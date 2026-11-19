import sys
from PIL import Image
src, out = sys.argv[1], sys.argv[2]
im = Image.open(src).convert("RGB")
W, H = im.size
px = im.load()
# região do símbolo: metade esquerda, antes do "C" de Core
regiao = (0, 0, 1030, H)
# bbox dos pixels não-brancos
xs, ys = [], []
for y in range(0, H):
    for x in range(regiao[0], regiao[2]):
        r, g, b = px[x, y]
        if min(r, g, b) < 200:
            xs.append(x); ys.append(y)
x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
pad = 8
box = (x0 - pad, y0 - pad, x1 + pad + 1, y1 + pad + 1)
print("bbox", box)
crop = im.crop(box)
cw, ch = crop.size
lado = max(cw, ch)
res = Image.new("RGBA", (lado, lado), (0, 0, 0, 0))
cp = crop.load(); rp = res.load()
ox, oy = (lado - cw) // 2, (lado - ch) // 2
for y in range(ch):
    for x in range(cw):
        r, g, b = cp[x, y]
        a = min(1.0, max(0.0, (255 - min(r, g, b)) / 190.0))
        if a < 0.04:
            continue
        # tira a mistura com o branco: obs = a*C + (1-a)*255
        c = [max(0, min(255, round((v - (1 - a) * 255) / a))) for v in (r, g, b)]
        rp[x + ox, y + oy] = (c[0], c[1], c[2], round(a * 255))
res = res.resize((512, 512), Image.LANCZOS)
res.save(out)
print("ok", res.size)
