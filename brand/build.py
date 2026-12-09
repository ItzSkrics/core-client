# Regenerates every Core logo asset.  Needs: pip install pillow fonttools playwright && playwright install chromium
import os, json
from PIL import Image
from playwright.sync_api import sync_playwright
from mark import RING, CORE, GAPS, GAP, PIECES, VIEWBOX, wedge, corner
from word import wordmark

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.environ.get('CORE_ROOT', os.path.dirname(HERE))
BRAND = os.path.join(ROOT, 'brand'); os.makedirs(BRAND, exist_ok=True)
TEX = os.path.join(ROOT, 'client-mod/src/main/resources/assets/core-client/textures/gui'); os.makedirs(TEX, exist_ok=True)
ACCENT = '#40E0FF'
QUADS = PIECES  # r, b, l: the triangle's three sides

WD, (wx0, wy0, wx1, wy1) = wordmark()
WVB = f'{wx0 - 20:.0f} {wy0 - 20:.0f} {wx1 - wx0 + 40:.0f} {wy1 - wy0 + 40:.0f}'
WASPECT = (wx1 - wx0 + 40) / (wy1 - wy0 + 40)

def defs(gap=GAP, light='#FFFFFF', dark='#B8C1D0'):
    out = [f'<mask id="gap" maskUnits="userSpaceOnUse" x="-20" y="-40" width="140" height="160">'
           f'<rect x="-20" y="-40" width="140" height="160" fill="#fff"/><path d="{GAPS}" stroke="#000" stroke-width="{gap}"/></mask>']
    for k, (a0, a1, mid) in QUADS.items():
        cx, cy = corner(mid)
        out.append(f'<clipPath id="w-{k}"><path d="{wedge(a0, a1, mid)}"/></clipPath>')
        out.append(f'<linearGradient id="g-{k}" gradientUnits="userSpaceOnUse" x1="50" y1="50" x2="{2 * cx - 50:.1f}" y2="{2 * cy - 50:.1f}">'
                   f'<stop offset="0" stop-color="{light}"/><stop offset="1" stop-color="{dark}"/></linearGradient>')
    return '<defs>' + ''.join(out) + '</defs>'

def shard(k, cls=''):
    c = f' class="shard {cls}"' if cls is not None else ''
    return (f'<g{c} data-q="{k}"><g clip-path="url(#w-{k})"><path d="{RING}" fill-rule="evenodd" fill="url(#g-{k})" '
            f'stroke="url(#g-{k})" stroke-width="3" stroke-linejoin="round" mask="url(#gap)"/></g></g>')

def mark_body(core=ACCENT, only=None, show_core=True):
    s = ''.join(shard(k, 'shard-' + k) for k in QUADS if only in (None, k))
    if show_core:
        s += f'<path class="core" d="{CORE}" fill="{core}" stroke="{core}" stroke-width="4" stroke-linejoin="round"/>'
    return s

def svg(viewbox, body, size=''):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{viewbox}" {size}>{body}</svg>'

MARK = svg(VIEWBOX, defs() + mark_body())
WORD = svg(WVB, f'<path d="{WD}" fill="#F0F4FA"/>')
ICON = svg('0 0 100 100', defs() + '<rect width="100" height="100" rx="24" fill="#0F131A"/>'
           '<g transform="translate(17 25) scale(0.66)">' + mark_body() + '</g>')
wh = 30; ww = wh * WASPECT
LOCKUP = svg(f'0 0 {72 + 16 + ww:.0f} 72', defs() + '<g transform="translate(0 8.3) scale(0.72)">' + mark_body() + '</g>'
             + f'<svg x="{88}" y="{(72 - wh) / 2:.1f}" width="{ww:.1f}" height="{wh}" viewBox="{WVB}"><path d="{WD}" fill="#F0F4FA"/></svg>')
for name, s in [('core-mark.svg', MARK), ('core-wordmark.svg', WORD), ('core-icon.svg', ICON), ('core-lockup.svg', LOCKUP)]:
    open(os.path.join(BRAND, name), 'w').write(s)

# Pieces the launcher inlines (defs + shard groups + wordmark path)
json.dump({'viewbox': VIEWBOX, 'defs': defs(), 'shards': ''.join(shard(k, 'shard-' + k) for k in QUADS), 'core': CORE,
           'word_d': WD, 'word_vb': WVB, 'word_aspect': WASPECT},
          open(os.path.join(HERE, 'launcher-parts.json'), 'w'))

with sync_playwright() as p:
    b = p.chromium.launch(); pg = b.new_page()
    def shot(s, w, h, path):
        pg.set_viewport_size({'width': w, 'height': h})
        pg.set_content(f'<html><body style="margin:0;background:transparent">{s.replace("<svg ", f"<svg width=\"{w}\" height=\"{h}\" ", 1)}</body></html>')
        pg.screenshot(path=path, omit_background=True)
    shot(ICON, 512, 512, os.path.join(BRAND, 'icon-512.png'))
    shot(LOCKUP, int(1200), int(1200 * 72 / (88 + ww)), os.path.join(BRAND, 'lockup.png'))
    # in-game textures (white so the game can tint/fade them)
    shot(svg('0 0 100 100', defs(light='#FFFFFF', dark='#BCC5D3') + shard('b', None)), 256, 256, os.path.join(TEX, 'shard.png'))
    shot(svg('0 0 100 100', f'<path d="{CORE}" fill="#FFFFFF" stroke="#FFFFFF" stroke-width="4" stroke-linejoin="round"/>'), 256, 256, os.path.join(TEX, 'core.png'))
    shot(svg('0 0 100 100', '<defs><radialGradient id="r"><stop offset="0" stop-color="#fff" stop-opacity="1"/>'
             '<stop offset="0.4" stop-color="#fff" stop-opacity="0.35"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient></defs>'
             '<circle cx="50" cy="50" r="50" fill="url(#r)"/>'), 128, 128, os.path.join(TEX, 'glow.png'))
    WH = 96
    shot(svg(WVB, f'<path d="{WD}" fill="#FFFFFF"/>'), round(WH * WASPECT), WH, os.path.join(TEX, 'wordmark.png'))
    b.close()

for n in ['shard', 'core', 'glow', 'wordmark']:
    open(os.path.join(TEX, n + '.png.mcmeta'), 'w').write('{"texture":{"blur":true}}\n')
for old in ['mark_draw', 'wordmark_draw', 'dot']:
    for ext in ['.png', '.png.mcmeta']:
        f = os.path.join(TEX, old + ext)
        if os.path.exists(f): os.remove(f)

ic = Image.open(os.path.join(BRAND, 'icon-512.png'))
ic.save(os.path.join(ROOT, 'client-mod/src/main/resources/assets/core-client/icon.png'))
ic.save(os.path.join(ROOT, 'launcher/build/icon.png'))
ic.save(os.path.join(ROOT, 'launcher/build/icon.ico'), sizes=[(256, 256), (128, 128), (64, 64), (48, 48), (32, 32), (16, 16)])
print('wordmark texture', round(96 * WASPECT), 'x 96; aspect', WASPECT)
