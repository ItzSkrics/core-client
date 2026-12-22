# Icons for the wardrobe cards (white, tinted in game). One 64x64 cell per entry, in this order:
# NONE, HALO, CROWN, HORNS, EARS, HEADBAND, WINGS, CAPE, BACKPACK, ORBIT, SPARKLE, EMBERS
import math, os
import cairocffi as cairo
HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(os.path.dirname(HERE), 'client-mod/src/main/resources/assets/core-client/textures/gui')
N = 12; W = 64
s = cairo.ImageSurface(cairo.FORMAT_ARGB32, W * N, W); c = cairo.Context(s)
c.set_source_rgba(1, 1, 1, 1); c.set_line_cap(cairo.LINE_CAP_ROUND); c.set_line_join(cairo.LINE_JOIN_ROUND)
def cell(i): c.save(); c.translate(i * W, 0)
def done(): c.restore()
def head(cx=32, cy=40, r=9):  # a little head to put things on
    c.set_source_rgba(1, 1, 1, 0.35); c.rectangle(cx - r, cy - r, 2 * r, 2 * r); c.fill(); c.set_source_rgba(1, 1, 1, 1)
# 0 none
cell(0); c.set_line_width(4); c.arc(32, 32, 15, 0, 2 * math.pi); c.stroke(); c.move_to(21, 43); c.line_to(43, 21); c.stroke(); done()
# 1 halo
cell(1); head(); c.set_line_width(4); c.save(); c.translate(32, 20); c.scale(1, 0.38); c.arc(0, 0, 15, 0, 2 * math.pi); c.restore(); c.stroke(); done()
# 2 crown
cell(2); head(); c.move_to(20, 30); c.line_to(20, 16); c.line_to(26, 23); c.line_to(32, 12); c.line_to(38, 23); c.line_to(44, 16); c.line_to(44, 30); c.close_path(); c.fill(); done()
# 3 horns
cell(3); head(); c.set_line_width(4.5)
for sx in (-1, 1):
    c.move_to(32 + sx * 6, 31); c.curve_to(32 + sx * 13, 26, 32 + sx * 15, 18, 32 + sx * 11, 10); c.stroke()
done()
# 4 ears
cell(4); head()
for sx in (-1, 1):
    c.move_to(32 + sx * 3, 31); c.line_to(32 + sx * 13, 31); c.line_to(32 + sx * 11, 14); c.close_path(); c.fill()
done()
# 5 headband
cell(5); head(); c.rectangle(21, 34, 22, 5); c.fill(); c.set_line_width(3.5); c.move_to(43, 36); c.line_to(52, 44); c.move_to(43, 36); c.line_to(50, 48); c.stroke(); done()
# 6 wings
cell(6)
for sx in (-1, 1):
    for k in range(3):
        c.move_to(32, 22); c.line_to(32 + sx * (12 + k * 6), 14 + k * 2); c.line_to(32 + sx * (10 + k * 5), 36 + k * 4); c.close_path()
        c.set_source_rgba(1, 1, 1, 1 - k * 0.22); c.fill()
c.set_source_rgba(1, 1, 1, 1); done()
# 7 cape
cell(7); c.move_to(22, 12); c.line_to(42, 12); c.line_to(46, 52); c.line_to(18, 52); c.close_path(); c.fill()
c.set_operator(cairo.OPERATOR_CLEAR); c.move_to(32, 24); c.line_to(39, 37); c.line_to(25, 37); c.close_path(); c.fill(); c.set_operator(cairo.OPERATOR_OVER); done()
# 8 backpack
cell(8); c.rectangle(20, 18, 24, 32); c.fill(); c.set_operator(cairo.OPERATOR_CLEAR); c.rectangle(24, 34, 16, 11); c.fill(); c.set_operator(cairo.OPERATOR_OVER)
c.set_line_width(3.5); c.move_to(26, 18); c.curve_to(26, 10, 38, 10, 38, 18); c.stroke(); done()
# 9 orbit shards
cell(9); c.set_line_width(2); c.save(); c.translate(32, 34); c.scale(1, 0.4); c.arc(0, 0, 22, 0, 2 * math.pi); c.restore(); c.set_source_rgba(1, 1, 1, 0.45); c.stroke(); c.set_source_rgba(1, 1, 1, 1)
for (x, y, r) in ((14, 33, 6), (46, 28, 5), (34, 44, 7)):
    c.move_to(x, y - r); c.line_to(x + r * 0.87, y + r * 0.5); c.line_to(x - r * 0.87, y + r * 0.5); c.close_path(); c.fill()
done()
# 10 sparkle
cell(10)
def star(x, y, r):
    c.move_to(x, y - r); c.curve_to(x, y, x, y, x + r, y); c.curve_to(x, y, x, y, x, y + r); c.curve_to(x, y, x, y, x - r, y); c.curve_to(x, y, x, y, x, y - r); c.fill()
star(26, 30, 13); star(44, 18, 7); star(44, 44, 6); done()
# 11 embers
cell(11)
for (x, y, r, a) in ((22, 46, 4, 1), (32, 36, 5, 1), (42, 26, 4, 0.8), (28, 20, 3, 0.6), (40, 48, 3, 0.9), (36, 12, 2.5, 0.5)):
    c.set_source_rgba(1, 1, 1, a); c.arc(x, y, r, 0, 2 * math.pi); c.fill()
c.set_source_rgba(1, 1, 1, 1); done()
s.write_to_png(os.path.join(TEX, 'wardrobe_icons.png'))
open(os.path.join(TEX, 'wardrobe_icons.png.mcmeta'), 'w').write('{"texture":{"blur":true}}\n')
print('icons written')
