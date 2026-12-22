# Builds the emote wheel textures for the client mod: one ring segment, a centre disc and a
# stick-figure icon per emote (posed with the same angles as dev.coreclient.emote.Emote).
# Needs: pip install cairocffi
import math, os
import cairocffi as cairo

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(os.path.dirname(HERE), 'client-mod/src/main/resources/assets/core-client/textures/gui')
os.makedirs(TEX, exist_ok=True)

# ---- ring segment (8 per wheel), pointing up, white so the game can tint it ----
S = 256
surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, S, S); c = cairo.Context(surf)
cx = cy = S / 2; R = S / 2 - 4; r = R * 0.39; gap = math.radians(2.2)
a0, a1 = math.radians(-90 - 22.5) + gap, math.radians(-90 + 22.5) - gap
c.new_path(); c.arc(cx, cy, R, a0, a1); c.arc_negative(cx, cy, r, a1 + math.radians(1.2), a0 - math.radians(1.2)); c.close_path()
c.set_source_rgba(1, 1, 1, 1); c.set_line_join(cairo.LINE_JOIN_ROUND); c.set_line_width(7); c.fill_preserve(); c.stroke()
surf.write_to_png(os.path.join(TEX, 'wheel_segment.png'))

# ---- centre disc ----
surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, 128, 128); c = cairo.Context(surf)
c.arc(64, 64, 62, 0, 2 * math.pi); c.set_source_rgba(1, 1, 1, 1); c.fill()
surf.write_to_png(os.path.join(TEX, 'wheel_center.png'))

# ---- stick-figure icons: hand-posed in 2D so each pose reads at a glance ----
# Each figure: head (center, radius), and polylines for arms/legs, in a 64x64 cell.
LEGS = [[(32, 40), (26, 58)], [(32, 40), (38, 58)]]
FIGURES = {
    'WAVE':     dict(head=(32, 13), arms=[[(32, 24), (22, 38)], [(32, 24), (43, 19), (46, 6)]],
                     marks=[[(50, 4), (54, 8)], [(51, 11), (55, 12)]]),
    'CLAP':     dict(head=(32, 13), arms=[[(32, 24), (22, 31), (30, 27)], [(32, 24), (42, 31), (34, 27)]],
                     marks=[[(32, 34), (32, 37)], [(26, 34), (24, 36)], [(38, 34), (40, 36)]]),
    'CHEER':    dict(head=(32, 14), arms=[[(32, 24), (21, 7)], [(32, 24), (43, 7)]],
                     legs=[[(32, 40), (24, 58)], [(32, 40), (40, 58)]]),
    'DAB':      dict(head=(27, 16), arms=[[(32, 24), (51, 9)], [(32, 24), (19, 20), (27, 11)]]),
    'FACEPALM': dict(head=(31, 14), arms=[[(32, 24), (22, 38)], [(32, 24), (41, 27), (34, 14)]]),
    'POINT':    dict(head=(32, 13), arms=[[(32, 24), (22, 38)], [(32, 24), (54, 22)]],
                     marks=[[(58, 22), (61, 22)]]),
    'SHRUG':    dict(head=(33, 13), arms=[[(32, 24), (20, 31), (15, 23)], [(32, 24), (44, 31), (49, 23)]]),
    'DANCE':    dict(head=(33, 13), arms=[[(32, 24), (47, 8)], [(32, 24), (18, 36)]],
                     legs=[[(32, 40), (41, 47), (44, 58)], [(32, 40), (27, 58)]], tilt=4),
}
ORDER = ['WAVE', 'CLAP', 'CHEER', 'DAB', 'FACEPALM', 'POINT', 'SHRUG', 'DANCE']
W = 64
surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, W * len(ORDER), W); c = cairo.Context(surf)
c.set_source_rgba(1, 1, 1, 1); c.set_line_cap(cairo.LINE_CAP_ROUND); c.set_line_join(cairo.LINE_JOIN_ROUND)
for i, name in enumerate(ORDER):
    f = FIGURES[name]; ox = i * W
    def line(pts, wdt):
        c.set_line_width(wdt); c.move_to(ox + pts[0][0], pts[0][1])
        for x, y in pts[1:]: c.line_to(ox + x, y)
        c.stroke()
    hip = (32 + f.get('tilt', 0) * 0, 40)
    line([(32, 22), hip], 4.6)                       # body
    for leg in f.get('legs', LEGS): line(leg, 4.6)
    for arm in f['arms']: line(arm, 4.2)
    for m in f.get('marks', []): line(m, 2.4)        # little motion lines
    hx, hy = f['head']; c.arc(ox + hx, hy, 7, 0, 2 * math.pi); c.fill()
surf.write_to_png(os.path.join(TEX, 'emote_icons.png'))
for n in ['wheel_segment', 'wheel_center', 'emote_icons']:
    open(os.path.join(TEX, n + '.png.mcmeta'), 'w').write('{"texture":{"blur":true}}\n')
print('emote textures written')
