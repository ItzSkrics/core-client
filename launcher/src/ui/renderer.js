const $ = (id) => document.getElementById(id);
const api = window.coreApi;

let settings = {};
let account = null;
let state = 'idle'; // idle | preparing | running
let mods = [];
let themes = [];

// ---------- helpers ----------
let toastTimer;
function toast(msg, error = false) {
  const t = $('toast');
  t.textContent = msg;
  t.classList.toggle('error', error);
  t.hidden = false;
  t.style.animation = 'none'; void t.offsetWidth; t.style.animation = '';
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => (t.hidden = true), error ? 7000 : 3200);
}

function log(line) {
  const el = $('log');
  const atBottom = el.scrollTop + el.clientHeight >= el.scrollHeight - 20;
  el.textContent += line + '\n';
  if (el.textContent.length > 200000) el.textContent = el.textContent.slice(-150000);
  if (atBottom) el.scrollTop = el.scrollHeight;
}

function setStatus(text) {
  $('status').textContent = text || ' ';
}

// ---------- rendering ----------
function renderAccount() {
  $('account').hidden = !account;
  if (account) {
    $('account-name').textContent = account.name;
    const img = $('avatar');
    img.style.visibility = 'visible';
    img.onerror = () => (img.style.visibility = 'hidden');
    img.src = `https://mc-heads.net/avatar/${account.uuid}/64`;
  }
  renderPlay();
}

function renderPlay() {
  const play = $('btn-play');
  const label = $('play-label');
  play.classList.toggle('signin', !account);
  play.classList.toggle('busy', state !== 'idle');
  if (!account) {
    play.disabled = false;
    label.textContent = 'Sign in with Microsoft';
    setStatus('Use the Microsoft account that owns Minecraft.');
    return;
  }
  if (state === 'preparing') { play.disabled = true; label.textContent = 'Launching'; return; }
  if (state === 'running') { play.disabled = true; label.textContent = 'Playing'; setStatus('Minecraft is running.'); return; }
  play.disabled = false;
  label.textContent = 'Play';
  setStatus(settings.quickJoinEnabled && settings.quickJoin ? `Joins ${settings.quickJoin}` : `Signed in as ${account.name}`);
}

function setProgress(label, value) {
  const fill = $('play-fill');
  if (value == null || Number.isNaN(value)) {
    fill.classList.add('indeterminate');
    fill.style.transform = '';
    setStatus(label);
  } else {
    fill.classList.remove('indeterminate');
    fill.style.transform = `scaleX(${Math.max(0.02, Math.min(1, value))})`;
    setStatus(`${label} · ${Math.round(value * 100)}%`);
  }
}

function resetProgress() {
  const fill = $('play-fill');
  fill.classList.remove('indeterminate');
  fill.style.transform = 'scaleX(0)';
}

async function save(patch) {
  settings = await api.saveSettings(patch);
  renderPlay();
}

// ---------- settings ----------
function buildSettings(totalGb) {
  const ram = $('ram');
  ram.max = Math.max(2, Math.min(16, totalGb - 1));
  ram.value = settings.ramGb;
  $('ram-value').textContent = `${settings.ramGb} GB`;
  ram.oninput = () => ($('ram-value').textContent = `${ram.value} GB`);
  ram.onchange = () => save({ ramGb: Number(ram.value) });

  const list = $('mod-list');
  list.innerHTML = '';
  for (const m of mods) {
    const on = m.required || (settings.mods[m.slug] ?? !m.defaultOff);
    const row = document.createElement('div');
    row.className = 'toggle-row';
    const text = document.createElement('div');
    const name = document.createElement('span');
    name.textContent = m.name;
    const note = document.createElement('small');
    note.textContent = m.required ? 'Required' : m.note;
    text.append(name, note);
    const sw = document.createElement('label');
    sw.className = 'switch';
    sw.innerHTML = '<input type="checkbox" /><span></span>';
    const input = sw.querySelector('input');
    input.checked = on;
    input.disabled = !!m.required;
    input.setAttribute('aria-label', m.name);
    input.onchange = () => save({ mods: { ...settings.mods, [m.slug]: input.checked } });
    row.append(text, sw);
    list.append(row);
  }

  $('quick-join').value = settings.quickJoin || '';
  $('quick-join').onchange = (e) => save({ quickJoin: e.target.value.trim() });
  $('quick-join-on').checked = !!settings.quickJoinEnabled;
  $('quick-join-on').onchange = (e) => save({ quickJoinEnabled: e.target.checked });
  $('close-on-launch').checked = !!settings.closeOnLaunch;
  $('close-on-launch').onchange = (e) => save({ closeOnLaunch: e.target.checked });
  $('sync-theme').checked = settings.syncTheme !== false;
  $('sync-theme').onchange = (e) => save({ syncTheme: e.target.checked });
  $('auto-update-mods').checked = settings.autoUpdateMods !== false;
  $('auto-update-mods').onchange = (e) => save({ autoUpdateMods: e.target.checked });
  buildSwatches();
  $('skin-colors').checked = settings.skinColors !== false;
  $('skin-colors').onchange = (e) => save({ skinColors: e.target.checked });
  showPalette(settings.skinPalette);
}

// ---------- skin colours ----------
function showPalette(p) {
  const box = $('palette');
  box.innerHTML = '';
  if (!p || !p.length) {
    box.append(Object.assign(document.createElement('span'), { className: 'empty-pal', textContent: 'Sign in to read your skin' }));
    return;
  }
  ['Main', 'Second', 'Accent', 'Dark'].forEach((label, i) => {
    const sw = document.createElement('span');
    sw.style.background = `#${(p[i] >>> 0).toString(16).padStart(6, '0')}`;
    sw.dataset.label = label;
    sw.title = label;
    box.append(sw);
  });
}
$('btn-palette').onclick = async () => {
  const b = $('btn-palette');
  b.disabled = true; b.textContent = 'Reading…';
  const p = await api.refreshPalette();
  b.disabled = false; b.textContent = 'Refresh';
  if (p) { settings.skinPalette = p; showPalette(p); toast('Cosmetic colours updated from your skin'); }
  else toast("Couldn't read your skin", true);
};
api.on('account', (a) => { account = a; renderAccount(); toast(`Signed in as ${a.name}`); });
api.on('account-error', (m) => toast(m, true));
api.on('palette', (p) => { settings.skinPalette = p; showPalette(p); });

// ---------- themes ----------
function applyTheme(t) {
  const r = document.documentElement.style;
  r.setProperty('--accent', t.accent);
  r.setProperty('--accent-rgb', t.rgb);
  r.setProperty('--ink', t.ink);
  r.setProperty('--bg', t.bg);
  r.setProperty('--bg-2', t.bg2);
  document.documentElement.dataset.theme = t.id;
  $('theme-name').textContent = t.name;
}

function buildSwatches() {
  const wrap = $('swatches');
  wrap.innerHTML = '';
  const current = settings.theme || 'cyan';
  for (const t of themes) {
    const b = document.createElement('button');
    b.className = 'swatch';
    b.setAttribute('role', 'radio');
    b.setAttribute('aria-checked', String(t.id === current));
    b.setAttribute('aria-label', t.name);
    b.title = t.name;
    b.style.setProperty('--sw', t.accent);
    // a tiny star in the theme color
    b.innerHTML = `<svg viewBox="0 0 100 100"><path fill="${t.accent}" d="${document.querySelector('.lockup-mark .core').getAttribute('d')}" transform="translate(50 50) scale(1.5) translate(-50 -50)"/></svg>`;
    b.onclick = async () => {
      applyTheme(t);
      await save({ theme: t.id });
      buildSwatches();
      // replay the star pop so the change feels alive
      const m = document.querySelector('.lockup-mark');
      m.classList.remove('repop'); void m.getBoundingClientRect(); m.classList.add('repop');
    };
    wrap.append(b);
  }
  const t = themes.find((x) => x.id === current) || themes[0];
  if (t) $('theme-name').textContent = t.name;
}

// ---------- events ----------
$('btn-min').onclick = () => api.window('minimize');
$('btn-close').onclick = () => api.window('close');
// ---------- pages (sidebar) ----------
let modsOpened = false;
function showPage(name) {
  document.querySelectorAll('.page').forEach((p) => p.classList.toggle('active', p.id === `page-${name}`));
  document.querySelectorAll('.nav-item').forEach((b) => {
    const on = b.dataset.page === name;
    b.classList.toggle('active', on);
    if (on) b.setAttribute('aria-current', 'page'); else b.removeAttribute('aria-current');
  });
  if (name === 'mods') {
    if (!modsOpened) { modsOpened = true; runSearch(); refreshInstalled(); }
    setTimeout(() => $('mod-search').focus(), 60);
  }
}
document.querySelectorAll('.nav-item').forEach((b) => (b.onclick = () => showPage(b.dataset.page)));
$('btn-folder').onclick = () => api.openFolder();

// ---------- image cape ----------
function renderCape(c) {
  if (!c) return;
  $('cape-img').hidden = !c.image;
  if (c.image) $('cape-img').src = c.image;
  $('cape-empty').hidden = !!c.image;
  $('btn-cape').textContent = c.image ? 'Change image' : 'Choose image';
  $('btn-cape-remove').hidden = !c.image;
}
async function refreshCape() {
  try { renderCape(await api.cape.get()); } catch (_) {}
}
$('btn-cape').onclick = async () => {
  try {
    const c = await api.cape.pick();
    renderCape(c);
    if (!c.canceled) toast(c.gameRunning ? 'Cape updated. If it doesn\u2019t show, pick Image cape in the Wardrobe.' : 'Cape set. You\u2019ll wear it in game.');
  } catch (err) {
    toast(String(err && err.message ? err.message : err).replace(/^Error invoking remote method '[^']+': (Error: )?/, ''));
  }
};
$('btn-cape-remove').onclick = async () => {
  try { renderCape(await api.cape.remove()); toast('Cape picture removed.'); } catch (_) {}
};
refreshCape();
$('btn-console').onclick = () => { $('console').hidden = false; };
$('btn-console-close').onclick = () => ($('console').hidden = true);

$('account-chip').onclick = (e) => { e.stopPropagation(); $('account-menu').hidden = !$('account-menu').hidden; };
document.addEventListener('click', () => ($('account-menu').hidden = true));
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape') { $('console').hidden = true; $('account-menu').hidden = true; }
});

$('btn-logout').onclick = async () => { await api.logout(); account = null; renderAccount(); };

$('btn-play').onclick = async () => {
  if (!account) {
    const play = $('btn-play');
    play.disabled = true;
    $('play-label').textContent = 'Waiting for Microsoft…';
    const res = await api.login();
    if (res.ok) { account = res.account; toast(`Signed in as ${account.name}`); }
    else if (!res.cancelled) toast(res.error || 'Sign-in failed', true);
    renderAccount();
    return;
  }
  state = 'preparing';
  renderPlay();
  setProgress('Preparing', null);
  const res = await api.launch();
  if (!res.ok) {
    state = 'idle';
    resetProgress();
    renderPlay();
    toast(res.error || 'Launch failed', true);
  }
};

// ---------- mods (Modrinth) ----------
const M = api.mods;
const fmt = (n) => (n >= 1e6 ? (n / 1e6).toFixed(1) + 'M' : n >= 1e3 ? Math.round(n / 1e3) + 'K' : String(n));
const loaderSvg = () => document.querySelector('.play .loader').cloneNode(true);
let modQuery = { query: '', index: 'relevance', category: '', offset: 0 };
let searchTimer;
let searchSeq = 0;

function modIcon(src, title) {
  const box = document.createElement('div');
  box.className = 'mod-icon';
  if (src) {
    const img = document.createElement('img');
    img.alt = '';
    img.loading = 'lazy';
    img.onerror = () => { img.remove(); box.textContent = (title || '?')[0].toUpperCase(); };
    img.src = src;
    box.append(img);
  } else {
    box.textContent = (title || '?')[0].toUpperCase();
  }
  return box;
}

function emptyState(text, loading = false) {
  const d = document.createElement('div');
  d.className = 'empty';
  if (loading) d.append(loaderSvg());
  const p = document.createElement('p');
  p.textContent = text;
  d.append(p);
  return d;
}

async function runSearch(append = false) {
  const seq = ++searchSeq;
  const list = $('results');
  if (!append) { modQuery.offset = 0; list.innerHTML = ''; list.append(emptyState('Searching Modrinth…', true)); }
  const res = await M.search(modQuery);
  if (seq !== searchSeq) return; // a newer search started
  if (!append) list.innerHTML = '';
  if (!res.ok) { list.append(emptyState(`Couldn't reach Modrinth. ${res.error}`)); $('btn-more').hidden = true; return; }
  const { hits, total } = res.data;
  if (!hits.length && !append) list.append(emptyState('No Fabric 1.21.11 mods match that search.'));
  hits.forEach((h, i) => list.append(resultRow(h, i)));
  modQuery.offset += hits.length;
  $('btn-more').hidden = modQuery.offset >= total;
}

function resultRow(h, i) {
  const row = document.createElement('div');
  row.className = 'mod-row';
  row.style.animationDelay = `${Math.min(i, 10) * 25}ms`;
  const main = document.createElement('div');
  main.className = 'mod-main';
  const title = document.createElement('div');
  title.className = 'mod-title';
  title.textContent = h.title;
  const by = document.createElement('small');
  by.textContent = `by ${h.author}`;
  title.append(by);
  const desc = document.createElement('div');
  desc.className = 'mod-desc';
  desc.textContent = h.description;
  const meta = document.createElement('div');
  meta.className = 'mod-meta';
  meta.append(Object.assign(document.createElement('span'), { textContent: `↓ ${fmt(h.downloads)}` }));
  if (h.builtIn) meta.append(Object.assign(document.createElement('span'), { className: 'tag accent', textContent: 'Built in' }));
  for (const c of h.categories.filter((c) => c !== 'fabric').slice(0, 2)) {
    meta.append(Object.assign(document.createElement('span'), { className: 'tag', textContent: c }));
  }
  main.append(title, desc, meta);

  const btn = document.createElement('button');
  btn.className = 'install';
  const setDone = () => { btn.className = 'install done'; btn.disabled = true; btn.textContent = 'Installed'; };
  if (h.installed) setDone(); else btn.textContent = 'Install';
  btn.onclick = async () => {
    btn.disabled = true;
    btn.textContent = '';
    btn.append(loaderSvg(), document.createTextNode('Installing'));
    const r = await M.install(h.id);
    if (r.ok) {
      setDone();
      const extra = (r.data || []).slice(1);
      toast(h.builtIn ? `${h.title} turned on` : `Installed ${h.title}${extra.length ? ` + ${extra.join(', ')}` : ''}`);
      refreshInstalled();
      if (h.builtIn) { settings = await api.saveSettings({}); buildSettings(Number($('ram').max) + 1); }
    } else {
      btn.disabled = false;
      btn.textContent = 'Install';
      toast(r.error, true);
    }
  };
  row.append(modIcon(h.icon, h.title), main, btn);
  return row;
}

async function refreshInstalled() {
  const list = $('installed');
  const r = await M.list();
  list.innerHTML = '';
  if (!r.ok) { list.append(emptyState(r.error)); return; }
  const items = r.data;
  $('installed-count').textContent = items.length ? String(items.length) : '';
  const on = items.filter((m) => m.enabled).length;
  $('installed-note').textContent = items.length ? `${on} of ${items.length} enabled · built-in performance mods are in Settings` : '';
  if (!items.length) { list.append(emptyState('No mods yet. Find some in Browse.')); return; }
  items.forEach((m, i) => {
    const row = document.createElement('div');
    row.className = 'mod-row' + (m.enabled ? '' : ' off');
    row.style.animationDelay = `${Math.min(i, 10) * 25}ms`;
    const main = document.createElement('div');
    main.className = 'mod-main';
    const title = document.createElement('div');
    title.className = 'mod-title';
    title.textContent = m.title;
    if (m.version) title.append(Object.assign(document.createElement('small'), { textContent: m.version }));
    const meta = document.createElement('div');
    meta.className = 'mod-meta';
    meta.append(Object.assign(document.createElement('span'), { className: 'tag', textContent: m.local ? 'Added manually' : m.dependency ? 'Dependency' : 'Modrinth' }));
    main.append(title, meta);

    const sw = document.createElement('label');
    sw.className = 'switch';
    sw.innerHTML = '<input type="checkbox" /><span></span>';
    const input = sw.querySelector('input');
    input.checked = m.enabled;
    input.setAttribute('aria-label', `Enable ${m.title}`);
    input.onchange = async () => {
      const res = await M.toggle(m.file, input.checked);
      if (!res.ok) { input.checked = !input.checked; toast(res.error, true); return; }
      row.classList.toggle('off', !input.checked);
      refreshInstalled();
    };

    const del = document.createElement('button');
    del.className = 'icon-action';
    del.setAttribute('aria-label', `Remove ${m.title}`);
    del.title = 'Remove';
    del.innerHTML = '<svg viewBox="0 0 24 24"><path d="M5 7h14M10 7V5h4v2M7 7l1 12h8l1-12" /></svg>';
    del.onclick = async () => {
      if (del.dataset.confirm !== '1') { del.dataset.confirm = '1'; del.title = 'Click again to remove'; toast(`Click again to remove ${m.title}`); setTimeout(() => (del.dataset.confirm = ''), 3000); return; }
      const res = await M.remove(m.file);
      if (!res.ok) { toast(res.error, true); return; }
      toast(`Removed ${m.title}`);
      refreshInstalled();
    };
    row.append(modIcon(m.icon, m.title), main, sw, del);
    list.append(row);
  });
}

function showTab(name) {
  const browse = name === 'browse';
  $('tab-browse').classList.toggle('active', browse);
  $('tab-installed').classList.toggle('active', !browse);
  $('tab-browse').setAttribute('aria-selected', String(browse));
  $('tab-installed').setAttribute('aria-selected', String(!browse));
  $('pane-browse').hidden = !browse;
  $('pane-installed').hidden = browse;
  if (!browse) refreshInstalled();
}

$('tab-browse').onclick = () => showTab('browse');
$('tab-installed').onclick = () => showTab('installed');
$('mod-search').oninput = (e) => {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(() => { modQuery.query = e.target.value.trim(); runSearch(); }, 280);
};
$('mod-sort').onchange = (e) => { modQuery.index = e.target.value; runSearch(); };
document.querySelectorAll('#mod-cats .chip').forEach((c) => {
  c.onclick = () => {
    document.querySelectorAll('#mod-cats .chip').forEach((x) => x.classList.toggle('active', x === c));
    modQuery.category = c.dataset.cat;
    runSearch();
  };
});
$('btn-more').onclick = () => runSearch(true);
$('btn-mods-folder').onclick = () => M.openFolder();
$('btn-mods-update').onclick = async () => {
  const b = $('btn-mods-update');
  b.disabled = true; b.textContent = 'Checking…';
  const r = await M.update();
  b.disabled = false; b.textContent = 'Check for updates';
  if (!r.ok) toast(r.error, true);
  else toast(r.data.length ? `Updated ${r.data.join(', ')}` : 'All mods are up to date');
  refreshInstalled();
};

// ---------- launcher updates ----------
function setUpdateNote(text, cls = '') {
  const n = $('update-note');
  n.textContent = text;
  n.className = 'update-note' + (cls ? ' ' + cls : '');
}

$('btn-check-update').onclick = async () => {
  const b = $('btn-check-update');
  if (b.dataset.ready === '1') { api.installUpdate(); return; }
  b.disabled = true; b.textContent = 'Checking…';
  const r = await api.checkUpdate();
  b.disabled = false; b.textContent = 'Check for updates';
  if (r.state === 'none') setUpdateNote(`You're on the latest version (v${$('app-version').textContent.replace(/^v/, '')}).`, 'good');
  else if (r.state === 'downloading') setUpdateNote(`Downloading v${r.version}…`, 'good');
  else if (r.state === 'ready') showUpdate(r);
  else if (r.state === 'dev') setUpdateNote('Updates only work in the installed launcher.');
  else if (r.state === 'off') setUpdateNote('Updates are not set up for this build.', 'bad');
  else setUpdateNote(`Couldn't check: ${r.error || 'no connection'}`, 'bad');
};

function showUpdate(u) {
  if (u.state === 'none') { setUpdateNote("You're on the latest version.", 'good'); return; }
  if (u.state === 'error') return;
  if (u.state === 'ready') {
    setUpdateNote(`v${u.version} is ready.`, 'good');
    const b = $('btn-check-update');
    b.dataset.ready = '1';
    b.textContent = 'Restart to update';
  } else if (u.percent != null) {
    setUpdateNote(`Downloading update · ${Math.round(u.percent)}%`, 'good');
  }
  const chip = $('update-chip');
  chip.hidden = false;
  if (u.state === 'ready') {
    chip.disabled = state !== 'idle';
    $('update-text').textContent = `Update ${u.version} ready · Restart`;
  } else {
    chip.disabled = true;
    $('update-text').textContent = u.percent != null ? `Updating · ${Math.round(u.percent)}%` : 'Downloading update…';
  }
}
$('update-chip').onclick = () => api.installUpdate();
api.on('update', showUpdate);

api.on('log', log);
api.on('progress', ({ label, value }) => { if (state === 'preparing') setProgress(label, value); });
api.on('state', (s) => {
  state = s;
  if (s !== 'preparing') resetProgress();
  renderPlay();
});

// ---------- what's new (release notes of the version you just updated to) ----------
function showWhatsNew(w, version) {
  if (!w) return;
  const lines = (w.notes || '').split('\n').filter(Boolean);
  if (lines.length) {
    $('new-label').textContent = `New in v${version}`;
    $('new-title').textContent = lines[0].replace(/\s*\(.*?\)\s*$/, '');
    const body = $('new-body');
    body.textContent = '';
    for (const l of lines.slice(1, 6)) {
      const li = document.createElement('li');
      li.textContent = l.replace(/^[-*]\s*/, '');
      body.appendChild(li);
    }
  }
  if (w.updated) setTimeout(() => toast(`Updated to v${version}`), 900);
}

// ---------- start: the logo intro plays while we load, then the app fades in ----------
(async () => {
  // shards in -> star pops -> zoom -> text fades in, then a short hold (click to skip)
  let skip;
  const minSplash = new Promise((r) => { skip = r; setTimeout(r, 2500); });
  $('splash').addEventListener('click', () => skip(), { once: true });
  const init = await api.init();
  settings = init.settings;
  account = init.account;
  mods = init.mods;
  themes = init.themes || [];
  $('mc-version').textContent = init.mcVersion;
  $('app-version').textContent = `v${init.version}`;
  buildSettings(init.totalGb);
  renderAccount();
  if (init.updateReady) showUpdate({ state: 'ready', version: init.updateReady });
  showWhatsNew(init.whatsNew, init.version);
  await minSplash;
  document.body.classList.remove('booting');
  if (init.restoreError) setTimeout(() => toast(init.restoreError, true), 800);
})();
