"""The operating table's screen art, baked into GUI textures (no text - the game draws that): the opened skull
with its frayed links (pick), the close-up of one nerve to stitch (stitch), and the head cut in half for the
transorbital route without the pick (eye: the game draws the pick, at whatever depth you've tapped it to)."""
import numpy as np, math, random, os
from PIL import Image
src=open('/tmp/death/surgery_eye.py').read()
pre=src[:src.index("def choose():")]
pre=pre.replace("    tip=E+dirn*(14+30*depth)\n    if too_deep: tip=E+dirn*52\n    back=E-dirn*46\n",
                "    tip=E+dirn*(14+30*depth)\n    if too_deep: tip=E+dirn*52\n    back=E-dirn*46\n    if NOPICK: return np.array([x0+back[0],y0+back[1]]),dirn\n")
NOPICK=True
exec(pre)
OUT='/home/claude/repo/bta-villagers/src/main/resources/assets/btavillagers/textures/gui/'
def save(I,name,mask_bg=True):
    A=np.zeros((256,256,4),np.uint8); A[:I.shape[0],:I.shape[1],:3]=I; A[:I.shape[0],:I.shape[1],3]=255
    Image.fromarray(A).save(OUT+name)
def base():
    I=canvas(256,212); rect(I,0,0,256,212,(16,16,20)); panel(I,4,4,248,204); return I
HK=1.35
exec(open('/tmp/death/surgery_hands.py').read().split("def screen(state)")[0].split("def cap(")[0].split("STEEL=")[0])   # (palettes)
# --- the skull, opened: pick a frayed link
MX,MY,MW,MH=56,24,144,124
I=base(); inset(I,MX-2,MY-2,MW+4,MH+4,(30,10,12))
frays=[((44,22),(64,30)),((28,62),(40,80)),((96,70),(112,58)),((80,96),(98,104))]
whole_brain(I,MX,MY,MW,MH,frays,sel=-1)
lp=(MX+14,MY+92); rp=(MX+MW-14,MY+96)
hand(I,lp,(0.86,-0.5),+1,lambda: forceps(I,lp,(MX+40,MY+30)))
hand(I,rp,(-0.86,-0.5),-1,lambda: needle(I,rp,(MX+MW-30,MY+78),None))
save(I,'surgery_pick.png')
# --- one nerve, close up, cut: stitch it
I=base(); inset(I,MX-2,MY-2,MW+4,MH+4,(30,10,12))
a,b=closeup(I,MX,MY,MW,MH,0,joined=False)
lp=(MX+20,MY+96); rp=(MX+MW-18,MY+100)
hand(I,lp,(0.86,-0.5),+1,lambda: forceps(I,lp,(a[0]-7,a[1]+2)))
hand(I,rp,(-0.86,-0.5),-1,lambda: needle(I,rp,b,(a[0]-2,a[1]-4)))
save(I,'surgery_stitch.png')
# --- the head, cut in half: in through the eye
HK=0.9
EX,EY,EW,EH=24,26,160,124
I=base(); inset(I,EX-2,EY-2,EW+4,EH+4,(24,10,14))
heel,d=crosssec(I,EX,EY,EW,EH,depth=0.0)
mh=(EX+6,EY+104); mallet_tool(I,mh,(heel[0]-6,heel[1]+2)); hand(I,mh,(0.45,-0.9),+1,lambda: None)
save(I,'surgery_eye.png')
print('heel',heel,'dir',d)
