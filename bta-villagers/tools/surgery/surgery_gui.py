"""Mock-ups of the operating table's screen, in the vanilla GUI style, drawn pixel by pixel."""
import numpy as np, math, random
from PIL import Image
exec(open('/tmp/steer/note_preview.py').read().split("PAPER=")[0])
S=3
def canvas(w,h): return np.zeros((h,w,3),np.uint8)
def rect(I,x,y,w,h,c): I[y:y+h,x:x+w]=c
def panel(I,x,y,w,h):
    """the grey vanilla panel: light face, white top-left edge, dark bottom-right edge, black outline"""
    rect(I,x,y,w,h,(198,198,198)); rect(I,x+1,y+1,w-2,1,(255,255,255)); rect(I,x+1,y+1,1,h-2,(255,255,255))
    rect(I,x+1,y+h-2,w-2,1,(85,85,85)); rect(I,x+w-2,y+1,1,h-2,(85,85,85))
    rect(I,x,y,w,1,(0,0,0)); rect(I,x,y+h-1,w,1,(0,0,0)); rect(I,x,y,1,h,(0,0,0)); rect(I,x+w-1,y,1,h,(0,0,0))
def inset(I,x,y,w,h,fill=(139,139,139)):
    rect(I,x,y,w,h,fill); rect(I,x,y,w,1,(55,55,55)); rect(I,x,y,1,h,(55,55,55)); rect(I,x,y+h-1,w,1,(255,255,255)); rect(I,x+w-1,y,1,h,(255,255,255))
def slot(I,x,y,red=False):
    inset(I,x,y,18,18,(139,139,139) if not red else (160,90,90))
def text(I,s,x,y,col=(64,64,64),shadow=False,scale=1):
    """the game's own font, 8 px tall (drawn from its font page at 2x, so halved)"""
    for ch in s:
        g,w=glyph(ch); a=g[...,3]>0
        for yy,xx in zip(*np.where(a)):
            X=x+(xx*scale)//2; Y=y+(yy*scale)//2
            if shadow and 0<=Y+1<I.shape[0] and 0<=X+1<I.shape[1]: I[Y+1,X+1]=tuple(int(v*0.25) for v in col)
            if 0<=Y<I.shape[0] and 0<=X<I.shape[1]: I[Y,X]=col
        x+=(w//2+1)*scale
def tw(s): return sw(s)
def sprite(I,x,y,spr):
    for yy in range(spr.shape[0]):
        for xx in range(spr.shape[1]):
            if spr[yy,xx,3]: I[y+yy,x+xx]=spr[yy,xx,:3]
def icon(rows,pal):
    """a 16x16 item icon from rows of characters, one per pixel"""
    A=np.zeros((16,16,4),np.uint8)
    for y,row in enumerate(rows):
        for x,c in enumerate(row):
            if c!='.': A[y,x,:3]=pal[c]; A[y,x,3]=255
    return A
P={'k':(30,30,34),'s':(198,204,212),'S':(236,240,246),'d':(110,114,122),'w':(108,74,48),'W':(140,98,62),'b':(70,46,30),
   'r':(170,20,20),'R':(220,40,30),'g':(196,232,214),'G':(150,204,180),'h':(110,170,140),'p':(214,120,150),'P':(240,160,180),
   'y':(230,220,190),'Y':(250,246,230),'o':(200,170,90),'c':(150,200,230),'C':(200,230,250),'m':(70,40,70),'e':(100,170,90)}
SAW=icon(["................","................","..kkkkkkkkkk....",".ksSsSsSsSsSk...",".kdddddddddddk..","..kkkkkkkkkkdk..","...........kdk..","...........kwk..","..........kwWk..",".........kwWk...","........kwWk....","........kbk.....","................","................","................","................"],P)
SCALPEL=icon(["................","..............k.",".............kS.","............kSk.","...........kSk..","..........kSdk..",".........kdk....","........kdk.....",".......kwk......","......kwWk......",".....kwWk.......","....kwWk........","...kbWk.........","...kbk..........","................","................"],P)
FORCEPS=icon(["................","...k.......k....","...kS.....kS....","....kS...kS.....",".....kS.kS......","......kSS.......","......kdd.......",".....kd.dk......","....kd...dk.....","...kd.....dk....","..kd.......dk...","..kk.......kk...","................","................","................","................"],P)
SPOOL=icon(["................","....kkkkkkkk....","....kwWWWWwk....",".....kkkkkk.....",".....krRRrk.....",".....kRrRRk.....",".....krRRrk.....",".....kRrRRk.....",".....kkkkkk.....","....kwWWWWwk....","....kkkkkkkk.R..","............rR..","..............R.","................","................","................"],P)
SEDATIVE=icon(["................","......kkkk......","......kwWk......","......kkkk......",".....kCCCCk.....","....kCccccCk....","....kceeeecCk...","....kceeeeec k..".replace(' ','k'),"....kceeeeeck...","....kceeeeeck...","....kcCeeeeck...",".....kcccck.....","......kkkk......","................","................","................"],P)
GLOVES=icon(["................","..k.k.k.........",".kgkgkgk........",".kgkgkgk.kk.....",".kgggggkkgk.....",".kggggggggk.....",".kGgggggGk......",".kGgggggk.......","..kGgggGk.......","..khhhhhk.......","..khhhhhk.......","...kkkkk........","................","................","................","................"],P)
def brain(I,x0,y0,state='open',wired=False,botched=False):
    """the brain, from above: two folded hemispheres, regions tinted - front (job), sides (temper), back (memory), core (keep out)"""
    W,H=96,80
    r=random.Random(5)
    rect(I,x0,y0,W,H,(40,14,16))                                                        # the open skull's inside, dark and wet
    for yy in range(H):
        for xx in range(W):
            nx=(xx-W/2)/(W*0.44); ny=(yy-H/2)/(H*0.46)
            d=nx*nx+ny*ny
            if 0.96<d<1.25: I[y0+yy,x0+xx]=(214,206,186) if (xx+yy)%5 else (190,180,160)  # the rim of bone
    if state=='closed':
        for yy in range(H):
            for xx in range(W):
                nx=(xx-W/2)/(W*0.44); ny=(yy-H/2)/(H*0.46)
                if nx*nx+ny*ny<1.0:
                    I[y0+yy,x0+xx]=(150,104,82) if r.random()<0.85 else (128,88,70)            # scalp
        for t in range(0,360,7):                                                          # where the saw goes: a dashed line round the crown
            a=math.radians(t); X=int(x0+W/2+math.cos(a)*W*0.36); Y=int(y0+H/2+math.sin(a)*H*0.38)
            if (t//7)%2==0: I[Y,X]=(250,250,250); I[Y,X+1]=(250,250,250)
        return
    PINK=np.array([226,150,160]); GROOVE=np.array([136,58,78]); LIT=np.array([244,184,190]); SHADE=np.array([200,118,134])
    g=np.random.default_rng(11).random((6,7))
    N=np.asarray(Image.fromarray((g*255).astype(np.uint8)).resize((W,H),Image.BICUBIC)).astype(float)/255
    N=N+0.18*np.asarray(Image.fromarray((np.random.default_rng(12).random((10,12))*255).astype(np.uint8)).resize((W,H),Image.BICUBIC)).astype(float)/255
    band=(N*9.0)%1.0                                                                      # contour bands of a smooth field: they wind like folds
    for yy in range(H):
        for xx in range(W):
            nx=(xx-W/2)/(W*0.42); ny=(yy-H/2)/(H*0.44)
            d=nx*nx+ny*ny
            if d>=1.0: continue
            bv=band[yy,xx]
            c=GROOVE if bv<0.2 else LIT if bv<0.36 else PINK if bv<0.76 else SHADE        # a groove, light on the ridge after it, shadow before the next
            if d>0.8: c=(c*0.84).astype(int)
            if ny<-0.42: c=c*np.array([1.04,1.0,0.86])                                        # front: their trade
            elif ny>0.46: c=c*np.array([0.9,0.86,1.08])                                       # back: memory
            else: c=c*np.array([0.94,0.98,1.06])                                              # sides: temper
            if botched and r.random()<0.04: c=np.array([70,16,20])
            I[y0+yy,x0+xx]=np.clip(c,0,255).astype(np.uint8)
    for xx in range(W):                                                                   # faint borders between the regions
        for (ny0) in (-0.42,0.46):
            yy=int(H/2+ny0*H*0.44)
            nx=(xx-W/2)/(W*0.42)
            if nx*nx+ny0*ny0<0.95 and xx%3: I[y0+yy,x0+xx]=(I[y0+yy,x0+xx]*0.8).astype(np.uint8)
    for yy in range(H):                                                                   # the core: keep out
        for xx in range(W):
            if (xx-W/2)**2+((yy-H/2)*1.1)**2<26: I[y0+yy,x0+xx]=(150,30,36) if ((xx+yy)%2) else (126,20,28)
    for yy in range(H):                                                                   # the deep cleft between the halves
        I[y0+yy,x0+W//2]=(70,24,32)
    nodes={'front':[(32,14),(64,14)],'side':[(16,40),(80,40),(22,28),(74,52)],'back':[(34,66),(62,66)],'core':[(48,40)]}
    for reg,pts in nodes.items():
        for (xx,yy) in pts:
            c=(255,236,120) if reg!='core' else (255,60,50)
            rect(I,x0+xx-1,y0+yy-1,3,3,(40,10,12)); I[y0+yy,x0+xx]=c
    if wired:                                                                             # a new path traced in red wire
        path=[(32,14),(22,28),(16,40),(34,66)]
        for (a,b) in zip(path,path[1:]):
            n=max(abs(b[0]-a[0]),abs(b[1]-a[1]))
            for i in range(n+1):
                X=int(round(a[0]+(b[0]-a[0])*i/n)); Y=int(round(a[1]+(b[1]-a[1])*i/n))
                I[y0+Y,x0+X]=(255,40,30); I[y0+Y+1,x0+X]=(120,10,10)
        X,Y=x0+52,y0+30                                                                    # the wire still in hand, heading in
        for i in range(16): I[Y-i//2,X+i]=(255,40,30)
    if botched:
        for (xx,yy) in ((44,36),(52,44),(46,46),(50,34)): rect(I,x0+xx,y0+yy,2,2,(120,8,12))
def heart(I,x,y,w,h,bpm,ok=True):
    inset(I,x,y,w,h,(8,14,10))
    col=(80,255,120) if ok else (255,70,60)
    base=y+h-7; prev=None
    for xx in range(w-4):
        t=(xx*bpm/60.0)%22
        yy=base-(8 if 6<t<7 else -3 if 7<t<8 else 2 if 9<t<11 else 0)
        I[yy,x+2+xx]=col
        if prev is not None and abs(prev-yy)>1:
            for k in range(min(prev,yy),max(prev,yy)): I[k,x+2+xx]=col
        prev=yy
    text(I,'%d bpm'%bpm,x+w-tw('%d bpm'%bpm)-3,y+2,col)
def portrait(I,x,y,prof=0,eyes_dx=0,botched=False):
    V=np.array(Image.open('/home/claude/repo/bta-villagers/src/main/resources/assets/btavillagers/textures/entity/villager/%d.png'%prof).convert('RGBA'))
    F=V[8:18,8:16,:3].copy()
    if botched: F[4,1:3]=(250,250,250); F[4,5:7]=(250,250,250); F[4,1]=(20,20,20); F[4,6]=(20,20,20)
    inset(I,x,y,34,42,(60,60,60))
    for yy in range(10):
        for xx in range(8): rect(I,x+1+xx*4,y+1+yy*4,4,4,F[yy,xx])
def screen(state):
    W,H=256,236; I=canvas(W,H); rect(I,0,0,W,H,(16,16,20))
    panel(I,4,4,248,228)
    text(I,'Operating Table',12,10)
    names=['Bone Saw','Scalpel','Forceps','Neural Wire','Sedative']
    tools=[SAW,SCALPEL,FORCEPS,SPOOL,SEDATIVE]
    for i,t in enumerate(tools):                                                          # the tools, down the left
        slot(I,12,24+i*22); sprite(I,13,25+i*22,t)
    sel={'closed':0,'open':3,'botched':1}[state]
    rect(I,11,23+sel*22,20,1,(255,255,255)); rect(I,11,42+sel*22,20,1,(255,255,255)); rect(I,11,23+sel*22,1,20,(255,255,255)); rect(I,30,23+sel*22,1,20,(255,255,255))
    inset(I,38,22,104,90,(30,10,12))                                                      # the skull, in the middle
    brain(I,42,27,'closed' if state=='closed' else 'open',wired=(state=='open'),botched=(state=='botched'))
    portrait(I,150,22,0,botched=(state=='botched'))                                        # whose head it is
    text(I,'Farmer' if state!='botched' else 'F?rm..r',188,24)
    text(I,'Calm' if state=='closed' else 'Afraid' if state=='open' else '???',188,34,(64,64,64) if state!='botched' else (150,30,30))
    text(I,'Sedated',188,44,(40,110,40))
    heart(I,150,68,96,26,{'closed':64,'open':112,'botched':178}[state],ok=(state!='botched'))
    slot(I,150,98,red=(state=='closed')); 
    if state!='closed': sprite(I,151,99,GLOVES)
    text(I,'Gloves on' if state!='closed' else 'Put on gloves!',172,103,(40,110,40) if state!='closed' else (170,30,30))
    msg={'closed':'Saw along the line to open the skull.','open':'Front lobe: their trade.','botched':'You cut the core.'}[state]
    text(I,msg,38,116,(64,64,64) if state!='botched' else (150,20,20))
    if state=='open':                                                                     # the time left before they wake
        inset(I,188,55,58,6,(40,40,40)); rect(I,189,56,32,4,(220,180,60))                 # how long before they come round
    for r_ in range(3):                                                                   # your inventory
        for c in range(9): slot(I,47+c*18,140+r_*18)
    for c in range(9): slot(I,47+c*18,198)
    text(I,'Inventory',47,131)
    hb=[SAW,SCALPEL,GLOVES,SPOOL,SEDATIVE]
    for i,t in enumerate(hb[:3] if state!='closed' else [SAW,SCALPEL,GLOVES]):
        sprite(I,48+i*18,199,t)
    return Image.fromarray(I).resize((W*S,H*S),Image.NEAREST)
ims=[screen(s) for s in ('closed','open','botched')]
sheet=Image.new('RGB',(ims[0].width*3+40,ims[0].height),(10,10,12))
for i,im in enumerate(ims): sheet.paste(im,(i*(ims[0].width+20),0))
sheet.save('/home/claude/out/surgery_gui.png'); print(sheet.size)
