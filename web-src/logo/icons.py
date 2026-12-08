import numpy as np, os
from PIL import Image, ImageDraw
R='/home/claude/taqti-repo/app/src/main/res/'
logo=Image.open('logo_full.png')   # 492x792
def grad(n):
    y,x=np.mgrid[0:n,0:n]/(n-1); t=(x+y)/2
    c0=np.array([254,254,254.]);c1=np.array([212,216,222.])
    return Image.fromarray((c0+(c1-c0)*t[...,None]).astype(np.uint8),'RGB').convert('RGBA')
def place(canvas,frac):
    n=canvas.size[0]; h=int(n*frac); w=int(h*logo.size[0]/logo.size[1])
    l=logo.resize((w,h),Image.LANCZOS); canvas.alpha_composite(l,((n-w)//2,(n-h)//2)); return canvas
# adaptive layers (432px = 108dp @ xxxhdpi); safe zone 66% -> logo height 0.60
fg=place(Image.new('RGBA',(432,432),(0,0,0,0)),0.60)
os.makedirs(R+'drawable-nodpi',exist_ok=True)
fg.save(R+'drawable-nodpi/ic_launcher_foreground.png',optimize=True)
bgimg=grad(432); bgimg.save(R+'drawable-nodpi/ic_launcher_background.png',optimize=True)
mono=Image.new('RGBA',(432,432),(0,0,0,0)); m=place(Image.new('RGBA',(432,432),(0,0,0,0)),0.60)
arr=np.array(m); arr[...,:3]=0; Image.fromarray(arr,'RGBA').save(R+'drawable-nodpi/ic_launcher_monochrome.png',optimize=True)
# legacy
sizes={'mdpi':48,'hdpi':72,'xhdpi':96,'xxhdpi':144,'xxxhdpi':192}
for d,s in sizes.items():
    S=s*4
    base=grad(S); place(base,0.66)
    sq=base.resize((s,s),Image.LANCZOS)
    mask=Image.new('L',(S,S),0); ImageDraw.Draw(mask).rounded_rectangle((0,0,S-1,S-1),radius=int(S*0.22),fill=255)
    out=Image.new('RGBA',(S,S),(0,0,0,0)); out.paste(base,(0,0),mask); out.resize((s,s),Image.LANCZOS).save(R+f'mipmap-{d}/ic_launcher.png',optimize=True)
    mk=Image.new('L',(S,S),0); ImageDraw.Draw(mk).ellipse((0,0,S-1,S-1),fill=255)
    b2=grad(S); place(b2,0.60)
    o2=Image.new('RGBA',(S,S),(0,0,0,0)); o2.paste(b2,(0,0),mk); o2.resize((s,s),Image.LANCZOS).save(R+f'mipmap-{d}/ic_launcher_round.png',optimize=True)
open(R+'drawable/ic_launcher_foreground.xml','w').write('')  # placeholder removed below
os.remove(R+'drawable/ic_launcher_foreground.xml'); os.remove(R+'drawable/ic_launcher_background.xml')
adapt='''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
'''
for n in ('ic_launcher.xml','ic_launcher_round.xml'): open(R+'mipmap-anydpi-v26/'+n,'w').write(adapt)
# preview
pv=Image.new('RGBA',(432*2+30,432),(60,60,70,255)); pv.alpha_composite(bgimg,(0,0)); pv.alpha_composite(fg,(0,0)); pv.alpha_composite(Image.open(R+'mipmap-xxxhdpi/ic_launcher.png').resize((432,432)),(462,0)); pv.save('prev_icon.png')
print('ok')
