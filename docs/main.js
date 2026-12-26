(() => {
  document.documentElement.classList.add('js');
  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // Loader
  const loader = document.getElementById('loader');
  const fill = document.getElementById('loaderFill');
  const pct = document.getElementById('loaderPct');
  let p = 0;
  const tick = () => {
    p = Math.min(100, p + (p < 70 ? 18 : p < 92 ? 8 : 3));
    if (fill) fill.style.width = p + '%';
    if (pct) pct.textContent = String(Math.round(p)).padStart(2, '0');
    if (p < 100) setTimeout(tick, 90);
  };
  if (!reduce) tick();
  const hideLoader = () => {
    if (fill) fill.style.width = '100%';
    if (pct) pct.textContent = '100';
    setTimeout(() => loader && loader.classList.add('is-done'), reduce ? 0 : 250);
  };
  if (document.readyState === 'complete') hideLoader();
  else window.addEventListener('load', hideLoader, { once: true });
  setTimeout(hideLoader, 2200); // safety

  // Nav
  const nav = document.getElementById('nav');
  const toggle = document.getElementById('navToggle');
  const menu = document.getElementById('navMenu');
  const onScroll = () => { if (nav) nav.classList.toggle('scrolled', window.scrollY > 24); };
  onScroll();
  window.addEventListener('scroll', onScroll, { passive: true });
  if (toggle && menu) {
    toggle.addEventListener('click', () => {
      const open = menu.classList.toggle('open');
      toggle.classList.toggle('open', open);
      toggle.setAttribute('aria-expanded', String(open));
      toggle.setAttribute('aria-label', open ? 'Close menu' : 'Open menu');
    });
    menu.querySelectorAll('a[href^="#"]').forEach(a => a.addEventListener('click', () => {
      menu.classList.remove('open'); toggle.classList.remove('open'); toggle.setAttribute('aria-expanded', 'false');
    }));
  }

  // Reveal
  const reveals = Array.from(document.querySelectorAll('.reveal'));
  if (!reduce && 'IntersectionObserver' in window) {
    const io = new IntersectionObserver((entries) => {
      entries.forEach(e => { if (e.isIntersecting) { e.target.classList.add('is-visible'); io.unobserve(e.target); } });
    }, { threshold: 0.14, rootMargin: '0px 0px -6% 0px' });
    reveals.forEach(el => io.observe(el));
  } else {
    reveals.forEach(el => el.classList.add('is-visible'));
  }

  // Preview switcher
  const rows = Array.from(document.querySelectorAll('.chart-row[data-screen]'));
  const slides = Array.from(document.querySelectorAll('.preview-slide[data-screen]'));
  const label = document.getElementById('previewLabel');
  const title = document.getElementById('previewTitle');
  const desc = document.getElementById('previewDesc');
  const tag = document.getElementById('previewTag');
  function showScreen(name) {
    rows.forEach(r => r.classList.toggle('is-active', r.dataset.screen === name));
    slides.forEach(s => s.classList.toggle('is-active', s.dataset.screen === name));
    const row = rows.find(r => r.dataset.screen === name);
    if (row) {
      if (label) label.textContent = row.dataset.label || '';
      if (title) title.textContent = row.dataset.title || '';
      if (desc) desc.textContent = row.dataset.desc || '';
      if (tag) tag.textContent = row.dataset.tag || '';
    }
  }
  rows.forEach(r => r.addEventListener('click', () => showScreen(r.dataset.screen)));

  // Party form
  const form = document.getElementById('partyForm');
  const input = document.getElementById('partyCode');
  const err = document.getElementById('partyError');
  function parseCode(raw) {
    const v = (raw || '').trim();
    if (!v) return '';
    try {
      const u = new URL(v, window.location.origin);
      const q = u.searchParams.get('code');
      if (q && /^[A-Za-z0-9]{6}$/.test(q)) return q.toUpperCase();
      const m = u.pathname.match(/\/invite\/?$/i);
      if (m && q) return q.toUpperCase();
    } catch (_) {}
    const m2 = v.match(/([A-Za-z0-9]{6})/);
    return m2 ? m2[1].toUpperCase() : '';
  }
  if (form) {
    form.addEventListener('submit', (e) => {
      e.preventDefault();
      const code = parseCode(input ? input.value : '');
      if (!code) { if (err) err.hidden = false; if (input) input.focus(); return; }
      if (err) err.hidden = true;
      window.location.href = 'invite.html?code=' + encodeURIComponent(code);
    });
    if (input) input.addEventListener('input', () => { if (err) err.hidden = true; });
  }

  // Signature hero motion: scroll-scrubbed image + dial
  function initMotion() {
    if (reduce) return;
    const heroImg = document.getElementById('heroImg');
    const sweep = document.getElementById('dialSweep');
    const signal = document.getElementById('signalValue');
    const hero = document.querySelector('.hero');
    if (!hero) return;

    const onHeroScroll = () => {
      const r = hero.getBoundingClientRect();
      const total = Math.max(1, r.height - window.innerHeight * 0.2);
      const prog = Math.min(1, Math.max(0, (-r.top) / total));
      if (heroImg) heroImg.style.transform = `scale(${1.04 + prog * 0.08}) translate3d(0, ${prog * 28}px, 0)`;
      if (sweep) sweep.style.transform = `rotate(${prog * 220}deg)`;
      if (signal) signal.textContent = (92.6 + prog * 0.8).toFixed(1);
    };
    window.addEventListener('scroll', onHeroScroll, { passive: true });
    onHeroScroll();

    // GSAP enhancement
    if (window.gsap && window.ScrollTrigger) {
      try {
        gsap.registerPlugin(ScrollTrigger);
        gsap.fromTo('.hero-anim', { y: 28, autoAlpha: 0 }, { y: 0, autoAlpha: 1, duration: 0.9, stagger: 0.1, ease: 'power3.out', delay: 0.25 });
        gsap.to('.hero-orb-a', { y: -30, x: 18, duration: 6, repeat: -1, yoyo: true, ease: 'sine.inOut' });
        gsap.to('.hero-orb-b', { y: 24, x: -14, duration: 5.5, repeat: -1, yoyo: true, ease: 'sine.inOut' });
        gsap.utils.toArray('.mood-card').forEach((card, i) => {
          gsap.fromTo(card, { y: 24, autoAlpha: 0.92 }, { y: 0, autoAlpha: 1, duration: 0.8, ease: 'power2.out',
            scrollTrigger: { trigger: card, start: 'top 85%' } });
        });
      } catch (_) { /* no-op */ }
    } else {
      // fallback: ensure hero anims visible
      document.querySelectorAll('.hero-anim').forEach(el => { el.style.opacity = '1'; el.style.transform = 'none'; });
    }
  }

  // magnetic buttons (subtle)
  function initMag() {
    if (reduce || window.matchMedia('(pointer: coarse)').matches) return;
    document.querySelectorAll('.mag').forEach(el => {
      el.addEventListener('mousemove', (e) => {
        const r = el.getBoundingClientRect();
        const x = (e.clientX - r.left - r.width / 2) * 0.12;
        const y = (e.clientY - r.top - r.height / 2) * 0.12;
        el.style.transform = `translate(${x}px, ${y}px)`;
      });
      el.addEventListener('mouseleave', () => { el.style.transform = ''; });
    });
  }

  // init after load so GSAP is available (defer)
  if (document.readyState === 'complete') { initMotion(); initMag(); }
  else window.addEventListener('load', () => { initMotion(); initMag(); }, { once: true });
})();
