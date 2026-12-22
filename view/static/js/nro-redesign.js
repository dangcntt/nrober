(function () {
  'use strict';

  // 1. Mobile Navigation Drawer
  var menuBtn = document.getElementById('mobileMenuBtn');
  var drawer = document.getElementById('mobileDrawer');
  if (menuBtn && drawer) {
    menuBtn.addEventListener('click', function () {
      var open = drawer.classList.toggle('is-open');
      menuBtn.setAttribute('aria-expanded', open ? 'true' : 'false');
    });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && drawer.classList.contains('is-open')) {
        drawer.classList.remove('is-open');
        menuBtn.setAttribute('aria-expanded', 'false');
        menuBtn.focus();
      }
    });
  }

  // 2. Dismissible BQT Notice Strip (persists 24h)
  var notice = document.getElementById('bqtNotice');
  var closeBtn = document.getElementById('bqtNoticeClose');
  var dontShow = document.getElementById('bqtDontShow');
  var NOTICE_KEY = 'nro_bqt_notice_hide_until';
  if (notice) {
    try {
      var hideUntil = parseInt(localStorage.getItem(NOTICE_KEY) || '0', 10);
      if (hideUntil && Date.now() < hideUntil) {
        notice.classList.add('is-hidden');
      }
    } catch (e) {}

    if (closeBtn) {
      closeBtn.addEventListener('click', function () {
        if (dontShow && dontShow.checked) {
          try {
            localStorage.setItem(NOTICE_KEY, String(Date.now() + 24 * 60 * 60 * 1000));
          } catch (e) {}
        }
        notice.classList.add('is-hidden');
      });
    }
  }

  // 3. Lightweight Toggleable Snow (18 flakes max)
  var snowLayer = document.getElementById('nroSnowLayer');
  var snowToggle = document.getElementById('snowToggleBtn');
  var SNOW_KEY = 'nro_snow_enabled';
  if (snowLayer) {
    var flakes = '';
    for (var i = 0; i < 18; i++) {
      var left = ((i * 5.7) % 98) + 1;
      var size = (i % 3 === 0 ? 7 : 5);
      var dur = 9 + (i % 7) * 1.6;
      var delay = -((i * 1.3) % 12);
      var opacity = 0.45 + (i % 4) * 0.12;
      flakes += '<span class="nro-flake" style="left:' + left + '%;width:' + size + 'px;height:' + size + 'px;opacity:' + opacity + ';animation-duration:' + dur + 's;animation-delay:' + delay + 's;"></span>';
    }
    snowLayer.innerHTML = flakes;

    var snowEnabled = true;
    try {
      var savedSnow = localStorage.getItem(SNOW_KEY);
      if (savedSnow === '0') snowEnabled = false;
    } catch (e) {}

    function applySnow(on) {
      document.body.classList.toggle('snow-off', !on);
      if (snowToggle) {
        snowToggle.textContent = on ? 'Tắt tuyết' : 'Bật tuyết';
        snowToggle.setAttribute('aria-pressed', on ? 'true' : 'false');
      }
    }
    applySnow(snowEnabled);

    if (snowToggle) {
      snowToggle.addEventListener('click', function () {
        snowEnabled = !snowEnabled;
        try { localStorage.setItem(SNOW_KEY, snowEnabled ? '1' : '0'); } catch (e) {}
        applySnow(snowEnabled);
      });
    }
  }

  // 4. Copy Server IP Button
  document.querySelectorAll('[data-copy-ip]').forEach(function (btn) {
    var defaultHtml = btn.innerHTML;
    btn.addEventListener('click', function () {
      var text = btn.getAttribute('data-copy-ip') || '';
      if (!text) return;
      var done = function () {
        btn.classList.add('is-copied');
        btn.textContent = 'Đã chép: ' + text;
        window.setTimeout(function () {
          btn.classList.remove('is-copied');
          btn.innerHTML = defaultHtml;
        }, 2000);
      };
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(done).catch(function () {
          fallbackCopy(text, done);
        });
      } else {
        fallbackCopy(text, done);
      }
    });
  });

  function fallbackCopy(text, cb) {
    var ta = document.createElement('textarea');
    ta.value = text;
    ta.style.position = 'fixed';
    ta.style.opacity = '0';
    document.body.appendChild(ta);
    ta.select();
    try {
      document.execCommand('copy');
      cb();
    } catch (e) {}
    document.body.removeChild(ta);
  }

  // 5. Skill GIF Tier Switcher (Cơ Bản / VIP)
  var skillStage = document.querySelector('[data-skill-stage]');
  if (skillStage) {
    var tierBtns = skillStage.querySelectorAll('[data-tier]');
    var skillImgs = skillStage.querySelectorAll('img[data-src-basic]');
    tierBtns.forEach(function (btn) {
      btn.addEventListener('click', function () {
        var tier = btn.getAttribute('data-tier');
        tierBtns.forEach(function (b) {
          var active = b === btn;
          b.classList.toggle('is-active', active);
          b.setAttribute('aria-pressed', active ? 'true' : 'false');
        });
        skillImgs.forEach(function (img) {
          var nextSrc = tier === 'vip'
            ? img.getAttribute('data-src-vip')
            : img.getAttribute('data-src-basic');
          if (nextSrc && img.getAttribute('src') !== nextSrc) {
            img.setAttribute('src', nextSrc);
          }
        });
      });
    });
  }

  // 6. Planet Tabs (works on both trang-chu.php and gioi-thieu.php)
  document.querySelectorAll('[data-planet-group]').forEach(function (group) {
    var tabs = group.querySelectorAll('.planet-tab[data-planet]');
    var panels = group.querySelectorAll('.planet-panel[data-planet-panel]');
    tabs.forEach(function (tab) {
      tab.addEventListener('click', function () {
        var target = tab.getAttribute('data-planet');
        tabs.forEach(function (t) {
          var active = t === tab;
          t.classList.toggle('is-active', active);
          t.setAttribute('aria-selected', active ? 'true' : 'false');
        });
        panels.forEach(function (p) {
          p.classList.toggle('is-active', p.getAttribute('data-planet-panel') === target);
        });
      });
    });
  });

  // 7. Screenshot Galleries (gioi-thieu.php)
  document.querySelectorAll('[data-gallery]').forEach(function (gallery) {
    var slides = gallery.querySelectorAll('.gallery-slide');
    var dots = gallery.querySelectorAll('.gallery-dot');
    var prev = gallery.querySelector('[data-gallery-prev]');
    var next = gallery.querySelector('[data-gallery-next]');
    var idx = 0;

    function show(n) {
      if (!slides.length) return;
      idx = (n + slides.length) % slides.length;
      slides.forEach(function (s, i) { s.classList.toggle('is-active', i === idx); });
      dots.forEach(function (d, i) {
        d.classList.toggle('is-active', i === idx);
        d.setAttribute('aria-pressed', i === idx ? 'true' : 'false');
      });
    }

    dots.forEach(function (d, i) { d.addEventListener('click', function () { show(i); }); });
    if (prev) prev.addEventListener('click', function () { show(idx - 1); });
    if (next) next.addEventListener('click', function () { show(idx + 1); });
  });

  // 8. Back to Top
  var backTop = document.getElementById('backTop');
  if (backTop) {
    var toggleBackTop = function () {
      backTop.classList.toggle('is-visible', window.scrollY > 220);
    };
    toggleBackTop();
    window.addEventListener('scroll', toggleBackTop, { passive: true });
    backTop.addEventListener('click', function () {
      window.scrollTo({ top: 0, behavior: 'smooth' });
    });
  }
})();
