package com.example.ui.components

import android.Manifest
import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import org.webrtc.*

/** Carries the sound and picture of a connected call between the two phones. */
@Composable
fun WebRtcCall(callId: String, isCaller: Boolean, video: Boolean, muted: Boolean, videoOn: Boolean, front: Boolean) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        allowed = r.values.all { it }
    }
    LaunchedEffect(Unit) {
        ask.launch(if (video) arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
            else arrayOf(Manifest.permission.RECORD_AUDIO))
    }
    if (!allowed) return
    // The database is the same one the rest of the app uses.
    val session = remember(callId) {
        CallSessionMedia(context.applicationContext,
            FirebaseFirestore.getInstance(context.getString(com.example.R.string.firestore_database_id)).collection("calls").document(callId),
            isCaller, video)
    }
    DisposableEffect(session) { session.start(); onDispose { session.close() } }
    LaunchedEffect(muted, videoOn) { session.setEnabled(!muted, videoOn) }
    var lastFront by remember { mutableStateOf(true) }
    LaunchedEffect(front) { if (front != lastFront) { lastFront = front; session.switchCamera() } }

    Box(Modifier.fillMaxSize()) {
        if (video) {
            session.remote?.let { Track(it, session.egl, Modifier.fillMaxSize(), false) }
            session.local?.let { Track(it, session.egl, Modifier.align(Alignment.TopEnd).padding(16.dp).size(110.dp, 150.dp), true) }
        }
        Text(session.status, color = Color.White, modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp))
    }
}

@Composable
private fun Track(track: VideoTrack, egl: EglBase, modifier: Modifier, onTop: Boolean) {
    key(track) {
        AndroidView(
            factory = { SurfaceViewRenderer(it).apply { init(egl.eglBaseContext, null); setZOrderMediaOverlay(onTop); track.addSink(this) } },
            onRelease = { view -> runCatching { track.removeSink(view) }; view.release() },
            modifier = modifier
        )
    }
}

private class CallSessionMedia(
    private val context: Context,
    private val call: DocumentReference,
    private val isCaller: Boolean,
    private val video: Boolean
) {
    val egl: EglBase = EglBase.create()
    var remote by mutableStateOf<VideoTrack?>(null)
    var local by mutableStateOf<VideoTrack?>(null)
    var status by mutableStateOf("Connecting…")

    private var factory: PeerConnectionFactory? = null
    private var peer: PeerConnection? = null
    private var audio: AudioTrack? = null
    private var audioSource: AudioSource? = null
    private var videoSource: VideoSource? = null
    private var capturer: CameraVideoCapturer? = null
    private var helper: SurfaceTextureHelper? = null
    private var listener: ListenerRegistration? = null
    private var sent = false
    private var closed = false
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    fun start() {
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(context).createInitializationOptions())
        val f = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(egl.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl.eglBaseContext))
            .createPeerConnectionFactory()
        factory = f
        // STUN only. Add a TURN server for reliable calls on mobile data.
        val ice = listOf(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer())
        val pc = f.createPeerConnection(PeerConnection.RTCConfiguration(ice), object : PeerConnection.Observer {
            override fun onAddTrack(receiver: RtpReceiver, streams: Array<out MediaStream>) {
                (receiver.track() as? VideoTrack)?.let { track -> handler.post { remote = track } }
            }
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
                handler.post {
                    if (state == PeerConnection.IceConnectionState.CONNECTED) status = ""
                    if (state == PeerConnection.IceConnectionState.FAILED) status = "Could not connect on this network"
                }
            }
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) {
                if (state == PeerConnection.IceGatheringState.COMPLETE) handler.post { publish() }
            }
            override fun onSignalingChange(state: PeerConnection.SignalingState) {}
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceCandidate(candidate: IceCandidate) {}
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>) {}
            override fun onAddStream(stream: MediaStream) {}
            override fun onRemoveStream(stream: MediaStream) {}
            override fun onDataChannel(channel: DataChannel) {}
            override fun onRenegotiationNeeded() {}
        }) ?: return
        peer = pc
        audioSource = f.createAudioSource(MediaConstraints())
        audio = f.createAudioTrack("audio", audioSource).also { pc.addTrack(it) }
        if (video) {
            val cameras = Camera2Enumerator(context)
            val name = cameras.deviceNames.firstOrNull { cameras.isFrontFacing(it) } ?: cameras.deviceNames.firstOrNull()
            if (name != null) {
                val camera = cameras.createCapturer(name, null)
                val source = f.createVideoSource(false)
                helper = SurfaceTextureHelper.create("camera", egl.eglBaseContext)
                camera.initialize(helper, context, source.capturerObserver)
                camera.startCapture(640, 480, 30)
                capturer = camera
                videoSource = source
                local = f.createVideoTrack("video", source).also { pc.addTrack(it) }
            }
        }
        val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        manager.mode = AudioManager.MODE_IN_COMMUNICATION
        @Suppress("DEPRECATION")
        manager.isSpeakerphoneOn = video

        // The caller writes an offer; the other phone replies with an answer.
        val theirs = call.collection("rtc").document(if (isCaller) "answer" else "offer")
        if (isCaller) {
            // Remove an old answer before listening for the new one.
            call.collection("rtc").document("answer").delete().addOnCompleteListener {
                if (!closed) { pc.createOffer(sdp(), MediaConstraints()); listen(theirs) }
            }
        } else listen(theirs)
    }

    private fun listen(doc: DocumentReference) {
        listener = doc.addSnapshotListener { snap, error ->
            if (error != null) status = "Call setup was refused"
            val text = snap?.getString("sdp") ?: return@addSnapshotListener
            val pc = peer ?: return@addSnapshotListener
            if (pc.remoteDescription != null) return@addSnapshotListener
            val type = if (isCaller) SessionDescription.Type.ANSWER else SessionDescription.Type.OFFER
            pc.setRemoteDescription(object : SimpleSdp() {
                override fun onSetSuccess() { if (!isCaller) handler.post { peer?.createAnswer(sdp(), MediaConstraints()) } }
            }, SessionDescription(type, text))
        }
    }

    private fun sdp(): SdpObserver = object : SimpleSdp() {
        override fun onCreateSuccess(description: SessionDescription) {
            handler.post {
                peer?.setLocalDescription(SimpleSdp(), description)
                // Send after network addresses are gathered, or after four seconds.
                handler.postDelayed({ publish() }, 4000)
            }
        }
    }

    private fun publish() {
        val description = peer?.localDescription ?: return
        if (sent || closed) return
        sent = true
        call.collection("rtc").document(if (isCaller) "offer" else "answer").set(mapOf("sdp" to description.description))
    }

    fun setEnabled(microphone: Boolean, camera: Boolean) {
        audio?.setEnabled(microphone)
        local?.setEnabled(camera)
    }

    fun switchCamera() { capturer?.switchCamera(null) }

    fun close() {
        closed = true
        handler.removeCallbacksAndMessages(null)
        listener?.remove()
        val oldLocal = local
        local = null
        remote = null
        runCatching { capturer?.stopCapture() }
        capturer?.dispose()
        peer?.dispose()
        peer = null
        oldLocal?.dispose()
        videoSource?.dispose()
        audio?.dispose()
        audioSource?.dispose()
        helper?.dispose()
        factory?.dispose()
        (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).mode = AudioManager.MODE_NORMAL
        if (isCaller) call.collection("rtc").document("offer").delete()
    }
}

private open class SimpleSdp : SdpObserver {
    override fun onCreateSuccess(description: SessionDescription) {}
    override fun onSetSuccess() {}
    override fun onCreateFailure(error: String?) {}
    override fun onSetFailure(error: String?) {}
}
