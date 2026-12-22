// Reads the player's skin and picks four colours for cosmetics: primary, secondary, accent, dark.
const { nativeImage } = require('electron');

const UA = 'ItzSkrics/CoreLauncher (github.com/ItzSkrics/core-client)';

async function skinUrl(uuid) {
  const res = await fetch(`https://sessionserver.mojang.com/session/minecraft/profile/${uuid.replace(/-/g, '')}`, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error(`Mojang ${res.status}`);
  const profile = await res.json();
  const prop = (profile.properties || []).find((p) => p.name === 'textures');
  if (!prop) throw new Error('No skin on this account');
  const tex = JSON.parse(Buffer.from(prop.value, 'base64').toString('utf8'));
  if (!tex.textures || !tex.textures.SKIN) throw new Error('Default skin');
  return tex.textures.SKIN.url.replace(/^http:/, 'https:');
}

// [x0, y0, x1, y1, weight]: outfit counts most, hair a bit, the face not at all
const REGIONS = [
  [16, 16, 40, 32, 1.0], [40, 16, 56, 32, 1.0], [0, 16, 16, 32, 1.0],           // body, right arm, right leg
  [16, 48, 32, 64, 1.0], [32, 48, 48, 64, 1.0],                                   // left leg, left arm
  [16, 32, 40, 48, 1.2], [40, 32, 56, 48, 1.2], [0, 32, 16, 48, 1.2], [0, 48, 16, 64, 1.2], [48, 48, 64, 64, 1.2], // overlays
  [0, 0, 32, 8, 0.5], [0, 8, 8, 16, 0.5], [16, 8, 32, 16, 0.5],                   // head top/sides (hair), no face
  [32, 0, 64, 16, 0.7],                                                           // hat layer
];

function analyse(bitmap, w, h) {
  const buckets = new Map();
  for (const [x0, y0, x1, y1, wt] of REGIONS) {
    if (y1 > h) continue;
    for (let y = y0; y < y1; y++) {
      for (let x = x0; x < x1; x++) {
        const i = (y * w + x) * 4;
        const b = bitmap[i], g = bitmap[i + 1], r = bitmap[i + 2], a = bitmap[i + 3]; // BGRA
        if (a < 200) continue;
        const key = (r >> 4) << 8 | (g >> 4) << 4 | (b >> 4);
        const e = buckets.get(key) || { w: 0, r: 0, g: 0, b: 0 };
        e.w += wt; e.r += r * wt; e.g += g * wt; e.b += b * wt;
        buckets.set(key, e);
      }
    }
  }
  let colors = [...buckets.values()].map((e) => ({ w: e.w, r: e.r / e.w, g: e.g / e.w, b: e.b / e.w }));
  colors.sort((a, b) => b.w - a.w);
  // merge near-identical shades so one outfit colour isn't split into many
  const merged = [];
  for (const c of colors) {
    const m = merged.find((x) => dist(x, c) < 42);
    if (m) {
      const t = m.w + c.w;
      m.r = (m.r * m.w + c.r * c.w) / t; m.g = (m.g * m.w + c.g * c.w) / t; m.b = (m.b * m.w + c.b * c.w) / t; m.w = t;
    } else merged.push({ ...c });
  }
  merged.sort((a, b) => b.w - a.w);
  if (!merged.length) throw new Error('Empty skin');

  const primary = merged[0];
  const secondary = merged.find((c) => dist(c, primary) > 60) || shade(primary, 0.6);
  const top = merged.slice(0, 10);
  let accent = top
    .filter((c) => dist(c, primary) > 40)
    .map((c) => ({ c, score: sat(c) * val(c) * Math.pow(c.w, 0.3) }))
    .sort((a, b) => b.score - a.score)[0];
  accent = accent && sat(accent.c) > 0.25 ? accent.c : vivid(primary);
  let dark = top.slice().sort((a, b) => lum(a) - lum(b))[0];
  if (lum(dark) > 70) dark = shade(dark, 70 / lum(dark));

  return [primary, secondary, accent, dark].map(toInt);
}

function dist(a, b) { return Math.hypot(a.r - b.r, a.g - b.g, a.b - b.b); }
function lum(c) { return 0.2126 * c.r + 0.7152 * c.g + 0.0722 * c.b; }
function val(c) { return Math.max(c.r, c.g, c.b) / 255; }
function sat(c) { const mx = Math.max(c.r, c.g, c.b), mn = Math.min(c.r, c.g, c.b); return mx === 0 ? 0 : (mx - mn) / mx; }
function shade(c, f) { return { w: c.w, r: Math.min(255, c.r * f), g: Math.min(255, c.g * f), b: Math.min(255, c.b * f) }; }
function vivid(c) {
  // push a dull colour towards a brighter, more saturated version of itself
  const avg = (c.r + c.g + c.b) / 3;
  const s = (v) => Math.max(0, Math.min(255, avg + (v - avg) * 1.8 + 30));
  return { w: c.w, r: s(c.r), g: s(c.g), b: s(c.b) };
}
function toInt(c) { return (Math.round(c.r) << 16) | (Math.round(c.g) << 8) | Math.round(c.b); }

/** Returns [primary, secondary, accent, dark] as RGB ints for the given account. */
async function skinPalette(uuid) {
  const url = await skinUrl(uuid);
  const res = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error(`Skin download ${res.status}`);
  const img = nativeImage.createFromBuffer(Buffer.from(await res.arrayBuffer()));
  const { width, height } = img.getSize();
  if (width !== 64 || (height !== 64 && height !== 32)) throw new Error(`Unusual skin size ${width}x${height}`);
  return analyse(img.toBitmap(), width, height);
}

module.exports = { skinPalette, analyse, skinUrl, UA };
