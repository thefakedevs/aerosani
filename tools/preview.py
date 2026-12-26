"""Orthographic checks of the Bedrock geometry from four sides."""
import numpy as np
from PIL import Image
from model import atlas,solids,root,assets,math
texture=np.asarray(atlas)
def R(axis,a):
    r=np.eye(3);i=(axis+1)%3;j=(axis+2)%3
    c,s=math.cos(math.radians(a)),math.sin(math.radians(a))
    r[i,i]=r[j,j]=c;r[i,j]=-s;r[j,i]=s
    return r
def render(angle,elev=15,scale=16):
    W,H=1600,1100
    view=R(0,-elev)@R(1,angle)
    cols=np.zeros((H,W,4),dtype=np.uint8)
    depth=np.full((H,W),np.inf)
    for a,size,p,rot,rect in solids:
        x,y,z=rot;rot=R(2,z)@R(1,y)@R(0,x)
        corners=np.array([[a[i]+size[i]*((k>>i)&1) for i in range(3)] for k in range(8)])
        q=((corners-p)@rot.T+p-[0,21,-4])@view.T
        q=q*[scale,-scale,scale]+[W/2,H/2,0]
        for axis in range(3):
            for high in [0,1]:
                n=view@rot[:,axis]*(high*2-1)
                if n[2]>=-1e-5:continue
                k=high<<axis;o=q[k];u=q[k^(1<<((axis+1)%3))]-o;v=q[k^(1<<((axis+2)%3))]-o
                points=[o,o+u,o+v,o+u+v]
                l,t=np.maximum(np.floor(np.min(points,0)[:2]).astype(int),0)
                r,d=np.minimum(np.ceil(np.max(points,0)[:2]).astype(int),[W,H])
                if l>=r or t>=d:continue
                Y,X=np.mgrid[t:d,l:r];dx=X-o[0];dy=Y-o[1];det=u[0]*v[1]-v[0]*u[1]
                f=(dx*v[1]-dy*v[0])/det;g=(dy*u[0]-dx*u[1])/det
                zz=o[2]+u[2]*f+v[2]*g
                dep=depth[t:d,l:r];mask=(zz<dep)&(f>=0)&(g>=0)&(f<=1)&(g<=1)
                if not np.any(mask):continue
                dep[mask]=zz[mask]
                shade=.78+.36*np.dot(n,[-.42,.78,-.44])
                face=[['west','east'],['down','up'],['north','south']][axis][high]
                x0,y0,x1,y1=rect[face]['uv']
                s,tv=(g,f) if axis!=2 else (f,g)
                tx=x0+np.minimum(x1-x0-1,(s[mask]*(x1-x0)).astype(int))
                ty=y0+np.minimum(y1-y0-1,((1-tv[mask])*(y1-y0)).astype(int))
                cols[t:d,l:r,:3][mask]=np.clip(texture[ty,tx]*shade,0,255);cols[t:d,l:r,3][mask]=255
    return Image.fromarray(cols)
def bg(image):
    out=Image.new('RGB',image.size,(36,47,54));out.paste(image,mask=image.getchannel('A'));return out
front=render(-49)
bg(front).save(root/'model/preview.png')
icon=Image.new('RGBA',(1600,1600));icon.paste(front,(0,250))
icon.resize((64,64),Image.Resampling.LANCZOS).save(assets/'textures/item/nkl_26.png')
# SBW draws VehicleIcon at 32 x 8. Align details to the final HUD pixel grid.
profile=[
    '       ###      ',
    '   #######     #',
    '    ########   #',
    '   #  ###### # #',
    '  ########## ###',
    ' ############  #',
    '   #      #    #',
    '######  ######  ',
]
hud=Image.new('RGBA',(32,8))
for y,row in enumerate(profile):
    for x,pixel in enumerate(row):
        if pixel=='#':hud.putpixel((8+x,y),(255,255,255,255))
path=assets/'textures/vehicle_icon/nkl_26_icon.png'
path.parent.mkdir(parents=True,exist_ok=True)
hud.resize((256,64),Image.Resampling.NEAREST).save(path)
sheet=Image.new('RGB',(1600,1100))
for i,im in enumerate([front,render(131),render(90,3),render(20,35,13.7)]):
    sheet.paste(bg(im).resize((800,550),Image.Resampling.LANCZOS),(800*(i%2),550*(i//2)))
sheet.save(root/'model/views.png')
