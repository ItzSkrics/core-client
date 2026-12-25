# Icons for the wardrobe cards (white; the game tints them). One 64x64 cell per entry:
# NONE first, then every cosmetic in the same order as dev.coreclient.cosmetic.Cosmetic.
import math, os
import cairocffi as cairo
HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(os.path.dirname(HERE), 'client-mod/src/main/resources/assets/core-client/textures/gui')
ORDER = ['NONE', 'HALO', 'CROWN', 'HORNS', 'EARS', 'HEADBAND', 'TOP_HAT', 'WIZARD_HAT', 'BEANIE', 'ANTLERS',
         'BUNNY_EARS', 'HEADPHONES', 'VISOR', 'PROPELLER',
         'WINGS', 'CAPE', 'BACKPACK', 'DRAGON_WINGS', 'BUTTERFLY', 'SWORD', 'JETPACK', 'DEVIL_TAIL', 'FOX_TAIL',
         'ORBIT', 'CRYSTALS', 'GYRO', 'ORBS', 'PET',
         'SPARKLE', 'EMBERS', 'FLAMES', 'HEARTS', 'NOTES', 'SNOW', 'SOUL_FIRE', 'RUNES', 'IMAGE_CAPE']
W = 64
s = cairo.ImageSurface(cairo.FORMAT_ARGB32, W * len(ORDER), W); c = cairo.Context(s)
c.set_line_cap(cairo.LINE_CAP_ROUND); c.set_line_join(cairo.LINE_JOIN_ROUND)
def white(a=1.0): c.set_source_rgba(1, 1, 1, a)
def head(cy=42, r=9):
    white(0.35); c.rectangle(32 - r, cy - r, 2 * r, 2 * r); c.fill(); white()
def poly(pts, fill=True):
    c.move_to(*pts[0])
    for p in pts[1:]: c.line_to(*p)
    c.close_path(); c.fill() if fill else c.stroke()
def hole(fn):
    c.set_operator(cairo.OPERATOR_CLEAR); fn(); c.set_operator(cairo.OPERATOR_OVER)
def star4(x, y, r):
    c.move_to(x, y - r); c.curve_to(x, y, x, y, x + r, y); c.curve_to(x, y, x, y, x, y + r)
    c.curve_to(x, y, x, y, x - r, y); c.curve_to(x, y, x, y, x, y - r); c.fill()
def tri(x, y, r):
    poly([(x, y - r), (x + r * 0.87, y + r * 0.5), (x - r * 0.87, y + r * 0.5)])

def NONE(): c.set_line_width(4); c.arc(32, 32, 15, 0, 2 * math.pi); c.stroke(); c.move_to(21, 43); c.line_to(43, 21); c.stroke()
def HALO(): head(); c.set_line_width(4); c.save(); c.translate(32, 20); c.scale(1, 0.38); c.arc(0, 0, 15, 0, 2 * math.pi); c.restore(); c.stroke()
def CROWN(): head(); poly([(20, 32), (20, 18), (26, 25), (32, 14), (38, 25), (44, 18), (44, 32)])
def HORNS():
    head(); c.set_line_width(4.5)
    for sx in (-1, 1): c.move_to(32 + sx * 6, 33); c.curve_to(32 + sx * 13, 28, 32 + sx * 15, 20, 32 + sx * 11, 12); c.stroke()
def EARS():
    head()
    for sx in (-1, 1): poly([(32 + sx * 3, 33), (32 + sx * 13, 33), (32 + sx * 11, 16)])
def HEADBAND():
    head(); c.rectangle(22, 36, 20, 5); c.fill(); c.set_line_width(3); c.move_to(42, 38); c.line_to(51, 46); c.move_to(42, 38); c.line_to(49, 50); c.stroke()
def TOP_HAT(): head(46, 8); c.rectangle(17, 34, 30, 4); c.fill(); c.rectangle(22, 12, 20, 22); c.fill(); hole(lambda: (c.rectangle(22, 27, 20, 3), c.fill()))
def WIZARD_HAT(): head(48, 8); c.rectangle(14, 37, 36, 4); c.fill(); poly([(20, 37), (44, 37), (36, 18), (44, 8), (30, 14)]); hole(lambda: star4(31, 29, 4))
def BEANIE():
    head(46, 8); c.arc(32, 36, 13, math.pi, 2 * math.pi); c.fill(); c.rectangle(18, 34, 28, 6); c.fill(); c.arc(32, 20, 4.5, 0, 2 * math.pi); c.fill()
def ANTLERS():
    head(); c.set_line_width(3.5)
    for sx in (-1, 1):
        c.move_to(32 + sx * 5, 34); c.line_to(32 + sx * 12, 22); c.line_to(32 + sx * 16, 10); c.stroke()
        c.move_to(32 + sx * 10, 25); c.line_to(32 + sx * 6, 16); c.stroke(); c.move_to(32 + sx * 14, 15); c.line_to(32 + sx * 10, 8); c.stroke()
def BUNNY_EARS():
    head(46, 8)
    for sx in (-1, 1):
        c.save(); c.translate(32 + sx * 6, 22); c.rotate(sx * 0.2); c.scale(0.45, 1); c.arc(0, 0, 11, 0, 2 * math.pi); c.restore(); c.fill()
def HEADPHONES():
    head(); c.set_line_width(4); c.arc(32, 38, 14, math.pi, 2 * math.pi); c.stroke()
    for sx in (-1, 1): c.rectangle(32 + sx * 14 - 4, 34, 8, 13); c.fill()
def VISOR():
    head(40, 11); hole(lambda: (c.rectangle(19, 34, 26, 7), c.fill())); c.rectangle(20, 35, 24, 5); c.fill()
def PROPELLER():
    head(48, 8); c.arc(32, 40, 10, math.pi, 2 * math.pi); c.fill(); c.rectangle(31, 20, 2, 10); c.fill()
    for sx in (-1, 1): c.save(); c.translate(32 + sx * 9, 19); c.scale(1, 0.35); c.arc(0, 0, 9, 0, 2 * math.pi); c.restore(); c.fill()
def WINGS():
    for sx in (-1, 1):
        for k in range(3):
            white(1 - k * 0.22); poly([(32, 22), (32 + sx * (12 + k * 6), 14 + k * 2), (32 + sx * (10 + k * 5), 36 + k * 4)])
    white()
def CAPE(): poly([(22, 12), (42, 12), (46, 52), (18, 52)]); hole(lambda: tri(32, 32, 7))
def BACKPACK():
    c.rectangle(20, 18, 24, 32); c.fill(); hole(lambda: (c.rectangle(24, 34, 16, 11), c.fill()))
    c.set_line_width(3.5); c.move_to(26, 18); c.curve_to(26, 10, 38, 10, 38, 18); c.stroke()
def DRAGON_WINGS():
    for sx in (-1, 1):
        poly([(32, 24), (32 + sx * 26, 12), (32 + sx * 22, 24), (32 + sx * 25, 34), (32 + sx * 16, 36), (32 + sx * 14, 46), (32 + sx * 5, 38)])
def BUTTERFLY():
    for sx in (-1, 1):
        c.save(); c.translate(32 + sx * 11, 24); c.rotate(sx * -0.4); c.scale(1, 0.8); c.arc(0, 0, 11, 0, 2 * math.pi); c.restore(); c.fill()
        c.save(); c.translate(32 + sx * 8, 42); c.scale(0.8, 1); c.arc(0, 0, 7, 0, 2 * math.pi); c.restore(); c.fill()
    c.rectangle(30.5, 18, 3, 30); c.fill()
def SWORD():
    c.save(); c.translate(32, 32); c.rotate(0.78)
    poly([(-3, -24), (0, -28), (3, -24), (3, 8), (-3, 8)]); c.rectangle(-10, 8, 20, 4); c.fill(); c.rectangle(-2, 12, 4, 10); c.fill()
    c.restore()
def JETPACK():
    for sx in (-1, 1):
        c.rectangle(32 + sx * 9 - 6, 12, 12, 30); c.fill(); white(0.7); poly([(32 + sx * 9 - 4, 44), (32 + sx * 9 + 4, 44), (32 + sx * 9, 56)]); white()
def DEVIL_TAIL():
    c.set_line_width(4); c.move_to(14, 12); c.curve_to(42, 12, 16, 40, 42, 44); c.stroke(); poly([(38, 38), (52, 46), (40, 52)])
def FOX_TAIL():
    c.save(); c.translate(30, 32); c.rotate(-0.6); c.scale(0.5, 1); c.arc(0, 0, 22, 0, 2 * math.pi); c.restore(); c.fill()
    hole(lambda: (c.save(), c.translate(42, 14), c.scale(0.7, 0.7), c.arc(0, 0, 6, 0, 2 * math.pi), c.restore(), c.fill()))
def ORBIT():
    c.set_line_width(2); c.save(); c.translate(32, 34); c.scale(1, 0.4); c.arc(0, 0, 22, 0, 2 * math.pi); c.restore(); white(0.45); c.stroke(); white()
    for (x, y, r) in ((14, 33, 6), (46, 28, 5), (34, 44, 7)): tri(x, y, r)
def CRYSTALS():
    for (x, y, h) in ((20, 30, 10), (38, 20, 8), (44, 42, 9), (28, 46, 6)):
        poly([(x, y - h), (x + h * 0.45, y), (x, y + h), (x - h * 0.45, y)])
def GYRO():
    c.set_line_width(3)
    for rot in (0.5, -0.5):
        c.save(); c.translate(32, 32); c.rotate(rot); c.scale(1, 0.35); c.arc(0, 0, 22, 0, 2 * math.pi); c.restore(); c.stroke()
    c.arc(32, 32, 4, 0, 2 * math.pi); c.fill()
def ORBS():
    for (x, y, r) in ((18, 22, 5), (44, 18, 4), (48, 40, 6), (24, 46, 4), (33, 32, 3)):
        white(0.3); c.arc(x, y, r * 1.8, 0, 2 * math.pi); c.fill(); white(); c.arc(x, y, r, 0, 2 * math.pi); c.fill()
def PET():
    c.rectangle(16, 16, 32, 32); c.fill(); hole(lambda: (c.rectangle(22, 28, 6, 8), c.fill(), c.rectangle(36, 28, 6, 8), c.fill()))
def SPARKLE(): star4(26, 30, 13); star4(44, 18, 7); star4(44, 44, 6)
def EMBERS():
    for (x, y, r, a) in ((22, 46, 4, 1), (32, 36, 5, 1), (42, 26, 4, 0.8), (28, 20, 3, 0.6), (40, 48, 3, 0.9), (36, 12, 2.5, 0.5)):
        white(a); c.arc(x, y, r, 0, 2 * math.pi); c.fill()
    white()
def FLAMES():
    c.move_to(32, 8); c.curve_to(52, 28, 48, 54, 32, 54); c.curve_to(16, 54, 12, 34, 24, 22); c.curve_to(24, 32, 30, 34, 32, 8); c.fill()
    hole(lambda: (c.move_to(32, 30), c.curve_to(42, 40, 40, 50, 32, 50), c.curve_to(24, 50, 22, 42, 32, 30), c.fill()))
def HEARTS():
    def heart(x, y, r):
        c.move_to(x, y + r); c.curve_to(x - r * 2, y - r * 0.2, x - r * 0.8, y - r * 1.6, x, y - r * 0.5)
        c.curve_to(x + r * 0.8, y - r * 1.6, x + r * 2, y - r * 0.2, x, y + r); c.fill()
    heart(26, 36, 11); white(0.7); heart(46, 18, 6); white()
def NOTES():
    c.set_line_width(3.5); c.arc(22, 46, 6, 0, 2 * math.pi); c.fill(); c.arc(44, 40, 6, 0, 2 * math.pi); c.fill()
    c.move_to(27, 46); c.line_to(27, 16); c.line_to(49, 10); c.line_to(49, 40); c.stroke(); c.set_line_width(6); c.move_to(27, 19); c.line_to(49, 13); c.stroke()
def SNOW():
    c.set_line_width(3.5)
    for k in range(3):
        a = k * math.pi / 3; dx, dy = math.cos(a) * 20, math.sin(a) * 20
        c.move_to(32 - dx, 32 - dy); c.line_to(32 + dx, 32 + dy); c.stroke()
    c.arc(32, 32, 4, 0, 2 * math.pi); c.fill()
def SOUL_FIRE():
    FLAMES(); white(0.5); c.arc(32, 16, 3, 0, 2 * math.pi); c.fill(); white()
def RUNES():
    c.set_line_width(3)
    for (x, y) in ((20, 18), (42, 22), (28, 42), (46, 44)):
        c.move_to(x - 5, y - 6); c.line_to(x + 5, y - 6); c.move_to(x, y - 6); c.line_to(x, y + 6); c.move_to(x - 5, y + 2); c.line_to(x + 4, y + 6); c.stroke()
def IMAGE_CAPE():
    # cape with a little picture (sun and hills) cut out of it
    poly([(22, 12), (42, 12), (46, 52), (18, 52)])
    def pic():
        c.arc(37, 24, 3.5, 0, 2 * math.pi); c.fill()
        c.move_to(22, 44); c.line_to(29, 31); c.line_to(34, 38); c.line_to(38, 33); c.line_to(44, 44); c.close_path(); c.fill()
    hole(pic)

for i, name in enumerate(ORDER):
    c.save(); c.translate(i * W, 0); white(); globals()[name](); c.restore()
s.write_to_png(os.path.join(TEX, 'wardrobe_icons.png'))
print(len(ORDER), 'icons written')
