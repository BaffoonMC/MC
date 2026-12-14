"""Operating table v2: brain in the middle, a gloved hand each side, stitching neurons. Pixel by pixel, vanilla GUI style."""
import numpy as np, math, random
from PIL import Image
src=open('/tmp/death/surgery_gui.py').read()
exec(src.split("def brain(")[0])                     # panel, inset, slot, text, icons, palette
exec("def heart("+src.split("def heart(")[1].split("def screen(")[0])   # heart monitor, portrait

GL=dict(hi=(228,243,250),base=(186,221,236),sh=(140,182,206),out=(44,60,78))
CUFF=dict(hi=(200,230,242),base=(160,200,220),sh=(118,160,186),out=(44,60,78))
SCRUB=dict(hi=(112,172,150),base=(78,138,118),sh=(54,104,88),out=(28,52,44))
STEEL=dict(hi=(244,246,250),base=(196,202,212),sh=(120,126,138),out=(40,42,50))

def cap(I,a,b,r,pal,clip=None):
    """a capsule, lit from the top left, outlined"""
    ax,ay=a; bx,by=b; dx,dy=bx-ax,by-ay; L2=dx*dx+dy*dy or 1
    x0=int(min(ax,bx)-r-1); x1=int(max(ax,bx)+r+2); y0=int(min(ay,by)-r-1); y1=int(max(ay,by)+r+2)
    for y in range(max(y0,0),min(y1,I.shape[0])):
        for x in range(max(x0,0),min(x1,I.shape[1])):
            if clip and not clip(x,y): continue
            t=max(0,min(1,((x-ax)*dx+(y-ay)*dy)/L2)); ox=x-(ax+t*dx); oy=y-(ay+t*dy); d=math.hypot(ox,oy)
            if d>r: continue
            lv=(-0.6*ox-0.8*oy)/r
            I[y,x]=pal['out'] if d>r-1.0 else pal['hi'] if lv>0.42 else pal['sh'] if lv<-0.3 else pal['base']

def line(I,a,b,c,w=1):
    n=int(max(abs(b[0]-a[0]),abs(b[1]-a[1])))+1
    for i in range(n+1):
        x=int(round(a[0]+(b[0]-a[0])*i/n)); y=int(round(a[1]+(b[1]-a[1])*i/n))
        for k in range(w):
            if 0<=y+k<I.shape[0] and 0<=x<I.shape[1]: I[y+k,x]=c

def hand(I,pinch,u,side,tool):
    """a gloved hand, fixed size, pinching a tool at `pinch`, the arm along -u off the screen. side=+1 left, -1 right"""
    P=np.array(pinch,float); u=np.array(u,float); u/=np.linalg.norm(u); K=1.35; L=34*K
    W=P-u*L; v=np.array([-u[1],u[0]])*side*-1       # v: towards the thumb (the lower side)
    p=lambda a,b: tuple(W+u*a*K+v*b*K)
    cap(I,p(-90,0),p(-3,0),11*K,SCRUB)                 # scrubs sleeve
    line(I,p(-40,-9),p(-40,9),SCRUB['sh'])
    cap(I,p(-4,0),p(3,0),10*K,CUFF)                    # the glove's cuff, rolled
    line(I,p(0,-9),p(0,9),CUFF['sh'])
    cap(I,p(7,-1),p(16,-1),9*K,GL)                     # back of the hand
    for k,(s0,e0) in enumerate(((-7,-8),(-3,-4),(1,0))):   # three fingers curled under
        cap(I,p(17+k,s0),p(23+k*2,e0),3.2*K,GL)
    cap(I,p(9,7),p(32,3),3.4*K,GL)                    # thumb
    tool()
    cap(I,p(17,3),p(34,1),3.2*K,GL)                     # index finger over the tool
    line(I,p(12,-6),p(14,-2),GL['sh']); line(I,p(8,-7),p(10,-3),GL['sh'])

def forceps(I,a,b):
    """two steel arms from the fingers to the tip, closing at b"""
    a=np.array(a,float); b=np.array(b,float); u=(b-a)/np.linalg.norm(b-a); v=np.array([-u[1],u[0]])
    for s in (-1,1):
        cap(I,tuple(a+v*2.4*s-u*8),tuple(b+v*0.6*s),1.3,STEEL)

def needle(I,a,b,thread_to):
    """a curved suture needle at b, held at a, with dark thread trailing to thread_to"""
    line(I,a,b,STEEL['out'],2); line(I,a,b,STEEL['base'])
    cx,cy=b
    for t in range(0,190,6):                         # half a ring
        r=math.radians(t+200); x=int(round(cx+math.cos(r)*6)); y=int(round(cy+math.sin(r)*5))
        I[y,x]=STEEL['hi'] if t<90 else STEEL['sh']; I[y+1,x]=STEEL['out']
    tx,ty=int(cx+math.cos(math.radians(200))*6),int(cy+math.sin(math.radians(200))*5)
    if thread_to: sag(I,(tx,ty),thread_to)

def sag(I,a,b,c=(34,40,96),h=(96,104,176)):
    n=40
    for i in range(n+1):
        t=i/n; x=a[0]+(b[0]-a[0])*t; y=a[1]+(b[1]-a[1])*t+math.sin(t*math.pi)*6
        I[int(y),int(x)]=c; I[int(y)-1,int(x)]=h if i%3 else c

def tissue(W,H,seed,freq,dark=1.0):
    PINK=np.array([226,150,160]); GROOVE=np.array([136,58,78]); LIT=np.array([244,184,190]); SHADE=np.array([200,118,134])
    g=np.random.default_rng(seed).random(freq)
    N=np.asarray(Image.fromarray((g*255).astype(np.uint8)).resize((W,H),Image.BICUBIC)).astype(float)/255
    N=N+0.18*np.asarray(Image.fromarray((np.random.default_rng(seed+1).random((freq[0]*2,freq[1]*2))*255).astype(np.uint8)).resize((W,H),Image.BICUBIC)).astype(float)/255
    band=(N*9.0)%1.0
    T=np.zeros((H,W,3))
    for y in range(H):
        for x in range(W):
            bv=band[y,x]; T[y,x]=GROOVE if bv<0.2 else LIT if bv<0.36 else PINK if bv<0.76 else SHADE
    return T*dark

def whole_brain(I,x0,y0,W,H,frays,sel):
    rect(I,x0,y0,W,H,(40,14,16))
    T=tissue(W,H,11,(7,8))
    for y in range(H):
        for x in range(W):
            nx=(x-W/2)/(W*0.44); ny=(y-H/2)/(H*0.46); d=nx*nx+ny*ny
            if 0.92<d<1.18: I[y0+y,x0+x]=(214,206,186) if (x+y)%5 else (190,180,160)
            nx=(x-W/2)/(W*0.42); ny=(y-H/2)/(H*0.44); d=nx*nx+ny*ny
            if d>=1: continue
            c=T[y,x]*(0.84 if d>0.8 else 1)
            c=c*(np.array([1.03,1.0,0.92]) if ny<-0.42 else np.array([0.9,0.86,1.08]) if ny>0.46 else np.array([0.94,0.98,1.06]))
            I[y0+y,x0+x]=np.clip(c,0,255)
    for y in range(H): I[y0+y,x0+W//2]=(70,24,32)
    for y in range(H):
        for x in range(W):
            if (x-W/2)**2+((y-H/2)*1.1)**2<36: I[y0+y,x0+x]=(150,30,36) if (x+y)%2 else (126,20,28)
    for i,(a,b) in enumerate(frays):                 # frayed links: a glowing nerve, broken in the middle, sparking
        ax,ay=x0+a[0],y0+a[1]; bx,by=x0+b[0],y0+b[1]; mx,my=(ax+bx)/2,(ay+by)/2
        for (p,q) in (((ax,ay),(mx-(bx-ax)*0.12,my-(by-ay)*0.12)),((mx+(bx-ax)*0.12,my+(by-ay)*0.12),(bx,by))):
            line(I,p,q,(120,90,20),2); line(I,p,q,(255,220,90))
        rect(I,ax-1,ay-1,3,3,(40,10,12)); I[ay,ax]=(255,240,140); rect(I,bx-1,by-1,3,3,(40,10,12)); I[by,bx]=(255,240,140)
        for k in range(4): I[int(my)+random.Random(i*9+k).randint(-3,3),int(mx)+random.Random(i*7+k).randint(-3,3)]=(255,255,200)
        if i==sel:                                   # the one you picked: white corner brackets
            x,y,w,h=int(min(ax,bx))-4,int(min(ay,by))-4,int(abs(bx-ax))+9,int(abs(by-ay))+9
            for (cx,cy,sx,sy) in ((x,y,1,1),(x+w,y,-1,1),(x,y+h,1,-1),(x+w,y+h,-1,-1)):
                line(I,(cx,cy),(cx+3*sx,cy),(255,255,255)); line(I,(cx,cy),(cx,cy+3*sy),(255,255,255))

def closeup(I,x0,y0,W,H,stitches,joined=False):
    """zoomed in on one nerve: two cells, the cord between them cut, ends held together with stitches"""
    T=tissue(W,H,31,(4,5),1.0); T=(0.35*T+0.65*np.array([170,96,112]))*0.62
    for y in range(H):
        for x in range(W): I[y0+y,x0+x]=np.clip(T[y,x],0,255)
    r=random.Random(3)
    def dendrites(cx,cy,ang0,ang1):
        for k in range(7):
            a=math.radians(r.uniform(ang0,ang1)); x,y=cx,cy; L=r.randint(10,22)
            for s in range(L):
                a+=r.uniform(-0.35,0.35); x+=math.cos(a); y+=math.sin(a)
                if not(0<=x<W and 0<=y<H): break
                I[y0+int(y),x0+int(x)]=(176,96,156) if s<L-4 else (150,80,134)
                if s==L//2 and r.random()<0.7:
                    b=a+r.choice((-0.8,0.8)); xx,yy=x,y
                    for _ in range(6): xx+=math.cos(b); yy+=math.sin(b); I[y0+int(yy)%H,x0+int(xx)%W]=(150,80,134)
    def body(cx,cy):
        for y in range(-10,11):
            for x in range(-11,12):
                rr=math.hypot(x/1.1,y)+math.sin(math.atan2(y,x)*5+cx)*0.7
                if rr<9: I[y0+cy+y,x0+cx+x]=(70,24,60) if rr>8 else (220,140,200) if (x+y)<-6 else (196,116,178)
        for y in range(-3,4):
            for x in range(-3,4):
                if x*x+y*y<10: I[y0+cy+y,x0+cx+x]=(110,40,100) if x*x+y*y>4 else (140,60,128)
    L=(26,H//2); R=(W-26,H//2+4); g0=W//2-5; g1=W//2+5
    dendrites(*L,100,260); dendrites(*R,-80,80)
    glow=(255,226,110) if joined else (226,170,206)
    def cord(a,b):
        a=(x0+a[0],y0+a[1]); b=(x0+b[0],y0+b[1])
        line(I,(a[0],a[1]-1),(b[0],b[1]-1),(80,30,70),6); line(I,a,b,glow,3); line(I,a,b,tuple(min(255,c+30) for c in glow),1)
    lm=(g0,int(L[1]+(R[1]-L[1])*0.45)); rm=(g1,int(L[1]+(R[1]-L[1])*0.55))
    cord(L,lm); cord(rm,R)
    if not joined:                                    # frayed ends
        for k in range(-2,3):
            line(I,(x0+lm[0],y0+lm[1]+1+k),(x0+lm[0]+2+abs(k),y0+lm[1]+1+k*2),(226,170,206)); line(I,(x0+rm[0],y0+rm[1]+1+k),(x0+rm[0]-2-abs(k),y0+rm[1]+1+k*2),(226,170,206))
    else:
        cord(lm,rm)
        for k in range(5):                             # a signal running along it
            x=L[0]+12+k*20; y=int(L[1]+(R[1]-L[1])*(x-L[0])/(R[0]-L[0]))
            rect(I,x0+x-1,y0+y-1,3,4,(255,255,210))
    body(*L); body(*R)
    TH=(30,34,84); TL=(120,130,200)
    cy=lambda x: int(L[1]+(R[1]-L[1])*(x-L[0])/(R[0]-L[0]))
    spots=[g0-4+i*4 for i in range(5)]
    for i,x in enumerate(spots):                       # each stitch: an X of dark thread wrapped over the join
        X=x0+x; Y=y0+cy(x)
        if i<stitches:
            line(I,(X-2,Y-4),(X+2,Y+4),TH); line(I,(X+2,Y-4),(X-2,Y+4),TH)
            I[Y-4,X-2]=TL; I[Y-4,X+2]=TL; I[Y+4,X-2]=TH; I[Y+4,X+2]=TH
    nx=spots[min(stitches,4)]
    return (x0+nx,y0+cy(nx)),(x0+nx+6,y0+cy(nx)-5)

def pips(I,x,y,done,total=5):
    for i in range(total):
        inset(I,x+i*10,y,9,9,(70,70,70) if i>=done else (60,64,120))
        if i<done: line(I,(x+i*10+2,y+2),(x+i*10+6,y+6),(200,206,250)); line(I,(x+i*10+6,y+2),(x+i*10+2,y+6),(200,206,250))

def screen(state):
    W,H=256,212; I=canvas(W,H); rect(I,0,0,W,H,(16,16,20))
    panel(I,4,4,248,204)
    text(I,'Operating Table',12,10)
    prof=1 if state=='done' else 0
    inset(I,230,6,18,18,(60,60,60))                  # whose head it is
    V=np.array(Image.open('/home/claude/repo/bta-villagers/src/main/resources/assets/btavillagers/textures/entity/villager/%d.png'%prof).convert('RGB'))
    for yy in range(8):
        for xx in range(8): rect(I,231+xx*2,7+yy*2,2,2,V[8+yy,8+xx])
    bpm={'pick':70,'stitch':104,'done':66}[state]
    inset(I,188,8,40,14,(8,14,10)); prev=None
    for xx in range(36):
        t=(xx*bpm/60.0)%22; yy=8+10-(6 if 6<t<7 else -2 if 7<t<8 else 1 if 9<t<11 else 0)
        if prev is not None:
            for k in range(min(prev,yy),max(prev,yy)+1): I[k,190+xx]=(80,255,120)
        prev=yy
    text(I,'%d bpm'%bpm,184-tw('%d bpm'%bpm),11,(40,110,40) if bpm<100 else (170,120,20))
    MX,MY,MW,MH=56,24,144,124
    inset(I,MX-2,MY-2,MW+4,MH+4,(30,10,12))
    if state=='pick':
        frays=[((44,22),(64,30)),((28,62),(40,80)),((96,70),(112,58)),((80,96),(98,104))]
        whole_brain(I,MX,MY,MW,MH,frays,sel=0)
        lp=(MX+14,MY+92); rp=(MX+MW-14,MY+96)
        hand(I,lp,(0.86,-0.5),+1,lambda: forceps(I,lp,(MX+40,MY+30)))
        hand(I,rp,(-0.86,-0.5),-1,lambda: needle(I,rp,(MX+MW-30,MY+78),None))
        text(I,'Front lobe: their trade.',W//2-tw('Front lobe: their trade.')//2,MY+MH+6)
        text(I,'Pick a frayed link to stitch.',W//2-tw('Pick a frayed link to stitch.')//2,MY+MH+18,(90,90,90))
        pips(I,W//2-25,MY+MH+32,0)
    else:
        n=3 if state=='stitch' else 5
        a,b=closeup(I,MX,MY,MW,MH,n,joined=(state=='done'))
        if state=='stitch':
            tip=b
            lp=(MX+20,MY+96); rp=(MX+MW-18,MY+100)
            hand(I,lp,(0.86,-0.5),+1,lambda: forceps(I,lp,(a[0]-7,a[1]+2)))
            hand(I,rp,(-0.86,-0.5),-1,lambda: needle(I,rp,tip,(a[0]-2,a[1]-4)))
            for t in range(0,360,45):                  # where the next stitch goes
                x=int(a[0]+math.cos(math.radians(t))*4); y=int(a[1]+math.sin(math.radians(t))*4); I[y,x]=(255,255,255)
            text(I,'Stitch the cord back together.',W//2-tw('Stitch the cord back together.')//2,MY+MH+6)
            inset(I,W//2-50,MY+MH+19,100,8,(40,40,40)); rect(I,W//2+4,MY+MH+20,16,6,(70,170,80)); rect(I,W//2+10,MY+MH+18,2,10,(255,255,255))
            pips(I,W//2-25,MY+MH+32,n)
        else:
            lp=(MX+10,MY+104); rp=(MX+MW-10,MY+106)
            hand(I,lp,(0.86,-0.5),+1,lambda: forceps(I,lp,(MX+26,MY+92)))
            hand(I,rp,(-0.86,-0.5),-1,lambda: needle(I,rp,(MX+MW-24,MY+96),None))
            s='Farmer  >  Librarian'
            text(I,'The link holds.',W//2-tw('The link holds.')//2,MY+MH+6,(40,110,40))
            text(I,s,W//2-tw(s)//2,MY+MH+18)
            pips(I,W//2-25,MY+MH+32,5)
    return Image.fromarray(I).resize((W*S,H*S),Image.NEAREST)

ims=[screen(s) for s in ('pick','stitch','done')]
sheet=Image.new('RGB',(ims[0].width*3+40,ims[0].height),(10,10,12))
for i,im in enumerate(ims): sheet.paste(im,(i*(ims[0].width+20),0))
sheet.save('/home/claude/out/surgery_hands.png'); print(sheet.size)
