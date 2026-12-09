const $ = (id) => document.getElementById(id);
const api = window.coreApi;

let settings = {};
let account = null;
let state = 'idle'; // idle | preparing | running
let mods = [];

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
}

// ---------- events ----------
$('btn-min').onclick = () => api.window('minimize');
$('btn-close').onclick = () => api.window('close');
$('btn-settings').onclick = () => ($('settings').hidden = false);
$('btn-settings-close').onclick = () => ($('settings').hidden = true);
$('settings').addEventListener('mousedown', (e) => { if (e.target.id === 'settings') $('settings').hidden = true; });
$('btn-folder').onclick = () => api.openFolder();
$('btn-console').onclick = () => ($('console').hidden = !$('console').hidden);
$('btn-console-close').onclick = () => ($('console').hidden = true);

$('account-chip').onclick = (e) => { e.stopPropagation(); $('account-menu').hidden = !$('account-menu').hidden; };
document.addEventListener('click', () => ($('account-menu').hidden = true));
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape') { $('settings').hidden = true; $('console').hidden = true; $('account-menu').hidden = true; }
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

// ---------- launcher updates ----------
function showUpdate(u) {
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
  $('mc-version').textContent = init.mcVersion;
  $('app-version').textContent = `v${init.version}`;
  buildSettings(init.totalGb);
  renderAccount();
  if (init.updateReady) showUpdate({ state: 'ready', version: init.updateReady });
  await minSplash;
  document.body.classList.remove('booting');
  if (init.restoreError) setTimeout(() => toast(init.restoreError, true), 800);
})();
