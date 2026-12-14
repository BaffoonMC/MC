"""Operating table: the procedure choice, and the transorbital route - a pick in above the eye, a mallet, a sweep."""
import numpy as np, math, random
from PIL import Image
src=open('/tmp/death/surgery_hands.py').read()
HK=0.9
exec(src[:src.index("def screen(state)")].replace("K=1.35","K=HK"))

WOOD=dict(hi=(170,124,76),base=(132,94,56),sh=(96,66,38),out=(46,30,18))
VSK=np.array([186,136,112]); VSK_D=np.array([150,104,84]); FLESH=np.array([120,44,48]); BONE_C=np.array([222,212,186])
def pick_icon():
    A=np.zeros((16,16,4),np.uint8)
    for i in range(11): A[13-i,2+i]=(200,206,216,255); A[12-i,2+i]=(236,240,246,255) if i>2 else (200,206,216,255)
    for (x,y) in ((1,14),(2,14),(1,13),(2,13),(3,13),(2,12),(0,15),(1,15)): A[y,x]=(120,124,134,255)
    A[2,13]=(250,250,255,255); return A
def mallet_icon():
    A=np.zeros((16,16,4),np.uint8)
    for i in range(9): A[14-i,3+i]=(110,72,40,255); A[13-i,3+i]=(140,98,58,255)
    for y in range(1,7):
        for x in range(8,15): A[y,x]=(150,108,64,255) if (x+y)%3 else (120,84,48,255)
    A[1,8:15]=(176,132,84,255); A[6,8:15]=(90,60,34,255); return A
PICK=pick_icon(); MALLET=mallet_icon()

def crosssec(I,x0,y0,W,H,depth=0.0,sweep=(),cut=0,bruise=False,too_deep=False):
    """a villager's head, cut down the middle, facing left: skin, bone, the brain with its front lobe lit, the eye, the long nose"""
    rect(I,x0,y0,W,H,(24,10,14))
    T=tissue(W,H,7,(9,11))
    hx0,hx1,hy0,hy1=74,150,8,112                                     # the head
    for y in range(H):
        for x in range(W):
            if hx0<=x<hx1 and hy0<=y<hy1:
                e=min(x-hx0,hx1-1-x,y-hy0,hy1-1-y)
                if e<3: c=VSK if e>0 else VSK_D*0.7                    # skin
                elif e<7 and y<80: c=BONE_C*(0.9 if (x+y)%4 else 0.8)   # the skull, round the brain
                elif y<78 and x>=hx0+7: c=T[y,x]*(np.array([1.06,1.0,0.84]) if x<hx0+30 else np.array([0.94,0.98,1.06]))  # front lobe warm
                else: c=np.array([150,100,84])*(0.92 if (x*3+y)%5 else 0.84)*(1-0.25*((y-80)/32.0))   # below: the face and jaw, cut
                if hx0+7<=x<hx1-7 and 74<=y<80: c=BONE_C*0.85          # the floor of the skull
                I[y0+y,x0+x]=np.clip(c,0,255)
    for x in range(hx0+30,hx0+32):                                    # faint line where the front lobe ends
        for y in range(hy0+7,74,2): I[y0+y,x0+x]=(I[y0+y,x0+x]*0.75).astype(np.uint8)
    for y in range(36,46):                                            # the core, deep in the middle
        for x in range(114,126):
            if (x-120)**2+((y-41)*1.2)**2<26: I[y0+y,x0+x]=(150,30,36) if (x+y)%2 else (124,20,28)
    rect(I,x0+hx0-6,y0+44,16,4,(52,34,24))                            # the brow, jutting
    rect(I,x0+hx0-4,y0+48,6,9,(230,226,218)); rect(I,x0+hx0-4,y0+50,2,5,(46,120,60))   # the eye: white, the green at the front
    if bruise: rect(I,x0+hx0-5,y0+47,8,12,(70,40,80)); rect(I,x0+hx0-4,y0+49,6,7,(230,226,218)); rect(I,x0+hx0-4,y0+50,2,5,(46,120,60))
    rect(I,x0+hx0-1,y0+46,4,14,(BONE_C*0.8).astype(int))              # the socket's bone, behind the eye
    for y in range(60,92):                                            # the long nose
        for x in range(hx0-18,hx0):
            e=min(x-(hx0-18),hx0-1-x,y-60,91-y)
            I[y0+y,x0+x]=VSK_D*0.7 if e==0 else VSK*(0.92 if (x+y)%4 else 0.86)
    rect(I,x0+hx0,y0+98,6,2,(80,50,40))                                # mouth
    links=[((84,30),(96,22)),((82,44),(98,40)),((86,58),(100,62)),((92,16),(102,30))]
    for i,(a,b) in enumerate(links):                                  # the front lobe's links to the rest: these get cut
        col=(255,220,90) if i>=cut else (120,30,30)
        line(I,(x0+a[0],y0+a[1]),(x0+b[0],y0+b[1]),col)
        if i<cut: I[y0+(a[1]+b[1])//2,x0+(a[0]+b[0])//2]=(24,10,14)
    E=np.array([hx0+2.0,47.0])                                        # in over the eye, under the brow
    dirn=np.array([1.0,-0.36]); dirn/=np.linalg.norm(dirn)
    for ang in sweep:                                                 # ghosts of the sweep
        a=math.radians(ang); d2=np.array([dirn[0]*math.cos(a)-dirn[1]*math.sin(a),dirn[0]*math.sin(a)+dirn[1]*math.cos(a)])
        tip=E+d2*(14+30*depth); line(I,(x0+E[0],y0+E[1]),(x0+tip[0],y0+tip[1]),(150,156,170))
    tip=E+dirn*(14+30*depth)
    if too_deep: tip=E+dirn*52
    back=E-dirn*46
    line(I,(x0+back[0],y0+back[1]),(x0+tip[0],y0+tip[1]),(60,62,72),2); line(I,(x0+back[0],y0+back[1]),(x0+tip[0],y0+tip[1]),(214,220,230))
    cap(I,(x0+back[0]-dirn[0]*4,y0+back[1]-dirn[1]*4),(x0+back[0]+dirn[0]*3,y0+back[1]+dirn[1]*3),2.6,STEEL)   # the pick's heel, for the mallet
    for k in range(3): I[y0+int(E[1])+2+k*2,x0+int(E[0])-1]=(130,20,24)    # a little blood from the lid
    if too_deep:
        for (dx,dy) in ((0,0),(1,1),(-1,2),(2,-1)): rect(I,x0+int(tip[0])+dx-1,y0+int(tip[1])+dy-1,3,3,(90,8,12))
    return np.array([x0+back[0],y0+back[1]]),dirn

def gauge(I,x,y,h,val,lo,hi,label):
    """the depth: a column, a green band where it must stop, the pick's tip on it"""
    inset(I,x,y,12,h,(30,30,30))
    rect(I,x+1,y+1+int((h-2)*lo),10,int((h-2)*(hi-lo)),(60,150,70))
    for k in range(0,h,8): rect(I,x+1,y+k,3,1,(120,120,120))
    yy=y+1+int((h-2)*val); rect(I,x-2,yy,16,2,(255,255,255))
    text(I,label,x+6-tw(label)//2,y+h+3,(64,64,64))

def arc(I,cx,cy,r,ang,lim):
    for t in range(-60,61,3):
        a=math.radians(t-90); I[int(cy+math.sin(a)*r),int(cx+math.cos(a)*r)]=(60,150,70) if abs(t)<=lim else (90,90,90)
    a=math.radians(ang-90); line(I,(cx,cy),(cx+math.cos(a)*(r-2),cy+math.sin(a)*(r-2)),(255,255,255))
    rect(I,cx-1,cy-1,3,3,(40,40,40))

def mallet_tool(I,hand_at,head_at):
    cap(I,hand_at,head_at,1.6,WOOD)
    d=np.subtract(head_at,hand_at); d=d/np.linalg.norm(d); n=np.array([-d[1],d[0]])
    cap(I,tuple(np.array(head_at)+n*6),tuple(np.array(head_at)-n*6),4.2,WOOD)

def header(I,title,bpm,prof=0,eyes=None):
    panel(I,4,4,248,204); text(I,title,12,10)
    inset(I,230,6,18,18,(60,60,60))
    V=np.array(Image.open('/home/claude/repo/bta-villagers/src/main/resources/assets/btavillagers/textures/entity/villager/%d.png'%prof).convert('RGB'))
    F=V[8:16,8:16].copy()
    if eyes=='bruised': F[3:6,0:3]=(70,40,80); F[3:6,5:8]=(70,40,80); F[4,1]=(240,240,236); F[4,6]=(240,240,236); F[4,2]=(46,120,60); F[4,5]=(46,120,60)
    if eyes=='dead': F[4,1:3]=(20,20,20); F[4,5:7]=(20,20,20)
    for yy in range(8):
        for xx in range(8): rect(I,231+xx*2,7+yy*2,2,2,F[yy,xx])
    inset(I,188,8,40,14,(8,14,10)); prev=None; col=(80,255,120) if bpm>0 else (255,70,60)
    for xx in range(36):
        t=(xx*max(bpm,1)/60.0)%22; yy=8+10-((6 if 6<t<7 else -2 if 7<t<8 else 1 if 9<t<11 else 0) if bpm>0 else 0)
        if prev is not None:
            for k in range(min(prev,yy),max(prev,yy)+1): I[k,190+xx]=col
        prev=yy
    s='%d bpm'%bpm if bpm>0 else 'flat'
    text(I,s,184-tw(s),11,(40,110,40) if 0<bpm<100 else (170,120,20) if bpm>0 else (170,30,30))

def choose():
    W,H=256,212; I=canvas(W,H); rect(I,0,0,W,H,(16,16,20)); header(I,'Operating Table',72)
    for k,(icon,icon2,name,need,res,risk) in enumerate((
        (SAW,SPOOL,'Open the skull',['Saw, scalpel, forceps,','needle and thread'],['You choose what changes:','trade, temper, memory'],'Slow. Miss and cut the core.'),
        (PICK,MALLET,'Through the eye',['Ice pick and mallet'],['Always the same: Hollow','calm, tireless, no trades'],'Quick. Too deep and it dies.'))):
        y=26+k*86
        inset(I,12,y,232,80,(150,150,150) if k==1 else (139,139,139))
        if k==1:                                                       # this one's picked
            rect(I,11,y-1,234,1,(255,255,255)); rect(I,11,y+80,234,1,(255,255,255)); rect(I,11,y-1,1,82,(255,255,255)); rect(I,244,y-1,1,82,(255,255,255))
        slot(I,18,y+6); sprite(I,19,y+7,icon); slot(I,18,y+26); sprite(I,19,y+27,icon2)
        text(I,name,44,y+6,(255,255,255) if k==1 else (40,40,40))
        text(I,'Needs:',44,y+20,(80,80,80));
        for i,l in enumerate(need): text(I,l,84,y+20+i*10,(40,40,40))
        text(I,'Does:',44,y+42,(80,80,80))
        for i,l in enumerate(res): text(I,l,84,y+42+i*10,(40,40,40))
        text(I,risk,44,y+64,(150,30,30))
    text(I,'Sedative: 1   Gloves: on',12,200-6,(40,110,40))
    return I

def tap():
    W,H=256,212; I=canvas(W,H); rect(I,0,0,W,H,(16,16,20)); header(I,'Through the eye',96)
    MX,MY,MW,MH=24,26,160,124; inset(I,MX-2,MY-2,MW+4,MH+4,(24,10,14))
    heel,d=crosssec(I,MX,MY,MW,MH,depth=0.55,cut=0)
    st=heel+d*18; hand(I,(st[0],st[1]+2),(0.95,-0.32),+1,lambda: None)      # left hand steadies the pick
    mh=(MX+6,MY+104); mallet_tool(I,mh,(heel[0]-6,heel[1]+2)); hand(I,mh,(0.45,-0.9),+1,lambda: None)
    for k,(dx,dy) in enumerate(((-12,-4),(-14,2),(-10,8))): line(I,(heel[0]+dx,heel[1]+dy),(heel[0]+dx-4,heel[1]+dy),(255,255,255))   # the knock
    gauge(I,204,30,100,0.55,0.48,0.66,'Depth')
    text(I,'Tap the mallet. Stop in the green.',W//2-tw('Tap the mallet. Stop in the green.')//2,MY+MH+8)
    pips(I,W//2-25,MY+MH+22,3)
    return I

def sweep():
    W,H=256,212; I=canvas(W,H); rect(I,0,0,W,H,(16,16,20)); header(I,'Through the eye',88)
    MX,MY,MW,MH=24,26,160,124; inset(I,MX-2,MY-2,MW+4,MH+4,(24,10,14))
    heel,d=crosssec(I,MX,MY,MW,MH,depth=0.6,sweep=(-20,20),cut=3)
    st=heel+d*18; hand(I,(st[0],st[1]+2),(0.95,-0.32),+1,lambda: None)
    arc(I,214,92,26,-14,20)
    text(I,'Sweep',214-tw('Sweep')//2,100,(64,64,64))
    text(I,'Cut: 3/4',214-tw('Cut: 3/4')//2,112,(150,30,30))
    text(I,'Swing it in, then out. Keep to the green.',W//2-tw('Swing it in, then out. Keep to the green.')//2,MY+MH+8)
    return I

def result():
    W,H=256,212; I=canvas(W,H); rect(I,0,0,W,H,(16,16,20)); header(I,'Operating Table',58,eyes='bruised')
    inset(I,14,28,62,74,(60,60,60))
    V=np.array(Image.open('/home/claude/repo/bta-villagers/src/main/resources/assets/btavillagers/textures/entity/villager/0.png').convert('RGB'))
    F=V[8:18,8:16].copy(); F[3:6,0:3]=(70,40,80); F[3:6,5:8]=(70,40,80); F[4,1]=(240,240,236); F[4,6]=(240,240,236); F[4,2]=(46,120,60); F[4,5]=(46,120,60)
    F[4,2]=(30,30,30); F[4,5]=(30,30,30)                              # pupils gone wide and flat
    for yy in range(10):
        for xx in range(8): rect(I,15+xx*7,29+yy*7,7,7,F[yy,xx])
    text(I,'Farmer',86,30); text(I,'Hollow',86,42,(110,60,130))
    for i,(l,c) in enumerate((('+ Never runs, never panics',(40,110,40)),('+ Works day and night',(40,110,40)),('+ Follows you if led',(40,110,40)),
                              ('- Will not trade',(150,30,30)),('- Bruised eyes, a week',(150,30,30)))):
        text(I,l,86,58+i*10,c)
    inset(I,14,112,228,82,(139,139,139))
    text(I,'Went wrong?',20,117,(40,40,40))
    for i,l in enumerate(('Too deep: into the core. It dies.','Swept too wide: blind in that eye.','Not deep enough: nothing changes,','  and it remembers you did it.')):
        text(I,l,20,130+i*12,(60,60,60) if i<3 else (110,40,40))
    return I

def deep():
    W,H=256,212; I=canvas(W,H); rect(I,0,0,W,H,(16,16,20)); header(I,'Through the eye',0,eyes='dead')
    MX,MY,MW,MH=24,26,160,124; inset(I,MX-2,MY-2,MW+4,MH+4,(24,10,14))
    heel,d=crosssec(I,MX,MY,MW,MH,depth=1.0,too_deep=True,cut=1)
    st=heel+d*18; hand(I,(st[0],st[1]+2),(0.95,-0.32),+1,lambda: None)
    gauge(I,204,30,100,0.95,0.48,0.66,'Depth')
    text(I,'Too deep. You hit the core.',W//2-tw('Too deep. You hit the core.')//2,MY+MH+8,(150,20,20))
    return I

def guide():
    W,H=256,212; I=canvas(W,H); rect(I,0,0,W,H,(16,16,20)); panel(I,4,4,248,204); text(I,'How it goes',12,10)
    steps=[(SEDATIVE,'1  Sedate it','Use the sedative on a villager.'),(GLOVES,'2  Carry it, strap it','Sneak-click to lift; click the table.'),
           (GLOVES,'3  Gloves on','No gloves, no cutting.'),(PICK,'4  Pick a way in','The skull, or the eye.'),
           (SPOOL,'5  Operate','Before the sedative wears off.'),(SCALPEL,'6  It wakes','Bandaged, or bruised. Changed.')]
    for i,(ic,a,b) in enumerate(steps):
        y=26+i*29; slot(I,12,y); sprite(I,13,y+1,ic); text(I,a,36,y+1,(40,40,40)); text(I,b,36,y+11,(90,90,90))
    return I
ims=[Image.fromarray(f()).resize((256*3,212*3),Image.NEAREST) for f in (guide,choose,tap,sweep,result,deep)]
sheet=Image.new('RGB',(768*3+40,636*2+20),(10,10,12))
for i,im in enumerate(ims): sheet.paste(im,((i%3)*788,(i//3)*656))
sheet.save('/home/claude/out/surgery_transorbital.png'); print(sheet.size)
