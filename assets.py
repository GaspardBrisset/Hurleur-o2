import numpy as np, wave
from PIL import Image, ImageDraw, ImageChops
sr=32000; T=3.2; N=int(sr*T); t=np.arange(N)/sr
# sirène : balayage 1,1-3,4 kHz, zone où un haut-parleur de téléphone est le plus fort
f=2250+1150*np.sin(2*np.pi*t/0.8-np.pi/2)
ph=2*np.pi*np.cumsum(f)/sr; ph*=(2*np.pi*round(ph[-1]/(2*np.pi)))/ph[-1]
s=np.tanh(3*np.sin(ph)+.6*np.sin(2*ph)); s=s/abs(s).max()*.95
w=wave.open('res/raw/sirene.wav','wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(sr); w.writeframes((s*32767).astype('<i2').tobytes())
# Logo : une lune qui crie (même géométrie que Logo.java, grille de 100)
def logo(S,size,color,bg=None):
    k=size/100; o=(S-size)/2; X=lambda v:o+v*k
    m=Image.new('L',(S,S)); d=ImageDraw.Draw(m)
    d.ellipse([X(10),X(24),X(70),X(84)],fill=255); d.ellipse([X(27),X(15),X(79),X(67)],fill=0)
    for r in(12,26,40):
        cx,cy=50,46; w=7
        d.arc([X(cx-r-w/2),X(cy-r-w/2),X(cx+r+w/2),X(cy+r+w/2)],-75,-1,fill=255,width=int(w*k))
        import math
        for a in(-75,-1):
            x=cx+r*math.cos(math.radians(a)); y=cy+r*math.sin(math.radians(a)); d.ellipse([X(x-w/2),X(y-w/2),X(x+w/2),X(y+w/2)],fill=255)
    i=Image.new('RGBA',(S,S)); i.paste(Image.new('RGBA',(S,S),color),(0,0),m)
    if bg:
        b=Image.new('RGBA',(S,S)); ImageDraw.Draw(b).rounded_rectangle([0,0,S-1,S-1],S*.22,fill=bg); b.alpha_composite(i); return b
    return i
logo(1024,760,'#E9A766','#171923').resize((192,192),3).save('res/mipmap-xxhdpi/icon.png')
logo(1296,620,'#E9A766').resize((432,432),3).save('res/drawable/icon_fg.png')
logo(1024,1000,'white').resize((96,96),3).save('res/drawable/ic_stat.png')
