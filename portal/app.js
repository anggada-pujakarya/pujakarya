/*
 * PUJAKARYA client portal. Plain JavaScript, no build step, served by GitHub Pages.
 *
 * Clients sign in with Google (Google Identity Services ID token). The backend (Apps Script, backend/Code.gs) checks the
 * token, finds the client's brand and returns only what that client may see, in one 'portal' call.
 *
 * Safety: every value from the Sheet goes on the page with textContent, never as HTML; links open only when they are
 * http(s). The backend URL comes from config.js alone (written by the Pages workflow) and must be an Apps Script web app,
 * so no link can send someone's sign-in to another server.
 */
(function () {
  'use strict';

  var CONFIG = window.PUJAKARYA_CONFIG || {};
  var BACKEND_PATTERN = /^https:\/\/script\.google\.com\/(?:a\/macros\/[A-Za-z0-9.-]+|macros)\/s\/[A-Za-z0-9_-]+\/exec$/;
  var BACKEND = BACKEND_PATTERN.test(String(CONFIG.backendUrl || '')) ? String(CONFIG.backendUrl) : '';
  var GOOGLE_CLIENT_ID = String(CONFIG.googleClientId || '');
  var TOKEN_KEY = 'pujakarya.portal.token';
  var LANG_KEY = 'pujakarya.portal.lang';
  var CLIENT_KEY = 'pujakarya.portal.client';
  var NEW_DAYS = 7;

  var lang = readStore(localStorage, LANG_KEY) === 'en' ? 'en' : 'id';
  var last = null; // the latest portal answer, kept to redraw on a language switch
  var gsiReady = false;

  // ------------------------------------------------------------------ Words

  /** English is the key. Indonesian first: most clients read the portal in Bahasa Indonesia. */
  var ID = {
    'Skip to content': 'Langsung ke isi', 'Client Portal': 'Portal Klien', 'Sign Out': 'Keluar',
    'Loading your view…': 'Memuat tampilan Anda…',
    "Hello! Let's see how your brand is doing.": 'Halo! Yuk, lihat perkembangan brand Anda.',
    'Sign in with the Google account PUJAKARYA registered for your brand.': 'Masuk dengan akun Google yang didaftarkan PUJAKARYA untuk brand Anda.',
    "We only read your name and email to check that you're on the list.": 'Kami hanya membaca nama dan email Anda untuk memastikan Anda terdaftar.',
    'Almost ready': 'Sebentar lagi siap',
    "This portal isn't connected yet. PUJAKARYA will send you the link once it's ready.": 'Portal ini belum tersambung. PUJAKARYA akan mengirim tautannya begitu siap.',
    'View As Client': 'Lihat Sebagai Klien', 'Admins see exactly what this client sees.': 'Admin melihat persis apa yang dilihat klien ini.',
    'This Week': 'Minggu Ini', 'Results': 'Hasil', 'Insights': 'Insight', 'Ideas': 'Ide', 'Calendar': 'Kalender',
    'Best Posts': 'Konten Terbaik', 'All Published Content': 'Semua Konten Terbit',
    "What we noticed about your market, what it means, and how we'll test it.": 'Apa yang kami temukan tentang pasar Anda, artinya, dan cara kami mengujinya.',
    "Ideas we've prepared for your brand, and where each one stands.": 'Ide yang kami siapkan untuk brand Anda, dan sampai mana prosesnya.',
    "Indonesian moments to plan around, plus your brand's own dates.": 'Momen di Indonesia untuk perencanaan, plus tanggal khusus brand Anda.',
    'From the PUJAKARYA team. Numbers update each time you open this page.': 'Dari tim PUJAKARYA. Angka diperbarui setiap kali Anda membuka halaman ini.',
    'We never show names or contact details of members of the public.': 'Kami tidak pernah menampilkan nama atau kontak warga yang kami amati.',
    'Hi, {0}!': 'Halo, {0}!',
    'This week: {0}, {1} and {2} for you.': 'Minggu ini: {0}, {1}, dan {2} untuk Anda.',
    '{0} new post': '{0} konten baru', '{0} new posts': '{0} konten baru', '{0} new idea': '{0} ide baru', '{0} new ideas': '{0} ide baru',
    '{0} new insight': '{0} insight baru', '{0} new insights': '{0} insight baru', 'Idea': 'Ide',
    "A quiet week so far. Here's what's coming up next.": 'Minggu ini masih tenang. Ini yang akan datang.',
    'New Posts · 7 Days': 'Konten Baru · 7 Hari', 'New Ideas · 7 Days': 'Ide Baru · 7 Hari', 'New Insights · 7 Days': 'Insight Baru · 7 Hari',
    'Next Moment': 'Momen Berikutnya', 'Nothing Scheduled': 'Belum Ada Jadwal', 'Just Shared': 'Baru Dibagikan',
    'Posts': 'Konten', 'Views': 'Tayangan', 'Reach': 'Jangkauan', 'Engagement Rate': 'Engagement Rate',
    'Likes': 'Suka', 'Comments': 'Komentar', 'Shares': 'Dibagikan', 'Saves': 'Disimpan',
    'From the latest numbers of {0} of {1} posts. Engagement rate = likes, comments, shares and saves over reach.':
      'Dari angka terbaru {0} dari {1} konten. Engagement rate = suka, komentar, dibagikan, dan disimpan dibagi jangkauan.',
    'No published content yet. Your first results will show here.': 'Belum ada konten terbit. Hasil pertama Anda akan muncul di sini.',
    'No numbers yet': 'Belum ada angka', 'Open Post': 'Buka Konten', 'Published {0}': 'Terbit {0}',
    'No insights shared yet. We share them as soon as they are ready.': 'Belum ada insight yang dibagikan. Kami bagikan begitu siap.',
    'No ideas shared yet. We share them as soon as they are ready.': 'Belum ada ide yang dibagikan. Kami bagikan begitu siap.',
    'Nothing coming up.': 'Belum ada agenda.',
    'What We Saw': 'Yang Kami Lihat', 'What It Means': 'Artinya', 'Test To Run': 'Uji yang Dijalankan', 'How To Judge': 'Cara Menilai',
    'Sources': 'Sumber', 'Source {0}': 'Sumber {0}', 'Observed {0}': 'Diamati {0}', 'Shared {0}': 'Dibagikan {0}', 'New': 'Baru',
    '{0} Confidence': 'Keyakinan {0}', 'Low': 'Rendah', 'Medium': 'Sedang', 'High': 'Tinggi',
    'Target Audience': 'Target Audiens', 'Event Date': 'Tanggal Acara', 'Location': 'Lokasi', 'Platforms': 'Platform', 'Topics': 'Topik',
    'Approved': 'Disetujui', 'In Production': 'Dalam Produksi', 'Published': 'Terbit',
    'Long-form': 'Long-form', 'Short-form': 'Short-form', 'Program': 'Program', 'Offline Event': 'Acara Offline',
    'On Now': 'Sedang Berlangsung', 'Today': 'Hari Ini', 'Tomorrow': 'Besok', 'In {0} Days': '{0} Hari Lagi',
    'Your Brand': 'Brand Anda',
    'National Holiday': 'Hari Libur Nasional', 'Joint Leave': 'Cuti Bersama', 'National Day': 'Hari Kebangsaan',
    'Shopping Promo': 'Promo Belanja', 'Payday': 'Gajian', 'Season': 'Momen Musiman', 'Global Holiday': 'Hari Libur Internasional',
    'Global Day': 'Hari Internasional', 'Client Date': 'Tanggal Klien',
    'No active clients yet. Add one in the app first.': 'Belum ada klien aktif. Tambahkan dulu di aplikasi.',
    'The client portal is for our clients. The team works in the PUJAKARYA app.': 'Portal ini untuk klien kami. Tim bekerja di aplikasi PUJAKARYA.',
    "Web sign-in isn't set up yet. Ask PUJAKARYA.": 'Masuk lewat web belum disiapkan. Hubungi PUJAKARYA.',
    "This Google account isn't registered for a brand yet. Ask your PUJAKARYA contact to add it.": 'Akun Google ini belum terdaftar untuk brand mana pun. Minta kontak PUJAKARYA Anda untuk menambahkannya.',
    'This client account is paused. Contact PUJAKARYA.': 'Akun klien ini sedang dijeda. Hubungi PUJAKARYA.',
    'This account is not linked to a client yet. Ask PUJAKARYA to add it.': 'Akun ini belum terhubung ke klien. Minta PUJAKARYA menambahkannya.',
    'This account is disabled. Ask an admin.': 'Akun ini dinonaktifkan. Hubungi PUJAKARYA.',
    'Google sign-in could not be verified. Try again.': 'Masuk dengan Google tidak bisa diverifikasi. Coba lagi.',
    'Your session has expired. Please sign in again.': 'Sesi Anda sudah berakhir. Silakan masuk lagi.',
    "Couldn't reach PUJAKARYA. Check your connection and try again.": 'Tidak bisa terhubung ke PUJAKARYA. Periksa koneksi Anda lalu coba lagi.',
    'Something went wrong. Please try again.': 'Ada yang salah. Silakan coba lagi.'
  };

  /** English display for values the Sheet stores in sentence case. */
  var EN = {
    'In production': 'In Production', 'Offline event': 'Offline Event',
    'Holiday': 'National Holiday', 'Retail moment': 'National Day', 'Twin date': 'Shopping Promo', 'Shopping day': 'Shopping Promo', 'Client date': 'Client Date'
  };

  var topicNames = {}; // English topic -> Indonesian, from the Sheet's Topics tab

  function t(en) {
    var key = EN[en] || en;
    var s = lang === 'id' ? (ID[key] || topicNames[key] || key) : key;
    for (var i = 1; i < arguments.length; i++) s = s.split('{' + (i - 1) + '}').join(String(arguments[i]));
    return s;
  }

  // ------------------------------------------------------------------ Small helpers

  function readStore(store, key) { try { return store.getItem(key); } catch (e) { return null; } }
  function writeStore(store, key, value) { try { if (value === null) store.removeItem(key); else store.setItem(key, value); } catch (e) { /* private mode */ } }
  function $(id) { return document.getElementById(id); }
  function show(id, on) { $(id).classList.toggle('hidden', !on); }

  /** A new element; [text] always goes in as text. */
  function el(tag, cls, text) {
    var e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text !== undefined && text !== null && text !== '') e.textContent = String(text);
    return e;
  }

  function add(parent) { for (var i = 1; i < arguments.length; i++) if (arguments[i]) parent.appendChild(arguments[i]); return parent; }
  function clear(node) { while (node.firstChild) node.removeChild(node.firstChild); return node; }

  /** An http(s) address, or null. Anything else (javascript:, data:, typos) never becomes a link. */
  function safeUrl(u) {
    try {
      var url = new URL(String(u || '').trim());
      return url.protocol === 'https:' || url.protocol === 'http:' ? url.href : null;
    } catch (e) { return null; }
  }

  function link(href, text, cls) {
    var a = el('a', cls, text);
    a.href = href;
    a.target = '_blank';
    a.rel = 'noopener noreferrer';
    return a;
  }

  function anchorId(prefix, id) { return prefix + '-' + String(id || '').replace(/[^A-Za-z0-9_-]/g, ''); }

  /** "2027-03-10" or "2027-03-10 14:05" as a local date, or null. */
  function day(s) {
    var m = /^(\d{4})-(\d{2})-(\d{2})/.exec(String(s || ''));
    return m ? new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3])) : null;
  }
  function daysBetween(a, b) { return Math.round((b - a) / 86400000); }
  function locale() { return lang === 'id' ? 'id-ID' : 'en-GB'; }
  function fmtDate(d, opts) { return d ? new Intl.DateTimeFormat(locale(), opts || { day: 'numeric', month: 'short', year: 'numeric' }).format(d) : ''; }
  function num(v) { var n = parseInt(String(v === undefined || v === null ? '' : v).replace(/[^\d]/g, ''), 10); return isNaN(n) ? null : n; }
  function fmtNum(n) { return new Intl.NumberFormat(locale()).format(n); }
  function fmtCompact(n) { return new Intl.NumberFormat(locale(), { notation: 'compact', maximumFractionDigits: 1 }).format(n); }
  function fmtPct(x) { return new Intl.NumberFormat(locale(), { style: 'percent', maximumFractionDigits: 1 }).format(x); }

  /** "1 new post" or "3 new posts" (Indonesian has one form). */
  function many(n, one, other) { return t(n === 1 ? one : other, fmtNum(n)); }

  function badge(text, kind) { return el('span', 'badge' + (kind ? ' ' + kind : ''), text); }
  function empty(text) { return el('div', 'empty', text); }

  // ------------------------------------------------------------------ Backend

  function api(action, extra) {
    var body = { action: action };
    var token = readStore(localStorage, TOKEN_KEY);
    if (token) body.token = token;
    Object.keys(extra || {}).forEach(function (k) { body[k] = extra[k]; });
    // text/plain keeps this a simple request, which Apps Script answers without a CORS preflight.
    return fetch(BACKEND, { method: 'POST', headers: { 'Content-Type': 'text/plain;charset=utf-8' }, body: JSON.stringify(body), redirect: 'follow' })
      .then(function (r) { return r.json(); }, function () { var e = new Error("Couldn't reach PUJAKARYA. Check your connection and try again."); e.code = 'network'; throw e; })
      .then(function (res) {
        if (!res || !res.ok) { var e = new Error((res && res.error) || 'Something went wrong. Please try again.'); e.code = (res && res.code) || 'error'; throw e; }
        return res;
      });
  }

  function messageFor(err) {
    var m = String(err && err.message || '');
    if (/is not registered/.test(m)) return t("This Google account isn't registered for a brand yet. Ask your PUJAKARYA contact to add it.");
    if (ID[m] || lang === 'en') return t(m);
    return t('Something went wrong. Please try again.');
  }

  // ------------------------------------------------------------------ Screens

  function screen(name) {
    ['loading', 'signin', 'setup', 'portal'].forEach(function (s) { show(s, s === name); });
    show('signout', name === 'portal');
  }

  function showSignIn(error) {
    screen('signin');
    var box = $('signin-error');
    box.textContent = error || '';
    show('signin-error', !!error);
    renderGoogleButton();
  }

  function renderGoogleButton() {
    if (!gsiReady || $('signin').classList.contains('hidden')) return;
    var host = clear($('gsi-button'));
    window.google.accounts.id.renderButton(host, {
      theme: 'outline', size: 'large', shape: 'pill', text: 'signin_with', logo_alignment: 'left', locale: lang === 'id' ? 'id' : 'en'
    });
  }

  function initGoogle() {
    if (gsiReady || !(window.google && window.google.accounts && window.google.accounts.id)) return false;
    window.google.accounts.id.initialize({
      client_id: GOOGLE_CLIENT_ID,
      callback: onCredential,
      auto_select: true,
      cancel_on_tap_outside: true,
      itp_support: true,
      use_fedcm_for_prompt: true
    });
    gsiReady = true;
    renderGoogleButton();
    if (!readStore(localStorage, TOKEN_KEY)) window.google.accounts.id.prompt();
    return true;
  }

  function onCredential(response) {
    screen('loading');
    api('loginGoogle', { idToken: response.credential })
      .then(function (res) { writeStore(localStorage, TOKEN_KEY, res.token); load(); })
      .catch(function (err) { showSignIn(messageFor(err)); });
  }

  function signOut() {
    var done = function () {
      writeStore(localStorage, TOKEN_KEY, null);
      writeStore(sessionStorage, CLIENT_KEY, null);
      last = null;
      if (gsiReady) window.google.accounts.id.disableAutoSelect();
      showSignIn();
    };
    api('logout').then(done, done);
  }

  function load() {
    if (!readStore(localStorage, TOKEN_KEY)) { showSignIn(); return; }
    screen('loading');
    var wanted = readStore(sessionStorage, CLIENT_KEY) || '';
    api('portal', wanted ? { client: wanted } : {})
      .then(function (res) {
        if (res.clients && !res.client) {
          // An admin without a pick yet: open the first client.
          if (!res.clients.length) { showSignIn(t('No active clients yet. Add one in the app first.')); return; }
          writeStore(sessionStorage, CLIENT_KEY, res.clients[0]);
          load();
          return;
        }
        last = res;
        render(res);
        screen('portal');
      })
      .catch(function (err) {
        // An expired session, or a team member who belongs in the app: start again from the sign-in card.
        if (err.code === 'unauthenticated' || err.code === 'forbidden') writeStore(localStorage, TOKEN_KEY, null);
        if (err.code === 'not_found') { writeStore(sessionStorage, CLIENT_KEY, null); }
        showSignIn(messageFor(err));
      });
  }

  // ------------------------------------------------------------------ Drawing

  function render(res) {
    topicNames = {};
    (res.topics || []).forEach(function (x) { if (x && x.en) topicNames[x.en] = x.id || x.en; });
    var today = day(res.today) || new Date();
    var since = new Date(today.getFullYear(), today.getMonth(), today.getDate() - (NEW_DAYS - 1));
    var c = res.client || {};

    $('hello').textContent = t('Hi, {0}!', (res.user && res.user.name) || '');
    $('client-name').textContent = c.Name || '';
    $('client-meta').textContent = [c.Category, c.Regions, c['Priority Channels']].filter(Boolean).join(' · ');
    document.title = (c.Name ? c.Name + ' · ' : '') + 'PUJAKARYA';
    renderPicker(res);

    var isNew = function (stamp) { var d = day(stamp); return !!d && d >= since; };
    var content = (res.content || []).slice().sort(function (a, b) { return String(b['Published Date']).localeCompare(String(a['Published Date'])); });
    var ideas = (res.ideas || []).slice().sort(function (a, b) { return String(b['Shared At']).localeCompare(String(a['Shared At'])); });
    var insights = (res.insights || []).slice().sort(function (a, b) { return String(b['Shared At']).localeCompare(String(a['Shared At'])); });
    var moments = (res.calendar || []).map(function (m) {
      var start = day(m.Date), end = day(m['End Date']) || start;
      return { row: m, start: start, end: end && end >= start ? end : start };
    }).filter(function (m) { return m.start && m.end >= today; })
      .sort(function (a, b) { return a.start - b.start; });

    renderBrief(content.filter(function (x) { return isNew(x['Published Date']); }),
      ideas.filter(function (x) { return isNew(x['Shared At']); }),
      insights.filter(function (x) { return isNew(x['Shared At']); }), moments, today);
    renderResults(content, res.performance || [], today);
    renderInsights(insights, isNew);
    renderIdeas(ideas, isNew);
    renderCalendar(moments, today);
  }

  function renderPicker(res) {
    var picker = $('picker');
    show('picker', !!res.clients);
    if (!res.clients) return;
    var select = clear($('client-select'));
    res.clients.forEach(function (name) {
      var o = el('option', null, name);
      o.value = name;
      if (res.client && name === res.client.Name) o.selected = true;
      select.appendChild(o);
    });
    picker.dataset.ready = '1';
  }

  function tile(value, label) { return add(el('div', 'tile'), el('b', null, value), el('span', null, label)); }

  function countdown(m, today) {
    if (m.start <= today && today <= m.end && m.end > m.start) return t('On Now');
    var n = daysBetween(today, m.start);
    if (n <= 0) return t('Today');
    if (n === 1) return t('Tomorrow');
    return t('In {0} Days', n);
  }

  function momentName(m) { return lang === 'id' ? (m.row.Indonesian || m.row.Moment) : (m.row.Moment || m.row.Indonesian); }

  function renderBrief(newContent, newIdeas, newInsights, moments, today) {
    var any = newContent.length + newIdeas.length + newInsights.length;
    $('brief-summary').textContent = any
      ? t('This week: {0}, {1} and {2} for you.', many(newContent.length, '{0} new post', '{0} new posts'),
        many(newIdeas.length, '{0} new idea', '{0} new ideas'), many(newInsights.length, '{0} new insight', '{0} new insights'))
      : t("A quiet week so far. Here's what's coming up next.");
    var next = moments[0];
    add(clear($('brief-tiles')),
      tile(fmtNum(newContent.length), t('New Posts · 7 Days')),
      tile(fmtNum(newIdeas.length), t('New Ideas · 7 Days')),
      tile(fmtNum(newInsights.length), t('New Insights · 7 Days')),
      next ? add(el('div', 'tile'), el('b', null, countdown(next, today)), el('span', null, t('Next Moment') + ': ' + momentName(next)))
        : tile('–', t('Nothing Scheduled')));
    var box = clear($('brief-new'));
    var fresh = newInsights.map(function (x) { return { kind: 'Insight', title: x.Title, href: '#' + anchorId('insight', x.ID) }; })
      .concat(newIdeas.map(function (x) { return { kind: 'Idea', title: x.Title, href: '#' + anchorId('idea', x.ID) }; }));
    if (!fresh.length) return;
    add(box, el('h3', null, t('Just Shared')));
    var list = el('div', 'list');
    fresh.forEach(function (f) {
      var a = el('a', 't', f.title || '—');
      a.href = f.href;
      add(list, add(el('div', 'list-row'), a, add(el('div', 'n'), badge(t(f.kind), 'new'))));
    });
    box.appendChild(list);
  }

  /** The newest numbers of each post: the latest Metric Date wins, then the row added last. */
  function latestMetrics(perf) {
    var best = {};
    perf.forEach(function (p) {
      var id = p['Content ID'];
      if (!id) return;
      if (!best[id] || String(p['Metric Date']) >= String(best[id]['Metric Date'])) best[id] = p;
    });
    return best;
  }

  function metricBoxes(p) {
    var box = el('div', 'metrics');
    [['Views', 'Views'], ['Reach', 'Reach'], ['Likes', 'Likes'], ['Comments', 'Comments'], ['Shares', 'Shares'], ['Saves', 'Saves']].forEach(function (k) {
      var v = num(p[k[0]]);
      if (v === null) return;
      add(box, add(el('div'), el('b', null, fmtCompact(v)), el('span', null, t(k[1]))));
    });
    return box.childNodes.length ? box : null;
  }

  function renderResults(content, perf, today) {
    var latest = latestMetrics(perf);
    var views = 0, reach = 0, engaged = 0, reachForEr = 0, counted = 0;
    content.forEach(function (c) {
      var p = latest[c.ID];
      if (!p) return;
      counted++;
      views += num(p.Views) || 0;
      var r = num(p.Reach) || 0;
      reach += r;
      if (r > 0) {
        reachForEr += r;
        engaged += (num(p.Likes) || 0) + (num(p.Comments) || 0) + (num(p.Shares) || 0) + (num(p.Saves) || 0);
      }
    });
    add(clear($('result-tiles')),
      tile(fmtNum(content.length), t('Posts')),
      tile(counted ? fmtCompact(views) : '–', t('Views')),
      tile(counted ? fmtCompact(reach) : '–', t('Reach')),
      tile(reachForEr ? fmtPct(engaged / reachForEr) : '–', t('Engagement Rate')));
    $('result-note').textContent = content.length
      ? t('From the latest numbers of {0} of {1} posts. Engagement rate = likes, comments, shares and saves over reach.', counted, content.length) : '';

    var best = clear($('best'));
    var ranked = content.filter(function (c) { return latest[c.ID]; })
      .sort(function (a, b) { return (num(latest[b.ID].Views) || num(latest[b.ID].Reach) || 0) - (num(latest[a.ID].Views) || num(latest[a.ID].Reach) || 0); })
      .slice(0, 3);
    if (!ranked.length) best.appendChild(empty(content.length ? t('No numbers yet') : t('No published content yet. Your first results will show here.')));
    ranked.forEach(function (c) { best.appendChild(contentCard(c, latest[c.ID])); });

    var all = clear($('all-content'));
    show('all-content', content.length > 0);
    all.previousElementSibling.classList.toggle('hidden', content.length === 0);
    content.forEach(function (c) {
      var p = latest[c.ID];
      var url = safeUrl(c.URL);
      var title = url ? link(url, c.Title || '—', 't') : el('div', 't', c.Title || '—');
      var meta = el('div', 'meta', [c.Platform, t(c.Format || ''), fmtDate(day(c['Published Date']))].filter(Boolean).join(' · '));
      var n = el('div', 'n', p && num(p.Views) !== null ? fmtCompact(num(p.Views)) + ' ' + t('Views').toLowerCase() : '');
      add(all, add(el('div', 'list-row'), add(el('div'), title, meta), n));
    });
  }

  function contentCard(c, p) {
    var card = el('article', 'card');
    add(card,
      add(el('div', 'row'), c.Platform ? badge(c.Platform) : null, c.Format ? badge(t(c.Format)) : null),
      el('h4', null, c.Title || '—'),
      el('p', 'meta', [c['Program / Campaign'], c['Published Date'] ? t('Published {0}', fmtDate(day(c['Published Date']))) : ''].filter(Boolean).join(' · ')),
      p ? metricBoxes(p) : null);
    var url = safeUrl(c.URL);
    if (url) card.appendChild(link(url, t('Open Post') + ' ↗', 'open'));
    return card;
  }

  function labelled(label, text) {
    if (!text) return null;
    var f = document.createDocumentFragment();
    f.appendChild(el('div', 'label', t(label)));
    f.appendChild(el('p', null, text));
    return f;
  }

  function renderInsights(list, isNew) {
    var box = clear($('insight-list'));
    if (!list.length) { box.appendChild(empty(t('No insights shared yet. We share them as soon as they are ready.'))); return; }
    list.forEach(function (x) {
      var card = el('article', 'card');
      card.id = anchorId('insight', x.ID);
      var links = String(x['Source Links'] || '').split(/[\s,]+/).map(safeUrl).filter(Boolean);
      var sources = null;
      if (links.length) {
        sources = document.createDocumentFragment();
        sources.appendChild(el('div', 'label', t('Sources')));
        var l = el('div', 'links');
        // Only the site's name shows: a post's address can carry the handle of a member of the public.
        links.slice(0, 8).forEach(function (u, i) { l.appendChild(link(u, t('Source {0}', i + 1) + ' · ' + new URL(u).hostname.replace(/^(www|m|vt)\./, '') + ' ↗')); });
        sources.appendChild(l);
      }
      add(card,
        add(el('div', 'row'), isNew(x['Shared At']) ? badge(t('New'), 'new') : null,
          x.Confidence ? badge(t('{0} Confidence', t(x.Confidence)), x.Confidence === 'High' ? 'good' : (x.Confidence === 'Low' ? 'warn' : '')) : null),
        el('h4', null, x.Title || '—'),
        el('p', 'meta', [x['Observed Date'] ? t('Observed {0}', fmtDate(day(x['Observed Date']))) : '', x['Shared At'] ? t('Shared {0}', fmtDate(day(x['Shared At']))) : ''].filter(Boolean).join(' · ')),
        labelled('What We Saw', x['What We Saw']),
        labelled('What It Means', x['What It Means']),
        labelled('Test To Run', x['Test To Run']),
        labelled('How To Judge', x['How To Judge']),
        sources);
      box.appendChild(card);
    });
  }

  var STATUS_KIND = { 'New': '', 'Approved': 'good', 'In production': 'warn', 'Published': 'good' };

  function renderIdeas(list, isNew) {
    var box = clear($('idea-list'));
    if (!list.length) { box.appendChild(empty(t('No ideas shared yet. We share them as soon as they are ready.'))); return; }
    list.forEach(function (x) {
      var card = el('article', 'card');
      card.id = anchorId('idea', x.ID);
      var topics = String(x.Topics || '').split(',').map(function (s) { return s.trim(); }).filter(Boolean);
      var topicRow = null;
      if (topics.length) { topicRow = el('div', 'row'); topics.forEach(function (tp) { topicRow.appendChild(badge(t(tp))); }); }
      var facts = [
        x.Platforms ? t('Platforms') + ': ' + x.Platforms : '',
        x['Target Audience'] ? t('Target Audience') + ': ' + x['Target Audience'] : '',
        x['Event Date'] ? t('Event Date') + ': ' + fmtDate(day(x['Event Date'])) : '',
        x.Location ? t('Location') + ': ' + x.Location : ''
      ].filter(Boolean);
      add(card,
        add(el('div', 'row'), isNew(x['Shared At']) ? badge(t('New'), 'new') : null,
          x.Status ? badge(t(x.Status), STATUS_KIND[x.Status]) : null, x.Category ? badge(t(x.Category)) : null),
        el('h4', null, x.Title || '—'),
        x.Description ? el('p', null, x.Description) : null,
        topicRow,
        facts.length ? el('p', 'meta', facts.join(' · ')) : null);
      box.appendChild(card);
    });
  }

  function renderCalendar(moments, today) {
    var box = clear($('calendar-list'));
    if (!moments.length) { box.appendChild(empty(t('Nothing coming up.'))); return; }
    var month = '';
    moments.slice(0, 60).forEach(function (m) {
      var label = fmtDate(m.start, { month: 'long', year: 'numeric' });
      if (label !== month) { month = label; box.appendChild(el('div', 'month', label)); }
      var mine = !!String(m.row.Client || '').trim();
      var dates = m.end > m.start ? fmtDate(m.start, { day: 'numeric', month: 'short' }) + ' – ' + fmtDate(m.end, { day: 'numeric', month: 'short' })
        : fmtDate(m.start, { weekday: 'long' });
      var type = m.row.Type ? t(m.row.Type) : '';
      add(box, add(el('div', 'moment' + (mine ? ' mine' : '')),
        add(el('div', 'date'), el('b', null, String(m.start.getDate())), el('span', null, fmtDate(m.start, { month: 'short' }))),
        add(el('div'), el('div', 'name', momentName(m)),
          add(el('div', 'row'), el('span', 'meta', dates), type ? badge(type) : null, mine ? badge(t('Your Brand'), 'new') : null)),
        badge(countdown(m, today), 'count' + (m.start <= today ? ' good' : ''))));
    });
  }

  // ------------------------------------------------------------------ Language, tabs, start

  function applyLang() {
    document.documentElement.lang = lang;
    $('lang').textContent = lang === 'id' ? 'EN' : 'ID';
    $('lang').setAttribute('aria-label', lang === 'id' ? 'Switch to English' : 'Ganti ke Bahasa Indonesia');
    Array.prototype.forEach.call(document.querySelectorAll('[data-i18n]'), function (n) { n.textContent = t(n.getAttribute('data-i18n')); });
    $('tabs').setAttribute('aria-label', lang === 'id' ? 'Bagian' : 'Sections');
  }

  function watchTabs() {
    if (!('IntersectionObserver' in window)) return;
    var links = Array.prototype.slice.call(document.querySelectorAll('#tabs a'));
    links[0].classList.add('on');
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (e) {
        if (!e.isIntersecting) return;
        links.forEach(function (a) {
          var on = a.getAttribute('href') === '#' + e.target.id;
          a.classList.toggle('on', on);
          if (on && a.scrollIntoView) a.parentNode.scrollTo({ left: a.offsetLeft - 20, behavior: 'smooth' });
        });
      });
    }, { rootMargin: '-120px 0px -60% 0px' });
    ['brief', 'results', 'insights', 'ideas', 'calendar'].forEach(function (id) { io.observe($(id)); });
  }

  function start() {
    applyLang();
    $('lang').addEventListener('click', function () {
      lang = lang === 'id' ? 'en' : 'id';
      writeStore(localStorage, LANG_KEY, lang);
      applyLang();
      if (last) render(last);
      renderGoogleButton();
    });
    $('signout').addEventListener('click', signOut);
    $('client-select').addEventListener('change', function (e) { writeStore(sessionStorage, CLIENT_KEY, e.target.value); load(); });
    watchTabs();

    if (!BACKEND || !GOOGLE_CLIENT_ID) { screen('setup'); return; }
    // Google's script loads on its own time; check until it's there.
    if (!initGoogle()) {
      var tries = 0;
      var timer = setInterval(function () { if (initGoogle() || ++tries > 100) clearInterval(timer); }, 100);
    }
    load();
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start);
  else start();
})();
