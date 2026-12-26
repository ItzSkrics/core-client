// The 3D you on the home page: your skin on a glowing ring, in one of ten calm poses.
// It stands at a slight angle and looks toward your mouse; drag to turn it and it eases back.
// Changing pose blends into the new one. The pose you pick is remembered.
(function () {
  const canvas = document.getElementById('stage-canvas');
  const stage = document.getElementById('stage');
  if (!canvas || !stage || !window.skinview3d || !window.CORE_POSES) return;

  const POSES = window.CORE_POSES;
  const nameEl = document.getElementById('pose-name');
  const dotsEl = document.getElementById('pose-dots');
  const burstEl = document.getElementById('stage-burst');
  const homePage = document.getElementById('page-home');
  const floorEl = stage.querySelector('.stage-floor');

  let viewer;
  try {
    viewer = new skinview3d.SkinViewer({ canvas, width: 300, height: 400, pixelRatio: 'match-device' });
  } catch (e) {
    stage.style.display = 'none'; // no WebGL: just leave the space empty
    return;
  }
  viewer.fov = 36;
  viewer.zoom = 0.74;
  viewer.autoRotate = false;
  viewer.controls.enableRotate = false; // we turn the player ourselves (see "turning")
  viewer.controls.enableZoom = false;
  viewer.controls.enablePan = false;
  viewer.background = null;
  viewer.globalLight.intensity = 3.2;
  viewer.cameraLight.intensity = 0.7;

  // ---------- size ----------
  function fit() {
    const r = canvas.getBoundingClientRect();
    if (r.width > 10 && r.height > 10) viewer.setSize(Math.round(r.width), Math.round(r.height));
  }
  new ResizeObserver(fit).observe(stage);

  // ---------- only draw while you can see it ----------
  function visible() {
    return !document.hidden && homePage && homePage.classList.contains('active') && stage.offsetParent !== null;
  }
  function updatePaused() {
    viewer.renderPaused = !visible();
  }
  document.addEventListener('visibilitychange', updatePaused);
  if (homePage) new MutationObserver(updatePaused).observe(homePage, { attributes: true, attributeFilter: ['class'] });

  // ---------- poses ----------
  let index = Math.max(0, POSES.findIndex((p) => p.id === localStorage.getItem('core.pose')));
  const dots = POSES.map((p, i) => {
    const b = document.createElement('button');
    b.title = p.name;
    b.addEventListener('click', () => setPose(i, true));
    dotsEl.appendChild(b);
    return b;
  });

  // ---------- blending and looking ----------
  const ease = (k) => (k <= 0 ? 0 : k >= 1 ? 1 : k * k * (3 - 2 * k));
  const player = viewer.playerObject;
  const sk = player.skin;
  const parts = () => [sk.head, sk.body, sk.rightArm, sk.leftArm, sk.rightLeg, sk.leftLeg, player, player.cape];
  let blendFrom = null, blendK = 1;
  function snapshot() {
    return parts().map((o) => [o.rotation.x, o.rotation.y, o.rotation.z, o.position.x, o.position.y, o.position.z]);
  }
  function restore(state) {
    parts().forEach((o, i) => {
      const f = state[i];
      o.rotation.set(f[0], f[1], f[2]);
      o.position.set(f[3], f[4], f[5]);
    });
  }
  function blend(dt) {
    if (!blendFrom || blendK >= 1) return;
    blendK = Math.min(1, blendK + dt / 0.5);
    const e = ease(blendK);
    parts().forEach((o, i) => {
      const f = blendFrom[i];
      o.rotation.set(f[0] + (o.rotation.x - f[0]) * e, f[1] + (o.rotation.y - f[1]) * e, f[2] + (o.rotation.z - f[2]) * e);
      o.position.set(f[3] + (o.position.x - f[3]) * e, f[4] + (o.position.y - f[4]) * e, f[5] + (o.position.z - f[5]) * e);
    });
  }

  // where your mouse is, -1..1 across the window (smoothed in tick)
  let mouseX = 0, mouseY = 0, lookYaw = 0, lookPitch = 0, lookAmount = 1;
  window.addEventListener('mousemove', (e) => {
    mouseX = Math.max(-1, Math.min(1, (e.clientX / window.innerWidth) * 2 - 1));
    mouseY = Math.max(-1, Math.min(1, (e.clientY / window.innerHeight) * 2 - 1));
  });
  document.addEventListener('mouseleave', () => { mouseX = 0; mouseY = 0; });
  function look() {
    const a = lookAmount;
    sk.head.rotation.y += lookYaw * a * 0.8;
    sk.head.rotation.x += lookPitch * a;
    sk.body.rotation.y += lookYaw * a * 0.12;
  }

  function setPose(i, fancy) {
    index = (i + POSES.length) % POSES.length;
    const pose = POSES[index];
    blendFrom = fancy ? snapshot() : null;
    blendK = fancy ? 0 : 1;
    const anim = pose.make();
    const update = anim.update.bind(anim);
    let raw = null; // the pose as the animation left it, before looking and blending
    anim.update = (p, dt) => {
      if (raw) restore(raw); // some animations leave joints alone: start them from the clean pose
      update(p, dt);
      raw = snapshot();
      look();
      blend(dt);
    };
    viewer.animation = anim;
    zoomTarget = pose.id === 'fly' ? 0.62 : 0.74;
    lookTarget = pose.look === undefined ? 1 : pose.look;
    nameEl.textContent = pose.name;
    dots.forEach((d, k) => d.classList.toggle('on', k === index));
    try { localStorage.setItem('core.pose', pose.id); } catch (_) {}
    if (fancy) {
      nameEl.classList.remove('swap');
      void nameEl.offsetWidth;
      nameEl.classList.add('swap');
      burst();
    }
  }
  let zoomTarget = 0.74, lookTarget = 1;
  document.getElementById('pose-prev').addEventListener('click', () => setPose(index - 1, true));
  document.getElementById('pose-next').addEventListener('click', () => setPose(index + 1, true));

  function burst() {
    burstEl.classList.remove('go');
    void burstEl.offsetWidth;
    burstEl.classList.add('go');
  }

  // ---------- turning ----------
  const REST = 0.32; // a slight three-quarter view
  const wrapper = viewer.playerWrapper;
  let yaw = REST, yawVel = 0, dragging = false, dragX = 0, released = 0;
  canvas.addEventListener('pointerdown', (e) => {
    dragging = true;
    dragX = e.clientX;
    yawVel = 0;
    canvas.setPointerCapture(e.pointerId);
  });
  canvas.addEventListener('pointermove', (e) => {
    if (!dragging) return;
    const d = (e.clientX - dragX) * 0.012;
    dragX = e.clientX;
    yaw += d;
    yawVel = d;
  });
  const release = () => { if (dragging) { dragging = false; released = performance.now(); } };
  canvas.addEventListener('pointerup', release);
  canvas.addEventListener('pointercancel', release);

  // ---------- entrance and per-frame easing ----------
  let dropStart = 0; // when the entrance began (0 = waiting for the skin)
  let last = performance.now();
  canvas.style.opacity = '0';
  function tick(now) {
    const dt = Math.min(0.05, (now - last) / 1000);
    last = now;
    // entrance: rise a little and fade in
    let y = -6;
    if (dropStart) {
      const k = Math.min(1, (now - dropStart) / 1100);
      const e = 1 - Math.pow(1 - k, 3);
      y = -6 * (1 - e);
      canvas.style.opacity = String(e);
      if (!tick.landed && k > 0.35) { tick.landed = true; burst(); }
    }
    wrapper.position.y = y;

    // turning: momentum after a drag, then glide back to the resting angle
    if (!dragging) {
      yaw += yawVel;
      yawVel *= Math.pow(0.9, dt * 60);
      if (now - released > 1400) {
        const target = REST + Math.round((yaw - REST) / (2 * Math.PI)) * 2 * Math.PI;
        yaw += (target - yaw) * (1 - Math.exp(-dt * 2.6));
      }
    }
    wrapper.rotation.y = yaw;

    // look toward the mouse, relative to where the body faces
    const f = 1 - Math.exp(-dt * 5);
    const wantYaw = Math.max(-0.75, Math.min(0.75, mouseX * 0.85 - (yaw - REST) - REST * 0.6));
    lookYaw += (wantYaw - lookYaw) * f;
    lookPitch += (mouseY * 0.35 - lookPitch) * f;
    lookAmount += (lookTarget - lookAmount) * f;
    viewer.zoom += (zoomTarget - viewer.zoom) * (1 - Math.exp(-dt * 4));

    placeFloor();
    requestAnimationFrame(tick);
  }
  requestAnimationFrame(tick);

  // Put the glowing floor right under the feet: project the floor point through the 3D camera.
  function placeFloor() {
    const cam = viewer.camera;
    if (!cam || !cam.matrixWorldInverse) return;
    cam.updateMatrixWorld();
    const v = cam.matrixWorldInverse.elements, pm = cam.projectionMatrix.elements;
    const px = 0, py = -16.5, pz = 0; // the player's feet (model units)
    const vx = v[0] * px + v[4] * py + v[8] * pz + v[12];
    const vy = v[1] * px + v[5] * py + v[9] * pz + v[13];
    const vz = v[2] * px + v[6] * py + v[10] * pz + v[14];
    const cy = pm[1] * vx + pm[5] * vy + pm[9] * vz + pm[13];
    const cw = pm[3] * vx + pm[7] * vy + pm[11] * vz + pm[15];
    if (Math.abs(cw) < 1e-6) return;
    const ndcY = cy / cw;
    const top = canvas.offsetTop + (1 - ndcY) / 2 * canvas.clientHeight;
    floorEl.style.top = top + 'px';
    // ring size follows the zoom, so it always matches the player
    const vx2 = v[0] * 12 + v[4] * py + v[8] * pz + v[12], vy2 = v[1] * 12 + v[5] * py + v[9] * pz + v[13], vz2 = v[2] * 12 + v[6] * py + v[10] * pz + v[14];
    const cx2 = pm[0] * vx2 + pm[4] * vy2 + pm[8] * vz2 + pm[12], cw2 = pm[3] * vx2 + pm[7] * vy2 + pm[11] * vz2 + pm[15];
    const cx1 = pm[0] * vx + pm[4] * vy + pm[8] * vz + pm[12];
    const r = Math.abs(cx2 / cw2 - cx1 / cw) / 2 * canvas.clientWidth;
    const size = Math.max(80, Math.min(320, r * 2));
    floorEl.style.width = size + 'px';
    floorEl.style.height = size + 'px';
  }

  // ---------- your skin ----------
  async function loadSkin() {
    let url = null;
    try { url = window.coreApi && (await window.coreApi.skin()); } catch (_) {}
    try {
      if (url) await viewer.loadSkin(url, { model: 'auto-detect' });
    } catch (_) {}
    fit();
    setPose(index, false);
    // drop in once the launcher has finished its intro
    const start = () => { if (!dropStart) { dropStart = performance.now(); tick.landed = false; } };
    if (document.body.classList.contains('booting')) {
      const mo = new MutationObserver(() => {
        if (!document.body.classList.contains('booting')) { mo.disconnect(); setTimeout(start, 450); }
      });
      mo.observe(document.body, { attributes: true, attributeFilter: ['class'] });
    } else {
      start();
    }
  }
  loadSkin();

  // sign in / out: swap the skin without replaying the entrance
  async function reloadSkin() {
    let url = null;
    try { url = window.coreApi && (await window.coreApi.skin()); } catch (_) {}
    try {
      if (url) await viewer.loadSkin(url, { model: 'auto-detect' });
      else viewer.resetSkin();
    } catch (_) {}
    burst();
  }
  // ---------- your cape picture ----------
  // Lays the 10:16 picture out like a Minecraft cape texture (64 x 32, here 16x bigger).
  function capeCanvas(img) {
    const S = 16, c = document.createElement('canvas');
    c.width = 64 * S; c.height = 32 * S;
    const g = c.getContext('2d');
    g.imageSmoothingEnabled = true;
    g.imageSmoothingQuality = 'high';
    // average colour for the edges
    const t = document.createElement('canvas'); t.width = t.height = 1;
    const tg = t.getContext('2d'); tg.drawImage(img, 0, 0, 1, 1);
    const [r, gg, b] = tg.getImageData(0, 0, 1, 1).data;
    g.fillStyle = `rgb(${Math.round(r * 0.7)}, ${Math.round(gg * 0.7)}, ${Math.round(b * 0.7)})`;
    g.fillRect(0, 0, 22 * S, 17 * S);
    g.drawImage(img, 1 * S, 1 * S, 10 * S, 16 * S);        // outside (seen from behind)
    g.drawImage(img, 12 * S, 1 * S, 10 * S, 16 * S);       // inside, darker
    g.fillStyle = 'rgba(8,9,12,0.6)';
    g.fillRect(12 * S, 1 * S, 10 * S, 16 * S);
    return c;
  }
  async function loadCape() {
    let c = null;
    try { c = window.coreApi && window.coreApi.cape && (await window.coreApi.cape.get()); } catch (_) {}
    try {
      if (c && c.on && c.image) {
        const img = new Image();
        img.src = c.image;
        await img.decode();
        await viewer.loadCape(capeCanvas(img));
      } else {
        viewer.loadCape(null);
      }
    } catch (_) {}
  }
  loadCape();

  if (window.coreApi && window.coreApi.on) {
    window.coreApi.on('cape-changed', () => { loadCape(); burst(); });
    window.coreApi.on('skin-changed', () => reloadSkin());
    window.coreApi.on('account', () => reloadSkin());
  }
  updatePaused();
})();
