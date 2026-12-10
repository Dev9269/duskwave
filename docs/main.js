/**
 * Duskwave landing — hero scene (step 2)
 * Fixed WebGL canvas: dusk ocean + 3D phone. Scroll scrubs timeline.
 */
import * as THREE from 'three';
import { RoundedBoxGeometry } from 'https://cdn.jsdelivr.net/npm/three@0.170.0/examples/jsm/geometries/RoundedBoxGeometry.js';

const CONFIG = {
  dprCap: 1.5,
  mobile: window.matchMedia('(max-width: 900px), (pointer: coarse)').matches,
  reduceMotion: window.matchMedia('(prefers-reduced-motion: reduce)').matches,
};

const state = {
  renderer: null, scene: null, camera: null,
  phone: null, phoneGroup: null, screenMat: null,
  wave: null, waveMat: null,
  clock: new THREE.Clock(),
  raf: 0, visible: true,
  scroll: 0,
  pointer: { x: 0, y: 0, tx: 0, ty: 0 },
  ready: false,
};

function init() {
  document.body.classList.toggle('reduce-motion', CONFIG.reduceMotion);

  // Reveal hero text immediately (even before 3D)
  revealHero();

  const canvas = document.getElementById('scene');
  if (!canvas) return;

  // WebGL support check
  const gl = canvas.getContext('webgl2') || canvas.getContext('webgl');
  if (!gl) {
    document.body.classList.add('no-webgl');
    return;
  }
  if (CONFIG.reduceMotion) {
    // Still show static 3D? no: respect reduced motion -> static layout
    // Keep a subtle static frame by rendering once.
  }

  setupRenderer(canvas);
  setupScene();
  createLights();
  createWave();
  createPhone();
  setupScroll();
  setupResize();
  setupVisibility();
  setupPointer();

  state.ready = true;
  state.clock.start();
  renderOnce(); // first frame
  if (!CONFIG.reduceMotion) requestAnimationFrame(tick);
  else renderOnce(); // static
}

function setupRenderer(canvas) {
  const renderer = new THREE.WebGLRenderer({
    canvas,
    antialias: !CONFIG.mobile,
    alpha: true,
    powerPreference: 'high-performance',
  });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, CONFIG.dprCap));
  renderer.setSize(window.innerWidth, window.innerHeight, false);
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.05;
  renderer.setClearColor(0x07070a, 1);
  state.renderer = renderer;
}

function setupScene() {
  const scene = new THREE.Scene();
  // Dusk fog: deep warm-violet dark
  scene.fog = new THREE.FogExp2(0x0a090d, 0.018);
  state.scene = scene;

  const camera = new THREE.PerspectiveCamera(42, window.innerWidth / window.innerHeight, 0.1, 120);
  setCameraForViewport(camera);
  scene.add(camera);
  state.camera = camera;
}

function setCameraForViewport(camera) {
  const w = window.innerWidth;
  const mobile = w < 900;
  // Camera framing: on mobile keep phone visible on the right/center-top area
  if (mobile) {
    camera.position.set(0.2, 1.4, 8.8);
    camera.lookAt(0.2, 0.2, 0);
    camera.fov = 48;
  } else {
    camera.position.set(-1.2, 1.35, 7.6);
    camera.lookAt(1.35, 0.55, 0);
    camera.fov = 40;
  }
  camera.updateProjectionMatrix();
}

function createLights() {
  const { scene } = state;
  const ambient = new THREE.AmbientLight(0x8a7a9a, 0.55);
  scene.add(ambient);

  // warm dusk key
  const key = new THREE.DirectionalLight(0xffc07a, 2.2);
  key.position.set(4, 5, 4);
  scene.add(key);

  // coral rim
  const rim = new THREE.DirectionalLight(0xff6a5a, 1.1);
  rim.position.set(-5, 2.5, -2);
  scene.add(rim);

  // violet fill
  const fill = new THREE.PointLight(0x8b7bff, 18, 30);
  fill.position.set(-3, 1.2, 4);
  scene.add(fill);

  // low amber bounce
  const bounce = new THREE.PointLight(0xffb86b, 10, 25);
  bounce.position.set(3, -1.5, 3);
  scene.add(bounce);
}
function createWave() {
  const { scene } = state;
  const mobile = CONFIG.mobile;
  const wSeg = mobile ? 120 : 220;
  const dSeg = mobile ? 70 : 120;
  const width = 26;
  const depth = 18;

  const geo = new THREE.PlaneGeometry(width, depth, wSeg, dSeg);
  geo.rotateX(-Math.PI * 2.2 / 8); // tilt back
  // We'll drive Y in JS for control and "reacts" later.
  const pos = geo.attributes.position;
  const base = new Float32Array(pos.array.length);
  base.set(pos.array);
  geo.userData.base = base;
  geo.userData.wSeg = wSeg;
  geo.userData.dSeg = dSeg;

  // Vertex colors: dusk amber -> violet
  const colors = new Float32Array(pos.count * 3);
  const c1 = new THREE.Color(0xffb86b);
  const c2 = new THREE.Color(0xff5d6c);
  const c3 = new THREE.Color(0x8b7bff);
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i);
    const z = pos.getZ(i);
    const t = (x / width + 0.5);
    const d = (z / depth + 0.5);
    const c = c1.clone().lerp(c2, Math.max(0, Math.min(1, t * 0.8 + 0.1))).lerp(c3, Math.max(0, Math.min(1, d * 0.55)));
    // fade edges
    const edge = Math.pow(Math.min(1, (0.5 - Math.abs(t - 0.5)) * 2), 0.5) * Math.pow(Math.min(1, (0.5 - Math.abs(d - 0.5)) * 2), 0.4);
    c.multiplyScalar(0.35 + edge * 0.9);
    colors[i * 3] = c.r; colors[i * 3 + 1] = c.g; colors[i * 3 + 2] = c.b;
  }
  geo.setAttribute('color', new THREE.BufferAttribute(colors, 3));

  const mat = new THREE.PointsMaterial({
    size: mobile ? 0.045 : 0.038,
    vertexColors: true,
    transparent: true,
    opacity: 0.92,
    blending: THREE.AdditiveBlending,
    depthWrite: false,
    sizeAttenuation: true,
  });

  const points = new THREE.Points(geo, mat);
  points.position.set(1.6, -1.65, -1.2);
  scene.add(points);

  // A subtle dark plane under wave for depth
  const floorGeo = new THREE.PlaneGeometry(40, 30);
  floorGeo.rotateX(-Math.PI / 2);
  const floorMat = new THREE.MeshBasicMaterial({ color: 0x07070a, transparent: true, opacity: 0.85 });
  const floor = new THREE.Mesh(floorGeo, floorMat);
  floor.position.set(1.6, -2.3, -1.2);
  scene.add(floor);

  state.wave = points;
  state.waveMat = mat;
}

function updateWave(time, intensityMul = 1) {
  const wave = state.wave;
  if (!wave) return;
  const geo = wave.geometry;
  const pos = geo.attributes.position;
  const base = geo.userData.base;
  const h = document.documentElement;
  const scroll = h.scrollTop / (h.scrollHeight - h.clientHeight || 1);
  const calm = Math.min(1, Math.max(0, (scroll - 0.65) * 2.2)); // calms toward dawn
  const intensity = (1.0 - calm * 0.55) * intensityMul;
  const t = time * 0.55;

  for (let i = 0; i < pos.count; i++) {
    const ix = i * 3;
    const bx = base[ix];
    const by = base[ix + 1];
    const bz = base[ix + 2];
    // layered sine waves
    const y =
      Math.sin(bx * 0.85 + t * 1.2) * 0.22 * intensity +
      Math.sin(bz * 1.2 + t * 0.9) * 0.18 * intensity +
      Math.sin((bx + bz) * 0.55 + t * 1.8) * 0.10 * intensity +
      Math.sin(bx * 2.2 - t * 0.7) * 0.05 * intensity;
    pos.array[ix + 1] = by + y;
  }
  pos.needsUpdate = true;

  // gentle drift
  wave.rotation.z = Math.sin(t * 0.15) * 0.01;
  wave.position.y = -1.65 + Math.sin(t * 0.3) * 0.04;
}
function createPhone() {
  const { scene } = state;
  const group = new THREE.Group();
  group.name = 'phoneGroup';

  // Phone dimensions (roughly modern phone proportions)
  const W = 2.05, H = 4.25, D = 0.16, R = 0.28;
  const bodyGeo = new RoundedBoxGeometry(W, H, D, 6, R);
  const bodyMat = new THREE.MeshPhysicalMaterial({
    color: 0x1a1820,
    metalness: 0.75,
    roughness: 0.28,
    clearcoat: 0.35,
    clearcoatRoughness: 0.35,
  });
  const body = new THREE.Mesh(bodyGeo, bodyMat);
  group.add(body);

  // Slight bezel frame
  const bezelGeo = new RoundedBoxGeometry(W - 0.08, H - 0.08, D + 0.01, 6, R - 0.03);
  const bezelMat = new THREE.MeshStandardMaterial({ color: 0x0c0b10, metalness: 0.5, roughness: 0.5 });
  const bezel = new THREE.Mesh(bezelGeo, bezelMat);
  bezel.position.z = 0.002;
  group.add(bezel);

  // Screen
  const screenW = W - 0.22;
  const screenH = H - 0.22;
  const screenGeo = new THREE.PlaneGeometry(screenW, screenH);
  const screenTex = createScreenTexture();
  screenTex.colorSpace = THREE.SRGBColorSpace;
  screenTex.anisotropy = state.renderer?.capabilities.getMaxAnisotropy?.() || 1;
  const screenMat = new THREE.MeshBasicMaterial({ map: screenTex, toneMapped: false });
  const screen = new THREE.Mesh(screenGeo, screenMat);
  screen.position.z = D / 2 + 0.012;
  screen.name = 'screen';
  group.add(screen);

  // Screen glow (fake bloom) - additive plane slightly larger
  const glowGeo = new THREE.PlaneGeometry(screenW + 0.35, screenH + 0.35);
  const glowMat = new THREE.MeshBasicMaterial({
    color: 0xffa86a,
    transparent: true,
    opacity: 0.12,
    blending: THREE.AdditiveBlending,
    depthWrite: false,
  });
  const glow = new THREE.Mesh(glowGeo, glowMat);
  glow.position.z = D / 2 - 0.01;
  glow.name = 'glow';
  group.add(glow);

  // Subtle camera notch hint
  const notchGeo = new RoundedBoxGeometry(0.34, 0.08, 0.02, 3, 0.03);
  const notchMat = new THREE.MeshBasicMaterial({ color: 0x050507 });
  const notch = new THREE.Mesh(notchGeo, notchMat);
  notch.position.set(0, H / 2 - 0.28, D / 2 + 0.02);
  group.add(notch);

  // Position for hero (right side)
  positionPhoneForViewport(group);

  scene.add(group);
  state.phone = screen;
  state.phoneGroup = group;
  state.screenMat = screenMat;
}

function positionPhoneForViewport(group) {
  const w = window.innerWidth;
  if (w < 900) {
    group.position.set(0.9, 0.2, 0.2);
    group.rotation.set(0.08, -0.42, 0.02);
    group.scale.setScalar(0.82);
  } else if (w < 1200) {
    group.position.set(2.1, 0.35, 0.1);
    group.rotation.set(0.06, -0.38, 0.01);
    group.scale.setScalar(0.92);
  } else {
    group.position.set(2.55, 0.4, 0.0);
    group.rotation.set(0.06, -0.42, 0.015);
    group.scale.setScalar(1);
  }
  // Store base transform for scroll animation
  group.userData.basePos = group.position.clone();
  group.userData.baseRot = group.rotation.clone();
  group.userData.baseScale = group.scale.x;
}

function createScreenTexture() {
  const c = document.createElement('canvas');
  c.width = 720; c.height = 1500;
  const ctx = c.getContext('2d');

  // background
  const bg = ctx.createLinearGradient(0, 0, 100, 1500);
  bg.addColorStop(0, '#1a1216');
  bg.addColorStop(0.35, '#120f16');
  bg.addColorStop(1, '#09080c');
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, c.width, c.height);

  // ambient glow
  const g1 = ctx.createRadialGradient(420, 420, 20, 420, 420, 520);
  g1.addColorStop(0, 'rgba(255,150,90,0.55)');
  g1.addColorStop(0.45, 'rgba(255,93,108,0.18)');
  g1.addColorStop(1, 'rgba(0,0,0,0)');
  ctx.fillStyle = g1; ctx.fillRect(0, 0, c.width, c.height);

  const g2 = ctx.createRadialGradient(220, 980, 20, 220, 980, 480);
  g2.addColorStop(0, 'rgba(139,123,255,0.30)');
  g2.addColorStop(1, 'rgba(0,0,0,0)');
  ctx.fillStyle = g2; ctx.fillRect(0, 0, c.width, c.height);

  // "album art" area
  roundRect(ctx, 90, 260, 540, 540, 42);
  const art = ctx.createLinearGradient(90, 260, 630, 800);
  art.addColorStop(0, '#4a2a2f');
  art.addColorStop(0.4, '#7a3a3a');
  art.addColorStop(0.7, '#3a2848');
  art.addColorStop(1, '#1a1422');
  ctx.fillStyle = art; ctx.fill();
  // ring
  ctx.strokeStyle = 'rgba(246,241,232,0.08)';
  ctx.lineWidth = 2; ctx.stroke();

  // vinyl-like circle
  ctx.save();
  ctx.beginPath(); ctx.arc(360, 530, 170, 0, Math.PI * 2); ctx.clip();
  const vinyl = ctx.createRadialGradient(360, 530, 20, 360, 530, 180);
  vinyl.addColorStop(0, '#ffb86b');
  vinyl.addColorStop(0.08, '#ff8a5c');
  vinyl.addColorStop(0.18, '#2a1f24');
  vinyl.addColorStop(0.5, '#171318');
  vinyl.addColorStop(0.52, '#2a2228');
  vinyl.addColorStop(1, '#0f0d12');
  ctx.fillStyle = vinyl; ctx.fill();
  for (let r = 50; r < 170; r += 12) {
    ctx.beginPath(); ctx.arc(360, 530, r, 0, Math.PI * 2);
    ctx.strokeStyle = 'rgba(246,241,232,0.04)'; ctx.lineWidth = 1; ctx.stroke();
  }
  ctx.beginPath(); ctx.arc(360, 530, 22, 0, Math.PI * 2);
  ctx.fillStyle = '#0b0a0d'; ctx.fill();
  ctx.restore();

  // text
  ctx.fillStyle = 'rgba(246,241,232,0.55)';
  ctx.font = '500 24px DM Sans, sans-serif';
  ctx.fillText('NOW PLAYING', 90, 180);

  ctx.fillStyle = '#f6f1e8';
  ctx.font = '700 64px DM Sans, sans-serif';
  ctx.fillText('After Dark', 90, 900);

  ctx.fillStyle = 'rgba(246,241,232,0.62)';
  ctx.font = '400 30px DM Sans, sans-serif';
  ctx.fillText('Duskwave', 90, 952);

  // progress bar
  roundRect(ctx, 90, 1035, 540, 6, 3);
  ctx.fillStyle = 'rgba(246,241,232,0.14)'; ctx.fill();
  roundRect(ctx, 90, 1035, 240, 6, 3);
  const bar = ctx.createLinearGradient(90, 0, 330, 0);
  bar.addColorStop(0, '#ffb86b'); bar.addColorStop(1, '#ff5d6c');
  ctx.fillStyle = bar; ctx.fill();
  ctx.beginPath(); ctx.arc(330, 1038, 9, 0, Math.PI*2); ctx.fillStyle = '#f6f1e8'; ctx.fill();

  ctx.fillStyle = 'rgba(246,241,232,0.45)';
  ctx.font = '400 22px DM Sans, sans-serif';
  ctx.fillText('1:12', 90, 1082);
  ctx.fillText('3:49', 578, 1082);

  // controls
  // prev
  ctx.strokeStyle = '#f6f1e8'; ctx.lineWidth = 3; ctx.lineCap = 'round';
  ctx.beginPath(); ctx.moveTo(250, 1180); ctx.lineTo(250, 1230); ctx.stroke();
  ctx.beginPath(); ctx.moveTo(310, 1180); ctx.lineTo(260, 1205); ctx.lineTo(310, 1230); ctx.closePath(); ctx.stroke();
  // play
  ctx.beginPath(); ctx.arc(360, 1205, 52, 0, Math.PI*2);
  const playG = ctx.createLinearGradient(308, 1153, 412, 1257);
  playG.addColorStop(0,'#ffb86b'); playG.addColorStop(1,'#ff5d6c');
  ctx.fillStyle = playG; ctx.fill();
  ctx.beginPath(); ctx.moveTo(348,1182); ctx.lineTo(382,1205); ctx.lineTo(348,1228); ctx.closePath();
  ctx.fillStyle = '#1a110b'; ctx.fill();
  // next
  ctx.strokeStyle = '#f6f1e8';
  ctx.beginPath(); ctx.moveTo(470, 1180); ctx.lineTo(470, 1230); ctx.stroke();
  ctx.beginPath(); ctx.moveTo(410, 1180); ctx.lineTo(460, 1205); ctx.lineTo(410, 1230); ctx.closePath(); ctx.stroke();

  // small brand
  ctx.fillStyle = 'rgba(246,241,232,0.35)';
  ctx.font = '600 20px DM Sans, sans-serif';
  ctx.letterSpacing = '4px';
  ctx.fillText('DUSKWAVE', 300, 1400);

  const tex = new THREE.CanvasTexture(c);
  tex.needsUpdate = true;
  return tex;
}

function roundRect(ctx, x, y, w, h, r) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
}
﻿const screens = { nowPlaying: null, library: null, lyrics: null };
let currentScreen = 'nowPlaying';

function makeScreenTextures() {
  screens.nowPlaying = state.screenMat?.map || createScreenTexture();
  screens.library = createLibraryTexture();
  screens.lyrics = createLyricsTexture();
  [screens.nowPlaying, screens.library, screens.lyrics].forEach(t => { if (t) { t.colorSpace = THREE.SRGBColorSpace; t.needsUpdate = true; } });
}

function setScreen(name) {
  if (!state.screenMat || !screens[name] || currentScreen === name) return;
  state.screenMat.map = screens[name];
  state.screenMat.needsUpdate = true;
  currentScreen = name;
}

function createLibraryTexture() {
  const c = document.createElement('canvas'); c.width = 720; c.height = 1500;
  const ctx = c.getContext('2d');
  const bg = ctx.createLinearGradient(0,0,0,1500); bg.addColorStop(0,'#15121a'); bg.addColorStop(1,'#08070b');
  ctx.fillStyle = bg; ctx.fillRect(0,0,720,1500);
  const g = ctx.createRadialGradient(540,300,10,540,300,420); g.addColorStop(0,'rgba(139,123,255,.35)'); g.addColorStop(1,'rgba(0,0,0,0)');
  ctx.fillStyle=g; ctx.fillRect(0,0,720,1500);
  ctx.fillStyle='rgba(246,241,232,.55)'; ctx.font='500 24px DM Sans, sans-serif'; ctx.fillText('YOUR LIBRARY', 72, 150);
  ctx.fillStyle='#f6f1e8'; ctx.font='700 62px DM Sans, sans-serif'; ctx.fillText('After Hours', 72, 240);
  ctx.fillStyle='rgba(246,241,232,.6)'; ctx.font='400 28px DM Sans, sans-serif'; ctx.fillText('Playlists  •  Local music  •  Queue', 72, 292);
  const items = [
    {t:'Midnight Drive', s:'Playlist • 24 tracks', c1:'#ffb86b', c2:'#ff5d6c'},
    {t:'Late Focus', s:'Local music • 18 tracks', c1:'#8b7bff', c2:'#5d6cff'},
    {t:'Neon Rain', s:'Playlist • 31 tracks', c1:'#ff7a7a', c2:'#a86bff'},
    {t:'Slow Burn', s:'Queue • 9 tracks', c1:'#f2a65a', c2:'#7b5cff'},
  ];
  items.forEach((it,i)=>{
    const y=360+i*170;
    roundRect(ctx,72,y,576,136,28); ctx.fillStyle='rgba(246,241,232,.05)'; ctx.fill();
    ctx.strokeStyle='rgba(246,241,232,.08)'; ctx.lineWidth=1.5; ctx.stroke();
    roundRect(ctx,96,y+22,92,92,22);
    const ag=ctx.createLinearGradient(96,y+22,188,y+114); ag.addColorStop(0,it.c1); ag.addColorStop(1,it.c2);
    ctx.fillStyle=ag; ctx.fill();
    ctx.fillStyle='#f6f1e8'; ctx.font='600 34px DM Sans, sans-serif'; ctx.fillText(it.t, 214, y+62);
    ctx.fillStyle='rgba(246,241,232,.55)'; ctx.font='400 24px DM Sans, sans-serif'; ctx.fillText(it.s, 214, y+100);
  });
  roundRect(ctx,52,1280,616,120,34); ctx.fillStyle='rgba(255,255,255,.07)'; ctx.fill();
  roundRect(ctx,78,1305,70,70,18); const mg=ctx.createLinearGradient(78,1305,148,1375); mg.addColorStop(0,'#ffb86b'); mg.addColorStop(1,'#ff5d6c'); ctx.fillStyle=mg; ctx.fill();
  ctx.fillStyle='#f6f1e8'; ctx.font='600 28px DM Sans, sans-serif'; ctx.fillText('After Dark', 170, 1338);
  ctx.fillStyle='rgba(246,241,232,.55)'; ctx.font='400 22px DM Sans, sans-serif'; ctx.fillText('Duskwave', 170, 1372);
  ctx.fillStyle='#f6f1e8'; ctx.beginPath(); ctx.moveTo(560,1322); ctx.lineTo(592,1340); ctx.lineTo(560,1358); ctx.closePath(); ctx.fill();
  ctx.fillStyle='rgba(246,241,232,.35)'; ctx.font='600 20px DM Sans, sans-serif'; ctx.fillText('DUSKWAVE', 300, 1460);
  const tex = new THREE.CanvasTexture(c); tex.needsUpdate=true; return tex;
}

function createLyricsTexture() {
  const c=document.createElement('canvas'); c.width=720; c.height=1500;
  const ctx=c.getContext('2d');
  const bg=ctx.createLinearGradient(0,0,120,1500); bg.addColorStop(0,'#1a1020'); bg.addColorStop(.5,'#120d18'); bg.addColorStop(1,'#08070b');
  ctx.fillStyle=bg; ctx.fillRect(0,0,720,1500);
  const g1=ctx.createRadialGradient(360,420,10,360,420,520); g1.addColorStop(0,'rgba(255,93,108,.28)'); g1.addColorStop(1,'rgba(0,0,0,0)');
  ctx.fillStyle=g1; ctx.fillRect(0,0,720,1500);
  const g2=ctx.createRadialGradient(520,980,10,520,980,420); g2.addColorStop(0,'rgba(139,123,255,.28)'); g2.addColorStop(1,'rgba(0,0,0,0)');
  ctx.fillStyle=g2; ctx.fillRect(0,0,720,1500);
  ctx.fillStyle='rgba(246,241,232,.55)'; ctx.font='500 24px DM Sans, sans-serif'; ctx.fillText('LYRICS', 72, 150);
  ctx.fillStyle='rgba(246,241,232,.35)'; ctx.font='700 54px DM Sans, sans-serif';
  ['The city sleeps', 'but the sound stays', 'in my bones'].forEach((l,i)=>ctx.fillText(l,72,360+i*78));
  ctx.fillStyle='#f6f1e8'; ctx.font='800 72px DM Sans, sans-serif';
  ctx.fillText('Feel every note',72,700);
  const grad=ctx.createLinearGradient(72,700,520,700); grad.addColorStop(0,'#ffb86b'); grad.addColorStop(1,'#ff5d6c');
  ctx.fillStyle=grad; ctx.fillText('after dark.',72,790);
  ctx.fillStyle='rgba(246,241,232,.28)'; ctx.font='700 54px DM Sans, sans-serif';
  ['Let it pull you', 'into the wave.'].forEach((l,i)=>ctx.fillText(l,72,930+i*78));
  roundRect(ctx,72,1220,576,6,3); ctx.fillStyle='rgba(246,241,232,.14)'; ctx.fill();
  roundRect(ctx,72,1220,320,6,3); const bar=ctx.createLinearGradient(72,0,392,0); bar.addColorStop(0,'#ffb86b'); bar.addColorStop(1,'#ff5d6c'); ctx.fillStyle=bar; ctx.fill();
  ctx.fillStyle='#f6f1e8'; ctx.font='600 30px DM Sans, sans-serif'; ctx.fillText('After Dark',72,1330);
  ctx.fillStyle='rgba(246,241,232,.55)'; ctx.font='400 24px DM Sans, sans-serif'; ctx.fillText('Duskwave',72,1370);
  ctx.fillStyle='rgba(246,241,232,.35)'; ctx.font='600 20px DM Sans, sans-serif'; ctx.fillText('DUSKWAVE', 300, 1460);
  const tex=new THREE.CanvasTexture(c); tex.needsUpdate=true; return tex;
}

﻿function setupScroll() {
  const progressBar = document.getElementById('scrollProgressBar');
  const updateProgress = () => {
    const h = document.documentElement;
    const p = h.scrollTop / (h.scrollHeight - h.clientHeight || 1);
    if (progressBar) progressBar.style.width = (p * 100) + '%';
  };
  window.addEventListener('scroll', updateProgress, { passive: true });
  updateProgress();

  // reveal non-hero elements
  const revealEls = [...document.querySelectorAll('.reveal')];
  if (CONFIG.reduceMotion || typeof gsap === 'undefined') {
    revealEls.forEach(el => { el.style.opacity = 1; el.style.transform = 'none'; });
  } else if (typeof ScrollTrigger !== 'undefined') {
    gsap.registerPlugin(ScrollTrigger);
    revealEls.forEach(el => {
      gsap.to(el, {
        opacity: 1, y: 0, duration: 0.9, ease: 'power3.out',
        scrollTrigger: { trigger: el, start: 'top 85%', once: true }
      });
    });
  } else {
    revealEls.forEach(el => { el.style.opacity = 1; el.style.transform = 'none'; });
  }

  // nav
  if (typeof ScrollTrigger !== 'undefined') {
    ScrollTrigger.create({ start: 20, onUpdate: (self) => document.getElementById('nav')?.classList.toggle('scrolled', self.scroll() > 20) });
  } else {
    window.addEventListener('scroll', () => document.getElementById('nav')?.classList.toggle('scrolled', window.scrollY > 20), { passive:true });
  }

  setupMidnightPanels();
  setupSceneTimeline();
}

function setupMidnightPanels() {
  const section = document.getElementById('midnight');
  const panels = [...document.querySelectorAll('.feature-panel')];
  const dots = [...document.querySelectorAll('.fdot')];
  if (!section || !panels.length) return;
  const setActive = (idx) => {
    panels.forEach((p,i)=>p.classList.toggle('is-active', i===idx));
    dots.forEach((d,i)=>d.classList.toggle('is-active', i===idx));
    const names = ['nowPlaying','library','lyrics'];
    setScreen(names[idx] || 'nowPlaying');
  };
  const onScroll = () => {
    const r = section.getBoundingClientRect();
    const vh = window.innerHeight || 1;
    const total = Math.max(1, r.height - vh);
    const progressed = Math.min(1, Math.max(0, (-r.top) / total));
    const idx = Math.min(2, Math.floor(progressed * 3));
    setActive(idx);
  };
  window.addEventListener('scroll', onScroll, { passive: true });
  onScroll();
}

function setupSceneTimeline() {
  if (CONFIG.reduceMotion || typeof gsap === 'undefined' || typeof ScrollTrigger === 'undefined') return;
  const group = state.phoneGroup;
  const cam = state.camera;
  if (!group || !cam) return;

  const mobile = window.innerWidth < 900;
  const basePos = group.userData.basePos.clone();
  const baseRot = group.userData.baseRot.clone();
  const baseScale = group.userData.baseScale;

  // Hero -> Nightfall
  gsap.timeline({
    scrollTrigger: { trigger: '#hero', start: 'top top', end: 'bottom top', scrub: 1.1 }
  }).to(group.position, { x: basePos.x + (mobile? -0.1:0.35), y: basePos.y + 0.45, z: basePos.z - 0.2, ease:'none' }, 0)
    .to(group.rotation, { x: baseRot.x + 0.08, y: baseRot.y + (mobile?0.18:0.30), z: baseRot.z - 0.01, ease:'none' }, 0)
    .to(group.scale, { x: baseScale*1.03, y: baseScale*1.03, z: baseScale*1.03, ease:'none' }, 0);

  // Camera push through nightfall
  const camBase = cam.position.clone();
  gsap.timeline({
    scrollTrigger: { trigger: '#nightfall', start: 'top bottom', end: 'bottom center', scrub: 1.2 }
  }).to(cam.position, {
    x: mobile ? camBase.x + 0.2 : camBase.x + 0.9,
    y: mobile ? camBase.y + 0.05 : camBase.y + 0.12,
    z: mobile ? camBase.z - 0.7 : camBase.z - 1.2,
    ease:'none',
    onUpdate: () => cam.lookAt(mobile ? 0.35 : 1.5, 0.45, 0),
  }, 0);

  // Midnight: rotate phone across feature beats
  gsap.timeline({
    scrollTrigger: { trigger: '#midnight', start: 'top center', end: 'bottom bottom', scrub: 1.1 }
  }).to(group.rotation, { y: baseRot.y + (mobile?0.35:0.55), x: baseRot.x + 0.02, ease:'none' }, 0)
    .to(group.position, { x: basePos.x + (mobile?0.0:0.55), y: basePos.y + 0.25, ease:'none' }, 0);

  // After hours: pull back slightly, bigger feel
  gsap.timeline({
    scrollTrigger: { trigger: '#afterhours', start: 'top bottom', end: 'bottom center', scrub: 1.1 }
  }).to(group.rotation, { y: baseRot.y + (mobile?0.15:0.18), x: baseRot.x + 0.04, ease:'none' }, 0)
    .to(group.position, { x: basePos.x + (mobile?0.0:0.25), y: basePos.y + 0.15, z: basePos.z + 0.2, ease:'none' }, 0)
    .to(cam.position, { z: mobile ? camBase.z - 0.2 : camBase.z - 0.6, ease:'none',
      onUpdate: () => cam.lookAt(mobile ? 0.25 : 1.2, 0.45, 0) }, 0);

  // Dawn: settle front
  gsap.timeline({
    scrollTrigger: { trigger: '#dawn', start: 'top 80%', end: 'bottom bottom', scrub: 1.2 }
  }).to(group.rotation, { x: baseRot.x, y: baseRot.y + 0.05, z: baseRot.z, ease:'none' }, 0)
    .to(group.position, { x: basePos.x + (mobile?-0.1:0.0), y: basePos.y + 0.1, z: basePos.z + 0.1, ease:'none' }, 0)
    .to(group.scale, { x: baseScale*0.98, y: baseScale*0.98, z: baseScale*0.98, ease:'none' }, 0);
}

﻿function setupPointer() {
  if (CONFIG.mobile || CONFIG.reduceMotion) return;
  window.addEventListener('pointermove', (e) => {
    state.pointer.tx = (e.clientX / window.innerWidth - 0.5);
    state.pointer.ty = (e.clientY / window.innerHeight - 0.5);
  }, { passive: true });
}

function setupResize() {
  let t;
  window.addEventListener('resize', () => {
    clearTimeout(t);
    t = setTimeout(() => {
      if (!state.renderer || !state.camera) return;
      const w = window.innerWidth, h = window.innerHeight;
      state.camera.aspect = w / h;
      setCameraForViewport(state.camera);
      state.renderer.setSize(w, h, false);
      state.renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, CONFIG.dprCap));
      if (state.phoneGroup) {
        positionPhoneForViewport(state.phoneGroup);
        ScrollTrigger?.refresh?.();
      }
      if (CONFIG.reduceMotion) renderOnce();
    }, 150);
  });
}

function setupVisibility() {
  document.addEventListener('visibilitychange', () => {
    state.visible = !document.hidden;
    if (state.visible && !CONFIG.reduceMotion) {
      state.clock.getDelta();
      requestAnimationFrame(tick);
    }
  });
}

function revealHero() {
  const els = [...document.querySelectorAll('.hero-reveal')];
  if (CONFIG.reduceMotion || typeof gsap === 'undefined') {
    els.forEach(el => { el.style.opacity = 1; el.style.transform = 'none'; });
    return;
  }
  document.body.classList.add('anim-ready');
  // ensure reveals start hidden for animation
  els.forEach(el => { el.style.opacity = 0; el.style.transform = 'translateY(26px)'; });
  gsap.to(els, { opacity: 1, y: 0, duration: 1.0, ease: 'power3.out', stagger: 0.12, delay: 0.1 });
}

function getScroll01() {
  const h = document.documentElement;
  return h.scrollTop / (h.scrollHeight - h.clientHeight || 1);
}

function tick() {
  if (!state.ready || !state.visible || CONFIG.reduceMotion) return;
  const t = state.clock.getElapsedTime();
  const s = getScroll01();

  // pointer parallax near top only
  state.pointer.x += (state.pointer.tx - state.pointer.x) * 0.03;
  state.pointer.y += (state.pointer.ty - state.pointer.y) * 0.03;
  if (state.phoneGroup && !CONFIG.mobile && window.scrollY < window.innerHeight * 0.45) {
    const baseRot = state.phoneGroup.userData.baseRot;
    if (baseRot) {
      state.phoneGroup.rotation.y = baseRot.y + state.pointer.x * 0.10;
      state.phoneGroup.rotation.x = baseRot.x - state.pointer.y * 0.05;
    }
  }

  // scene mood: after hours stronger, dawn calmer
  const after = smoothstep(0.62, 0.78, s);
  const dawn = smoothstep(0.82, 0.96, s);
  const intensity = 1 + after * 0.7 - dawn * 0.9;
  updateWave(t, intensity);

  // fog / color shift
  if (state.scene && state.scene.fog) {
    const fogNight = smoothstep(0.15, 0.45, s);
    const fogDawn = smoothstep(0.80, 0.98, s);
    state.scene.fog.density = 0.018 + fogNight * 0.006 - fogDawn * 0.008;
    // tint toward violet at night, warm at dawn
    const nightC = new THREE.Color(0x0a090d).lerp(new THREE.Color(0x0b0914), fogNight);
    const finalC = nightC.lerp(new THREE.Color(0x120f0c), fogDawn);
    state.scene.fog.color.copy(finalC);
    state.renderer.setClearColor(finalC, 1);
  }

  state.renderer.render(state.scene, state.camera);
  requestAnimationFrame(tick);
}

function smoothstep(a,b,x){ const t = Math.min(1, Math.max(0, (x-a)/(b-a||1))); return t*t*(3-2*t); }

function renderOnce() {
  if (!state.renderer || !state.scene || !state.camera) return;
  updateWave(0.5, 1);
  state.renderer.render(state.scene, state.camera);
}

function init() {
  document.body.classList.toggle('reduce-motion', CONFIG.reduceMotion);
  revealHero();

  const canvas = document.getElementById('scene');
  if (!canvas) return;
  const gl = canvas.getContext('webgl2') || canvas.getContext('webgl');
  if (!gl) { document.body.classList.add('no-webgl'); return; }

  setupRenderer(canvas);
  setupScene();
  createLights();
  createWave();
  createPhone();
  makeScreenTextures();
  setupScroll();
  setupResize();
  setupVisibility();
  setupPointer();

  state.ready = true;
  state.clock.start();
  renderOnce();
  if (!CONFIG.reduceMotion) requestAnimationFrame(tick);
  else renderOnce();
}

init();

