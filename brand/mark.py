# Core Client mark: a triangular shell split into three corner pieces around a solid triangle core.
# The centroid sits at (50, 50) so every piece rotates about the texture center in-game.
import math
C = (50.0, 50.0)
R_OUT, THICK, R_CORE, GAP = 46.0, 8.5, 14.0, 7.0

def tri(r, rot=-90.0, c=C):
    return [(c[0] + r * math.cos(math.radians(rot + 120 * i)), c[1] + r * math.sin(math.radians(rot + 120 * i))) for i in range(3)]

def path(pts):
    return 'M' + ' L'.join(f'{x:.2f} {y:.2f}' for x, y in pts) + 'Z'

OUTER = path(tri(R_OUT))
INNER = path(tri(R_OUT - 2 * THICK))       # inset by THICK (inradius = R/2)
RING = OUTER + ' ' + INNER                  # use with fill-rule="evenodd"
CORE = path(tri(R_CORE))
# gap rays point at the corners, so the three pieces are the triangle's sides
GAP_ANGLES = [-90.0, 30.0, 150.0]
GAPS = ' '.join(f'M{C[0]:.1f} {C[1]:.1f} L{C[0] + 90 * math.cos(math.radians(a)):.2f} {C[1] + 90 * math.sin(math.radians(a)):.2f}' for a in GAP_ANGLES)
# each piece is the wedge around one side: r (upper-right side), b (bottom side), l (upper-left side)
PIECES = {'r': (-90.0, 30.0, -30.0), 'b': (30.0, 150.0, 90.0), 'l': (150.0, 270.0, 210.0)}

def wedge(a0, a1, mid, r=120):
    p = [C] + [(C[0] + r * math.cos(math.radians(a)), C[1] + r * math.sin(math.radians(a))) for a in (a0, mid, a1)]
    return path(p)

def corner(mid, r=R_OUT / 2):  # point on the side's middle (inradius)
    return (C[0] + r * math.cos(math.radians(mid)), C[1] + r * math.sin(math.radians(mid)))

# optical centering: the triangle's box is y 4..73, so frame the 100-unit box 11.5 lower
VIEWBOX = '0 -11.5 100 100'
