package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.CrimsonHonor
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AppSoundStyle(
    val id: String,
    val label: String,
    val shortLabel: String
) {
    CHIME("chime", "Cadet Chime", "Chime"),
    COSMIC("cosmic", "Cosmic Drift", "Cosmic"),
    SOFT("soft", "Soft Felt", "Soft"),
    CRISP("crisp", "Crisp Tactical", "Crisp");

    companion object {
        fun fromId(raw: String?): AppSoundStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: CHIME
    }
}

enum class InteractionSoundKind {
    CLICK,
    TAB,
    CONFIRM,
    TOGGLE_ON,
    TOGGLE_OFF
}

/**
 * Persistent user preferences for startup and button interaction sound effects.
 * Thread-safe and safe to query from unit tests even before [init] is called.
 */
object AudioPreferences {
    private const val PREFS_NAME = "geajao_audio_prefs"
    private const val KEY_MUTED = "is_muted"
    private const val KEY_STARTUP_ENABLED = "startup_sound_enabled"
    private const val KEY_BUTTON_ENABLED = "button_sound_enabled"
    private const val KEY_MASTER_VOLUME = "master_volume"
    private const val KEY_SOUND_STYLE = "sound_style"

    const val DEFAULT_VOLUME = 0.72f

    private val _isMuted = MutableStateFlow(false)
    val isMutedFlow: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _startupSoundEnabled = MutableStateFlow(true)
    val startupSoundEnabledFlow: StateFlow<Boolean> = _startupSoundEnabled.asStateFlow()

    private val _buttonSoundEnabled = MutableStateFlow(true)
    val buttonSoundEnabledFlow: StateFlow<Boolean> = _buttonSoundEnabled.asStateFlow()

    private val _masterVolume = MutableStateFlow(DEFAULT_VOLUME)
    val masterVolumeFlow: StateFlow<Float> = _masterVolume.asStateFlow()

    private val _soundStyle = MutableStateFlow(AppSoundStyle.CHIME)
    val soundStyleFlow: StateFlow<AppSoundStyle> = _soundStyle.asStateFlow()

    @Volatile
    private var isInitialized = false

    val isMuted: Boolean get() = _isMuted.value
    val startupSoundEnabled: Boolean get() = _startupSoundEnabled.value
    val buttonSoundEnabled: Boolean get() = _buttonSoundEnabled.value
    val masterVolume: Float get() = _masterVolume.value
    val soundStyle: AppSoundStyle get() = _soundStyle.value

    fun init(context: Context) {
        if (isInitialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _isMuted.value = prefs.getBoolean(KEY_MUTED, false)
        _startupSoundEnabled.value = prefs.getBoolean(KEY_STARTUP_ENABLED, true)
        _buttonSoundEnabled.value = prefs.getBoolean(KEY_BUTTON_ENABLED, true)
        _masterVolume.value = prefs.getFloat(KEY_MASTER_VOLUME, DEFAULT_VOLUME).coerceIn(0f, 1f)
        _soundStyle.value = AppSoundStyle.fromId(prefs.getString(KEY_SOUND_STYLE, AppSoundStyle.CHIME.id))
        isInitialized = true
    }

    fun setMuted(context: Context?, muted: Boolean) {
        _isMuted.value = muted
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()?.putBoolean(KEY_MUTED, muted)?.apply()
    }

    fun setStartupSoundEnabled(context: Context?, enabled: Boolean) {
        _startupSoundEnabled.value = enabled
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()?.putBoolean(KEY_STARTUP_ENABLED, enabled)?.apply()
    }

    fun setButtonSoundEnabled(context: Context?, enabled: Boolean) {
        _buttonSoundEnabled.value = enabled
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()?.putBoolean(KEY_BUTTON_ENABLED, enabled)?.apply()
    }

    fun setMasterVolume(context: Context?, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _masterVolume.value = clamped
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()?.putFloat(KEY_MASTER_VOLUME, clamped)?.apply()
    }

    fun setSoundStyle(context: Context?, style: AppSoundStyle) {
        _soundStyle.value = style
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()?.putString(KEY_SOUND_STYLE, style.id)?.apply()
    }

    fun resetDefaults(context: Context?) {
        _isMuted.value = false
        _startupSoundEnabled.value = true
        _buttonSoundEnabled.value = true
        _masterVolume.value = DEFAULT_VOLUME
        _soundStyle.value = AppSoundStyle.CHIME
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean(KEY_MUTED, false)
            ?.putBoolean(KEY_STARTUP_ENABLED, true)
            ?.putBoolean(KEY_BUTTON_ENABLED, true)
            ?.putFloat(KEY_MASTER_VOLUME, DEFAULT_VOLUME)
            ?.putString(KEY_SOUND_STYLE, AppSoundStyle.CHIME.id)
            ?.apply()
    }

    fun effectiveStartupVolume(): Float =
        if (_isMuted.value || !_startupSoundEnabled.value) 0f else _masterVolume.value.coerceIn(0f, 1f)

    fun effectiveButtonVolume(): Float =
        if (_isMuted.value || !_buttonSoundEnabled.value) 0f else _masterVolume.value.coerceIn(0f, 1f)
}

/**
 * M3 Audio Settings panel allowing cadets to mute or customize startup chimes,
 * button interaction sounds, master volume, and sound synthesis style.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isMuted by AudioPreferences.isMutedFlow.collectAsStateWithLifecycle()
    val startupEnabled by AudioPreferences.startupSoundEnabledFlow.collectAsStateWithLifecycle()
    val buttonEnabled by AudioPreferences.buttonSoundEnabledFlow.collectAsStateWithLifecycle()
    val masterVolume by AudioPreferences.masterVolumeFlow.collectAsStateWithLifecycle()
    val soundStyle by AudioPreferences.soundStyleFlow.collectAsStateWithLifecycle()
    val lastPulseMs by StartupSoundEngine.lastAudioPulseMs.collectAsStateWithLifecycle()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("audio_settings_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Audio Muted" else "Audio Settings",
                        tint = if (isMuted) CrimsonHonor else MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Audio & Sound Effects",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isMuted) "All app sounds muted" else "${soundStyle.label} • ${(masterVolume * 100).roundToInt()}% volume",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (isMuted) CrimsonHonor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(
                    onClick = {
                        AudioPreferences.resetDefaults(context)
                        StartupSoundEngine.playInteraction(InteractionSoundKind.CONFIRM)
                    },
                    modifier = Modifier.testTag("audio_reset_defaults_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset Audio Defaults",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", maxLines = 1)
                }
            }

            // Live Animated Audio Waveform Visualizer (reacts to style, volume, mute & test clicks)
            AnimatedAudioWaveformVisualizer(
                barCount = 26,
                isActive = !isMuted && (startupEnabled || buttonEnabled),
                isMuted = isMuted,
                amplitudeScale = masterVolume.coerceIn(0.15f, 1f),
                soundStyle = soundStyle,
                pulseTimestampMs = lastPulseMs,
                height = 68.dp,
                darkBackdrop = true,
                testTagName = "audio_settings_waveform_visualizer"
            )

            // Master Mute Toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isMuted) CrimsonHonor.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(
                    1.dp,
                    if (isMuted) CrimsonHonor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mute All Sounds",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMuted) CrimsonHonor else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Silence startup chime & button taps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SquashToggleSwitch(
                        checked = isMuted,
                        onCheckedChange = { mute ->
                            AudioPreferences.setMuted(context, mute)
                            if (!mute) {
                                StartupSoundEngine.playInteraction(InteractionSoundKind.TOGGLE_ON, forcePreview = true)
                            }
                        },
                        activeColor = CrimsonHonor,
                        playSound = false,
                        modifier = Modifier.testTag("audio_master_mute_toggle")
                    )
                }
            }

            // Startup Chime Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = if (startupEnabled && !isMuted) EmeraldVerified else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Startup Chime",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Plays with logo launch animation",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SquashToggleSwitch(
                    checked = startupEnabled,
                    enabled = !isMuted,
                    onCheckedChange = { AudioPreferences.setStartupSoundEnabled(context, it) },
                    modifier = Modifier.testTag("audio_startup_toggle")
                )
            }

            // Button & Interaction Sounds Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = if (buttonEnabled && !isMuted) EmeraldVerified else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Button & Tap Sounds",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Subtle audio feedback on controls",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SquashToggleSwitch(
                    checked = buttonEnabled,
                    enabled = !isMuted,
                    onCheckedChange = { enabled ->
                        AudioPreferences.setButtonSoundEnabled(context, enabled)
                        if (enabled && !isMuted) {
                            StartupSoundEngine.playInteraction(InteractionSoundKind.TOGGLE_ON, forcePreview = true)
                        }
                    },
                    playSound = false,
                    modifier = Modifier.testTag("audio_button_sounds_toggle")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            // Master Volume Slider with Velocity Tilt
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sound Effects Volume",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isMuted) "Muted" else "${(masterVolume * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (isMuted) CrimsonHonor else MaterialTheme.colorScheme.primary
                    )
                }
                VelocityTiltSlider(
                    value = masterVolume,
                    onValueChange = { AudioPreferences.setMasterVolume(context, it) },
                    valueRange = 0f..1f,
                    labelFormatter = { "${(it * 100).roundToInt()}%" },
                    modifier = Modifier.testTag("audio_volume_slider")
                )
            }

            // Sound Style Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Sound Style",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppSoundStyle.entries.forEach { style ->
                        FilterChip(
                            selected = soundStyle == style,
                            onClick = {
                                AudioPreferences.setSoundStyle(context, style)
                                if (!isMuted) {
                                    StartupSoundEngine.playInteraction(InteractionSoundKind.TAB, forcePreview = true)
                                }
                            },
                            label = { Text(style.shortLabel, maxLines = 1) },
                            modifier = Modifier.testTag("audio_style_${style.id}")
                        )
                    }
                }
            }

            // Preview Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            StartupSoundEngine.playChime(forcePreview = true)
                        }
                    },
                    enabled = !isMuted && masterVolume > 0.01f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audio_test_startup_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Test Startup Sound",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test Startup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        StartupSoundEngine.playInteraction(InteractionSoundKind.CLICK, forcePreview = true)
                    },
                    enabled = !isMuted && masterVolume > 0.01f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audio_test_click_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = "Test Button Sound",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test Click", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
