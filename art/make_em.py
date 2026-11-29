import sys; sys.path.insert(0,'/tmp/icon/pylib')
import numpy as np
from PIL import Image, ImageFilter
N=32
C={'K':(27,21,48),'W':(246,243,255),'S':(205,199,234),'Y':(255,204,51),'O':(240,170,40),'R':(196,112,20),'D':(58,36,16),'P':(255,122,168),'H':(255,242,170),'T':(255,255,255)}
g=np.full((N,N),'.',dtype='<U1')
# bubble: rounded rect x 2..29, y 2..22, corner radius 4, plus tail bottom-left
x0,x1,y0,y1,rad=2,29,2,22,4
def inside(x,y):
    if not(x0<=x<=x1 and y0<=y<=y1): return False
    cx=min(max(x,x0+rad),x1-rad); cy=min(max(y,y0+rad),y1-rad)
    return (x-cx)**2+(y-cy)**2<=rad**2+1
for y in range(N):
    for x in range(N):
        if inside(x,y): g[y,x]='W'
for i,(a,b) in enumerate([(6,10),(6,9),(6,8),(6,7)]):   # tail rows y 23..26
    for x in range(a,b+1): g[23+i,x]='W'
# shading: bottom 2 rows inside bubble and right edge
for y in range(N):
    for x in range(N):
        if g[y,x]=='W' and (y>=y1-1 or x>=x1-1) : g[y,x]='S'
# outline
o=g.copy()
for y in range(N):
    for x in range(N):
        if g[y,x]=='.' and any(0<=y+dy<N and 0<=x+dx<N and g[y+dy,x+dx] in 'WS' for dy,dx in ((1,0),(-1,0),(0,1),(0,-1))): o[y,x]='K'
g=o
# face: disc centre (15.5,12) r 7.6
cx,cy,r=15.5,12.0,7.6
for y in range(N):
    for x in range(N):
        dd=(x-cx)**2+(y-cy)**2
        if dd<=r*r: g[y,x]='Y'
        elif dd<=(r+1)**2 and g[y,x] in 'WS': g[y,x]='R'
for y in range(N):
    for x in range(N):
        if g[y,x]=='Y' and (x-cx)**2+(y-cy)**2>(r-1.3)**2 and (x-cx)+(y-cy)>r*0.55: g[y,x]='O'
for (x,y) in [(11,7),(12,7),(11,8)]: g[y,x]='H'                           # highlight
for ex in (12,19):                                                          # eyes, closed happy arcs
    for (dx,dy) in [(-1,0),(0,-1),(1,0)]: g[10+dy,ex+dx]='D'
for (x,y) in [(10,13),(11,14),(12,15),(13,15),(14,16),(15,16),(16,16),(17,16),(18,15),(19,15),(20,14),(21,13)]: g[y,x]='D'   # smile
for (x,y) in [(13,14),(14,15),(15,15),(16,15),(17,15),(18,14)]: g[y,x]='T' if g[y,x]=='Y' else g[y,x]  # teeth
g[14,12]='T'; g[14,19]='T'
for (x,y) in [(9,12),(10,12),(21,12),(22,12)]: g[y,x]='P'                  # blush
spr=np.zeros((N,N,4),np.uint8)
for y in range(N):
    for x in range(N):
        if g[y,x]!='.': spr[y,x]=(*C[g[y,x]],255)
sp=Image.fromarray(spr,'RGBA'); sp.save('/tmp/icon/emote_sprite32.png')
S=512; up=sp.resize((N*13,N*13),Image.NEAREST); ox=(S-up.width)//2; oy=(S-up.height)//2+6
yy,xx=np.mgrid[0:S,0:S]/S; rr=np.sqrt((xx-0.5)**2+(yy-0.45)**2)
inner=np.array([0.36,0.40,0.92]); outer=np.array([0.10,0.10,0.30]); k=np.clip(rr/0.75,0,1)[...,None]**1.1
bg=inner*(1-k)+outer*k; gl=np.exp(-(((xx-0.5)**2+(yy-0.40)**2)/(2*0.2**2)))[...,None]; bg=np.clip(bg+gl*np.array([0.2,0.2,0.3])*0.4,0,1)
cv=Image.fromarray((bg*255).astype(np.uint8),'RGB').convert('RGBA')
shadow=Image.new('RGBA',(S,S),(0,0,0,0)); m=up.getchannel('A').point(lambda v:120 if v else 0)
shadow.paste(Image.new('RGBA',up.size,(10,8,30,255)),(ox+10,oy+14),m); cv.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(10)))
# small 4-point sparkles (pixel style)
star=np.array([[0,0,1,0,0],[0,0,1,0,0],[1,1,1,1,1],[0,0,1,0,0],[0,0,1,0,0]],np.uint8)
for (x,y,s) in [(440,70,10),(470,128,6),(58,420,7)]:
    st=Image.fromarray(np.dstack([star*255]*3+[star*235]).astype(np.uint8),'RGBA').resize((5*s,5*s),Image.NEAREST); cv.alpha_composite(st,(x-5*s//2,y-5*s//2))
cv.alpha_composite(up,(ox,oy)); cv.convert('RGB').save('/tmp/icon/creatorium-emotes-icon.png')
t=Image.new('RGBA',(S,S),(0,0,0,0)); t.alpha_composite(up,(ox,oy)); t.save('/tmp/icon/creatorium-emotes-icon-transparent.png'); print('ok')
