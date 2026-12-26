"""Shared, padded per-face UV atlas. All patterns are generated in model space."""
import numpy as np
from PIL import Image,ImageDraw
import math
palette={
 'snow':'d4d8cb','white':'eef0e2','shade':'9faea3','green':'545f48','olive':'747d5e',
 'edge':'778479','gun':'303940','black':'192228','metal':'54616a','nickel':'a2acac',
 'wood':'a56235','wood2':'76452a','leather':'663e2f','red':'ac3128','tip':'d94b32',
 'brass':'bf8650','glass':'2b4859','light':'ffe3a1','rubber':'242b2b','rust':'804837',
 'star':'d4d8cb','panel':'b9c5bd','dash':'233139','ice':'c7d4d4','vent':'434d4a'}
N=1024
atlas=Image.new('RGB',(N,N),'#20252a')
cache={}; skyline=np.zeros(N,dtype=int)
rng=np.random.default_rng(26042)
def rgb(name):return np.array(list(bytes.fromhex(palette[name])))
def dial(tile,name):
    draw=ImageDraw.Draw(tile)
    ivory='#fff3cb'
    glyphs=dict(zip('0123456789KM/HPSNEW%',[
        '75557','26227','71747','71717','55711','74717','74757','71111','75757','75717',
        '55655','57755','11244','55755','75744','74717','57775','74647','55575','51245']))
    def label(x,y,text,color=ivory):
        x,y=round(x)-4*len(text)+1,round(y)-5
        for i,ch in enumerate(text):
            for j,row in enumerate(glyphs[ch]):
                for k in range(3):
                    if int(row)&(4>>k):
                        u,v=x+i*8+k*2,y+2*j
                        draw.rectangle((u,v,u+1,v+1),fill=color)
    def point(deg,r):
        a=math.radians(deg)
        return (47.5+r*math.sin(a),47.5-r*math.cos(a))
    draw.ellipse((0,0,95,95),fill='#101719',outline='#68726c',width=3)
    draw.ellipse((7,7,88,88),outline='#435053')
    if name=='course':
        for i in range(36):
            draw.line((point(i*10,41),point(i*10,35 if i%3==0 else 38)),ivory,2)
        for i,rows in enumerate(((17,25,21,19,17),(31,16,30,16,31),(31,16,31,1,31),(17,17,21,21,10))):
            x,y=map(round,point(i*90,26))
            for j,row in enumerate(rows):
                for k in range(5):
                    if row&(16>>k):
                        u,v=x-5+k*2,y-5+j*2
                        draw.rectangle((u,v,u+1,v+1),fill='#ff6849' if i==0 else ivory)
    else:
        speed=name=='speed'
        count=32 if speed else 20
        for i in range(count+1):
            a=-120+240*i/count
            color='#ff6544' if (i>=28 if speed else i<=4) else ivory
            draw.line((point(a,41),point(a,33 if i%4==0 else 37)),color,2)
            if i%(8 if speed else 4)==0:label(*point(a,24),str(int(i*(2.5 if speed else 5))))
        label(48,74,'KM/H' if speed else 'HP%','#e0bf83')

def tile(name,w,h):
    w,h=max(2,round(3*w)),max(2,round(3*h))
    if name=='star':w=h=48
    instrument=name in ('speed','course','hull')
    if instrument:w=h=96
    key=name,w,h
    if key in cache:return cache[key]
    heights=np.lib.stride_tricks.sliding_window_view(skyline,w+4).max(axis=1)
    left=int(heights.argmin());base=int(heights[left])
    assert base+h+4<=N,(base,w,h)
    skyline[left:left+w+4]=base+h+4
    y,x=np.mgrid[:h,:w]
    dist=np.minimum.reduce([x,y,w-1-x,h-1-y])
    noise=rng.normal(0,3.8,(h,w))
    def grain(k):
        return rng.normal(size=(1+h//k,1+w//k))[y//k,x//k]
    weather=grain(3)*.65+grain(8)*.48+grain(2)*.45
    a=np.full((h,w,3),rgb('gun' if instrument else name),dtype=float)
    a+=(noise+weather*3.1)[...,None]
    if name in ('snow','white','panel','shade','star','green','olive','edge','ice'):
        # Worn whitewash exposes original field paint and tiny flecks of steel.
        chip=(weather+noise*.07+np.where(dist<1,1.25,0)>2.35)
        a[chip]=rgb('green' if name in ('snow','white','star','panel','ice') else 'metal')+noise[chip,None]
        if min(w,h)>10:
            a-=np.maximum(0,(y/h-.6)*26)[...,None]
            a+=np.where(dist==0,-17,np.where(dist==1,8,0))[...,None]
            for i in range(w//9):
                u=int(rng.integers(1,w-1));v=int(rng.integers(1,h-1))
                a[v:v+int(rng.integers(2,10)),u]*=.86
    elif name in ('wood','wood2','leather'):
        a+=(9*np.sin(x*.8+np.sin(.12*y))+grain(4)*3)[...,None]
        a[dist==0]*=.8
    elif name=='glass':
        t=y/h
        a[:]=rgb('glass')+np.stack([t*18,t*27,t*33],axis=2)
        a[(x+y*.6)%33<4]+=22
        a[(x+y*.6)%33<1]+=25
        a[dist==0]=rgb('black')
        a[(y==h-2)|(y==1)]=rgb('metal')
    elif name=='light':
        a+=np.where(x%3==0,-25,0)[...,None]
        a[(x<w*.45)&(y<h*.4)]=[255,250,214]
    else:
        a[0]+=15;a[-1]*=.77
        if w>3:a[:,0]+=8
    tile=Image.fromarray(np.uint8(a.clip(0,255)))
    if name=='star':
        draw=ImageDraw.Draw(tile)
        for radius,fill in [(23,'#702e25'),(21,'#c83528')]:
            draw.polygon([(24+math.sin(i*math.pi/5)*radius*(.43 if i%2 else 1),
                           25-math.cos(i*math.pi/5)*radius*(.43 if i%2 else 1)) for i in range(10)],fill)
        for _ in range(42):
            p=tuple(rng.integers(5,43,2))
            if tile.getpixel(p)[1]<90:draw.point(p,'#aa4b35' if rng.random()<.8 else '#dcd6c4')
    if instrument:dial(tile,name)
    atlas.paste(Image.fromarray(np.pad(np.array(tile),((2,2),(2,2),(0,0)),mode='edge')),(left,base))
    cache[key]=left+2,base+2,w,h
    return cache[key]
