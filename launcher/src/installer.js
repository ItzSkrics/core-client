// Downloads and prepares everything the game needs: Java 21, Fabric and the mods.
const fs = require('fs');
const fsp = require('fs/promises');
const path = require('path');
const os = require('os');
const { Readable } = require('stream');
const { pipeline } = require('stream/promises');
const { execFile } = require('child_process');
const AdmZip = require('adm-zip');

const MC_VERSION = '1.21.11';
const JAVA_MAJOR = 21;
const UA = 'ItzSkrics/CoreLauncher/1.0.0';

/** Modrinth projects the launcher keeps installed and updated. */
const MODS = [
  { slug: 'fabric-api', name: 'Fabric API', required: true },
  { slug: 'sodium', name: 'Sodium', note: 'Much higher FPS' },
  { slug: 'lithium', name: 'Lithium', note: 'Faster game logic' },
  { slug: 'ferrite-core', name: 'FerriteCore', note: 'Lower memory use' },
  { slug: 'entityculling', name: 'Entity Culling', note: 'Skips hidden entities' },
  { slug: 'immediatelyfast', name: 'ImmediatelyFast', note: 'Faster HUD and text rendering' },
  { slug: 'iris', name: 'Iris Shaders', note: 'Shader support (off by default)', defaultOff: true },
];

async function getJson(url) {
  const res = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error(`${res.status} ${res.statusText} for ${url}`);
  return res.json();
}

async function download(url, dest, onProgress) {
  await fsp.mkdir(path.dirname(dest), { recursive: true });
  const res = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error(`Download failed (${res.status}) ${url}`);
  const total = Number(res.headers.get('content-length')) || 0;
  let done = 0;
  const body = Readable.fromWeb(res.body);
  body.on('data', (chunk) => {
    done += chunk.length;
    if (onProgress && total) onProgress(done / total);
  });
  const tmp = dest + '.part';
  await pipeline(body, fs.createWriteStream(tmp));
  await fsp.rename(tmp, dest);
}

function findFile(dir, names, depth = 0) {
  if (depth > 5 || !fs.existsSync(dir)) return null;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isFile() && names.includes(entry.name) && path.basename(dir) === 'bin') return full;
    if (entry.isDirectory()) {
      const hit = findFile(full, names, depth + 1);
      if (hit) return hit;
    }
  }
  return null;
}

/** Returns a path to a Java 21 runtime, downloading Eclipse Temurin into the launcher folder if needed. */
async function ensureJava(root, log, progress) {
  const runtimeDir = path.join(root, 'runtime', `java-${JAVA_MAJOR}`);
  const exeNames = process.platform === 'win32' ? ['javaw.exe', 'java.exe'] : ['java'];
  const existing = findFile(runtimeDir, exeNames);
  if (existing) return existing;

  const osName = { win32: 'windows', darwin: 'mac', linux: 'linux' }[process.platform];
  const arch = { x64: 'x64', arm64: 'aarch64' }[process.arch] || 'x64';
  if (!osName) throw new Error(`Unsupported platform ${process.platform}`);

  log(`Downloading Java ${JAVA_MAJOR} (Temurin ${osName}-${arch})…`);
  const url = `https://api.adoptium.net/v3/binary/latest/${JAVA_MAJOR}/ga/${osName}/${arch}/jre/hotspot/normal/eclipse`;
  const archive = path.join(root, 'runtime', process.platform === 'win32' ? 'java.zip' : 'java.tar.gz');
  await download(url, archive, (p) => progress('Downloading Java', p));

  progress('Unpacking Java', 1);
  await fsp.rm(runtimeDir, { recursive: true, force: true });
  await fsp.mkdir(runtimeDir, { recursive: true });
  if (archive.endsWith('.zip')) {
    new AdmZip(archive).extractAllTo(runtimeDir, true);
  } else {
    await new Promise((resolve, reject) =>
      execFile('tar', ['-xzf', archive, '-C', runtimeDir], (err) => (err ? reject(err) : resolve())));
  }
  await fsp.rm(archive, { force: true });

  const exe = findFile(runtimeDir, exeNames);
  if (!exe) throw new Error('Java was downloaded but no java executable was found.');
  if (process.platform !== 'win32') await fsp.chmod(exe, 0o755);
  log(`Java ready: ${exe}`);
  return exe;
}

/** Installs the newest stable Fabric loader profile for the game version. Returns its version id. */
async function ensureFabric(root, log) {
  const versionsDir = path.join(root, 'versions');
  try {
    const loaders = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${MC_VERSION}`);
    const pick = loaders.find((l) => l.loader.stable) || loaders[0];
    const loader = pick.loader.version;
    const id = `fabric-loader-${loader}-${MC_VERSION}`;
    const file = path.join(versionsDir, id, `${id}.json`);
    if (!fs.existsSync(file)) {
      log(`Installing Fabric loader ${loader}…`);
      const profile = await getJson(
        `https://meta.fabricmc.net/v2/versions/loader/${MC_VERSION}/${loader}/profile/json`);
      await fsp.mkdir(path.dirname(file), { recursive: true });
      await fsp.writeFile(file, JSON.stringify(profile, null, 2));
    }
    return id;
  } catch (err) {
    // Offline: fall back to whatever Fabric profile is already installed
    if (fs.existsSync(versionsDir)) {
      const local = fs.readdirSync(versionsDir)
        .filter((d) => d.startsWith('fabric-loader-') && d.endsWith(`-${MC_VERSION}`))
        .sort().pop();
      if (local) {
        log(`Could not reach Fabric (${err.message}). Using installed ${local}.`);
        return local;
      }
    }
    throw new Error(`Could not install Fabric: ${err.message}`);
  }
}

/**
 * Newest Core Client mod jar from the GitHub release feed, cached in the launcher folder.
 * This lets mod updates reach players on their next launch, even before the launcher
 * itself restarts to update. Returns the cached jar path, or null to use the bundled one.
 */
async function latestClientMod(root, remote, log) {
  if (!remote || !remote.owner || remote.owner === 'OWNER') return null;
  const cacheDir = path.join(root, 'cache', 'core-client');
  try {
    const rel = await getJson(`https://api.github.com/repos/${remote.owner}/${remote.repo}/releases/latest`);
    const asset = (rel.assets || []).find((a) => /^core-client-[\d.]+\.jar$/.test(a.name));
    if (!asset) return null;
    const dest = path.join(cacheDir, asset.name);
    if (!fs.existsSync(dest)) {
      log(`Updating Core Client mod to ${rel.tag_name}…`);
      await fsp.rm(cacheDir, { recursive: true, force: true });
      await download(asset.browser_download_url, dest);
    }
    return dest;
  } catch (err) {
    // offline or rate-limited: use the last downloaded copy if we have one
    if (fs.existsSync(cacheDir)) {
      const cached = fs.readdirSync(cacheDir).find((n) => n.endsWith('.jar'));
      if (cached) return path.join(cacheDir, cached);
    }
    log(`Mod update check skipped: ${err.message}`);
    return null;
  }
}

/** Keeps the managed mods up to date. Mods the player added themselves are left alone. */
async function ensureMods(root, settings, bundledModsDir, log, progress, remote) {
  const modsDir = path.join(root, 'mods');
  await fsp.mkdir(modsDir, { recursive: true });
  const ledgerFile = path.join(modsDir, '.core-managed.json');
  let previous = [];
  try { previous = JSON.parse(await fsp.readFile(ledgerFile, 'utf8')); } catch { /* first run */ }

  const keep = []; // [{ slug, file }]
  const keepFile = (slug, file) => keep.push({ slug, file });
  const prevFiles = previous.map((e) => (typeof e === 'string' ? e : e.file));

  // 1. The Core Client mod: newest from the release feed, else the copy shipped with the launcher
  const remoteJar = await latestClientMod(root, remote, log);
  if (remoteJar) {
    const f = path.basename(remoteJar);
    await fsp.copyFile(remoteJar, path.join(modsDir, f));
    keepFile('bundled', f);
  } else if (fs.existsSync(bundledModsDir)) {
    for (const f of fs.readdirSync(bundledModsDir).filter((n) => n.endsWith('.jar'))) {
      await fsp.copyFile(path.join(bundledModsDir, f), path.join(modsDir, f));
      keepFile('bundled', f);
    }
  }
  if (!keep.some((e) => e.file.startsWith('core-client'))) {
    log('Warning: core-client.jar is not bundled. Build the client mod first (see README).');
  }

  // 2. Performance mods from Modrinth
  const wanted = MODS.filter((m) => m.required || (settings.mods[m.slug] ?? !m.defaultOff));
  let i = 0;
  for (const mod of wanted) {
    i++;
    progress(`Checking ${mod.name}`, i / wanted.length);
    try {
      const q = `loaders=${encodeURIComponent('["fabric"]')}&game_versions=${encodeURIComponent(`["${MC_VERSION}"]`)}`;
      const versions = await getJson(`https://api.modrinth.com/v2/project/${mod.slug}/version?${q}`);
      const v = versions.find((x) => x.version_type === 'release') || versions[0];
      if (!v) {
        log(`${mod.name}: no ${MC_VERSION} build yet, skipping.`);
        continue;
      }
      const file = v.files.find((f) => f.primary) || v.files[0];
      const dest = path.join(modsDir, file.filename);
      if (!fs.existsSync(dest)) {
        log(`Downloading ${mod.name} ${v.version_number}…`);
        await download(file.url, dest);
      }
      keepFile(mod.slug, file.filename);
    } catch (err) {
      // Offline: keep the previously installed file for this mod if there is one
      const prev = previous.find((e) => e && e.slug === mod.slug);
      const old = prev && fs.existsSync(path.join(modsDir, prev.file)) ? prev.file : null;
      if (old) keepFile(mod.slug, old);
      log(`${mod.name}: ${err.message}${old ? ' (using installed copy)' : ''}`);
      if (mod.required && !old) throw new Error(`${mod.name} is required and could not be downloaded.`);
    }
  }

  // 3. Remove managed files that are outdated or were switched off
  const keepNames = keep.map((e) => e.file);
  for (const f of prevFiles) {
    if (!keepNames.includes(f)) {
      await fsp.rm(path.join(modsDir, f), { force: true });
      log(`Removed ${f}`);
    }
  }
  await fsp.writeFile(ledgerFile, JSON.stringify(keep, null, 2));
}

/** Sensible first-run game options for a clean look. */
async function ensureOptions(root) {
  const file = path.join(root, 'options.txt');
  if (fs.existsSync(file)) return;
  const lines = [
    'guiScale:2',
    'renderDistance:12',
    'simulationDistance:8',
    'maxFps:260',
    'enableVsync:false',
    'menuBackgroundBlurriness:3',
    'showAutosaveIndicator:false',
    'onboardAccessibility:false',
    'tutorialStep:none',
    'skipMultiplayerWarning:true',
  ];
  await fsp.mkdir(root, { recursive: true });
  await fsp.writeFile(file, lines.join(os.EOL) + os.EOL);
}

module.exports = { MC_VERSION, MODS, ensureJava, ensureFabric, ensureMods, ensureOptions };
