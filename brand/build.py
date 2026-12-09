# Regenerates every Core logo asset.  Needs: pip install pillow fonttools playwright && playwright install chromium
import os, json
from PIL import Image
from playwright.sync_api import sync_playwright
from mark import OCT, CUT, CORE
from word import wordmark

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.environ.get('CORE_ROOT', os.path.dirname(HERE))
BRAND = os.path.join(ROOT, 'brand'); os.makedirs(BRAND, exist_ok=True)
TEX = os.path.join(ROOT, 'client-mod/src/main/resources/assets/core-client/textures/gui'); os.makedirs(TEX, exist_ok=True)
ACCENT = '#40E0FF'
QUADS = {'tr': (50, 0, 85, 15), 'br': (50, 50, 85, 85), 'bl': (0, 50, 15, 85), 'tl': (0, 0, 15, 15)}

WD, (wx0, wy0, wx1, wy1) = wordmark()
WVB = f'{wx0 - 20:.0f} {wy0 - 20:.0f} {wx1 - wx0 + 40:.0f} {wy1 - wy0 + 40:.0f}'
WASPECT = (wx1 - wx0 + 40) / (wy1 - wy0 + 40)

def defs(gap=5, light='#FFFFFF', dark='#AEB8C9'):
    out = [f'<mask id="cut" maskUnits="userSpaceOnUse" x="0" y="0" width="100" height="100"><rect width="100" height="100" fill="#fff"/>'
           f'<path d="{CUT}" fill="#000" stroke="#000" stroke-width="{gap}" stroke-linejoin="round"/></mask>']
    for k, (qx, qy, ox, oy) in QUADS.items():
        out.append(f'<clipPath id="q-{k}"><rect x="{qx}" y="{qy}" width="50" height="50"/></clipPath>')
        out.append(f'<linearGradient id="g-{k}" gradientUnits="userSpaceOnUse" x1="50" y1="50" x2="{ox}" y2="{oy}">'
                   f'<stop offset="0" stop-color="{light}"/><stop offset="1" stop-color="{dark}"/></linearGradient>')
    return '<defs>' + ''.join(out) + '</defs>'

def shard(k, cls=''):
    c = f' class="shard {cls}"' if cls is not None else ''
    return (f'<g{c} data-q="{k}"><g clip-path="url(#q-{k})"><path d="{OCT}" fill="url(#g-{k})" stroke="url(#g-{k})" '
            f'stroke-width="5" stroke-linejoin="round" mask="url(#cut)"/></g></g>')

def mark_body(core=ACCENT, only=None, show_core=True):
    s = ''.join(shard(k, 'shard-' + k) for k in QUADS if only in (None, k))
    if show_core:
        s += f'<path class="core" d="{CORE}" fill="{core}"/>'
    return s

def svg(viewbox, body, size=''):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{viewbox}" {size}>{body}</svg>'

MARK = svg('0 0 100 100', defs() + mark_body())
WORD = svg(WVB, f'<path d="{WD}" fill="#F0F4FA"/>')
ICON = svg('0 0 100 100', defs() + '<rect width="100" height="100" rx="24" fill="#0F131A"/>'
           '<g transform="translate(16 16) scale(0.68)">' + mark_body() + '</g>')
wh = 30; ww = wh * WASPECT
LOCKUP = svg(f'0 0 {72 + 16 + ww:.0f} 72', defs() + '<g transform="translate(0 0) scale(0.72)">' + mark_body() + '</g>'
             + f'<svg x="{88}" y="{(72 - wh) / 2:.1f}" width="{ww:.1f}" height="{wh}" viewBox="{WVB}"><path d="{WD}" fill="#F0F4FA"/></svg>')
for name, s in [('core-mark.svg', MARK), ('core-wordmark.svg', WORD), ('core-icon.svg', ICON), ('core-lockup.svg', LOCKUP)]:
    open(os.path.join(BRAND, name), 'w').write(s)

# Pieces the launcher inlines (defs + shard groups + wordmark path)
json.dump({'defs': defs(), 'shards': ''.join(shard(k, 'shard-' + k) for k in QUADS), 'core': CORE,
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
    shot(svg('0 0 100 100', defs(light='#FFFFFF', dark='#B4BDCC') + shard('tr', None)), 256, 256, os.path.join(TEX, 'shard.png'))
    shot(svg('0 0 100 100', f'<path d="{CORE}" fill="#FFFFFF"/>'), 256, 256, os.path.join(TEX, 'core.png'))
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
