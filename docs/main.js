import * as THREE from 'three';

(() => {
  'use strict';

  // ---------------------------
  // Helpers / state
  // ---------------------------
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const finePointer = window.matchMedia('(pointer:fine)').matches;
  const saveData = !!(navigator.connection && (navigator.connection.saveData || /2g/.test(navigator.connection.effectiveType || '')));

  // mark JS active
  document.body.classList.remove('no-js');
  document.body.classList.add('js');

  // ---------------------------
  // LOADER
  // ---------------------------
  const loader = $('#loader');
  const loaderFill = $('#loaderFill');
  function runLoader() {
    if (!loader || reduceMotion) {
      if (loader) loader.classList.add('hidden');
      document.body.classList.remove('loading');
      startIntro();
      return;
    }
    document.body.classList.add('loading');
    let p = 0;
    const tick = () => {
      p += Math.random() * 18 + 8;
      if (p > 100) p = 100;
      if (loaderFill) loaderFill.style.width = p + '%';
      if (p < 100) {
        setTimeout(tick, 120 + Math.random() * 140);
      } else {
        setTimeout(() => {
          loader.classList.add('hidden');
          document.body.classList.remove('loading');
          startIntro();
        }, 350);
      }
    };
    setTimeout(tick, 120);
  }

  // ---------------------------
  // NAV
  // ---------------------------
  const nav = $('#nav');
  const menuBtn = $('#menuBtn');
  const navMenu = $('#navMenu');

  function onScroll() {
    if (nav) nav.classList.toggle('scrolled', window.scrollY > 20);
  }
  window.addEventListener('scroll', onScroll, { passive: true });
  onScroll();

  if (menuBtn && navMenu) {
    menuBtn.addEventListener('click', () => {
      const open = navMenu.classList.toggle('open');
      menuBtn.classList.toggle('open', open);
      menuBtn.setAttribute('aria-expanded', open ? 'true' : 'false');
    });
    $$('#navMenu a').forEach(a => a.addEventListener('click', () => {
      navMenu.classList.remove('open');
      menuBtn.classList.remove('open');
      menuBtn.setAttribute('aria-expanded', 'false');
    }));
    document.addEventListener('click', (e) => {
      if (!navMenu.classList.contains('open')) return;
      if (nav.contains(e.target)) return;
      navMenu.classList.remove('open');
      menuBtn.classList.remove('open');
      menuBtn.setAttribute('aria-expanded', 'false');
    });
  }

  // Smooth anchor offset for fixed nav
  $$('a[href^="#"]').forEach(a => {
    a.addEventListener('click', (e) => {
      const id = a.getAttribute('href');
      if (!id || id === '#') return;
      const el = $(id);
      if (!el) return;
      e.preventDefault();
      const top = el.getBoundingClientRect().top + window.scrollY - 86;
      window.scrollTo({ top: Math.max(0, top), behavior: reduceMotion ? 'auto' : 'smooth' });
    });
  });

  // ---------------------------
  // CURSOR GLOW
  // ---------------------------
  const cursorGlow = $('#cursorGlow');
  if (cursorGlow && finePointer && !reduceMotion) {
    let cx = window.innerWidth / 2, cy = window.innerHeight / 2;
    let tx = cx, ty = cy;
    window.addEventListener('pointermove', (e) => { tx = e.clientX; ty = e.clientY; }, { passive: true });
    const rafCursor = () => {
      cx += (tx - cx) * 0.08;
      cy += (ty - cy) * 0.08;
      cursorGlow.style.transform = `translate(${cx - 210}px, ${cy - 210}px)`;
      requestAnimationFrame(rafCursor);
    };
    rafCursor();
  }

  // ---------------------------
  // MAGNETIC BUTTONS
  // ---------------------------
  if (finePointer && !reduceMotion) {
    $$('.mag').forEach(btn => {
      btn.addEventListener('pointermove', (e) => {
        const r = btn.getBoundingClientRect();
        const x = e.clientX - (r.left + r.width / 2);
        const y = e.clientY - (r.top + r.height / 2);
        btn.style.transform = `translate(${x * 0.18}px, ${y * 0.18}px)`;
      });
      btn.addEventListener('pointerleave', () => { btn.style.transform = ''; });
    });
  }

  // ---------------------------
  // REVEAL (fallback + GSAP ScrollTrigger)
  // ---------------------------
  function setupReveals() {
    const items = $$('.reveal');
    if (reduceMotion || !('IntersectionObserver' in window)) {
      items.forEach(el => el.classList.add('visible'));
      return;
    }
    // If GSAP ScrollTrigger is available, use it. Otherwise fallback.
    if (window.gsap && window.ScrollTrigger) {
      window.gsap.registerPlugin(window.ScrollTrigger);
      items.forEach((el) => {
        window.gsap.to(el, {
          opacity: 1,
          y: 0,
          duration: 0.9,
          ease: 'power3.out',
          scrollTrigger: {
            trigger: el,
            start: 'top 88%',
            once: true
          }
        });
      });
    } else {
      const io = new IntersectionObserver((entries) => {
        entries.forEach(e => { if (e.isIntersecting) { e.target.classList.add('visible'); io.unobserve(e.target); } });
      }, { threshold: 0.12, rootMargin: '0px 0px -30px 0px' });
      items.forEach(el => io.observe(el));
    }
  }

  // ---------------------------
  // HERO INTRO (GSAP)
  // ---------------------------
  function startIntro() {
    const heroItems = $$('.hero-anim');
    const titleLines = $$('.hero-title .line .word-solid, .hero-title .line .word-stroke, .hero-title .line .word-gradient');
    const player = $('.player');

    if (reduceMotion || !window.gsap) {
      heroItems.forEach(el => { el.style.opacity = 1; el.style.transform = 'none'; });
      setupReveals();
      return;
    }

    const tl = window.gsap.timeline({ defaults: { ease: 'power3.out' } });
    tl.from('.brand', { y: -20, opacity: 0, duration: 0.7 }, 0);
    tl.from('.nav-center, .nav-links a:not(.nav-dl):not(.nav-star), .menu-btn', { y: -16, opacity: 0, duration: 0.7, stagger: 0.05 }, 0.05);
    // The outlined download button is animated separately so its final state is
    // always opaque, even if the generic stagger tween is interrupted.
    tl.fromTo('.nav-star',
      { y: -16, opacity: 0 },
      { y: 0, opacity: 1, duration: 0.7, clearProps: 'opacity,transform' },
      0.3);
    tl.fromTo('.nav-dl',
      { y: -16, opacity: 0 },
      { y: 0, opacity: 1, duration: 0.7, clearProps: 'opacity,transform' },
      0.25);
    tl.from('.eyebrow.hero-anim', { y: 24, opacity: 0, duration: 0.8 }, 0.15);
    tl.from(titleLines, { yPercent: 110, opacity: 0, duration: 1.05, stagger: 0.12 }, 0.25);
    tl.from('.hero-lead', { y: 24, opacity: 0, duration: 0.9 }, 0.7);
    tl.from('.hero-actions .btn', { y: 20, opacity: 0, duration: 0.8, stagger: 0.1 }, 0.85);
    tl.from('.hero-meta .meta-item', { y: 20, opacity: 0, duration: 0.7, stagger: 0.08 }, 0.95);
    if (player) tl.from(player, { y: 40, opacity: 0, duration: 1.1, rotateX: 6, rotateY: -10 }, 0.35);
    tl.from('.scroll-cue', { y: -10, opacity: 0, duration: 0.8 }, 1.1);

    // gentle floating for player
    window.gsap.to(player, { y: -10, duration: 3.2, ease: 'sine.inOut', yoyo: true, repeat: -1, delay: 1.5 });

    setupReveals();
    setupScrollEffects();
  }

  function setupScrollEffects() {
    if (!window.gsap || !window.ScrollTrigger || reduceMotion) return;
    const g = window.gsap;

    // parallax glows
    $$('.hero-glow').forEach((el, i) => {
      g.to(el, {
        y: i === 0 ? 120 : -100,
        x: i === 0 ? -40 : 40,
        ease: 'none',
        scrollTrigger: { trigger: '.hero', start: 'top top', end: 'bottom top', scrub: 1 }
      });
    });

    // ticker speed feel (subtle scale)
    g.from('.ticker-track', {
      opacity: 0.6, duration: 1,
      scrollTrigger: { trigger: '.ticker', start: 'top 95%', once: true }
    });

    // section titles
    $$('.section-title.reveal').forEach((el) => {
      // already handled by reveal; add a little horizontal accent motion to accent text
      const accent = el.querySelector('.accent');
      if (accent) {
        g.fromTo(accent, { backgroundPositionX: '0%' }, {
          backgroundPositionX: '100%',
          ease: 'none',
          scrollTrigger: { trigger: el, start: 'top 85%', end: 'bottom 20%', scrub: 1 }
        });
      }
    });

    // preview cards parallax
    $$('.preview-card').forEach((card, i) => {
      const img = card.querySelector('img');
      if (!img) return;
      g.fromTo(img, { y: -18 }, { y: 18, ease: 'none', scrollTrigger: { trigger: card, start: 'top bottom', end: 'bottom top', scrub: 1 } });
    });

    // download glow
    const dglow = $('.download-glow');
    if (dglow) {
      g.to(dglow, { x: -60, y: 40, scale: 1.15, ease: 'none', scrollTrigger: { trigger: '.download-box', start: 'top bottom', end: 'bottom top', scrub: 1 } });
    }
  }
  // ---------------------------
  // THREE.JS BACKGROUND
  // ---------------------------
  function initThree() {
    const canvas = $('#bg3d');
    if (!canvas || reduceMotion || saveData) return false;
    if (typeof THREE === 'undefined') return false;

    let renderer;
    try {
      renderer = new THREE.WebGLRenderer({ canvas, antialias: window.devicePixelRatio < 2, alpha: true, powerPreference: 'high-performance' });
    } catch (e) {
      return false;
    }

    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(50, window.innerWidth / window.innerHeight, 0.1, 100);
    camera.position.set(0, 0, 18);

    const dpr = Math.min(window.devicePixelRatio || 1, 1.8);
    renderer.setPixelRatio(dpr);
    renderer.setSize(window.innerWidth, window.innerHeight, false);
    renderer.setClearColor(0x000000, 0);

    // lights
    const ambient = new THREE.AmbientLight(0xffffff, 0.2);
    scene.add(ambient);
    const p1 = new THREE.PointLight(0xc8ff5a, 18, 80);
    p1.position.set(8, 6, 10);
    scene.add(p1);
    const p2 = new THREE.PointLight(0xff4d5e, 12, 80);
    p2.position.set(-10, -6, 8);
    scene.add(p2);
    const p3 = new THREE.PointLight(0x52e5ff, 8, 80);
    p3.position.set(0, 8, 6);
    scene.add(p3);

    const group = new THREE.Group();
    scene.add(group);

    // rings
    const ringMat1 = new THREE.MeshBasicMaterial({ color: 0xc8ff5a, wireframe: true, transparent: true, opacity: 0.16 });
    const ringMat2 = new THREE.MeshBasicMaterial({ color: 0xff4d5e, wireframe: true, transparent: true, opacity: 0.10 });
    const ring1 = new THREE.Mesh(new THREE.TorusGeometry(7.5, 0.015, 16, 160), ringMat1);
    ring1.position.set(4.5, 0.5, -2);
    ring1.rotation.x = 1.1;
    ring1.rotation.y = 0.3;
    group.add(ring1);

    const ring2 = new THREE.Mesh(new THREE.TorusGeometry(5.2, 0.012, 16, 140), ringMat2);
    ring2.position.set(4.5, 0.5, -2);
    ring2.rotation.x = 0.7;
    ring2.rotation.y = -0.5;
    group.add(ring2);

    const ring3 = new THREE.Mesh(new THREE.TorusGeometry(10.5, 0.01, 16, 180), new THREE.MeshBasicMaterial({ color: 0x52e5ff, wireframe: true, transparent: true, opacity: 0.06 }));
    ring3.position.set(-4, -1, -6);
    ring3.rotation.x = 1.4;
    ring3.rotation.y = 0.2;
    group.add(ring3);

    // central orb (wireframe icosahedron)
    const orb = new THREE.Mesh(
      new THREE.IcosahedronGeometry(2.4, 2),
      new THREE.MeshStandardMaterial({ color: 0x1a1d16, emissive: 0xc8ff5a, emissiveIntensity: 0.18, wireframe: true, transparent: true, opacity: 0.35, roughness: 0.4, metalness: 0.2 })
    );
    orb.position.set(5.2, 0.2, -1);
    group.add(orb);

    // inner core
    const core = new THREE.Mesh(
      new THREE.SphereGeometry(1.1, 24, 24),
      new THREE.MeshBasicMaterial({ color: 0xc8ff5a, transparent: true, opacity: 0.06 })
    );
    core.position.copy(orb.position);
    group.add(core);

    // particles
    const isMobile = window.innerWidth < 900;
    const count = isMobile ? 700 : 1600;
    const positions = new Float32Array(count * 3);
    const colors = new Float32Array(count * 3);
    const colorA = new THREE.Color(0xc8ff5a);
    const colorB = new THREE.Color(0x52e5ff);
    const colorC = new THREE.Color(0xff4d5e);
    for (let i = 0; i < count; i++) {
      const i3 = i * 3;
      const r = 8 + Math.random() * 18;
      const theta = Math.random() * Math.PI * 2;
      const phi = Math.acos(2 * Math.random() - 1);
      positions[i3] = r * Math.sin(phi) * Math.cos(theta);
      positions[i3 + 1] = (Math.random() - 0.5) * 18;
      positions[i3 + 2] = (Math.random() - 0.5) * 14 - 4;
      const c = Math.random() < 0.6 ? colorA : (Math.random() < 0.7 ? colorB : colorC);
      const intensity = 0.4 + Math.random() * 0.6;
      colors[i3] = c.r * intensity;
      colors[i3 + 1] = c.g * intensity;
      colors[i3 + 2] = c.b * intensity;
    }
    const geo = new THREE.BufferGeometry();
    geo.setAttribute('position', new THREE.BufferAttribute(positions, 3));
    geo.setAttribute('color', new THREE.BufferAttribute(colors, 3));
    const points = new THREE.Points(geo, new THREE.PointsMaterial({ size: 0.045, vertexColors: true, transparent: true, opacity: 0.85, blending: THREE.AdditiveBlending, depthWrite: false }));
    scene.add(points);

    // waveform line
    const waveCount = 120;
    const waveGeo = new THREE.BufferGeometry();
    const wavePos = new Float32Array(waveCount * 3);
    for (let i = 0; i < waveCount; i++) {
      wavePos[i * 3] = (i / (waveCount - 1)) * 26 - 13;
      wavePos[i * 3 + 1] = -4.5;
      wavePos[i * 3 + 2] = -2;
    }
    waveGeo.setAttribute('position', new THREE.BufferAttribute(wavePos, 3));
    const waveMat = new THREE.LineBasicMaterial({ color: 0xc8ff5a, transparent: true, opacity: 0.18 });
    const wave = new THREE.Line(waveGeo, waveMat);
    scene.add(wave);

    // mouse
    let mx = 0, my = 0, txm = 0, tym = 0;
    if (finePointer) {
      window.addEventListener('pointermove', (e) => {
        txm = (e.clientX / window.innerWidth - 0.5) * 2;
        tym = (e.clientY / window.innerHeight - 0.5) * 2;
      }, { passive: true });
    }

    // scroll
    let scrollY = 0;
    window.addEventListener('scroll', () => { scrollY = window.scrollY || 0; }, { passive: true });

    let running = true;
    let raf = 0;
    const clock = new THREE.Clock();

    function resize() {
      const w = window.innerWidth, h = window.innerHeight;
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h, false);
    }
    window.addEventListener('resize', resize);

    document.addEventListener('visibilitychange', () => {
      if (document.hidden) { running = false; cancelAnimationFrame(raf); }
      else { if (!running) { running = true; clock.getDelta(); tick(); } }
    });

    function tick() {
      if (!running) return;
      raf = requestAnimationFrame(tick);
      const t = clock.getElapsedTime();
      mx += (txm - mx) * 0.03;
      my += (tym - my) * 0.03;

      ring1.rotation.z += 0.0015;
      ring1.rotation.x += 0.0008;
      ring2.rotation.z -= 0.0018;
      ring2.rotation.y += 0.0012;
      ring3.rotation.z += 0.0006;
      orb.rotation.y += 0.003;
      orb.rotation.x = Math.sin(t * 0.25) * 0.15;
      core.scale.setScalar(1 + Math.sin(t * 1.8) * 0.06);

      points.rotation.y = t * 0.015 + mx * 0.08;
      points.rotation.x = my * 0.04;

      group.rotation.y = mx * 0.12;
      group.rotation.x = -my * 0.08;
      group.position.y = Math.sin(t * 0.4) * 0.15 - (scrollY * 0.0008);

      // waveform
      const arr = wave.geometry.attributes.position.array;
      for (let i = 0; i < waveCount; i++) {
        const x = i / (waveCount - 1);
        arr[i * 3 + 1] = -4.8 + Math.sin(x * Math.PI * 6 + t * 1.6) * 0.35 + Math.sin(x * Math.PI * 14 - t * 2.2) * 0.12;
      }
      wave.geometry.attributes.position.needsUpdate = true;
      wave.position.x = Math.sin(t * 0.15) * 0.5;

      camera.position.x += (mx * 0.6 - camera.position.x) * 0.02;
      camera.position.y += (-my * 0.35 - camera.position.y) * 0.02;
      camera.lookAt(0, 0, 0);

      renderer.render(scene, camera);
    }
    tick();
    return true;
  }
  // ---------------------------
  // PLAYER DEMO
  // ---------------------------
  const tracks = [
    { title: 'AFTER DARK', artist: 'Duskwave / Original Vibe', art: 'promo/promo-1.webp', duration: 229 },
    { title: 'MIDNIGHT DRIVE', artist: 'Duskwave / Night Cruise', art: 'promo/promo-2.webp', duration: 214 },
    { title: 'NEON PULSE', artist: 'Duskwave / High Energy', art: 'promo/promo-3.webp', duration: 198 },
    { title: 'SLOW BURN', artist: 'Duskwave / Lo-Fi Calm', art: 'promo/promo-1.webp', duration: 251 }
  ];
  let trackIndex = 0;
  let playing = false;
  let progress = 84; // seconds (1:24)
  let timer = null;

  const playerTrack = $('#playerTrack');
  const playerArtist = $('#playerArtist');
  const playerArt = $('#playerArt');
  const progressFill = $('#progressFill');
  const timeNow = $('#timeNow');
  const timeTotal = $('#timeTotal');
  const btnPlay = $('#btnPlay');
  const btnPrev = $('#btnPrev');
  const btnNext = $('#btnNext');
  const eq = $('#eq');
  const chartRows = $$('.chart-row[data-track]');

  function fmtTime(sec) {
    sec = Math.max(0, Math.floor(sec));
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return m + ':' + String(s).padStart(2, '0');
  }
  function renderPlayer() {
    const t = tracks[trackIndex];
    if (playerTrack) playerTrack.textContent = t.title;
    if (playerArtist) playerArtist.textContent = t.artist;
    if (playerArt && playerArt.getAttribute('src') !== t.art) playerArt.setAttribute('src', t.art);
    if (timeTotal) timeTotal.textContent = fmtTime(t.duration);
    if (timeNow) timeNow.textContent = fmtTime(progress);
    if (progressFill) progressFill.style.width = Math.min(100, (progress / t.duration) * 100) + '%';
    chartRows.forEach((row, i) => row.classList.toggle('active', i === trackIndex));
  }
  function setPlaying(v) {
    playing = v;
    if (btnPlay) btnPlay.classList.toggle('playing', playing);
    if (eq) eq.classList.toggle('playing', playing);
    if (timer) { clearInterval(timer); timer = null; }
    if (playing) {
      timer = setInterval(() => {
        const t = tracks[trackIndex];
        progress += 1;
        if (progress >= t.duration) { nextTrack(); return; }
        if (timeNow) timeNow.textContent = fmtTime(progress);
        if (progressFill) progressFill.style.width = Math.min(100, (progress / t.duration) * 100) + '%';
      }, 1000);
    }
  }
  function loadTrack(index, autoplay) {
    trackIndex = (index + tracks.length) % tracks.length;
    progress = 0;
    renderPlayer();
    // small art transition
    if (playerArt && window.gsap && !reduceMotion) {
      window.gsap.fromTo(playerArt, { scale: 1.04, opacity: 0.6 }, { scale: 1, opacity: 1, duration: 0.7, ease: 'power2.out' });
    }
    if (autoplay) setPlaying(true);
  }
  function nextTrack() { loadTrack(trackIndex + 1, playing); }
  function prevTrack() { loadTrack(trackIndex - 1, playing); }

  if (btnPlay) btnPlay.addEventListener('click', () => setPlaying(!playing));
  if (btnNext) btnNext.addEventListener('click', () => nextTrack());
  if (btnPrev) btnPrev.addEventListener('click', () => prevTrack());

  chartRows.forEach(row => {
    row.addEventListener('click', () => {
      const idx = Number(row.getAttribute('data-track') || 0);
      if (idx === trackIndex) { setPlaying(!playing); return; }
      loadTrack(idx, true);
    });
  });

  // progress bar click
  const progressBar = $('#progressBar');
  if (progressBar) {
    progressBar.addEventListener('click', (e) => {
      const r = progressBar.getBoundingClientRect();
      const ratio = Math.min(1, Math.max(0, (e.clientX - r.left) / r.width));
      progress = Math.floor(ratio * tracks[trackIndex].duration);
      renderPlayer();
    });
  }

  renderPlayer();

  // ---------------------------
  // SCHEDULE DAY SELECTION (visual only)
  // ---------------------------
  $$('.schedule-day').forEach(day => {
    day.addEventListener('click', () => {
      $$('.schedule-day').forEach(d => d.classList.remove('active'));
      day.classList.add('active');
    });
  });

  // ---------------------------
  // LISTEN TOGETHER JOIN
  // ---------------------------
  const partyForm = $('#partyForm');
  if (partyForm) {
    const input = $('#partyCode');
    const error = $('#partyError');
    const codePattern = /^[A-Za-z0-9]{6}$/;

    const codeFrom = (raw) => {
      const value = (raw || '').trim();
      if (codePattern.test(value)) return value.toUpperCase();
      try {
        const url = new URL(value);
        const param = (url.searchParams.get('code') || '').trim();
        if (codePattern.test(param)) return param.toUpperCase();
        const parts = url.pathname.split('/').filter(Boolean);
        const last = parts[parts.length - 1] || '';
        if (codePattern.test(last)) return last.toUpperCase();
      } catch (_) {
        // Not a URL: fall through to the inline error.
      }
      return '';
    };

    partyForm.addEventListener('submit', (e) => {
      e.preventDefault();
      const code = codeFrom(input.value);
      if (!code) {
        error.hidden = false;
        input.focus();
        return;
      }
      error.hidden = true;
      window.location.href = 'invite.html?code=' + encodeURIComponent(code);
    });
    input.addEventListener('input', () => { error.hidden = true; });
  }

  // ---------------------------
  // BOOT
  // ---------------------------
  const hasWebGL = initThree();
  if (!hasWebGL) {
    // hide canvas gracefully; CSS background still looks good
    const c = $('#bg3d'); if (c) c.style.display = 'none';
  }
  runLoader();
})();
