import sys
from PIL import Image
im = Image.open(sys.argv[1]).convert("RGB"); W,H = im.size; px = im.load()
# bbox de tudo que não é branco
xs=[];ys=[]
for y in range(0,H,2):
    for x in range(0,W,2):
        if min(px[x,y])<200: xs.append(x); ys.append(y)
pad=10
box=(min(xs)-pad,min(ys)-pad,max(xs)+pad+2,max(ys)+pad+2); print("bbox",box)
crop=im.crop(box); cw,ch=crop.size; cp=crop.load()
orig=Image.new("RGBA",(cw,ch),(0,0,0,0)); clara=Image.new("RGBA",(cw,ch),(0,0,0,0))
op=orig.load(); lp=clara.load()
SIMB_FIM = 1030-box[0]   # fim do símbolo
CORE_FIM = 1865-box[0]   # fim de "Core", começo de "ERP"
# extensão do símbolo para o gradiente diagonal
sx0, sx1 = 0, SIMB_FIM
for y in range(ch):
    for x in range(cw):
        r,g,b=cp[x,y]
        a=min(1.0,max(0.0,(255-min(r,g,b))/190.0))
        if a<0.04: continue
        c=tuple(max(0,min(255,round((v-(1-a)*255)/a))) for v in (r,g,b))
        A=round(a*255)
        op[x,y]=c+(A,)
        if x<SIMB_FIM:
            t=((x/SIMB_FIM)+(1-y/ch))/2
            a0=(255,255,255); a1=(0x5F,0xDD,0xEC)
            lc=tuple(round(a0[k]*(1-t)+a1[k]*t) for k in range(3))
        elif x<CORE_FIM:
            lc=(255,255,255)
        else:
            lc=(0x8E,0xDC,0xEA)
        lp[x,y]=lc+(A,)
# altura final 240px de referência, mantendo proporção (arquivo em alta)
alvo_h=480; alvo_w=round(cw*alvo_h/ch)
orig.resize((alvo_w,alvo_h),Image.LANCZOS).save("logo-completa.png")
clara.resize((alvo_w,alvo_h),Image.LANCZOS).save("logo-completa-clara.png")
print("ok",alvo_w,alvo_h)
