from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen
def wordmark(text='CORE', font='/usr/share/fonts/opentype/inter/InterDisplay-SemiBold.otf', tracking=0.16):
    f=TTFont(font); gs=f.getGlyphSet(); cmap=f.getBestCmap(); upm=f['head'].unitsPerEm
    cap=f['OS/2'].sCapHeight
    pen=SVGPathPen(gs); x=0; track=tracking*upm
    for i,ch in enumerate(text):
        g=cmap[ord(ch)]
        tp=TransformPen(pen,(1,0,0,-1,x,cap))  # flip y, baseline at cap height => top at 0
        gs[g].draw(tp); x+=gs[g].width+(track if i<len(text)-1 else 0)
    # tight bounds
    bp=BoundsPen(gs); x2=0
    for i,ch in enumerate(text):
        g=cmap[ord(ch)]; tp=TransformPen(bp,(1,0,0,-1,x2,cap)); gs[g].draw(tp); x2+=gs[g].width+(track if i<len(text)-1 else 0)
    xmin,ymin,xmax,ymax=bp.bounds
    return pen.getCommands(), (xmin,ymin,xmax,ymax)
if __name__=='__main__':
    d,b=wordmark(); print(b, len(d))
