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

S, H = (32, 24), (32, 40)
FIGURES.update({
    'BOW':        dict(sh=(37, 26), hip=(31, 40), head=(43, 20), arms=[[(37, 26), (34, 34), (29, 32)], [(37, 26), (41, 37)]]),
    'SALUTE':     dict(arms=[[S, (21, 20), (25, 10)], [S, (40, 38)]]),
    'THUMBS_UP':  dict(arms=[[S, (44, 27), (46, 19)], [S, (22, 38)]], marks=[[(46, 16), (46, 10)]], fist=[(46, 19)]),
    'LAUGH':      dict(head=(32, 12), arms=[[S, (24, 32), (30, 36)], [S, (40, 32), (34, 36)]], marks=[[(44, 6), (49, 3)], [(45, 11), (51, 10)], [(20, 6), (15, 3)]]),
    'CRY':        dict(head=(32, 14), arms=[[S, (23, 26), (28, 15)], [S, (41, 26), (36, 15)]], drops=[(23, 26), (41, 26)]),
    'ANGRY':      dict(arms=[[S, (22, 34), (19, 40)], [S, (42, 34), (45, 40)]], fist=[(19, 40), (45, 40)], marks=[[(24, 4), (26, 0)], [(40, 4), (38, 0)], [(32, 3), (32, -1)]]),
    'THINK':      dict(arms=[[S, (40, 33), (35, 21)], [S, (24, 32), (40, 34)]], dots=[(44, 9, 2), (49, 5, 2.6), (55, 2, 3.2)]),
    'CALL_ME':    dict(arms=[[S, (42, 22), (38, 10)], [S, (22, 38)]], marks=[[(44, 5), (47, 8)], [(46, 1), (51, 6)]]),
    'FLEX':       dict(arms=[[S, (19, 23), (19, 11)], [S, (45, 23), (45, 11)]], fist=[(19, 11), (45, 11)]),
    'ROBOT':      dict(arms=[[S, (18, 24), (18, 36)], [S, (46, 24), (46, 12)]], square_head=True),
    'WAVE_BOTH':  dict(arms=[[S, (22, 14), (17, 4)], [S, (42, 14), (47, 4)]], marks=[[(11, 5), (8, 9)], [(53, 5), (56, 9)]]),
    'JUMPING_JACKS': dict(head=(32, 12), arms=[[S, (19, 10)], [S, (45, 10)]], legs=[[H, (21, 57)], [H, (43, 57)]]),
    'RUNNING_MAN': dict(arms=[[S, (24, 31), (28, 37)], [S, (40, 30), (44, 23)]], legs=[[H, (41, 48), (39, 58)], [H, (26, 50), (19, 55)]]),
    'FLOSS':      dict(arms=[[S, (17, 35)], [S, (23, 40)]], legs=[[H, (36, 58)], [H, (43, 57)]]),
    'HEADBANG':   dict(head=(33, 16), arms=[[S, (22, 7)], [S, (43, 7)]], marks=[[(24, 13), (21, 17)], [(42, 13), (45, 17)]]),
    'SWAY':       dict(head=(30, 13), arms=[[S, (17, 32)], [S, (45, 33)]], marks=[[(10, 20), (8, 26)], [(54, 20), (56, 26)]]),
    'DISCO':      dict(arms=[[S, (44, 14), (51, 4)], [S, (23, 31), (28, 38)]], legs=[[H, (26, 58)], [H, (42, 56)]]),
    'ZOMBIE':     dict(head=(34, 14), arms=[[S, (51, 23)], [S, (51, 28)]]),
    'CHICKEN':    dict(head=(33, 12), arms=[[S, (21, 25), (28, 31)], [S, (43, 25), (36, 31)]], beak=True),
    'SWIM':       dict(arms=[[S, (15, 17)], [S, (45, 34)]], waves=True),
    'MEDITATE':   dict(arms=[[S, (22, 32), (17, 40)], [S, (42, 32), (47, 40)]], legs=[[H, (20, 47), (40, 49)], [H, (44, 47), (24, 49)]]),
    'SLEEP':      dict(head=(34, 15), arms=[[S, (25, 38)], [S, (39, 38)]], zz=[(44, 10, 6), (52, 3, 4)]),
    'CONDUCTOR':  dict(arms=[[S, (44, 20), (51, 12)], [S, (22, 30), (19, 22)]], marks=[[(51, 12), (58, 5)]]),
    'AIR_GUITAR': dict(arms=[[S, (22, 31), (17, 25)], [S, (41, 31), (35, 37)]], guitar=True),
    'DRUMS':      dict(arms=[[S, (24, 30), (20, 36)], [S, (40, 30), (44, 36)]], marks=[[(20, 36), (14, 41)], [(44, 36), (50, 41)]], drum=True),
    'HELICOPTER': dict(arms=[[S, (46, 10)], [S, (22, 38)]], spin=True),
    'BOXING':     dict(arms=[[S, (42, 29), (50, 23)], [S, (35, 31), (38, 22)]], fist=[(50, 23), (38, 22)]),
    'KARATE':     dict(arms=[[S, (44, 16), (52, 25)], [S, (24, 30), (28, 23)]], legs=[[H, (24, 50), (21, 58)], [H, (40, 48), (46, 57)]],
                       marks=[[(55, 29), (58, 32)], [(56, 24), (60, 24)]]),
    'T_POSE':     dict(arms=[[S, (11, 24)], [S, (53, 24)]]),
    'GRIDDY':     dict(head=(34, 13), arms=[[S, (20, 30), (24, 40)], [S, (44, 30), (40, 40)]], legs=[[H, (41, 44), (39, 52)], [H, (28, 58)]]),
    'WIGGLE':     dict(arms=[[S, (19, 19)], [S, (44, 36)]], legs=[[H, (26, 58)], [H, (40, 48), (45, 56)]]),
    'BLOW_KISS':  dict(arms=[[S, (40, 26), (50, 18)], [S, (22, 38)]], hearts=[(56, 9, 4.5)]),
    'HEART':      dict(head=(32, 16), arms=[[S, (21, 13), (32, 3)], [S, (43, 13), (32, 3)]]),
    'BECKON':     dict(arms=[[S, (44, 28), (49, 20)], [S, (22, 38)]], marks=[[(53, 16), (55, 20)], [(54, 24), (57, 25)]]),
    'NO':         dict(arms=[[S, (42, 26), (44, 14)], [S, (22, 38)]], marks=[[(21, 8), (19, 14)], [(43, 8), (45, 14)]]),
    'YES':        dict(arms=[[S, (25, 38)], [S, (39, 38)]], marks=[[(44, 7), (44, 13)], [(20, 7), (20, 13)]]),
    'STRETCH':    dict(head=(32, 15), arms=[[S, (26, 10), (30, 2)], [S, (38, 10), (34, 2)]]),
    'YAWN':       dict(head=(32, 13), arms=[[S, (40, 22), (35, 16)], [S, (20, 16), (16, 7)]], mouth=True),
    'HERO':       dict(arms=[[S, (21, 30), (28, 38)], [S, (43, 30), (36, 38)]], legs=[[H, (24, 58)], [H, (40, 58)]], cape=True),
    'PEACE':      dict(arms=[[S, (44, 22), (46, 13)], [S, (22, 38)]], marks=[[(45, 13), (42, 6)], [(47, 13), (50, 6)]]),
    'SHUSH':      dict(arms=[[S, (42, 31), (34, 18)], [S, (22, 38)]], marks=[[(44, 9), (50, 7)], [(45, 14), (51, 14)]]),
    'PRAY':       dict(arms=[[S, (26, 32), (32, 24)], [S, (38, 32), (32, 24)]], marks=[[(25, 1), (27, 4)], [(39, 1), (37, 4)], [(32, -1), (32, 2)]]),
})
FIGURES.update({
    'TWERK':        dict(sh=(22, 30), hip=(37, 39), head=(16, 26), arms=[[S, (27, 44)], [S, (31, 45)]],
                         legs=[[H, (41, 48), (39, 58)], [H, (33, 49), (30, 58)]], marks=[[(46, 32), (50, 30)], [(47, 37), (52, 37)]]),
    'ORANGE_SWING': dict(head=(31, 13), arms=[[S, (46, 11)], [S, (39, 26), (49, 16)]],
                         legs=[[H, (27, 58)], [H, (42, 46), (47, 55)]]),
    'BOUNCE':       dict(head=(32, 15), sh=(32, 24), hip=(32, 42), arms=[[S, (41, 23), (43, 12)], [S, (24, 32), (27, 26)]],
                         legs=[[H, (27, 50), (26, 58)], [H, (37, 50), (38, 58)]]),
})
ORDER = ['WAVE', 'CLAP', 'CHEER', 'DAB', 'FACEPALM', 'POINT', 'SHRUG', 'DANCE',
         'BOW', 'SALUTE', 'THUMBS_UP', 'LAUGH', 'CRY', 'ANGRY', 'THINK', 'CALL_ME', 'FLEX', 'ROBOT',
         'WAVE_BOTH', 'JUMPING_JACKS', 'RUNNING_MAN', 'FLOSS', 'HEADBANG', 'SWAY', 'DISCO', 'ZOMBIE',
         'CHICKEN', 'SWIM', 'MEDITATE', 'SLEEP', 'CONDUCTOR', 'AIR_GUITAR', 'DRUMS', 'HELICOPTER', 'BOXING',
         'KARATE', 'T_POSE', 'GRIDDY', 'WIGGLE', 'BLOW_KISS', 'HEART', 'BECKON', 'NO', 'YES', 'STRETCH',
         'YAWN', 'HERO', 'PEACE', 'SHUSH', 'PRAY', 'TWERK', 'ORANGE_SWING', 'BOUNCE']
W = 64
surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, W * len(ORDER), W); c = cairo.Context(surf)
c.set_source_rgba(1, 1, 1, 1); c.set_line_cap(cairo.LINE_CAP_ROUND); c.set_line_join(cairo.LINE_JOIN_ROUND)
for i, name in enumerate(ORDER):
    f = FIGURES[name]; ox = i * W
    def line(pts, wdt):
        c.set_line_width(wdt); c.move_to(ox + pts[0][0], pts[0][1])
        for x, y in pts[1:]: c.line_to(ox + x, y)
        c.stroke()
    def disc(x, y, r, a=1.0):
        c.set_source_rgba(1, 1, 1, a); c.arc(ox + x, y, r, 0, 2 * math.pi); c.fill(); c.set_source_rgba(1, 1, 1, 1)
    def heart(x, y, r):
        x += ox; c.move_to(x, y + r); c.curve_to(x - r * 2, y - r * 0.2, x - r * 0.8, y - r * 1.6, x, y - r * 0.5)
        c.curve_to(x + r * 0.8, y - r * 1.6, x + r * 2, y - r * 0.2, x, y + r); c.fill()
    sh, hip = f.get('sh', (32, 22)), f.get('hip', (32, 40))
    if f.get('cape'):
        c.set_source_rgba(1, 1, 1, 0.35); c.move_to(ox + 26, 23); c.line_to(ox + 38, 23); c.line_to(ox + 46, 50); c.line_to(ox + 18, 50); c.close_path(); c.fill(); c.set_source_rgba(1, 1, 1, 1)
    if f.get('guitar'):
        c.set_source_rgba(1, 1, 1, 0.55); c.save(); c.translate(ox + 31, 39); c.rotate(-0.6); c.scale(1, 0.7); c.arc(0, 0, 7, 0, 2 * math.pi); c.restore(); c.fill()
        c.set_source_rgba(1, 1, 1, 1); line([(31, 39), (15, 24)], 2.4)
    if f.get('drum'):
        c.set_source_rgba(1, 1, 1, 0.5); c.save(); c.translate(ox + 32, 48); c.scale(1, 0.35); c.arc(0, 0, 13, 0, 2 * math.pi); c.restore(); c.fill(); c.set_source_rgba(1, 1, 1, 1)
    line([sh, hip], 4.6)
    for leg in f.get('legs', LEGS): line([hip] + leg[1:] if leg[0] == H else leg, 4.6)
    for arm in f['arms']: line([sh] + arm[1:] if arm[0] == S else arm, 4.2)
    for m in f.get('marks', []): line(m, 2.4)
    for (x, y) in f.get('fist', []): disc(x, y, 2.8)
    for (x, y, r) in f.get('dots', []): disc(x, y, r, 0.8)
    for (x, y, r) in f.get('hearts', []): heart(x, y, r)
    for (x, y) in f.get('drops', []): disc(x, y, 1.8, 0.8)
    for (x, y, r) in f.get('zz', []): line([(x - r / 2, y - r / 2), (x + r / 2, y - r / 2), (x - r / 2, y + r / 2), (x + r / 2, y + r / 2)], 2.2)
    if f.get('waves'):
        line([(6, 54), (13, 50), (20, 54), (27, 50), (34, 54), (41, 50), (48, 54), (55, 50), (60, 53)], 2.4)
    if f.get('spin'):
        c.set_line_width(2.2); c.arc(ox + 32, 24, 22, math.radians(-150), math.radians(-60)); c.stroke()
        c.arc(ox + 32, 24, 22, math.radians(-30), math.radians(10)); c.stroke()
    hx, hy = f.get('head', (32, 13))
    if f.get('square_head'):
        c.rectangle(ox + hx - 7, hy - 7, 14, 14); c.fill()
    else:
        c.arc(ox + hx, hy, 7, 0, 2 * math.pi); c.fill()
    if f.get('beak'):
        c.move_to(ox + hx + 6, hy - 1); c.line_to(ox + hx + 12, hy + 1); c.line_to(ox + hx + 6, hy + 3); c.close_path(); c.fill()
    if f.get('mouth'):
        c.set_operator(cairo.OPERATOR_CLEAR); c.arc(ox + hx, hy + 2, 2.6, 0, 2 * math.pi); c.fill(); c.set_operator(cairo.OPERATOR_OVER)
surf.write_to_png(os.path.join(TEX, 'emote_icons.png'))
for n in ['wheel_segment', 'wheel_center', 'emote_icons']:
    open(os.path.join(TEX, n + '.png.mcmeta'), 'w').write('{"texture":{"blur":true}}\n')
print('emote textures written')
