/**
 * PUJAKARYA backend — a Google Apps Script web app bound to the company Google Sheet.
 *
 * It runs as the sheet owner, so every record lands in this Sheet and every upload in the owner's
 * Drive folders. Employees never need direct access to the Sheet or the folders.
 * Free: it uses only the Apps Script quotas of the owner's Google account.
 *
 * Setup: see docs/SETUP.md in the repository. Private settings live in
 * Project Settings → Script properties (never in the public repo):
 *   SUPER_ADMINS            comma-separated emails exempt from the idea quota, with full admin rights
 *   REFERENCES_FOLDER_ID    Drive folder for reference uploads
 *   IMAGES_FOLDER_ID        optional, images (falls back to REFERENCES_FOLDER_ID)
 *   VIDEOS_FOLDER_ID        optional, videos (falls back to REFERENCES_FOLDER_ID)
 *   IDEAS_FOLDER_ID         optional, idea attachments (falls back to the folders above)
 *   ALLOWED_GOOGLE_DOMAINS  optional, e.g. "pujakarya.net": Google accounts on these domains are let in automatically
 *   ANDROID_CLIENT_ID       optional, the Android OAuth client ID; when set, Google tokens from other apps are refused
 *   DAILY_IDEA_QUOTA        optional, default 5
 *   BACKUP_FOLDER_ID        optional, Drive folder for the daily copy of this Sheet (menu: PUJAKARYA → Turn on daily backup)
 *   BACKUP_KEEP             optional, how many daily backups to keep, default 30
 *   WEEKLY_IDEA_QUOTA       optional, default 35
 *   WEEKLY_REMINDER_MAX     optional, default 25: the Friday 16:00 reminder goes only to people with this many ideas or fewer
 *   WEEKLY_DEADLINE         optional, default "FRI 19:00" (Jakarta time). A week runs from one deadline to the next,
 *                           so ideas sent after Friday 19:00 count toward the following week.
 */

var TABS = {
  Content: ['ID', 'Submitted At', 'Submitted By', 'Submitter Name', 'Title', 'Platform', 'Format', 'Published Date', 'URL', 'Program / Campaign', 'Notes', 'Idea ID'],
  Performance: ['ID', 'Content ID', 'Content Title', 'Submitted At', 'Submitted By', 'Submitter Name', 'Metric Date', 'Views', 'Reach', 'Likes', 'Comments', 'Shares', 'Saves', 'Watch Time', 'Notes'],
  References: ['ID', 'Submitted At', 'Submitted By', 'Submitter Name', 'Type', 'Title', 'Link', 'Drive Files', 'Category', 'Tags', 'Notes'],
  Ideas: ['ID', 'Submitted At', 'Submitted By', 'Submitter Name', 'Category', 'Title', 'Description', 'Topics', 'Platforms', 'Target Audience', 'Reference Links', 'Drive Files', 'Event Date', 'Location', 'Estimated Budget', 'Status', 'Approved By', 'Approved At', 'Status Note', 'Status Updated By', 'Status Updated At', 'Content IDs'],
  Trends: ['ID', 'Spotted Date', 'Submitted At', 'Submitted By', 'Submitter Name', 'Topic', 'Platform', 'Link', 'Description', 'Why It Matters', 'Momentum', 'Tags']
};
var PREFIX = { Content: 'CT', Performance: 'PF', References: 'RF', Ideas: 'ID', Trends: 'TR' };
var TOPICS = 'Topics';
var TOPIC_HEADERS = ['Topic', 'Indonesian', 'Active', 'Order'];
var DEFAULT_TOPICS = [
  ['Tech', 'Teknologi'], ['Arts', 'Seni'], ['Lifestyle', 'Gaya hidup'], ['Comedy', 'Komedi'], ['Travel', 'Travel'],
  ['Food', 'Kuliner'], ['Sports', 'Olahraga'], ['Fashion & Beauty', 'Fashion & Kecantikan'], ['Health & Fitness', 'Kesehatan & Kebugaran'],
  ['Music', 'Musik'], ['Gaming', 'Gaming'], ['Education', 'Edukasi'], ['Business & Finance', 'Bisnis & Keuangan'],
  ['Entertainment & Pop Culture', 'Hiburan & Budaya Pop'], ['News & Current Affairs', 'Berita & Isu Terkini'],
  ['Parenting & Family', 'Parenting & Keluarga'], ['Pets & Animals', 'Hewan Peliharaan & Satwa'], ['Automotive', 'Otomotif'],
  ['Religion & Spirituality', 'Religi & Spiritualitas'], ['Culture & Heritage', 'Budaya & Warisan'], ['Environment', 'Lingkungan'],
  ['DIY & Crafts', 'DIY & Kerajinan'], ['Movies & TV', 'Film & TV'], ['Others', 'Lainnya']
];
var USERS = 'Users';
var USER_HEADERS = ['Employee ID', 'Name', 'Email', 'Role', 'Active', 'Password Hash', 'Salt', 'Must Change Password', 'Created At', 'Last Login', 'Photo'];
var SESSIONS = '_Sessions';
var SESSION_HEADERS = ['Token Hash', 'User Key', 'Created At', 'Expires At'];
var SESSION_DAYS = 30;
var HASH_ROUNDS = 1000;
var MAX_IDEA_UPLOAD = 50 * 1024 * 1024;
var MAX_UPLOAD = 500 * 1024 * 1024;

// --------------------------------------------------------------------------- Web app entry

function doPost(e) {
  var out;
  try {
    var req = JSON.parse((e && e.postData && e.postData.contents) || '{}');
    out = handle_(req);
    out.ok = true;
  } catch (err) {
    out = { ok: false, error: String(err && err.message || err), code: (err && err.code) || 'error' };
  }
  return ContentService.createTextOutput(JSON.stringify(out)).setMimeType(ContentService.MimeType.JSON);
}

function doGet() {
  return ContentService.createTextOutput(JSON.stringify({ ok: true, service: 'pujakarya', time: now_() }))
    .setMimeType(ContentService.MimeType.JSON);
}

function handle_(req) {
  ensureTabs_();
  switch (req.action) {
    case 'ping': return { time: now_() };
    case 'loginPassword': return loginPassword_(req);
    case 'loginGoogle': return loginGoogle_(req);
  }
  var user = requireUser_(req.token);
  switch (req.action) {
    case 'me': return { user: publicUser_(user), quota: quotaFor_(user, today_()) };
    case 'logout': return logout_(req.token);
    case 'changePassword': return changePassword_(user, req);
    case 'list': return list_(req);
    case 'append': return append_(user, req);
    case 'startUpload': return startUpload_(user, req);
    case 'teamQuota': return teamQuota_(user, req);
    case 'approveIdeas': return approveIdeas_(user, req);
    case 'myApprovals': return myApprovals_(user, req);
    case 'setIdeaStatus': return setIdeaStatus_(user, req);
    case 'topics': return topics_();
    case 'setPhoto': return setPhoto_(user, req);
    case 'photo': return photo_(req);
    case 'people': return people_();
    case 'inspiration': return inspiration_(req);
  }
  throw fail_('Unknown action: ' + req.action, 'bad_request');
}

// --------------------------------------------------------------------------- Helpers

function fail_(message, code) { var e = new Error(message); e.code = code || 'error'; return e; }
function props_() { return PropertiesService.getScriptProperties(); }
function prop_(k, d) { var v = props_().getProperty(k); return (v === null || v === undefined || v === '') ? (d || '') : String(v).trim(); }
function tz_() { return Session.getScriptTimeZone() || 'Asia/Jakarta'; }
function now_() { return Utilities.formatDate(new Date(), tz_(), 'yyyy-MM-dd HH:mm'); }
function today_() { return Utilities.formatDate(new Date(), tz_(), 'yyyy-MM-dd'); }
function ss_() { return SpreadsheetApp.getActive(); }
function list_csv_(s) { return String(s || '').split(',').map(function (x) { return x.trim().toLowerCase(); }).filter(String); }

function cellDate_(v) {
  if (v instanceof Date) return Utilities.formatDate(v, tz_(), 'yyyy-MM-dd');
  return String(v || '').substring(0, 10);
}

function cellText_(v) {
  if (v instanceof Date) return Utilities.formatDate(v, tz_(), 'yyyy-MM-dd HH:mm');
  return v === null || v === undefined ? '' : String(v);
}

function hash_(text) {
  var bytes = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, text, Utilities.Charset.UTF_8);
  return bytes.map(function (b) { return ('0' + (b & 0xff).toString(16)).slice(-2); }).join('');
}

function hashPassword_(password, salt) {
  var h = salt + ':' + password;
  for (var i = 0; i < HASH_ROUNDS; i++) h = hash_(salt + h);
  return h;
}

function newId_(tab) {
  var alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  var s = '';
  for (var i = 0; i < 4; i++) s += alphabet.charAt(Math.floor(Math.random() * alphabet.length));
  return PREFIX[tab] + '-' + Utilities.formatDate(new Date(), tz_(), 'yyMMdd') + '-' + s;
}

// --------------------------------------------------------------------------- Tabs

function sheet_(name, headers, hidden) {
  var ss = ss_();
  var sh = ss.getSheetByName(name);
  if (!sh) {
    sh = ss.insertSheet(name);
    sh.getRange(1, 1, 1, headers.length).setValues([headers]).setFontWeight('bold');
    sh.setFrozenRows(1);
    if (hidden) sh.hideSheet();
  } else if (sh.getLastRow() === 0) {
    sh.getRange(1, 1, 1, headers.length).setValues([headers]).setFontWeight('bold');
    sh.setFrozenRows(1);
  } else {
    // Add any column a newer app version needs, to the right, keeping the admin's own columns.
    var have = sh.getRange(1, 1, 1, sh.getLastColumn()).getValues()[0].map(function (h) { return String(h).trim(); });
    headers.forEach(function (h) {
      if (have.indexOf(h) < 0) { sh.getRange(1, sh.getLastColumn() + 1).setValue(h).setFontWeight('bold'); have.push(h); }
    });
  }
  return sh;
}

function ensureTabs_() {
  var cache = CacheService.getScriptCache();
  if (cache.get('tabs_ok')) return;
  Object.keys(TABS).forEach(function (t) { sheet_(t, TABS[t]); });
  sheet_(USERS, USER_HEADERS);
  sheet_(SESSIONS, SESSION_HEADERS, true);
  var topics = sheet_(TOPICS, TOPIC_HEADERS);
  if (topics.getLastRow() <= 1) {
    topics.getRange(2, 1, DEFAULT_TOPICS.length, 4).setValues(DEFAULT_TOPICS.map(function (t, i) { return [t[0], t[1], 'TRUE', i + 1]; }));
  }
  cache.put('tabs_ok', '1', 600);
}

function readTable_(name) {
  var sh = ss_().getSheetByName(name);
  var values = sh.getDataRange().getValues();
  var header = values.shift().map(function (h) { return String(h).trim(); });
  return { sheet: sh, header: header, rows: values };
}

function rowObject_(header, row) {
  var o = {};
  header.forEach(function (h, i) { if (h) o[h] = cellText_(row[i]); });
  return o;
}

// --------------------------------------------------------------------------- Users & sessions

function superAdmins_() { return list_csv_(prop_('SUPER_ADMINS')); }

function findUser_(key) {
  key = String(key || '').trim().toLowerCase();
  if (!key) return null;
  var t = readTable_(USERS);
  var iId = t.header.indexOf('Employee ID'), iEmail = t.header.indexOf('Email');
  for (var r = 0; r < t.rows.length; r++) {
    var row = t.rows[r];
    if (String(row[iId]).trim().toLowerCase() === key || String(row[iEmail]).trim().toLowerCase() === key) {
      var u = rowObject_(t.header, row);
      u._row = r + 2;
      return u;
    }
  }
  return null;
}

function userKey_(u) { return (u['Employee ID'] || u['Email'] || '').trim(); }

function isActive_(u) {
  var a = String(u['Active'] || '').trim().toLowerCase();
  return a === '' || a === 'true' || a === 'yes' || a === 'y' || a === '1';
}

function roleOf_(u) {
  var email = String(u['Email'] || '').toLowerCase();
  if (email && superAdmins_().indexOf(email) >= 0) return 'Super Admin';
  var r = String(u['Role'] || '').trim();
  if (/^super/i.test(r)) return 'Super Admin';
  if (/^admin/i.test(r)) return 'Admin';
  return 'Employee';
}

function publicUser_(u) {
  var role = roleOf_(u);
  return {
    key: userKey_(u),
    employeeId: u['Employee ID'] || '',
    name: u['Name'] || u['Email'] || u['Employee ID'],
    email: u['Email'] || '',
    role: role,
    isAdmin: role !== 'Employee',
    quotaExempt: role === 'Super Admin',
    hasPassword: !!u['Password Hash'],
    mustChangePassword: !!u['Password Hash'] && /^(true|yes|y|1)$/i.test(String(u['Must Change Password'] || '')),
    photo: String(u['Photo'] || ''),
    dailyIdeaQuota: Number(prop_('DAILY_IDEA_QUOTA', '5')) || 5,
    weeklyIdeaQuota: weeklyQuota_()
  };
}

function createSession_(u) {
  var token = Utilities.getUuid().replace(/-/g, '') + Utilities.getUuid().replace(/-/g, '');
  var expires = new Date(Date.now() + SESSION_DAYS * 86400000);
  sheet_(SESSIONS, SESSION_HEADERS, true).appendRow([hash_(token), userKey_(u), now_(), expires.toISOString()]);
  var t = readTable_(USERS);
  var iLast = t.header.indexOf('Last Login');
  if (u._row && iLast >= 0) t.sheet.getRange(u._row, iLast + 1).setValue(now_());
  return token;
}

function requireUser_(token) {
  if (!token) throw fail_('Please sign in.', 'unauthenticated');
  var th = hash_(String(token));
  var cache = CacheService.getScriptCache();
  var key = cache.get('s_' + th);
  if (!key) {
    var t = readTable_(SESSIONS);
    for (var r = t.rows.length - 1; r >= 0; r--) {
      if (t.rows[r][0] === th) {
        if (new Date(t.rows[r][3]).getTime() < Date.now()) break;
        key = String(t.rows[r][1]);
        break;
      }
    }
    if (!key) throw fail_('Your session has expired. Please sign in again.', 'unauthenticated');
    cache.put('s_' + th, key, 21600);
  }
  var u = findUser_(key);
  if (!u || !isActive_(u)) throw fail_('This account is disabled. Ask an admin.', 'unauthenticated');
  return u;
}

function logout_(token) {
  var th = hash_(String(token));
  CacheService.getScriptCache().remove('s_' + th);
  var t = readTable_(SESSIONS);
  for (var r = t.rows.length - 1; r >= 0; r--) if (t.rows[r][0] === th) t.sheet.deleteRow(r + 2);
  return {};
}

function loginPassword_(req) {
  var id = String(req.employeeId || '').trim();
  var pw = String(req.password || '');
  var u = findUser_(id);
  if (!u || !u['Password Hash'] || hashPassword_(pw, u['Salt']) !== u['Password Hash']) {
    Utilities.sleep(800);
    throw fail_('Wrong employee ID or password.', 'bad_credentials');
  }
  if (!isActive_(u)) throw fail_('This account is disabled. Ask an admin.', 'forbidden');
  var token = createSession_(u);
  return { token: token, user: publicUser_(u), quota: quotaFor_(u, today_()) };
}

function loginGoogle_(req) {
  var res = UrlFetchApp.fetch('https://oauth2.googleapis.com/tokeninfo?access_token=' + encodeURIComponent(req.accessToken || ''), { muteHttpExceptions: true });
  if (res.getResponseCode() !== 200) throw fail_('Google sign-in could not be verified. Try again.', 'bad_credentials');
  var info = JSON.parse(res.getContentText());
  var email = String(info.email || '').toLowerCase();
  if (!email || String(info.email_verified) !== 'true') throw fail_('Your Google account has no verified email.', 'bad_credentials');
  var clientId = prop_('ANDROID_CLIENT_ID');
  if (clientId && info.azp !== clientId && info.aud !== clientId) throw fail_('Sign-in came from an unknown app.', 'bad_credentials');

  var u = findUser_(email);
  var domain = email.split('@')[1];
  var autoOk = superAdmins_().indexOf(email) >= 0 || list_csv_(prop_('ALLOWED_GOOGLE_DOMAINS')).indexOf(domain) >= 0;
  if (!u) {
    if (!autoOk) throw fail_(email + ' is not registered. Ask an admin to add you in the Users tab.', 'forbidden');
    var role = superAdmins_().indexOf(email) >= 0 ? 'Super Admin' : 'Employee';
    var name = email.split('@')[0];
    var who = UrlFetchApp.fetch('https://openidconnect.googleapis.com/v1/userinfo',
      { headers: { Authorization: 'Bearer ' + req.accessToken }, muteHttpExceptions: true });
    if (who.getResponseCode() === 200) name = JSON.parse(who.getContentText()).name || name;
    var t = readTable_(USERS);
    var fresh = { 'Name': name, 'Email': email, 'Role': role, 'Active': 'TRUE', 'Created At': now_() };
    t.sheet.appendRow(t.header.map(function (h) { return fresh[h] || ''; }));
    u = findUser_(email);
  }
  if (!isActive_(u)) throw fail_('This account is disabled. Ask an admin.', 'forbidden');
  var token = createSession_(u);
  return { token: token, user: publicUser_(u), quota: quotaFor_(u, today_()) };
}

function changePassword_(u, req) {
  var next = String(req.newPassword || '');
  if (next.length < 8) throw fail_('Use at least 8 characters.', 'bad_request');
  if (u['Password Hash'] && hashPassword_(String(req.oldPassword || ''), u['Salt']) !== u['Password Hash']) {
    throw fail_('Your current password is wrong.', 'bad_credentials');
  }
  setPassword_(u._row, next, false);
  return { user: publicUser_(findUser_(userKey_(u))) };
}

/** Stores a salted hash. [mustChange] = true makes the app ask for a new password at next sign-in. */
function setPassword_(row, password, mustChange) {
  var t = readTable_(USERS);
  var salt = Utilities.getUuid();
  var iMust = t.header.indexOf('Must Change Password');
  if (iMust >= 0) t.sheet.getRange(row, iMust + 1).setValue(mustChange ? 'TRUE' : 'FALSE');
  t.sheet.getRange(row, t.header.indexOf('Salt') + 1).setValue(salt);
  t.sheet.getRange(row, t.header.indexOf('Password Hash') + 1).setValue(hashPassword_(password, salt));
}

// --------------------------------------------------------------------------- Records

function checkTab_(tab) {
  if (!TABS[tab]) throw fail_('Unknown tab: ' + tab, 'bad_request');
}

function list_(req) {
  checkTab_(req.tab);
  var t = readTable_(req.tab);
  var limit = Math.min(Number(req.limit) || 400, 2000);
  var rows = t.rows.slice(-limit).filter(function (r) { return r.join('') !== ''; }).map(function (r) { return rowObject_(t.header, r); });
  rows.reverse();
  return { rows: rows };
}

function append_(u, req) {
  checkTab_(req.tab);
  var v = req.values || {};
  var id = newId_(req.tab);
  v['ID'] = id;
  v['Submitted At'] = now_();
  v['Submitted By'] = userKey_(u);
  v['Submitter Name'] = u['Name'] || userKey_(u);
  var t = readTable_(req.tab);
  var row = t.header.map(function (h) {
    var x = v[h];
    if (x === null || x === undefined) return '';
    if (typeof x === 'number' || typeof x === 'boolean') return x;
    x = String(x);
    // Text typed by employees is never evaluated as a formula.
    return /^[=+\-@]/.test(x) ? "'" + x : x;
  });
  var lock = LockService.getScriptLock();
  lock.waitLock(20000);
  try {
    t.sheet.appendRow(row);
    if (req.tab === 'Content' && v['Idea ID']) linkContentToIdea_(String(v['Idea ID']), id, u);
  } finally { lock.releaseLock(); }
  var out = { id: id };
  if (req.tab === 'Ideas') out.quota = quotaFor_(u, today_());
  return out;
}

// --------------------------------------------------------------------------- Uploads

/**
 * Opens a Drive resumable upload session in the owner's Drive and returns its URL.
 * The app then PUTs the file bytes straight to Google: the session URL itself authorises that upload.
 */
function startUpload_(u, req) {
  var size = Number(req.size) || -1;
  var mime = String(req.mimeType || 'application/octet-stream');
  var purpose = String(req.purpose || 'reference');
  var max = purpose === 'idea' ? MAX_IDEA_UPLOAD : MAX_UPLOAD;
  if (size > max) throw fail_('File is larger than ' + Math.round(max / 1048576) + ' MB.', 'too_large');
  if (size < 0 && purpose === 'idea') throw fail_('Could not read the file size.', 'bad_request');

  var refs = prop_('REFERENCES_FOLDER_ID');
  var folder = '';
  if (purpose === 'idea') folder = prop_('IDEAS_FOLDER_ID');
  if (!folder && mime.indexOf('image/') === 0) folder = prop_('IMAGES_FOLDER_ID');
  if (!folder && mime.indexOf('video/') === 0) folder = prop_('VIDEOS_FOLDER_ID');
  if (!folder) folder = refs || prop_('IMAGES_FOLDER_ID') || prop_('VIDEOS_FOLDER_ID') || prop_('IDEAS_FOLDER_ID');
  if (!folder) throw fail_('No Drive folder is set up yet. Ask the admin to set REFERENCES_FOLDER_ID.', 'not_configured');

  var safe = String(req.title || '').replace(/[\\\/:*?"<>|]/g, ' ').trim().substring(0, 60);
  var name = [today_(), safe, userKey_(u).split('@')[0], String(req.fileName || 'upload')].filter(String).join(' · ');
  var headers = { Authorization: 'Bearer ' + ScriptApp.getOAuthToken(), 'X-Upload-Content-Type': mime };
  if (size >= 0) headers['X-Upload-Content-Length'] = String(size);
  var res = UrlFetchApp.fetch(
    'https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&supportsAllDrives=true&fields=id,name,webViewLink',
    {
      method: 'post',
      contentType: 'application/json; charset=UTF-8',
      headers: headers,
      payload: JSON.stringify({ name: name, mimeType: mime, parents: [folder], description: 'Shared via PUJAKARYA app by ' + (u['Name'] || userKey_(u)) }),
      muteHttpExceptions: true
    }
  );
  if (res.getResponseCode() >= 300) throw fail_('Drive refused the upload: ' + res.getContentText().substring(0, 200), 'drive_error');
  var location = res.getHeaders()['Location'] || res.getHeaders()['location'];
  return { uploadUrl: location, fileName: name };
}

// --------------------------------------------------------------------------- Daily idea quota

var DAYS_ = { MON: 1, TUE: 2, WED: 3, THU: 4, FRI: 5, SAT: 6, SUN: 7 };

/** The current weekly window in script time: { start, deadline } as "yyyy-MM-dd HH:mm" (start exclusive, deadline inclusive). */
function weekWindow_(ref) {
  var spec = prop_('WEEKLY_DEADLINE', 'FRI 19:00').toUpperCase().split(/\s+/);
  var day = DAYS_[spec[0]] || 5;
  var hm = /^\d{1,2}:\d{2}$/.test(spec[1] || '') ? ('0' + spec[1]).slice(-5) : '19:00';
  var now = ref || new Date();
  var nowStamp = Utilities.formatDate(now, tz_(), 'yyyy-MM-dd HH:mm');
  for (var k = 0; k <= 7; k++) {
    var d = new Date(now.getTime() + k * 86400000);
    if (Number(Utilities.formatDate(d, tz_(), 'u')) !== day) continue;
    var deadline = Utilities.formatDate(d, tz_(), 'yyyy-MM-dd') + ' ' + hm;
    if (deadline < nowStamp) continue;
    var start = Utilities.formatDate(new Date(d.getTime() - 7 * 86400000), tz_(), 'yyyy-MM-dd') + ' ' + hm;
    return { start: start, deadline: deadline };
  }
  return { start: nowStamp, deadline: nowStamp };
}

function weekCounts_(win) {
  var t = readTable_('Ideas');
  var iAt = t.header.indexOf('Submitted At'), iBy = t.header.indexOf('Submitted By');
  var counts = {};
  t.rows.forEach(function (r) {
    var at = cellText_(r[iAt]).substring(0, 16);
    if (at > win.start && at <= win.deadline) {
      var k = String(r[iBy]).trim().toLowerCase();
      counts[k] = (counts[k] || 0) + 1;
    }
  });
  return counts;
}

function weeklyQuota_() { return Number(prop_('WEEKLY_IDEA_QUOTA', '35')) || 35; }

function ideaCounts_(date) {
  var t = readTable_('Ideas');
  var iAt = t.header.indexOf('Submitted At'), iBy = t.header.indexOf('Submitted By');
  var counts = {};
  t.rows.forEach(function (r) {
    if (cellDate_(r[iAt]) === date) {
      var k = String(r[iBy]).trim().toLowerCase();
      counts[k] = (counts[k] || 0) + 1;
    }
  });
  return counts;
}

function quotaFor_(u, date) {
  var p = publicUser_(u);
  var count = ideaCounts_(date)[p.key.toLowerCase()] || 0;
  var win = weekWindow_();
  var week = weekCounts_(win)[p.key.toLowerCase()] || 0;
  var weekly = weeklyQuota_();
  return {
    date: date, ideas: count, required: p.quotaExempt ? 0 : p.dailyIdeaQuota, exempt: p.quotaExempt,
    done: p.quotaExempt || count >= p.dailyIdeaQuota,
    weekIdeas: week, weekRequired: p.quotaExempt ? 0 : weekly, weekDone: p.quotaExempt || week >= weekly,
    weekRemind: !p.quotaExempt && week <= (Number(prop_('WEEKLY_REMINDER_MAX', '25')) || 0),
    weekStart: win.start, weekDeadline: win.deadline
  };
}

function teamQuota_(u, req) {
  if (publicUser_(u).isAdmin !== true) throw fail_('Only admins can see the team overview.', 'forbidden');
  var date = String(req.date || today_());
  var counts = ideaCounts_(date);
  var win = weekWindow_(new Date(date + 'T12:00:00+07:00'));
  var wcounts = weekCounts_(win);
  var weekly = weeklyQuota_();
  var t = readTable_(USERS);
  var people = t.rows.map(function (r) { return rowObject_(t.header, r); })
    .filter(function (x) { return userKey_(x) && isActive_(x); })
    .map(function (x) {
      var p = publicUser_(x);
      var c = counts[p.key.toLowerCase()] || 0;
      var w = wcounts[p.key.toLowerCase()] || 0;
      return {
        key: p.key, name: p.name, role: p.role, photo: p.photo, ideas: c, required: p.quotaExempt ? 0 : p.dailyIdeaQuota, exempt: p.quotaExempt,
        done: p.quotaExempt || c >= p.dailyIdeaQuota, weekIdeas: w, weekRequired: p.quotaExempt ? 0 : weekly, weekDone: p.quotaExempt || w >= weekly
      };
    });
  people.sort(function (a, b) { return (a.done - b.done) || (a.ideas - b.ideas) || a.name.localeCompare(b.name); });
  return { date: date, people: people, sheetUrl: ss_().getUrl(), weekStart: win.start, weekDeadline: win.deadline };
}

// --------------------------------------------------------------------------- Profile photos

var MAX_PHOTO_BYTES = 300 * 1024;

/** Drive folder for profile photos: PHOTOS_FOLDER_ID, or one made on first use and remembered. */
function photoFolder_() {
  var id = prop_('PHOTOS_FOLDER_ID');
  if (id) { try { return DriveApp.getFolderById(id); } catch (e) { /* deleted: make a new one */ } }
  var f = DriveApp.createFolder('PUJAKARYA Profile Photos');
  props_().setProperty('PHOTOS_FOLDER_ID', f.getId());
  return f;
}

/** Sets (data = base64 JPEG, made small by the app) or removes (no data) the signed-in person's photo. */
function setPhoto_(u, req) {
  sheet_(USERS, USER_HEADERS);
  var t = readTable_(USERS);
  var col = t.header.indexOf('Photo');
  if (col < 0 || !u._row) throw fail_('Could not save the photo.', 'error');
  var id = '';
  if (req.data) {
    var bytes = Utilities.base64Decode(String(req.data));
    if (bytes.length > MAX_PHOTO_BYTES) throw fail_('The photo is too large.', 'too_large');
    if (!((bytes[0] & 0xff) === 0xff && (bytes[1] & 0xff) === 0xd8)) throw fail_('The photo must be a JPEG image.', 'bad_request');
    var name = userKey_(u).split('@')[0] + ' ' + now_().replace(/[: ]/g, '-') + '.jpg';
    id = photoFolder_().createFile(Utilities.newBlob(bytes, 'image/jpeg', name)).getId();
  }
  var old = String(t.rows[u._row - 2][col] || '');
  t.sheet.getRange(u._row, col + 1).setValue(id);
  if (old && old !== id) { try { DriveApp.getFileById(old).setTrashed(true); } catch (e) { /* already gone */ } }
  return { photo: id };
}

/** Returns a profile photo as base64. Only files listed in the Users tab can be read this way. */
function photo_(req) {
  var id = String(req.id || '').trim();
  var t = readTable_(USERS);
  var col = t.header.indexOf('Photo');
  var known = col >= 0 && id && t.rows.some(function (r) { return String(r[col]).trim() === id; });
  if (!known) throw fail_('Photo not found.', 'not_found');
  return { id: id, data: Utilities.base64Encode(DriveApp.getFileById(id).getBlob().getBytes()) };
}

/** Everyone's display name and photo, keyed like the Submitted By column (no emails beyond that key). */
function people_() {
  var t = readTable_(USERS);
  return {
    people: t.rows.map(function (r) { return rowObject_(t.header, r); })
      .filter(function (x) { return userKey_(x) && isActive_(x); })
      .map(function (x) { return { key: userKey_(x), name: x['Name'] || userKey_(x), photo: String(x['Photo'] || '') }; })
  };
}

// --------------------------------------------------------------------------- Inspiration feed

/*
 * What's trending in Indonesia and the world, from free public sources, so nobody starts from a blank page:
 *   - Google Trends "Trending now" RSS (Indonesia and the United States): no key needed
 *   - Google News RSS (Indonesia top stories, entertainment, tech; world top stories): no key needed
 *   - YouTube most popular videos in Indonesia: only when the YOUTUBE_API_KEY script property is set (free key)
 *   - Wikipedia most-read pages (Indonesian and English): no key needed
 * Fetched at most every 3 hours (by a trigger, or on the first request after that) into the hidden _Inspiration tab.
 */
var INSPIRATION = '_Inspiration';
var INSPIRATION_HEADERS = ['Fetched At', 'Source', 'Region', 'Title', 'Detail', 'Link', 'Signal', 'Published'];
var INSPIRATION_MAX_AGE_MIN = 180;

function xmlText_(s) {
  s = String(s || '').replace(/^\s*<!\[CDATA\[([\s\S]*?)\]\]>\s*$/, '$1');
  return s.replace(/<[^>]+>/g, ' ')
    .replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/&#39;|&apos;/g, "'")
    .replace(/&#(\d+);/g, function (m, n) { return String.fromCharCode(Number(n)); })
    .replace(/&nbsp;/g, ' ').replace(/&amp;/g, '&').replace(/\s+/g, ' ').trim();
}

function xmlTag_(xml, tag) {
  var m = new RegExp('<' + tag + '(?:\\s[^>]*)?>([\\s\\S]*?)</' + tag + '>').exec(xml);
  return m ? m[1] : '';
}

function rssItems_(xml) {
  var out = [], re = /<item>([\s\S]*?)<\/item>/g, m;
  while ((m = re.exec(xml))) out.push(m[1]);
  return out;
}

function fetchText_(url) {
  var res = UrlFetchApp.fetch(url, { muteHttpExceptions: true, followRedirects: true, headers: { 'User-Agent': 'Mozilla/5.0 (PUJAKARYA inspiration feed)' } });
  if (res.getResponseCode() >= 300) throw new Error(url + ' answered ' + res.getResponseCode());
  return res.getContentText();
}

function googleTrends_(geo, region) {
  return rssItems_(fetchText_('https://trends.google.com/trending/rss?geo=' + geo)).slice(0, 12).map(function (it) {
    var news = xmlTag_(it, 'ht:news_item');
    return {
      source: 'Google Trends', region: region, title: xmlText_(xmlTag_(it, 'title')),
      detail: xmlText_(xmlTag_(news, 'ht:news_item_title')),
      link: xmlText_(xmlTag_(news, 'ht:news_item_url')) || ('https://trends.google.com/trending?geo=' + geo),
      signal: xmlText_(xmlTag_(it, 'ht:approx_traffic')) ? xmlText_(xmlTag_(it, 'ht:approx_traffic')) + ' searches' : '',
      published: xmlText_(xmlTag_(it, 'pubDate'))
    };
  });
}

function googleNews_(path, params, region, label) {
  return rssItems_(fetchText_('https://news.google.com/rss' + path + '?' + params)).slice(0, 8).map(function (it) {
    var title = xmlText_(xmlTag_(it, 'title'));
    var site = xmlText_(xmlTag_(it, 'source'));
    if (site && title.slice(-site.length - 3) === ' - ' + site) title = title.slice(0, -site.length - 3);
    return { source: 'Google News', region: region, title: title, detail: [label, site].filter(String).join(' · '),
      link: xmlText_(xmlTag_(it, 'link')), signal: '', published: xmlText_(xmlTag_(it, 'pubDate')) };
  });
}

function youtubePopular_(regionCode, region) {
  var key = prop_('YOUTUBE_API_KEY');
  if (!key) return [];
  var o = JSON.parse(fetchText_('https://www.googleapis.com/youtube/v3/videos?part=snippet,statistics&chart=mostPopular&maxResults=12&regionCode=' +
    regionCode + '&key=' + encodeURIComponent(key)));
  return (o.items || []).map(function (v) {
    var views = Number((v.statistics || {}).viewCount || 0);
    return { source: 'YouTube', region: region, title: v.snippet.title, detail: v.snippet.channelTitle,
      link: 'https://www.youtube.com/watch?v=' + v.id, signal: views ? compactNumber_(views) + ' views' : '', published: v.snippet.publishedAt };
  });
}

function wikipediaMostRead_(lang, region) {
  var d = new Date(Date.now() - 86400000);
  var path = Utilities.formatDate(d, 'UTC', 'yyyy/MM/dd');
  var o = JSON.parse(fetchText_('https://' + lang + '.wikipedia.org/api/rest_v1/feed/featured/' + path));
  var arts = ((o.mostread || {}).articles || []).filter(function (a) { return a.namespace === undefined || a.namespace.id === 0; });
  return arts.slice(0, 10).map(function (a) {
    return { source: 'Wikipedia', region: region, title: (a.titles && a.titles.normalized) || a.title, detail: a.description || '',
      link: (a.content_urls && a.content_urls.mobile && a.content_urls.mobile.page) || ('https://' + lang + '.wikipedia.org/wiki/' + encodeURIComponent(a.title)),
      signal: a.views ? compactNumber_(a.views) + ' reads' : '', published: path.replace(/\//g, '-') };
  });
}

function compactNumber_(n) {
  if (n >= 1e9) return (Math.round(n / 1e8) / 10) + 'B';
  if (n >= 1e6) return (Math.round(n / 1e5) / 10) + 'M';
  if (n >= 1e3) return (Math.round(n / 1e2) / 10) + 'K';
  return String(n);
}

/** Fetches every source; a source that fails is skipped so the others still show. */
function refreshInspiration() {
  var jobs = [
    function () { return googleTrends_('ID', 'Indonesia'); },
    function () { return googleTrends_('US', 'World'); },
    function () { return googleNews_('', 'hl=id&gl=ID&ceid=ID:id', 'Indonesia', 'Top stories'); },
    function () { return googleNews_('/headlines/section/topic/ENTERTAINMENT', 'hl=id&gl=ID&ceid=ID:id', 'Indonesia', 'Entertainment'); },
    function () { return googleNews_('/headlines/section/topic/TECHNOLOGY', 'hl=id&gl=ID&ceid=ID:id', 'Indonesia', 'Tech'); },
    function () { return googleNews_('', 'hl=en-US&gl=US&ceid=US:en', 'World', 'Top stories'); },
    function () { return youtubePopular_('ID', 'Indonesia'); },
    function () { return wikipediaMostRead_('id', 'Indonesia'); },
    function () { return wikipediaMostRead_('en', 'World'); }
  ];
  var items = [], errors = [];
  jobs.forEach(function (job) {
    try { items = items.concat(job().filter(function (x) { return x.title; })); } catch (e) { errors.push(String(e.message || e)); }
  });
  var sh = sheet_(INSPIRATION, INSPIRATION_HEADERS, true);
  var at = now_();
  if (items.length) {
    // Clear rather than delete: Sheets refuses to delete every row below a frozen header.
    if (sh.getLastRow() > 1) sh.getRange(2, 1, sh.getLastRow() - 1, Math.max(sh.getLastColumn(), INSPIRATION_HEADERS.length)).clearContent();
    sh.getRange(2, 1, items.length, INSPIRATION_HEADERS.length).setValues(items.map(function (x) {
      return [at, x.source, x.region, x.title, x.detail, x.link, x.signal, x.published].map(function (v) {
        v = String(v || ''); return /^[=+\-@]/.test(v) ? "'" + v : v;
      });
    }));
  }
  props_().setProperty('INSPIRATION_FETCHED_AT', at);
  if (errors.length) console.warn('Inspiration sources failed: ' + errors.join(' | '));
  return { count: items.length, errors: errors };
}

function minutesSince_(stamp) {
  if (!stamp) return Infinity;
  return (new Date(now_().replace(' ', 'T') + ':00Z').getTime() - new Date(String(stamp).replace(' ', 'T') + ':00Z').getTime()) / 60000;
}

function inspiration_(req) {
  var fetched = prop_('INSPIRATION_FETCHED_AT');
  if (minutesSince_(fetched) >= INSPIRATION_MAX_AGE_MIN || req.force === true) {
    var lock = LockService.getScriptLock();
    if (lock.tryLock(1000)) {
      try { if (minutesSince_(prop_('INSPIRATION_FETCHED_AT')) >= INSPIRATION_MAX_AGE_MIN || req.force === true) refreshInspiration(); }
      finally { lock.releaseLock(); }
    }
  }
  sheet_(INSPIRATION, INSPIRATION_HEADERS, true);
  var t = readTable_(INSPIRATION);
  return {
    fetchedAt: prop_('INSPIRATION_FETCHED_AT'),
    items: t.rows.filter(function (r) { return r.join('') !== ''; }).map(function (r) { return rowObject_(t.header, r); }).map(function (x) {
      return { source: x['Source'], region: x['Region'], title: x['Title'], detail: x['Detail'], link: x['Link'], signal: x['Signal'], published: x['Published'] };
    })
  };
}

function menuRefreshInspiration() {
  var r = refreshInspiration();
  SpreadsheetApp.getUi().alert('Inspiration feed: ' + r.count + ' items.' + (r.errors.length ? '\n\nSkipped: ' + r.errors.join('\n') : ''));
}

function menuEnableInspiration() {
  ScriptApp.getProjectTriggers().forEach(function (t) {
    if (t.getHandlerFunction() === 'refreshInspiration') ScriptApp.deleteTrigger(t);
  });
  ScriptApp.newTrigger('refreshInspiration').timeBased().everyHours(3).create();
  refreshInspiration();
  SpreadsheetApp.getUi().alert('The inspiration feed now refreshes every 3 hours.');
}

// --------------------------------------------------------------------------- Topic tags

/** Topic tags for ideas, edited by admins in the Topics tab (add rows, set Active to FALSE to hide, Order to sort). */
function topics_() {
  var t = readTable_(TOPICS);
  var h = t.header;
  var list = t.rows.map(function (r) {
    return { en: cellText_(r[h.indexOf('Topic')]).trim(), id: cellText_(r[h.indexOf('Indonesian')]).trim(),
      active: !/^(false|no|n|0)$/i.test(cellText_(r[h.indexOf('Active')]).trim()), order: Number(r[h.indexOf('Order')]) || 999 };
  }).filter(function (x) { return x.en && x.active; });
  list.sort(function (a, b) { return (a.en === 'Others') - (b.en === 'Others') || a.order - b.order; });
  return { topics: list.map(function (x) { return { en: x.en, id: x.id || x.en }; }) };
}

// --------------------------------------------------------------------------- Idea approval

/** Super Admins confirm ideas; the submitters' apps pick this up and show an approval notification. */
function approveIdeas_(u, req) {
  if (roleOf_(u) !== 'Super Admin') throw fail_('Only Super Admins can approve ideas.', 'forbidden');
  var ids = (req.ids || []).map(String);
  if (!ids.length) return { approved: 0 };
  var lock = LockService.getScriptLock();
  lock.waitLock(20000);
  try {
    var t = readTable_('Ideas');
    var iId = t.header.indexOf('ID'), iStatus = t.header.indexOf('Status');
    var iBy = t.header.indexOf('Approved By'), iAt = t.header.indexOf('Approved At');
    var stamp = now_(), who = u['Name'] || userKey_(u), n = 0;
    var iSBy = t.header.indexOf('Status Updated By'), iSAt = t.header.indexOf('Status Updated At');
    t.rows.forEach(function (r, i) {
      if (ids.indexOf(String(r[iId])) >= 0 && !r[iAt]) {
        var row = i + 2;
        t.sheet.getRange(row, iStatus + 1).setValue('Approved');
        if (iSBy >= 0) t.sheet.getRange(row, iSBy + 1).setValue(who);
        if (iSAt >= 0) t.sheet.getRange(row, iSAt + 1).setValue(stamp);
        t.sheet.getRange(row, iBy + 1).setValue(who);
        t.sheet.getRange(row, iAt + 1).setValue(stamp);
        n++;
      }
    });
    return { approved: n, at: stamp };
  } finally { lock.releaseLock(); }
}

var IDEA_STATUSES = ['New', 'Approved', 'In production', 'Published', 'Rejected'];

/**
 * Moves ideas through the pipeline: New → Approved → In production → Published, or Rejected (with a note).
 * Approving or rejecting is for Super Admins; Admins can mark ideas In production or Published.
 */
function setIdeaStatus_(u, req) {
  var role = roleOf_(u);
  var status = String(req.status || '');
  if (IDEA_STATUSES.indexOf(status) < 0) throw fail_('Unknown status: ' + status, 'bad_request');
  if (role === 'Employee') throw fail_('Only admins can change an idea status.', 'forbidden');
  if ((status === 'Approved' || status === 'Rejected' || status === 'New') && role !== 'Super Admin') {
    throw fail_('Only Super Admins can approve or reject ideas.', 'forbidden');
  }
  if (status === 'Approved') return approveIdeas_(u, req);
  var ids = (req.ids || []).map(String);
  var note = String(req.note || '').substring(0, 500);
  var lock = LockService.getScriptLock();
  lock.waitLock(20000);
  try {
    var t = readTable_('Ideas');
    var h = t.header, stamp = now_(), who = u['Name'] || userKey_(u), n = 0;
    t.rows.forEach(function (r, i) {
      if (ids.indexOf(String(r[h.indexOf('ID')])) < 0) return;
      var row = i + 2;
      t.sheet.getRange(row, h.indexOf('Status') + 1).setValue(status);
      t.sheet.getRange(row, h.indexOf('Status Note') + 1).setValue(/^[=+\-@]/.test(note) ? "'" + note : note);
      t.sheet.getRange(row, h.indexOf('Status Updated By') + 1).setValue(who);
      t.sheet.getRange(row, h.indexOf('Status Updated At') + 1).setValue(stamp);
      n++;
    });
    return { updated: n };
  } finally { lock.releaseLock(); }
}

/** Called when content is logged "from an idea": records the content ID on the idea and marks it Published. */
function linkContentToIdea_(ideaId, contentId, u) {
  var t = readTable_('Ideas');
  var h = t.header;
  for (var i = 0; i < t.rows.length; i++) {
    if (String(t.rows[i][h.indexOf('ID')]) !== ideaId) continue;
    var row = i + 2;
    var existing = cellText_(t.rows[i][h.indexOf('Content IDs')]);
    t.sheet.getRange(row, h.indexOf('Content IDs') + 1).setValue(existing ? existing + ', ' + contentId : contentId);
    t.sheet.getRange(row, h.indexOf('Status') + 1).setValue('Published');
    t.sheet.getRange(row, h.indexOf('Status Updated By') + 1).setValue(u['Name'] || userKey_(u));
    t.sheet.getRange(row, h.indexOf('Status Updated At') + 1).setValue(now_());
    return;
  }
}

/** Ideas by the signed-in person approved at or after [since] (the app drops ones it already announced) ("yyyy-MM-dd HH:mm"; empty = last 7 days). */
function myApprovals_(u, req) {
  var since = String(req.since || Utilities.formatDate(new Date(Date.now() - 7 * 86400000), tz_(), 'yyyy-MM-dd HH:mm'));
  var me = userKey_(u).toLowerCase();
  var t = readTable_('Ideas');
  var h = t.header;
  var out = [];
  t.rows.forEach(function (r) {
    var at = cellText_(r[h.indexOf('Approved At')]);
    if (at && at >= since && String(r[h.indexOf('Submitted By')]).trim().toLowerCase() === me) {
      out.push({ id: String(r[h.indexOf('ID')]), title: cellText_(r[h.indexOf('Title')]), approvedAt: at, approvedBy: cellText_(r[h.indexOf('Approved By')]) });
    }
  });
  return { approvals: out, now: now_() };
}

// --------------------------------------------------------------------------- Sheet menu & password column

function onOpen() {
  SpreadsheetApp.getUi().createMenu('PUJAKARYA')
    .addItem('Set up tabs', 'menuSetUpTabs')
    .addItem('Set password for a user…', 'menuSetPassword')
    .addSeparator()
    .addItem('Back up now', 'menuBackupNow')
    .addItem('Turn on daily backup (02:00)', 'menuEnableBackup')
    .addSeparator()
    .addItem('Refresh inspiration feed now', 'menuRefreshInspiration')
    .addItem('Turn on inspiration feed (every 3 hours)', 'menuEnableInspiration')
    .addToUi();
}

function menuSetUpTabs() {
  CacheService.getScriptCache().remove('tabs_ok');
  ensureTabs_();
  SpreadsheetApp.getUi().alert('All PUJAKARYA tabs are ready.');
}

function menuSetPassword() {
  var ui = SpreadsheetApp.getUi();
  var id = ui.prompt('Set password', 'Employee ID or email of the user:', ui.ButtonSet.OK_CANCEL);
  if (id.getSelectedButton() !== ui.Button.OK) return;
  var u = findUser_(id.getResponseText());
  if (!u) { ui.alert('No user with that ID or email in the Users tab.'); return; }
  var pw = ui.prompt('Set password', 'New password for ' + (u['Name'] || userKey_(u)) + ' (at least 8 characters):', ui.ButtonSet.OK_CANCEL);
  if (pw.getSelectedButton() !== ui.Button.OK) return;
  if (pw.getResponseText().length < 8) { ui.alert('Use at least 8 characters.'); return; }
  setPassword_(u._row, pw.getResponseText(), true);
  ui.alert('Starting password set for ' + (u['Name'] || userKey_(u)) + '. Share it privately; the app will ask them to choose a new one at first sign-in.');
}


// --------------------------------------------------------------------------- Drive backup

/** Copies this Sheet into BACKUP_FOLDER_ID as "PUJAKARYA Records backup yyyy-MM-dd HHmm" and keeps the newest BACKUP_KEEP copies. */
function backupNow() {
  var folderId = prop_('BACKUP_FOLDER_ID');
  if (!folderId) throw new Error('Set the script property BACKUP_FOLDER_ID to a Drive folder ID first.');
  var folder = DriveApp.getFolderById(folderId);
  var prefix = 'PUJAKARYA Records backup ';
  var name = prefix + Utilities.formatDate(new Date(), tz_(), 'yyyy-MM-dd HHmm');
  DriveApp.getFileById(ss_().getId()).makeCopy(name, folder);
  var keep = Number(prop_('BACKUP_KEEP', '30')) || 30;
  var copies = [];
  var it = folder.getFiles();
  while (it.hasNext()) {
    var f = it.next();
    if (f.getName().indexOf(prefix) === 0) copies.push(f);
  }
  copies.sort(function (a, b) { return b.getName() < a.getName() ? -1 : 1; });
  copies.slice(keep).forEach(function (f) { f.setTrashed(true); });
  return name;
}

function menuBackupNow() {
  var name = backupNow();
  SpreadsheetApp.getUi().alert('Backup saved: ' + name);
}

function menuEnableBackup() {
  ScriptApp.getProjectTriggers().forEach(function (t) {
    if (t.getHandlerFunction() === 'backupNow') ScriptApp.deleteTrigger(t);
  });
  ScriptApp.newTrigger('backupNow').timeBased().everyDays(1).atHour(2).inTimezone(tz_()).create();
  SpreadsheetApp.getUi().alert('Daily backup is on. A copy of this Sheet is saved every night around 02:00 WIB.');
}
