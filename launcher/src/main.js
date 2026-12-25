// Core Launcher: Electron main process.
// Cache compiled JS between runs for a faster start (Node 22+).
try { require('module').enableCompileCache?.(); } catch { /* older runtime */ }
const { app, BrowserWindow, ipcMain, shell, safeStorage, dialog, nativeImage } = require('electron');
const path = require('path');
const fs = require('fs');
const os = require('os');
const { Auth } = require('msmc');
const installer = require('./installer');
// Loaded only when needed so the window opens sooner
const lazy = (name) => { let m; return () => (m ||= require(name)); };
const mclc = lazy('minecraft-launcher-core');
const updater = lazy('electron-updater');
const UPDATE = require('./update-config.json');
const THEMES = require('./themes.json');
const { Modrinth } = require('./modrinth');
const { skinPalette, skinUrl, UA: SKIN_UA } = require('./skin');

const ROOT = path.join(app.getPath('appData'), '.coreclient');
const SETTINGS_FILE = path.join(ROOT, 'launcher-settings.json');
const ACCOUNT_FILE = path.join(ROOT, 'account.dat');
const BUNDLED_MODS = app.isPackaged
  ? path.join(process.resourcesPath, 'mods')
  : path.join(__dirname, '..', 'mods');

const TOTAL_GB = Math.floor(os.totalmem() / 1024 ** 3);
const DEFAULTS = {
  ramGb: Math.max(2, Math.min(6, Math.floor(TOTAL_GB / 3))),
  closeOnLaunch: false,
  quickJoin: '',
  quickJoinEnabled: false,
  mods: {},
  theme: 'cyan',
  syncTheme: true,       // use the launcher theme as the in-game accent too
  autoUpdateMods: true,  // update Modrinth mods when pressing Play
  skinColors: true,      // colour cosmetics from your skin
  skinPalette: null,     // last colours read from the skin
};
const themeOf = (id) => THEMES.find((t) => t.id === id) || THEMES[0];

let win;
const modrinth = new Modrinth({
  root: ROOT,
  mcVersion: installer.MC_VERSION,
  managed: installer.MODS,
  getSettings: () => loadSettings(),
  setManaged: (slug, on) => {
    const s = loadSettings();
    saveSettings({ ...s, mods: { ...s.mods, [slug]: on } });
  },
});
let account = null; // { name, uuid, mclc } for the signed-in player
// resolves once the saved login has been restored (or there was none), so the 3D player can wait for it
let markAccountReady;
const accountReady = new Promise((resolve) => { markAccountReady = resolve; });
let gameRunning = false;

// ---------- settings & account storage ----------
function loadSettings() {
  try { return { ...DEFAULTS, ...JSON.parse(fs.readFileSync(SETTINGS_FILE, 'utf8')) }; } catch { return { ...DEFAULTS }; }
}
function saveSettings(s) {
  fs.mkdirSync(ROOT, { recursive: true });
  fs.writeFileSync(SETTINGS_FILE, JSON.stringify(s, null, 2));
}
function saveRefreshToken(token) {
  fs.mkdirSync(ROOT, { recursive: true });
  const data = safeStorage.isEncryptionAvailable() ? safeStorage.encryptString(token) : Buffer.from(token, 'utf8');
  fs.writeFileSync(ACCOUNT_FILE, data);
}
function readRefreshToken() {
  if (!fs.existsSync(ACCOUNT_FILE)) return null;
  const data = fs.readFileSync(ACCOUNT_FILE);
  try {
    return safeStorage.isEncryptionAvailable() ? safeStorage.decryptString(data) : data.toString('utf8');
  } catch { return null; }
}

// ---------- network resilience for Microsoft / Xbox Live sign-in ----------
const NET_ERR = /ETIMEDOUT|ECONNRESET|ECONNREFUSED|ENOTFOUND|EAI_AGAIN|ENETUNREACH|EHOSTUNREACH|socket hang up|fetch failed|network|timed? ?out/i;
const isNetworkError = (err) => NET_ERR.test(String((err && (err.message || err.code)) || err) + ' ' + String(err && err.cause && (err.cause.code || err.cause.message) || ''));
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

/** Runs fn, retrying network failures (not real sign-in errors) with a short back-off. */
async function withRetry(fn, tries = 4) {
  let last;
  for (let i = 0; i < tries; i++) {
    try { return await fn(); } catch (err) {
      last = err;
      if (!isNetworkError(err)) throw err;
      log(`Network hiccup (${String(err.message || err).slice(0, 80)}), retrying…`);
      await sleep(1200 * (i + 1));
    }
  }
  throw last;
}

function friendlyError(err) {
  const msg = String(err && err.message ? err.message : err);
  if (isNetworkError(err)) {
    const host = (msg.match(/https?:\/\/([^/\s]+)/) || [])[1];
    return `Couldn't reach ${host && host.includes('xbox') ? 'Xbox Live' : 'Microsoft'} (the connection timed out). Check your internet, VPN or antivirus, then try again.`;
  }
  return msg;
}

async function finishLogin(xbox) {
  const mc = await withRetry(() => xbox.getMinecraft());
  if (!mc.profile) throw new Error('This Microsoft account does not own Minecraft: Java Edition.');
  saveRefreshToken(xbox.save());
  account = { name: mc.profile.name, uuid: mc.profile.id, mclc: mc.mclc() };
  refreshSkinPalette();
  send('skin-changed');
  return publicAccount();
}
function publicAccount() {
  return account ? { name: account.name, uuid: account.uuid } : null;
}

// ---------- window ----------
function createWindow() {
  win = new BrowserWindow({
    width: 1040,
    height: 640,
    minWidth: 860,
    minHeight: 560,
    frame: false,
    backgroundColor: themeOf(loadSettings().theme).bg,
    show: false,
    icon: path.join(__dirname, '..', 'build', 'icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
      spellcheck: false,
      backgroundThrottling: true,
    },
  });
  win.loadFile(path.join(__dirname, 'ui', 'index.html'));
  win.once('ready-to-show', () => win.show());
  // open external links in the default browser
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (url.startsWith('https://')) shell.openExternal(url);
    return { action: 'deny' };
  });
}

// ---------- self-update (GitHub Releases) ----------
let updateReady = null;
let updaterReady = false;
function setupAutoUpdate() {
  if (updaterReady || !app.isPackaged || UPDATE.owner === 'OWNER') return;
  updaterReady = true;
  const { autoUpdater } = updater();
  autoUpdater.autoDownload = true;
  autoUpdater.autoInstallOnAppQuit = true;
  autoUpdater.on('update-available', (i) => { log(`Launcher update ${i.version} found, downloading…`); send('update', { state: 'downloading', version: i.version }); });
  autoUpdater.on('download-progress', (p) => send('update', { state: 'downloading', percent: p.percent }));
  autoUpdater.on('update-downloaded', (i) => {
    updateReady = i.version;
    // keep the release notes so the next start can show "What's new"
    try { saveSettings({ ...loadSettings(), notes: { version: i.version, text: notesText(i.releaseNotes) } }); } catch (_) {}
    send('update', { state: 'ready', version: i.version });
  });
  autoUpdater.on('update-not-available', () => send('update', { state: 'none' }));
  autoUpdater.on('error', (e) => { log(`Update check failed: ${e.message || e}`); send('update', { state: 'error' }); });
  const check = () => autoUpdater.checkForUpdates().catch(() => {});
  check();
  setInterval(check, 15 * 60 * 1000);
}

/** Release notes arrive as HTML (GitHub) or a list of notes; turn them into plain lines. */
function notesText(n) {
  if (!n) return '';
  if (Array.isArray(n)) n = n.map((x) => x.note || '').join('\n');
  return String(n)
    .replace(/<br\s*\/?>/gi, '\n').replace(/<\/(p|li|h\d)>/gi, '\n').replace(/<[^>]+>/g, '')
    .replace(/&amp;/g, '&').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/&#39;/g, "'")
    .split('\n').map((l) => l.trim()).filter((l) => l && !/^(Co-Authored-By|Claude-Session):/i.test(l)).join('\n');
}

// "Check for updates" button
ipcMain.handle('check-update', async () => {
  if (!app.isPackaged) return { state: 'dev' };
  if (UPDATE.owner === 'OWNER') return { state: 'off' };
  if (updateReady) return { state: 'ready', version: updateReady };
  setupAutoUpdate();
  try {
    const r = await updater().autoUpdater.checkForUpdates();
    const latest = r && r.updateInfo && r.updateInfo.version;
    if (!latest || latest === app.getVersion()) return { state: 'none' };
    return { state: 'downloading', version: latest };
  } catch (err) {
    return { state: 'error', error: err.message || String(err) };
  }
});

ipcMain.handle('install-update', () => {
  if (updateReady && !gameRunning) updater().autoUpdater.quitAndInstall(true, true);
});

const send = (channel, payload) => { if (win && !win.isDestroyed()) win.webContents.send(channel, payload); };
const log = (msg) => send('log', msg);
const progress = (label, value) => send('progress', { label, value });

// ---------- IPC ----------
ipcMain.handle('init', async () => {
  const settings = loadSettings();
  let restoreError = null;
  const refresh = readRefreshToken();
  if (refresh) {
    try {
      const xbox = await withRetry(() => new Auth('select_account').refresh(refresh));
      await finishLogin(xbox);
    } catch (err) {
      log(`Could not restore session: ${err.message || err}`);
      if (isNetworkError(err)) {
        // Keep the saved login: it's the network, not the account. Keep trying quietly.
        restoreError = 'Offline: couldn\'t reach Microsoft. Reconnecting automatically…';
        retryRestoreLater(refresh);
      } else {
        restoreError = 'Session expired, please sign in again.';
      }
    }
  }
  return {
    account: publicAccount(),
    settings,
    totalGb: TOTAL_GB,
    mods: installer.MODS,
    themes: THEMES,
    mcVersion: installer.MC_VERSION,
    version: app.getVersion(),
    whatsNew: (markAccountReady(), whatsNew(settings)),
    restoreError,
    updateReady,
  };
});

/** After an update: the notes for this version, shown once on the home page. */
function whatsNew(settings) {
  const v = app.getVersion();
  const fresh = settings.lastVersion && settings.lastVersion !== v;
  if (settings.lastVersion !== v) saveSettings({ ...loadSettings(), lastVersion: v });
  const n = settings.notes && settings.notes.version === v ? settings.notes.text : '';
  return { updated: !!fresh, notes: n };
}

/** Background reconnect after a network failure at start-up. */
function retryRestoreLater(refresh, attempt = 1) {
  if (attempt > 10 || account) return;
  setTimeout(async () => {
    if (account) return;
    try {
      const xbox = await new Auth('select_account').refresh(refresh);
      await finishLogin(xbox);
      log('Reconnected to Microsoft.');
      send('account', publicAccount());
    } catch (err) {
      if (isNetworkError(err)) retryRestoreLater(refresh, attempt + 1);
      else send('account-error', 'Session expired, please sign in again.');
    }
  }, Math.min(60000, 8000 * attempt));
}

ipcMain.handle('login', async () => {
  try {
    const xbox = await new Auth('select_account').launch('electron', {
      width: 500, height: 650, resizable: false, title: 'Sign in with Microsoft', backgroundColor: '#0b0d12',
    });
    return { ok: true, account: await finishLogin(xbox) };
  } catch (err) {
    const msg = String(err && err.message ? err.message : err);
    if (msg.includes('gui.closed')) return { ok: false, cancelled: true };
    log(`Sign-in failed: ${msg}`);
    return { ok: false, error: friendlyError(err) };
  }
});

ipcMain.handle('logout', async () => {
  account = null;
  send('skin-changed');
  fs.rmSync(ACCOUNT_FILE, { force: true });
  return true;
});

ipcMain.handle('save-settings', async (_e, s) => {
  const merged = { ...loadSettings(), ...s };
  saveSettings(merged);
  return merged;
});

// ---------- skin colours for cosmetics ----------
async function refreshSkinPalette() {
  if (!account) return null;
  try {
    const palette = await skinPalette(account.uuid);
    saveSettings({ ...loadSettings(), skinPalette: palette });
    send('palette', palette);
    return palette;
  } catch (err) {
    log(`Skin colours: ${err.message}`);
    return loadSettings().skinPalette;
  }
}
ipcMain.handle('refresh-palette', () => refreshSkinPalette());

// ---------- the 3D player on the home page ----------
const skinCache = new Map();
async function fetchDataUrl(url) {
  const res = await fetch(url, { headers: { 'User-Agent': SKIN_UA } });
  if (!res.ok) throw new Error(`${res.status}`);
  return 'data:image/png;base64,' + Buffer.from(await res.arrayBuffer()).toString('base64');
}
ipcMain.handle('skin', async () => {
  // the page asks straight away; wait for the saved login so we show your skin, not Steve
  await Promise.race([accountReady, new Promise((r) => setTimeout(r, 15000))]);
  const id = account && account.uuid;
  const name = account && account.name;
  const key = id || 'steve';
  if (skinCache.has(key)) return skinCache.get(key);
  let data = null;
  if (id) {
    try { data = await fetchDataUrl(await skinUrl(id)); } catch (_) {}
  }
  // Mojang busy or down: look it up by your name instead
  if (!data && name) {
    try { data = await fetchDataUrl(`https://mc-heads.net/skin/${encodeURIComponent(name)}`); } catch (_) {}
  }
  if (!data) {
    try { data = await fetchDataUrl(`https://mc-heads.net/skin/${id || 'MHF_Steve'}`); } catch (_) {}
  }
  // only remember real results, so a hiccup doesn't stick until restart
  if (data && id) skinCache.set(key, data);
  return data;
});

// theme is read synchronously by the preload so the splash starts in the right color
ipcMain.on('get-theme', (e) => { e.returnValue = themeOf(loadSettings().theme); });

// ---------- Modrinth ----------
const modsCall = (fn) => async (_e, ...args) => {
  try { return { ok: true, data: await fn(...args) }; } catch (err) { return { ok: false, error: err.message || String(err) }; }
};
ipcMain.handle('mods-search', modsCall((params) => modrinth.search(params)));
ipcMain.handle('mods-install', modsCall(async (projectId) => {
  if (gameRunning) throw new Error('Close the game before changing mods.');
  return modrinth.install(projectId, log);
}));
ipcMain.handle('mods-list', modsCall(() => modrinth.list()));
ipcMain.handle('mods-toggle', modsCall(async (file, on) => {
  if (gameRunning) throw new Error('Close the game before changing mods.');
  return modrinth.setEnabled(file, on);
}));
ipcMain.handle('mods-remove', modsCall(async (file) => {
  if (gameRunning) throw new Error('Close the game before changing mods.');
  return modrinth.remove(file);
}));
ipcMain.handle('mods-update', modsCall(() => modrinth.updateAll(log)));
ipcMain.handle('open-mods-folder', async () => {
  const dir = path.join(ROOT, 'mods');
  fs.mkdirSync(dir, { recursive: true });
  shell.openPath(dir);
});

/** Writes the launcher theme into the client mod's config so the game uses the same accent. */
function syncThemeToGame(settings) {
  const file = path.join(ROOT, 'config', 'core-client.json');
  let cfg = {};
  try { cfg = JSON.parse(fs.readFileSync(file, 'utf8')); } catch { /* first launch */ }
  if (settings.syncTheme !== false) cfg.accent = themeOf(settings.theme).game;
  if (settings.skinColors !== false && settings.skinPalette) cfg.cosmeticPalette = settings.skinPalette;
  else delete cfg.cosmeticPalette;
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(cfg, null, 2));
}

// ---------- image cape ----------
// The picture is cropped to the cape's 10:16 shape and saved where the mod looks for it.
const capeFile = () => path.join(ROOT, 'core-client', 'cape.png');
const gameCfgFile = () => path.join(ROOT, 'config', 'core-client.json');
function readGameCfg() {
  try { return JSON.parse(fs.readFileSync(gameCfgFile(), 'utf8')); } catch { return {}; }
}
function writeGameCfg(cfg) {
  fs.mkdirSync(path.dirname(gameCfgFile()), { recursive: true });
  fs.writeFileSync(gameCfgFile(), JSON.stringify(cfg, null, 2));
}
function capeState() {
  let image = null;
  try { image = 'data:image/png;base64,' + fs.readFileSync(capeFile()).toString('base64'); } catch { /* none yet */ }
  return { image, on: !!image && readGameCfg().cosBack === 'IMAGE_CAPE', gameRunning };
}
ipcMain.handle('cape-get', async () => capeState());
ipcMain.handle('cape-pick', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: 'Choose a picture for your cape',
    filters: [{ name: 'Images', extensions: ['png', 'jpg', 'jpeg'] }],
    properties: ['openFile'],
  });
  if (res.canceled || !res.filePaths.length) return { ...capeState(), canceled: true };
  const img = nativeImage.createFromPath(res.filePaths[0]);
  if (img.isEmpty()) throw new Error("That picture couldn't be read. Try a PNG or JPG.");
  const { width: w, height: h } = img.getSize();
  // "cover": the biggest 10:16 window in the middle of the picture
  let cw = w, ch = h;
  if (w / h > 10 / 16) cw = Math.round(h * 10 / 16); else ch = Math.round(w * 16 / 10);
  const crop = img.crop({ x: Math.floor((w - cw) / 2), y: Math.floor((h - ch) / 2), width: Math.max(1, cw), height: Math.max(1, ch) });
  const out = crop.resize({ width: 240, height: 384, quality: 'best' });
  fs.mkdirSync(path.dirname(capeFile()), { recursive: true });
  fs.writeFileSync(capeFile(), out.toPNG());
  const cfg = readGameCfg();
  cfg.cosBack = 'IMAGE_CAPE';
  writeGameCfg(cfg);
  send('cape-changed');
  return capeState();
});
ipcMain.handle('cape-remove', async () => {
  fs.rmSync(capeFile(), { force: true });
  const cfg = readGameCfg();
  if (cfg.cosBack === 'IMAGE_CAPE') { cfg.cosBack = 'CAPE'; writeGameCfg(cfg); }
  send('cape-changed');
  return capeState();
});

ipcMain.handle('open-folder', async () => {
  fs.mkdirSync(ROOT, { recursive: true });
  shell.openPath(ROOT);
});

ipcMain.handle('launch', async () => {
  if (gameRunning) return { ok: false, error: 'The game is already running.' };
  if (!account) return { ok: false, error: 'Sign in first.' };
  const settings = loadSettings();
  gameRunning = true;
  send('state', 'preparing');
  try {
    fs.mkdirSync(ROOT, { recursive: true });

    // Refresh the Minecraft token if it is close to expiring
    try {
      const xbox = await withRetry(() => new Auth('select_account').refresh(readRefreshToken()), 2);
      await finishLogin(xbox);
    } catch (err) {
      log(`Token refresh skipped: ${err.message || err}`);
    }

    // Java, Fabric, mods and options are prepared at the same time
    progress('Getting ready', null);
    const quiet = () => {}; // only Java reports progress, so the bar doesn't jump around
    const [javaPath, fabricId] = await Promise.all([
      installer.ensureJava(ROOT, log, progress),
      installer.ensureFabric(ROOT, log),
      installer.ensureMods(ROOT, loadSettings(), BUNDLED_MODS, log, quiet, UPDATE),
      settings.autoUpdateMods !== false
        ? modrinth.updateAll(log).then((up) => { if (up.length) log(`Updated: ${up.join(', ')}`); })
          .catch((err) => log(`Mod updates skipped: ${err.message}`))
        : null,
      installer.ensureOptions(ROOT),
      settings.skinColors !== false ? refreshSkinPalette() : null,
    ]);
    syncThemeToGame(loadSettings());

    const ram = Math.max(1, Math.min(TOTAL_GB - 1 || 1, settings.ramGb));
    const opts = {
      root: ROOT,
      javaPath,
      authorization: account.mclc,
      version: { number: installer.MC_VERSION, type: 'release', custom: fabricId },
      // Same min and max heap: no stutter from the heap growing mid-game
      memory: { max: `${ram}G`, min: `${ram}G` },
      customArgs: [
        '-XX:+UseG1GC', '-XX:+ParallelRefProcEnabled', '-XX:MaxGCPauseMillis=130',
        '-XX:+UnlockExperimentalVMOptions', '-XX:+DisableExplicitGC',
        '-XX:G1NewSizePercent=28', '-XX:G1MaxNewSizePercent=50', '-XX:G1HeapRegionSize=16M',
        '-XX:G1ReservePercent=20', '-XX:G1MixedGCCountTarget=3', '-XX:InitiatingHeapOccupancyPercent=10',
        '-XX:SurvivorRatio=32', '-XX:MaxTenuringThreshold=1',
        '-XX:+PerfDisableSharedMem', '-XX:+UseStringDeduplication',
      ],
      overrides: { detached: false },
    };
    if (settings.quickJoinEnabled && settings.quickJoin.trim()) {
      opts.quickPlay = { type: 'multiplayer', identifier: settings.quickJoin.trim() };
    }

    const launcher = new (mclc().Client)();
    launcher.on('debug', (m) => log(String(m)));
    launcher.on('data', (m) => log(String(m).trimEnd()));
    launcher.on('progress', (p) => {
      if (p && p.total) progress(`Downloading ${p.type}`, p.task / p.total);
    });
    launcher.on('close', (code) => {
      gameRunning = false;
      send('state', 'idle');
      log(`Game closed (exit code ${code}).`);
      if (settings.closeOnLaunch && win && !win.isDestroyed()) win.show();
    });

    progress('Starting Minecraft', 1);
    const proc = await launcher.launch(opts);
    if (!proc) throw new Error('Minecraft failed to start. Open the console for details.');
    send('state', 'running');
    if (settings.closeOnLaunch) win.hide();
    return { ok: true };
  } catch (err) {
    gameRunning = false;
    send('state', 'idle');
    log(`Error: ${err.stack || err}`);
    return { ok: false, error: err.message || String(err) };
  }
});

ipcMain.on('window', (_e, action) => {
  if (!win) return;
  if (action === 'minimize') win.minimize();
  if (action === 'close') win.close();
});

// ---------- app lifecycle ----------
if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', () => { if (win) { win.show(); win.focus(); } });
  app.whenReady().then(() => { createWindow(); setTimeout(setupAutoUpdate, 4000); });
  app.on('window-all-closed', () => app.quit());
}
