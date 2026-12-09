import math
def octagon(r=44, rot=22.5, c=50):
    pts=[(c+r*math.cos(math.radians(rot+45*i-90)), c+r*math.sin(math.radians(rot+45*i-90))) for i in range(8)]
    return 'M'+' L'.join(f'{x:.2f} {y:.2f}' for x,y in pts)+'Z'
def star(tip=50, pinch=7, c=50):
    # 4-point star with concave sides; tip = distance of tips from center, pinch = how fat the waist is
    t=tip; p=pinch
    return (f'M{c} {c-t} Q{c+p} {c-p} {c+t} {c} Q{c+p} {c+p} {c} {c+t} '
            f'Q{c-p} {c+p} {c-t} {c} Q{c-p} {c-p} {c} {c-t}Z')
OCT=octagon(43); CUT=star(56, 6.5); CORE=star(31, 4.5)
def mark_svg(shard_fill='url(#g)', core='#40E0FF', size=None, gap=5, only=None, show_core=True, bg=None):
    sz=f'width="{size}" height="{size}" ' if size else ''
    quads={'tr':'50 0 50 50','br':'50 50 50 50','bl':'0 50 50 50','tl':'0 0 50 50'}
    shards=''.join(f'<g clip-path="url(#q{k})"><path d="{OCT}" fill="{shard_fill}" stroke="{shard_fill}" stroke-width="5" stroke-linejoin="round" mask="url(#cut)"/></g>' for k in quads if only in (None,k))
    clips=''.join(f'<clipPath id="q{k}"><rect x="{v.split()[0]}" y="{v.split()[1]}" width="{v.split()[2]}" height="{v.split()[3]}"/></clipPath>' for k,v in quads.items())
    return f'''<svg xmlns="http://www.w3.org/2000/svg" {sz}viewBox="0 0 100 100">
<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#B9C3D3"/></linearGradient>
<mask id="cut" maskUnits="userSpaceOnUse" x="0" y="0" width="100" height="100"><rect width="100" height="100" fill="#fff"/><path d="{CUT}" fill="#000" stroke="#000" stroke-width="{gap}" stroke-linejoin="round"/></mask>{clips}</defs>
{bg or ''}{shards}{f'<path d="{CORE}" fill="{core}"/>' if show_core else ''}</svg>'''
