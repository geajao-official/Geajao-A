// Mercury toggle: Liquid metal. The knob stretches into a bridge across the track, then pulls itself together on the other side.
// One file, no dependencies. From https://zerowing.in/toggles/
//
// Use it:
//   <script type="module" src="mercury.js"></script>
//
//   <tg-mercury style="display:block; width:360px; height:220px"></tg-mercury>
//
//   <script type="module">
//     const t = document.querySelector("tg-mercury");
//     t.addEventListener("change", (e) => console.log("on?", e.detail.checked));
//     // t.checked = true;  t.toggle();
//   </script>
//
// API: the `checked` attribute / .checked property, .toggle(), a "change" event ({detail: {checked}}).
// The switch scales to fit its box (designed at 360x220); fill="0.9" sets how much of the box it fills (default 0.82).
// The element paints its own scene background, so give it a rounded container if you want one.

// ---- shared base ----
// Shared base for every toggle in the library.
//
// Contract (every components/<id>.js follows it):
//   - `export default class extends ToggleBase` and `customElements.define('tg-<id>', …)` at the bottom.
//   - Override `template()` → HTML string for the shadow root (include its own <style>).
//     Everything is drawn inside a fixed design stage of W×H px (static W/H, default 360×220);
//     the base scales that stage to fit the host. The host itself is the full scene (paint
//     :host's background yourself if the style swaps day/night etc.).
//   - Override `render(on, instant)` → apply the on/off state. `instant` is true on first paint.
//   - Optional `tick(t, dt)` → called every animation frame while connected (t in ms, from
//     performance.now(), so a virtual clock can drive it). Return nothing.
//   - Any element with [data-hit] is the clickable switch; clicking it calls this.toggle().
//   - Time sources: only performance.now() / rAF / CSS transitions & animations. No setTimeout
//     chains for visible motion (capture seeks a virtual clock).
//
// Public API on every element: .checked (bool, reflects the `checked` attribute), .toggle(),
// 'change' event with detail {checked}. this.scale = current stage scale, this.dpr = devicePixelRatio.

class ToggleBase extends HTMLElement {
  static W = 360;
  static H = 220;
  static observedAttributes = ['checked'];

  constructor() {
    super();
    this.root = this.attachShadow({ mode: 'open' });
    this.scale = 1;
    this.dpr = Math.min(window.devicePixelRatio || 1, 2);
    this._raf = 0;
    this._last = 0;
  }

  template() { return ''; }
  render(_on, _instant) {}
  tick(_t, _dt) {}
  onResize() {}

  connectedCallback() {
    if (!this._built) {
      const { W, H } = this.constructor;
      this.root.innerHTML = `
        <style>
          :host { display: block; position: relative; overflow: hidden; contain: content; -webkit-tap-highlight-color: transparent; }
          .tg-stage { position: absolute; left: 50%; top: 50%; width: ${W}px; height: ${H}px;
            transform: translate(-50%, -50%) scale(var(--s, 1)); transform-origin: 50% 50%; }
          [data-hit] { cursor: pointer; }
        </style>
        <div class="tg-stage">${this.template()}</div>`;
      this.stage = this.root.querySelector('.tg-stage');
      this.root.addEventListener('click', (e) => {
        if (e.composedPath().some((n) => n instanceof Element && n.hasAttribute('data-hit'))) this.toggle();
      });
      this._built = true;
      this.setup?.();
      this.render(this.checked, true);
    }
    this._ro = new ResizeObserver(() => this._fit());
    this._ro.observe(this);
    this._fit();
    const loop = (t) => {
      const dt = this._last ? Math.min(t - this._last, 64) : 16;
      this._last = t;
      this.tick(t, dt);
      this._raf = requestAnimationFrame(loop);
    };
    this._raf = requestAnimationFrame(loop);
  }

  disconnectedCallback() {
    cancelAnimationFrame(this._raf);
    this._ro?.disconnect();
    this._last = 0;
  }

  _fit() {
    const { W, H } = this.constructor;
    const r = this.getBoundingClientRect();
    if (!r.width || !r.height) return;
    // Toggle fills ~78% of the shorter fit so every tile has breathing room.
    this.scale = Math.min(r.width / W, r.height / H) * (parseFloat(this.getAttribute('fill')) || 0.82);
    this.style.setProperty('--s', this.scale);
    this.onResize();
  }

  get checked() { return this.hasAttribute('checked'); }
  set checked(v) { this.toggleAttribute('checked', !!v); }

  attributeChangedCallback(name, oldV, newV) {
    if (name === 'checked' && this._built && (oldV === null) !== (newV === null)) {
      this.render(this.checked, false);
      this.dispatchEvent(new CustomEvent('change', { detail: { checked: this.checked }, bubbles: true }));
    }
  }

  toggle() { this.checked = !this.checked; }

  $(sel) { return this.root.querySelector(sel); }
  $$(sel) { return [...this.root.querySelectorAll(sel)]; }

  // Size a <canvas> to cover `w×h` design px at full device resolution.
  sizeCanvas(cv, w, h) {
    const k = this.scale * this.dpr;
    cv.width = Math.max(1, Math.round(w * k));
    cv.height = Math.max(1, Math.round(h * k));
    cv.style.width = w + 'px';
    cv.style.height = h + 'px';
    const ctx = cv.getContext('2d');
    ctx.setTransform(k, 0, 0, k, 0, 0);
    return ctx;
  }
}


const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v));
const lerp = (a, b, t) => a + (b - a) * t;

// ---- Mercury ----
// Mercury — a liquid-metal knob in a dark glass pill. Three acts on one timeline:
//   leave  — the leading edge shoots out along the track;
//   middle — a LIQUID BRIDGE spans the whole track, rippling, its neck thinning and pulsing
//            while mass flows across and the track light shifts dim → cool;
//   arrive — the trailing end thins and snaps, the droplet is pulled in, the mass wobbles to rest.
// Goo = SVG blur + alpha threshold used as a MASK, so the chrome painted underneath stays crisp.

// Library-standard geometry (matches Snow Globe): bezel 330×160 at (15,30), window 300×130 inset 15, knob Ø112.
const CY = 110, R = 56, X_OFF = 95, X_ON = 265;
const DUR = 1900, P1 = 0.2, P2 = 0.68;   // leave | middle (bridge) | arrive
const NRIP = 7;                          // ripple beads riding the bridge
const smooth = (x) => x * x * (3 - 2 * x);
const inOut = (x) => (x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2);
const outC = (x) => 1 - Math.pow(1 - x, 3);

export default class Mercury extends ToggleBase {
  template() {
    return `
<style>
  :host { background: radial-gradient(120% 90% at 50% 30%, #1c1f25 0%, #0d0f13 55%, #060709 100%); }
  svg { position: absolute; inset: 0; width: 360px; height: 220px; overflow: visible; }
  .glow, .tint, .dotOn, .dotOff { transition: none !important; }
  .glow { opacity: 0; }
  .tint { opacity: 0; }
  :host([checked]) .glow { opacity: .7; }
  :host([checked]) .tint { opacity: 1; }
  .dotOff { transition: opacity .5s; }
  :host([checked]) .dotOff { opacity: .15; }
  .dotOn { opacity: .12; }
  :host([checked]) .dotOn { opacity: 1; }
</style>
<svg viewBox="0 0 360 220" data-hit>
  <defs>
    <filter id="goo" x="-50%" y="-50%" width="200%" height="200%" color-interpolation-filters="sRGB">
      <feGaussianBlur in="SourceGraphic" stdDeviation="10"/>
      <feColorMatrix values="1 0 0 0 0  0 1 0 0 0  0 0 1 0 0  0 0 0 26 -11"/>
    </filter>
    <filter id="soft" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="6"/></filter>
    <filter id="soft2" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="2.2"/></filter>
    <filter id="big" x="-100%" y="-100%" width="300%" height="300%"><feGaussianBlur stdDeviation="22"/></filter>
    <filter id="drop" x="-40%" y="-40%" width="180%" height="200%">
      <feDropShadow dx="0" dy="6" stdDeviation="5" flood-color="#000" flood-opacity=".7"/>
    </filter>

    <clipPath id="pill"><rect x="30" y="45" width="300" height="130" rx="65"/></clipPath>
    <!-- brushed gunmetal bezel -->
    <linearGradient id="bzG" x1="0" y1="30" x2="0" y2="190" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#5a6069"/><stop offset=".12" stop-color="#3a3f47"/><stop offset=".5" stop-color="#262a30"/>
      <stop offset=".88" stop-color="#1b1e23"/><stop offset="1" stop-color="#2c3037"/>
    </linearGradient>
    <linearGradient id="bzSheen" x1="15" y1="0" x2="345" y2="0" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#fff" stop-opacity="0"/><stop offset=".3" stop-color="#fff" stop-opacity=".07"/>
      <stop offset=".42" stop-color="#fff" stop-opacity="0"/><stop offset=".7" stop-color="#fff" stop-opacity=".05"/><stop offset="1" stop-color="#fff" stop-opacity="0"/>
    </linearGradient>
    <filter id="brush" x="0" y="0" width="100%" height="100%">
      <feTurbulence type="fractalNoise" baseFrequency="0.004 0.9" numOctaves="2" seed="4"/>
      <feColorMatrix values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  0 0 0 .09 0"/>
    </filter>
    <filter id="bzDrop" x="-20%" y="-30%" width="140%" height="180%">
      <feDropShadow dx="0" dy="16" stdDeviation="14" flood-color="#000" flood-opacity=".7"/>
    </filter>
    <clipPath id="bzClip"><rect x="15" y="30" width="330" height="160" rx="80"/></clipPath>

    <linearGradient id="trackBg" x1="0" y1="45" x2="0" y2="175" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#030405"/><stop offset=".55" stop-color="#0b0d11"/><stop offset="1" stop-color="#171a20"/>
    </linearGradient>
    <linearGradient id="trackTint" x1="30" y1="0" x2="330" y2="0" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#0d2236" stop-opacity=".2"/><stop offset=".7" stop-color="#1d5d8f" stop-opacity=".55"/><stop offset="1" stop-color="#5ec4ff" stop-opacity=".75"/>
    </linearGradient>
    <linearGradient id="innerShade" x1="0" y1="45" x2="0" y2="175" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#000" stop-opacity=".85"/><stop offset=".3" stop-color="#000" stop-opacity="0"/>
      <stop offset=".85" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#fff" stop-opacity=".07"/>
    </linearGradient>
    <linearGradient id="rim" x1="0" y1="45" x2="0" y2="175" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#fff" stop-opacity=".02"/><stop offset=".55" stop-color="#fff" stop-opacity=".04"/><stop offset="1" stop-color="#fff" stop-opacity=".28"/>
    </linearGradient>
    <linearGradient id="glassTop" x1="0" y1="47" x2="0" y2="90" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#fff" stop-opacity=".16"/><stop offset="1" stop-color="#fff" stop-opacity="0"/>
    </linearGradient>

    <!-- chrome: vertical sky / horizon / ground bands -->
    <radialGradient id="chromeV" cx="95" cy="${CY - 140}" r="206" gradientUnits="userSpaceOnUse">
      <stop offset=".36" stop-color="#fbfdff"/><stop offset=".5" stop-color="#d6dfe9"/>
      <stop offset=".6" stop-color="#8794a3"/><stop offset=".665" stop-color="#2c323b"/>
      <stop offset=".705" stop-color="#0e1115"/><stop offset=".8" stop-color="#46505c"/>
      <stop offset=".9" stop-color="#aab7c6"/><stop offset="1" stop-color="#e9f0f7"/>
    </radialGradient>
    <!-- horizontal studio softbox reflections, follow the blob -->
    <linearGradient id="chromeH" x1="-88" y1="0" x2="88" y2="0" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#000" stop-opacity=".55"/><stop offset=".2" stop-color="#000" stop-opacity=".05"/>
      <stop offset=".3" stop-color="#fff" stop-opacity=".22"/><stop offset=".48" stop-color="#fff" stop-opacity="0"/>
      <stop offset=".7" stop-color="#000" stop-opacity="0"/><stop offset=".86" stop-color="#9fdcff" stop-opacity=".18"/>
      <stop offset="1" stop-color="#000" stop-opacity=".6"/>
    </linearGradient>
    <radialGradient id="edge" cx="0" cy="${CY}" r="${R + 6}" gradientUnits="userSpaceOnUse">
      <stop offset=".62" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".55"/>
    </radialGradient>
    <radialGradient id="ledOn"><stop offset="0" stop-color="#d8f3ff"/><stop offset=".4" stop-color="#5ec4ff"/><stop offset="1" stop-color="#5ec4ff" stop-opacity="0"/></radialGradient>

    <mask id="goomask" maskUnits="userSpaceOnUse" x="0" y="0" width="360" height="220">
      <g filter="url(#goo)" fill="#fff">
        <ellipse class="mBody"/>
        <ellipse class="mHead"/>
        <ellipse class="mNeck"/>
        <circle class="mDrop"/>
        ${Array.from({ length: NRIP }, () => '<circle class="mRip"/>').join('')}
      </g>
    </mask>
  </defs>

  <!-- ambient cool light when on -->
  <ellipse class="glow" cx="255" cy="114" rx="120" ry="66" fill="#2f8fd6" opacity="0" filter="url(#big)" style="mix-blend-mode:screen"/>

  <!-- track -->
  <!-- bezel: physical gunmetal frame, 15px thick -->
  <rect x="15" y="30" width="330" height="160" rx="80" fill="url(#bzG)" filter="url(#bzDrop)"/>
  <g clip-path="url(#bzClip)"><rect x="15" y="30" width="330" height="160" filter="url(#brush)"/>
    <rect x="15" y="30" width="330" height="160" fill="url(#bzSheen)"/></g>
  <rect x="15.75" y="30.75" width="328.5" height="158.5" rx="79.25" fill="none" stroke="#fff" stroke-opacity=".16" stroke-width="1.5"/>
  <rect x="15" y="30" width="330" height="160" rx="80" fill="none" stroke="#000" stroke-opacity=".5" stroke-width="1"/>
  <rect x="29" y="44" width="302" height="132" rx="66" fill="#08090b"/>
  <rect x="30" y="45" width="300" height="130" rx="65" fill="none" stroke="url(#rim)" stroke-width="1.5"/>
  <g clip-path="url(#pill)">
    <rect x="30" y="45" width="300" height="130" fill="url(#trackBg)"/>
    <rect class="tint" x="30" y="45" width="300" height="130" fill="url(#trackTint)"/>
    <circle class="dotOff" cx="95" cy="110" r="3.6" fill="#59616d"/>
    <circle class="dotOn" cx="265" cy="110" r="3.8" fill="#9fe0ff"/>
    <!-- floor reflection + contact shadow of the blob -->
    <ellipse class="shadow" cx="95" cy="168" rx="56" ry="11" fill="#000" opacity=".8" filter="url(#soft)"/>
    <ellipse class="reflect" cx="95" cy="164" rx="36" ry="6" fill="#c9e9ff" opacity=".08" filter="url(#soft2)"/>
    <rect x="30" y="45" width="300" height="130" fill="url(#innerShade)"/>
    <!-- recessed lip -->
    <rect x="30" y="45" width="300" height="130" rx="65" fill="none" stroke="#000" stroke-opacity=".55" stroke-width="10" filter="url(#soft2)"/>
  </g>

  <!-- the liquid metal -->
  <g filter="url(#drop)">
    <g mask="url(#goomask)">
      <rect x="0" y="0" width="360" height="220" fill="url(#chromeV)"/>
      <rect class="hband" x="0" y="0" width="360" height="220" fill="url(#chromeH)"/>
      <rect class="edgeR" x="0" y="0" width="360" height="220" fill="url(#edge)"/>
      <ellipse class="spec" cx="88" cy="78" rx="19" ry="8" fill="#fff" opacity=".95" filter="url(#soft2)"/>
      <rect class="streak" x="80" y="62" width="4" height="96" fill="#fff" opacity=".0" filter="url(#soft2)"/>
      <ellipse class="cool" cx="95" cy="150" rx="40" ry="8" fill="#7fd0ff" opacity="0" filter="url(#soft)"/>
      <ellipse class="bspec" cx="180" cy="96" rx="80" ry="2.6" fill="#fff" opacity="0" filter="url(#soft2)"/>
      <ellipse class="bcool" cx="180" cy="126" rx="90" ry="4" fill="#8fdcff" opacity="0" filter="url(#soft2)"/>
    </g>
  </g>

  <!-- glass highlight over everything -->
  <g clip-path="url(#pill)" pointer-events="none">
    <rect x="52" y="47" width="256" height="36" rx="18" fill="url(#glassTop)"/>
  </g>
</svg>`;
  }

  setup() {
    const on = this.checked;
    this.p = on ? 1 : 0;
    this._dir = on ? 1 : -1;
    this.g = null;                                   // displayed (smoothed) geometry
    this.drop = { x: 0, v: 0, r: 0, tgt: 0, hold: 0 };
    this.w = 0; this.wv = 0; this.snapped = true; this.landed = true;
    this.el = {
      body: this.$('.mBody'), neck: this.$('.mNeck'), chromeV: this.$('#chromeV'), head: this.$('.mHead'), drop: this.$('.mDrop'),
      rips: this.$$('.mRip'), hband: this.$('.hband'), edge: this.$('#edge'), chromeH: this.$('#chromeH'),
      spec: this.$('.spec'), streak: this.$('.streak'), shadow: this.$('.shadow'), bspec: this.$('.bspec'), bcool: this.$('.bcool'),
      reflect: this.$('.reflect'), cool: this.$('.cool'), glow: this.$('.glow'), tint: this.$('.tint'),
      dotOff: this.$('.dotOff'), dotOn: this.$('.dotOn'),
    };
  }

  render(on, instant) {
    this._dir = on ? 1 : -1;
    if (instant) { this.p = on ? 1 : 0; this.g = null; return; }
    // a reversal mid-way restarts the snap/landing beats for the new direction
    const u = this._dir > 0 ? this.p : 1 - this.p;
    this.snapped = u > 0.84; this.landed = u > 0.97;
  }

  // Canonical shape for progress u (0 = sitting at A, 1 = sitting at B); A/B choice mirrors it.
  shape(u, t, A, B) {
    const X = (k) => A + (B - A) * k;               // 0..1 along the track, in travel direction
    const pulse = Math.sin(t * 0.013) * 0.5 + Math.sin(t * 0.021 + 1) * 0.5;
    if (u < P1) {                                    // leave: leading tip races out
      const e = inOut(u / P1);
      return { a: X(0), ra: lerp(R, 42, e), b: X(e), rb: lerp(32, 42, e), neck: lerp(34, 24, e), bridge: e * 0.7 };
    }
    if (u < P2) {                                    // middle: bridge spans the track
      const m = (u - P1) / (P2 - P1);
      const thin = Math.sin(Math.PI * m);
      return { a: X(0), ra: lerp(42, 36, m), b: X(1), rb: lerp(42, 48, m),
        neck: 24 - 9 * thin + 3.2 * pulse, bridge: 0.7 + 0.3 * thin };
    }
    const r = (u - P2) / (1 - P2);                   // arrive: trailing end thins, snaps, retracts
    if (r < 0.45) {
      const k = r / 0.45;
      return { a: X(0.05 * k), ra: lerp(36, 17, k), b: X(1), rb: lerp(48, 52, k), neck: lerp(15 + 3 * pulse, 5, k), bridge: lerp(0.9, 0.5, k) };
    }
    const k = outC(clamp((r - 0.45) / 0.4));
    return { a: X(lerp(0.05, 1, k)), ra: lerp(4, 0, k), b: X(1), rb: lerp(52, R, smooth(clamp((r - 0.45) / 0.55))),
      neck: lerp(5, 0, k), bridge: lerp(0.4, 0, k) };
  }

  tick(t, dt) {
    if (!this.el) return;
    const target = this.checked ? 1 : 0;
    if (this.p !== target) this.p = target > this.p ? Math.min(target, this.p + dt / DUR) : Math.max(target, this.p - dt / DUR);
    const A = this._dir > 0 ? X_OFF : X_ON, B = this._dir > 0 ? X_ON : X_OFF;
    const u = this._dir > 0 ? this.p : 1 - this.p;
    const g = this.shape(u, t, A, B);
    // smooth the displayed geometry so a mid-way reversal blends instead of jumping
    if (!this.g) this.g = { ...g };
    const k = 1 - Math.exp(-dt / 45);
    for (const key of ['a', 'ra', 'b', 'rb', 'neck', 'bridge']) this.g[key] += (g[key] - this.g[key]) * k;

    // snap beat: the trailing bulb becomes a droplet that surface tension pulls back in
    const d = this.drop;
    if (!this.snapped && u > 0.84 && u < 0.99) {
      this.snapped = true;
      d.x = A + (B - A) * 0.05; d.v = 0; d.r = 17; d.hold = t;
    }
    if (u < 0.5) this.snapped = false;
    if (d.r > 0) {
      d.tgt = B;
      if (t - d.hold > 110) {
        const h = dt / 1000;
        d.v += (-90 * (d.x - d.tgt) - 11 * d.v) * h; d.x += d.v * h;
      }
      if (Math.abs(d.x - d.tgt) < R * 0.75) d.r = Math.max(0, d.r - dt * 0.08);
    }
    // landing beat: wobble kick
    if (!this.landed && u > 0.97) { this.landed = true; this.wv += 7; }
    if (u < 0.5) this.landed = false;
    const h = dt / 1000;
    this.wv += (-420 * this.w - 9 * this.wv) * h; this.w += this.wv * h;
    this._draw(t);
  }

  _draw(t) {
    const g = this.g, e = this.el;
    if (!g) return;
    const lo = Math.min(g.a, g.b), hi = Math.max(g.a, g.b);
    const span = hi - lo, mid = (g.a + g.b) / 2;
    const aw = Math.abs(this.w);
    // bulbs (body = trailing end a, head = leading end b)
    e.body.setAttribute('cx', g.a); e.body.setAttribute('cy', CY);
    e.body.setAttribute('rx', Math.max(0, g.ra)); e.body.setAttribute('ry', Math.max(0, g.ra));
    e.head.setAttribute('cx', g.b); e.head.setAttribute('cy', CY + 0.1 * aw * R);
    e.head.setAttribute('rx', Math.max(0, g.rb * (1 + 0.14 * aw))); e.head.setAttribute('ry', Math.max(0, g.rb * (1 - 0.11 * aw)));
    // bridge neck
    e.neck.setAttribute('cx', mid); e.neck.setAttribute('cy', CY + 1);
    e.neck.setAttribute('rx', g.neck > 0.5 ? span / 2 + g.neck * 0.6 : 0); e.neck.setAttribute('ry', Math.max(0, g.neck));
    // ripples: beads that travel along the bridge and swell as they pass
    const rp = g.bridge;
    e.rips.forEach((c, i) => {
      const f = ((i + 0.5) / NRIP + t * 0.00042) % 1;
      const x = lo + span * (0.12 + 0.76 * f);
      const swell = Math.sin(Math.PI * f) * (0.7 + 0.3 * Math.sin(t * 0.01 + i * 1.7));
      const r = rp > 0.05 && span > 60 ? g.neck * (0.55 + 0.5 * swell) * rp : 0;
      c.setAttribute('cx', x); c.setAttribute('cy', CY + 1 + Math.sin(t * 0.012 + i) * 2.5 * rp); c.setAttribute('r', Math.max(0, r));
    });
    const d = this.drop;
    e.drop.setAttribute('cx', d.x); e.drop.setAttribute('cy', CY + 6); e.drop.setAttribute('r', d.r);

    // chrome follows the mass, stretched to the bridge length
    const sx = (span / 2 + R + 6) / (R + 6);
    const cx = mid;
    e.chromeH.setAttribute('gradientTransform', `translate(${cx} 0) scale(${sx} 1)`);
    e.chromeV.setAttribute('cx', cx);
    e.edge.setAttribute('cx', cx);
    e.edge.setAttribute('gradientTransform', `translate(${cx} ${CY}) scale(${sx} 1) translate(${-cx} ${-CY})`);
    const lead = Math.sign(g.b - g.a) || 0;
    const sp = clamp(span / 170);
    e.spec.setAttribute('cx', g.b - 17 - lead * 4);
    e.spec.setAttribute('rx', 19);
    e.streak.setAttribute('opacity', 0);
    e.bspec.setAttribute('cx', mid); e.bspec.setAttribute('rx', Math.max(0, span * 0.42));
    e.bspec.setAttribute('cy', CY - Math.max(g.neck, 6) * 0.72);
    e.bspec.setAttribute('opacity', (sp * 0.85).toFixed(3));
    e.shadow.setAttribute('cx', cx); e.shadow.setAttribute('rx', 50 + span * 0.55 + aw * 12);
    e.reflect.setAttribute('cx', cx); e.reflect.setAttribute('rx', 36 + span * 0.45);
    // light: dim → cool, swelling while the bridge spans the track
    const on = smooth(clamp((this.p - 0.15) / 0.7));
    const bridgeGlow = g.bridge * sp;
    e.tint.style.opacity = clamp(on + bridgeGlow * 0.35).toFixed(3);
    e.glow.style.opacity = (on * 0.7 + bridgeGlow * 0.25).toFixed(3);
    e.glow.setAttribute('cx', lerp(180, 255, on));
    e.dotOff.style.opacity = lerp(1, 0.15, on).toFixed(3);
    e.dotOn.style.opacity = lerp(0.12, 1, on).toFixed(3);
    e.cool.setAttribute('cx', g.b); e.cool.setAttribute('opacity', (on * 0.32).toFixed(3));
    e.bcool.setAttribute('cx', mid); e.bcool.setAttribute('rx', Math.max(0, span * 0.4));
    e.bcool.setAttribute('cy', CY + Math.max(g.neck, 6) * 0.7);
    e.bcool.setAttribute('opacity', (bridgeGlow * 0.55).toFixed(3));
  }
}

customElements.define('tg-mercury', Mercury);
