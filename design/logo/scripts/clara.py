import sys
from PIL import Image
s = Image.open(sys.argv[1]); W, H = s.size
out = Image.new("RGBA", s.size, (0,0,0,0))
sp, op = s.load(), out.load()
a0 = (0xFF,0xFF,0xFF)  # canto inferior esquerdo: branco
a1 = (0x5F,0xDD,0xEC)  # canto superior direito: ciano claro da marca
for y in range(H):
    for x in range(W):
        al = sp[x,y][3]
        if not al: continue
        t = ((x/W) + (1 - y/H)) / 2  # diagonal, igual ao gradiente da logo
        c = tuple(round(a0[k]*(1-t)+a1[k]*t) for k in range(3))
        op[x,y] = c + (al,)
out.save(sys.argv[2])
