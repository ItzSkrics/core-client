// Modrinth mod support: search, install (with dependencies), enable/disable, remove, update.
// Mods installed here are tracked in mods/.core-user-mods.json, separately from the
// performance mods the launcher manages itself (installer.MODS), so the two never clash.
const fs = require('fs');
const fsp = require('fs/promises');
const path = require('path');
const crypto = require('crypto');
const { Readable } = require('stream');
const { pipeline } = require('stream/promises');

const API = 'https://api.modrinth.com/v2';
const UA = 'ItzSkrics/CoreLauncher (github.com/ItzSkrics/core-client)';

class Modrinth {
  /**
   * @param {object} o
   * @param {string} o.root          launcher root (.coreclient)
   * @param {string} o.mcVersion     e.g. 1.21.11
   * @param {Array}  o.managed       installer.MODS (slugs the launcher manages itself)
   * @param {Function} o.getSettings returns current launcher settings
   * @param {Function} o.setManaged  (slug, on) turns a managed mod on/off in settings
   */
  constructor(o) {
    Object.assign(this, o);
    this.modsDir = path.join(o.root, 'mods');
    this.ledgerFile = path.join(this.modsDir, '.core-user-mods.json');
    this.busy = new Set();
    this.searchCache = new Map(); // query -> { at, data } for 5 minutes
  }

  // ---------- http ----------
  async api(p, init = {}) {
    const res = await fetch(API + p, {
      ...init,
      headers: { 'User-Agent': UA, 'Content-Type': 'application/json', ...(init.headers || {}) },
    });
    if (res.status === 404) return null;
    if (!res.ok) throw new Error(`Modrinth ${res.status} ${res.statusText}`);
    return res.json();
  }

  async download(url, dest, expectedSha1) {
    await fsp.mkdir(path.dirname(dest), { recursive: true });
    const res = await fetch(url, { headers: { 'User-Agent': UA } });
    if (!res.ok) throw new Error(`Download failed (${res.status})`);
    const tmp = dest + '.part';
    await pipeline(Readable.fromWeb(res.body), fs.createWriteStream(tmp));
    if (expectedSha1 && (await sha1(tmp)) !== expectedSha1) {
      await fsp.rm(tmp, { force: true });
      throw new Error('Downloaded file failed its checksum.');
    }
    await fsp.rename(tmp, dest);
  }

  // ---------- ledger ----------
  async readLedger() {
    try { return JSON.parse(await fsp.readFile(this.ledgerFile, 'utf8')); } catch { return []; }
  }
  async writeLedger(list) {
    await fsp.mkdir(this.modsDir, { recursive: true });
    await fsp.writeFile(this.ledgerFile, JSON.stringify(list, null, 2));
  }
  managedSlugs() { return new Set(this.managed.map((m) => m.slug)); }

  // ---------- search ----------
  async search({ query = '', index = 'relevance', offset = 0, limit = 20, category = '' } = {}) {
    const facets = [['categories:fabric'], [`versions:${this.mcVersion}`], ['project_type:mod']];
    if (category) facets.push([`categories:${category}`]);
    const q = new URLSearchParams({ query, index, offset: String(offset), limit: String(limit), facets: JSON.stringify(facets) });
    const key = q.toString();
    const hit = this.searchCache.get(key);
    let r;
    if (hit && Date.now() - hit.at < 5 * 60 * 1000) r = hit.data;
    else {
      r = await this.api(`/search?${q}`);
      this.searchCache.set(key, { at: Date.now(), data: r });
      if (this.searchCache.size > 60) this.searchCache.delete(this.searchCache.keys().next().value);
    }
    const ledger = await this.readLedger();
    const installed = new Set(ledger.map((m) => m.projectId));
    const managed = this.managedSlugs();
    const settings = this.getSettings();
    return {
      total: r.total_hits,
      offset: r.offset,
      hits: r.hits.map((h) => {
        const m = this.managed.find((x) => x.slug === h.slug);
        const builtIn = managed.has(h.slug);
        const builtInOn = m && (m.required || (settings.mods[m.slug] ?? !m.defaultOff));
        return {
          id: h.project_id, slug: h.slug, title: h.title, author: h.author, description: h.description,
          icon: h.icon_url || '', downloads: h.downloads, follows: h.follows,
          categories: h.display_categories || h.categories || [],
          installed: installed.has(h.project_id) || (builtIn && builtInOn),
          builtIn,
        };
      }),
    };
  }

  // ---------- install ----------
  async bestVersion(projectId) {
    const q = new URLSearchParams({ loaders: JSON.stringify(['fabric']), game_versions: JSON.stringify([this.mcVersion]) });
    const versions = await this.api(`/project/${projectId}/version?${q}`);
    if (!versions || !versions.length) return null;
    return versions.find((v) => v.version_type === 'release') || versions[0];
  }

  /** Installs a project and its required dependencies. Returns the titles that were added. */
  async install(projectId, log = () => {}, seen = new Set()) {
    if (seen.has(projectId)) return [];
    seen.add(projectId);
    const project = await this.api(`/project/${projectId}`);
    if (!project) throw new Error('Mod not found on Modrinth.');

    // Mods the launcher already manages: switch them on instead of installing a second copy
    if (this.managedSlugs().has(project.slug)) {
      this.setManaged(project.slug, true);
      return [];
    }

    const ledger = await this.readLedger();
    if (ledger.some((m) => m.projectId === project.id)) return [];

    const v = await this.bestVersion(project.id);
    if (!v) throw new Error(`${project.title} has no Fabric ${this.mcVersion} version yet.`);
    const file = v.files.find((f) => f.primary) || v.files[0];
    if (this.busy.has(project.id)) return [];
    this.busy.add(project.id);
    try {
      log(`Installing ${project.title} ${v.version_number}…`);
      await this.download(file.url, path.join(this.modsDir, file.filename), file.hashes && file.hashes.sha1);
      const fresh = await this.readLedger();
      fresh.push({
        projectId: project.id, slug: project.slug, title: project.title, icon: project.icon_url || '',
        versionId: v.id, version: v.version_number, file: file.filename, enabled: true, dependency: seen.size > 1,
      });
      await this.writeLedger(fresh);
    } finally {
      this.busy.delete(project.id);
    }

    const added = [project.title];
    for (const dep of v.dependencies || []) {
      if (dep.dependency_type !== 'required' || !dep.project_id) continue;
      try {
        added.push(...(await this.install(dep.project_id, log, seen)));
      } catch (err) {
        log(`Dependency of ${project.title} could not be installed: ${err.message}`);
      }
    }
    return added;
  }

  // ---------- installed list ----------
  /** User mods from the ledger plus any jars the player dropped into the folder by hand. */
  async list() {
    const ledger = await this.readLedger();
    const managedFiles = await this.managedFiles();
    const known = new Set(ledger.flatMap((m) => [m.file, m.file + '.disabled']));
    const out = ledger.map((m) => ({ ...m, local: false, enabled: fs.existsSync(path.join(this.modsDir, m.file)) }));
    if (fs.existsSync(this.modsDir)) {
      for (const f of fs.readdirSync(this.modsDir)) {
        if (!/\.jar(\.disabled)?$/.test(f) || known.has(f) || managedFiles.has(f)) continue;
        const file = f.replace(/\.disabled$/, '');
        out.push({ projectId: null, title: file.replace(/\.jar$/, ''), file, local: true, enabled: !f.endsWith('.disabled'), icon: '' });
      }
    }
    // drop ledger entries whose file vanished
    return out.filter((m) => m.local || fs.existsSync(path.join(this.modsDir, m.file)) || fs.existsSync(path.join(this.modsDir, m.file + '.disabled')));
  }

  async managedFiles() {
    try {
      const l = JSON.parse(await fsp.readFile(path.join(this.modsDir, '.core-managed.json'), 'utf8'));
      return new Set(l.map((e) => (typeof e === 'string' ? e : e.file)));
    } catch { return new Set(); }
  }

  async setEnabled(file, on) {
    const a = path.join(this.modsDir, file);
    const b = a + '.disabled';
    if (on && fs.existsSync(b)) await fsp.rename(b, a);
    if (!on && fs.existsSync(a)) await fsp.rename(a, b);
    const ledger = await this.readLedger();
    const e = ledger.find((m) => m.file === file);
    if (e) { e.enabled = on; await this.writeLedger(ledger); }
  }

  async remove(file) {
    await fsp.rm(path.join(this.modsDir, file), { force: true });
    await fsp.rm(path.join(this.modsDir, file + '.disabled'), { force: true });
    await this.writeLedger((await this.readLedger()).filter((m) => m.file !== file));
  }

  // ---------- updates ----------
  /** Updates every Modrinth-installed mod to its newest Fabric build for this game version. */
  async updateAll(log = () => {}) {
    const ledger = await this.readLedger();
    if (!ledger.length) return [];
    const byHash = {};
    for (const m of ledger) {
      const p = [path.join(this.modsDir, m.file), path.join(this.modsDir, m.file + '.disabled')].find((x) => fs.existsSync(x));
      if (p) byHash[await sha1(p)] = m;
    }
    const hashes = Object.keys(byHash);
    if (!hashes.length) return [];
    const latest = await this.api('/version_files/update', {
      method: 'POST',
      body: JSON.stringify({ hashes, algorithm: 'sha1', loaders: ['fabric'], game_versions: [this.mcVersion] }),
    }) || {};
    const updated = [];
    for (const [hash, v] of Object.entries(latest)) {
      const m = byHash[hash];
      if (!m || !v || v.id === m.versionId) continue;
      const file = v.files.find((f) => f.primary) || v.files[0];
      if (!file || file.filename === m.file) continue;
      const enabled = fs.existsSync(path.join(this.modsDir, m.file));
      try {
        log(`Updating ${m.title} to ${v.version_number}…`);
        const target = path.join(this.modsDir, file.filename + (enabled ? '' : '.disabled'));
        await this.download(file.url, target, file.hashes && file.hashes.sha1);
        await fsp.rm(path.join(this.modsDir, m.file), { force: true });
        await fsp.rm(path.join(this.modsDir, m.file + '.disabled'), { force: true });
        Object.assign(m, { versionId: v.id, version: v.version_number, file: file.filename });
        updated.push(m.title);
      } catch (err) {
        log(`${m.title}: update failed (${err.message})`);
      }
    }
    await this.writeLedger(ledger);
    return updated;
  }
}

function sha1(file) {
  return new Promise((resolve, reject) => {
    const h = crypto.createHash('sha1');
    fs.createReadStream(file).on('data', (d) => h.update(d)).on('end', () => resolve(h.digest('hex'))).on('error', reject);
  });
}

module.exports = { Modrinth };
