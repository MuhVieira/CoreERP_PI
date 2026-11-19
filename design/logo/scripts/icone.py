import sys
from PIL import Image, ImageDraw
s = Image.open(sys.argv[1]); N = 512
grad = Image.new("RGBA", (N,N))
cores = [(0x0B,0x25,0x45),(0x0C,0x3A,0x66),(0x0B,0x6F,0x80),(0x0D,0x94,0x88)]
pos = [0,0.45,0.82,1]
gp = grad.load()
for y in range(N):
    for x in range(N):
        t = (y*0.966 + x*0.259)/(N*1.225)  # ~165deg
        i = 0
        while i < 2 and t > pos[i+1]: i += 1
        f = (t-pos[i])/(pos[i+1]-pos[i]); f = max(0,min(1,f))
        gp[x,y] = tuple(round(cores[i][k]*(1-f)+cores[i+1][k]*f) for k in range(3))+(255,)
mask = Image.new("L",(N,N),0); ImageDraw.Draw(mask).rounded_rectangle((0,0,N-1,N-1), radius=112, fill=255)
ic = Image.new("RGBA",(N,N),(0,0,0,0)); ic.paste(grad,(0,0),mask)
m = round(N*0.14); ic.alpha_composite(s.resize((N-2*m,N-2*m), Image.LANCZOS),(m,m))
ic.save(sys.argv[2])
