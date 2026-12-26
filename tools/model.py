"""Original NKL-26. Coordinates in sixteenths of a block; nose faces -Z."""
from pathlib import Path
import base64,json,math,uuid
from paint import tile,atlas,N
root=Path(__file__).resolve().parents[1]
assets=root/'src/main/resources/assets/aerosani'
def save(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,ensure_ascii=False,separators=(',',':')),encoding='utf8')
bones=[]; parts=[]; nodes={}; solids=[]
def uid(name):return str(uuid.uuid5(uuid.NAMESPACE_URL,'aerosani:'+name))
def bone(name,p=(0,0,0),parent='body'):
    global current
    current=dict(name=name,pivot=list(p),cubes=[])
    if parent:current['parent']=parent
    bones.append(current)
    nodes[name]=dict(name=name,origin=[-p[0],p[1],p[2]],uuid=uid(name),children=[],export=True,isOpen=False)
    if parent:nodes[parent]['children'].append(nodes[name])
def box(x,y,z,w,h,d,m='snow',rot=(0,0,0),p=None,faces=None):
    p=p or (x,y,z)
    a=[round(i,4) for i in [x-w/2,y-h/2,z-d/2]]
    size=[round(i,4) for i in (w,h,d)]
    uv={};rects={}
    for face,du,dv in [('west',d,h),('east',d,h),('north',w,h),('south',w,h),('up',w,d),('down',w,d)]:
        u,v,uw,vh=tile((faces or {}).get(face,m),du,dv)
        rects[face]=dict(uv=[u,v,u+uw,v+vh],texture=0)
        if face in ('up','down'):u+=uw;v+=vh;uw=-uw;vh=-vh
        uv[face]=dict(uv=[u,v],uv_size=[uw,vh])
    cube=dict(origin=a,size=size,uv=uv)
    rx,ry,rz=rot
    if any(rot):cube.update(rotation=[-rx,ry,-rz],pivot=list(p))
    current['cubes'].append(cube)
    id=uid(str(len(parts)));nodes[current['name']]['children'].append(id)
    parts.append({'name':current['name']+'_'+m+'_'+str(len(parts)),'type':'cube','uuid':id,
        'from':[-a[0]-w,a[1],a[2]],'to':[-a[0],a[1]+h,a[2]+d],
        'origin':[-p[0],p[1],p[2]],'rotation':[rx,-ry,-rz],'box_uv':False,'faces':rects})
    solids.append((a,size,p,rot,rects))
def rod(a,b,width,m,depth=None):
    # Rotate local +Y onto the segment; also used for diagonal steering linkages.
    x,y,z=[j-i for i,j in zip(a,b)]
    length=math.hypot(x,y,z)
    box(*[(i+j)/2 for i,j in zip(a,b)],width,length+.12,depth or width,m,
        (math.degrees(math.asin(z/length)),0,math.degrees(math.atan2(-x,y))))
def ring(x,y,z,r,thick,depth,m,count=16,axis='z'):
    for i in range(count):
        ang=i*360/count
        span=2*r*math.tan(math.pi/count)+.09
        # Keep the mitres closed without coplanar faces on adjacent segments.
        layer=depth+.04*(i%2)
        if axis=='z':box(x,y+r,z,span,thick,layer,m,(0,0,ang),(x,y,z))
        else:box(x,y,z-r,span,layer,thick,m,(0,ang,0),(x,y,z))
def disc(x,y,z,r,depth,m,axis='z'):
    for i in range(4):
        if axis=='z':box(x,y,z,.82*r,2*r,depth+i*.018,m,(0,0,45*i))
        else:box(x,y,z,.82*r,depth+i*.018,2*r,m,(0,45*i,0))
bone('root',parent=None);bone('body',parent='root')
bone('monocoque')
# Solid keel, continuous floor, engine bulkhead and armoured bow.
box(0,8.35,-4,18,3.8,46,'green')
box(0,10.6,-5,21.8,3.4,47.5,'olive')
box(0,12.6,-7.2,22,2.1,50,'shade')
box(0,20.6,17,21.4,18,2,'panel')
box(0,30,16,20,5,3,'shade')
box(0,10,-30.1,20.8,2.7,10.1,'green',(26,0,0))
box(0,10.6,-29.3,21.5,2.9,5.2,'olive',(26,0,0))
# Nose: two joined inclined plates and overlapping solid backing below the sill.
box(0,18.3,-31,21.6,14.4,1.8,'snow',(26.565,0,0))
box(0,22.55,-29.3,22,1.45,2,'shade',(26.565,0,0))
box(0,24.4,-27.9,21.6,1.45,1.5,'green',(26.565,0,0))
box(0,31.4,-24.4,21.1,2.2,1.55,'snow',(26.565,0,0))
box(0,31.5,-25.5,21.5,.65,3,'olive',(-8,0,0))
box(0,31.9,-25.6,21.6,.38,3.1,'white',(-8,0,0))
box(0,18.5,-29.8,20.8,10.5,3.7,'panel',(26.565,0,0))
box(0,18.5,-26.4,20.6,11.4,4.2,'shade')
box(0,13.3,-34.2,21.7,1.45,1.45,'olive')
box(0,12.37,-34.16,21.46,.65,1.31,'metal',(26,0,0))
box(0,13.9,-34.9,21.6,.35,.32,'edge')
for x in [-9,-6,-3,0,3,6,9]:
    box(x,13.3,-35,.42,.42,.28,'nickel')
    box(x,23.1,-30.05,.42,.42,.36,'edge')
# Sloped cab posts, lower chine, solid side walls and small recessed windows.
for s in (-1,1):
    box(s*10.35,18.55,-4.6,1.5,11.6,43.2,'snow')
    def panel(y0,y1,z0,z1,m='snow'):
        box(s*10.18,(y0+y1)/2,(z0+z1)/2,1.84,y1-y0,z1-z0,m)
    panel(24.35,32.4,-5.4,17)
    panel(24.35,32.4,-12.96,-5.4,'panel')
    panel(24.35,32.4,-25.2,-21.64)
    panel(29.8,32.4,-21.64,-12.96)
    panel(24.35,25.25,-21.64,-12.96)
    # The taper is backed by narrow strips under a continuous covering flange.
    for j in range(36):
        y=13.3+.5*j;front=-33.42+.5*(y-13.3)
        if front<-24.45:box(s*10.35,y,(front-24.25)/2,1.46,.5,-24.25-front,'snow')
    box(s*10.35,22.1,-29.1,1.62,21.8,1.25,'panel',(26.565,0,0))
    box(s*10.8,22.2,-29.68,.78,21.8,.52,'edge',(26.565,0,0))
    box(s*9.48,27.7,-26.25,1.85,7.8,1.44,'olive',(26.565,0,0))
    box(s*9.55,27.8,-26.95,1.23,7.8,.55,'snow',(26.565,0,0))
    box(s*10.24,10.55,-5.5,2.2,3.55,46,'green',(0,0,s*-17))
    box(s*11.25,13.46,-6,.62,1,46,'green')
    box(s*11.35,14.06,-6,.5,.28,46,'edge')
    box(s*11.26,30.9,-4.25,.5,.6,41.5,'edge')
    for z in range(-25,17,4):
        box(s*11.62,13.47,z,.26,.38,.38,'nickel')
        box(s*11.55,30.9,z,.22,.33,.33,'metal')
    for y in [25.1,29.9]:
        box(s*11.23,y,-17.3,.8,.68,9.3,'green')
        box(s*11.43,y+.32,-17.3,.54,.2,9.4,'shade')
    for z in [-21.64,-12.96]:box(s*11.26,27.45,z,.8,4.65,.6,'green')
    box(s*11.44,30.05,-17.3,1.35,.35,9.9,'white')
    box(s*11.21,27.4,-17.3,.68,5.1,.38,'metal')
    for y in [17,21,25,29]:box(s*11.2,y,16.3,.47,.42,.42,'metal')
    box(s*11.05,22.2,16.84,.85,17.1,.72,'olive')
    # Painted unit insignia and mounting rails.
    box(s*11.13,23.6,10.75,.15,9.9,9.9,'snow',faces={'east':'star','west':'star'})
    box(s*11.4,16,9,.62,.65,13.4,'shade')
    for z in (3.4,14.6):box(s*11.75,16,z,.47,.47,.48,'gun')
    for z in (-26,-22,-18,-14):
        box(s*11.17,15.4,z,.28,.46,.46,'edge')
    # Tactical stencil, read outwards on both sides.
    for k,glyph in enumerate([['111','001','111','100','111'],['111','100','111','101','111']]):
        for row,line in enumerate(glyph):
            for col,c in enumerate(line):
                if c=='1':box(s*11.41,23.65-row*1.04,-6.8+s*(k*4.3+col-3.1),.26,1.04,1,'green')
# Roof with cambered shoulders, steel edging and hatch well
box(0,32,-3.6,20.9,1.6,41.9,'panel')
box(0,32.88,-3.8,18.6,.73,41.6,'white')
for s in (-1,1):
    box(s*10.01,32.22,-3.8,2.74,.94,41.8,'snow',(0,0,-s*27))
    box(s*7.7,33.39,-12,.55,.36,23.7,'shade')
    box(s*7.68,33.6,-12,.4,.18,23.7,'snow')
for z in [-20,-11,-2]:
    box(0,33.29,z,15.3,.23,.48,'panel')
    for x in [-7,-3.5,3.5,7]:box(x,33.47,z,.32,.14,.32,'metal')
# Door on port side only.
bone('access')
for z in [-12.18,-.34]:box(11.25,22.45,z,.42,15.8,.36,'metal')
for y in [14.75,30.22]:box(11.23,y,-6.26,.45,.36,12.14,'metal')
for y in (17.45,27.45):
    box(11.62,y,-11.35,.42,1.3,3.1,'olive')
    box(11.93,y,-12.1,.55,2,.61,'gun')
    box(11.9,y,-10.65,.29,.45,.41,'nickel')
box(11.6,24.9,-1.9,.78,1.36,.98,'metal')
box(12.13,25,-2.8,.44,.49,2.53,'gun')
for z in [-10.5,-2]:
    rod((10,10,z),(14,7,z),.58,'metal')
box(14,7,-6.25,2.55,.55,10.7,'gun')
for i in range(8):box(14,7.34,-10.5+i*1.2,2.35,.2,.4,'edge')
# Sealed glazing is hidden for the seated driver only.
bone('move_glass')
box(0,27.66,-26.32,18.45,6.69,.55,'glass',(26.565,0,0))
for s in (-1,1):box(s*10.32,27.45,-17.31,.45,5.25,9.26,'glass')
rod((-7.6,24.8,-28.3),(2,26.5,-27.47),.24,'gun')
rod((-1.5,25.9,-27.8),(6,27.3,-27.11),.33,'black')
bone('cockpit')
box(0,22.64,-23.65,18,3.98,2.35,'gun')
box(0,24.64,-23.2,18.3,.3,2.5,'green')
box(0,24.18,-25.1,18.8,.85,4.35,'olive')
box(0,21.17,-22.35,17.9,.45,.5,'wood2')
for x in [-7.2,-2.35,2.35,7.2]:
    box(x,21.88,-22.33,.4,.4,.41,'nickel')
for x in (-7.8,7.8):box(x,23.6,-22.18,.5,.52,.45,'red' if x<0 else 'brass')
rod((0,19.5,-24.6),(0,20.25,-19.34),.48,'metal')
disc(0,19.5,-24.19,.67,.5,'gun')
for x,name in [(4.75,'speed'),(0,'course'),(-4.75,'hull')]:
    bone('mount_'+name,(x,22.94,-22.1),'cockpit')
    for dx in (-1.24,1.24):box(x+dx,21.74,-22.2,.135,.135,.16,'metal')
    box(x,22.94,-22.38,2.86,2.86,.25,'gun',faces={'south':name,'north':name})
    ring(x,22.94,-22.2,1.41,.13,.16,'nickel',20)
    disc(x,22.94,-21.99,.145,.12,'brass')
    bone('move_'+name,(x,22.94,-22.1),'cockpit')
    box(x,23.12,-22.1,.075,.68,.065,'tip')
    box(x,23.78,-22.1,.037,.64,.06,'tip')
    box(x,24.145,-22.1,.05,.09,.06,'light')
bone('move_wheel',(0,20.25,-19),'cockpit')
ring(0,20.25,-19,2.65,.36,.52,'wood2',20)
for ang in (20,140,270):
    box(1.46,20.25,-19,2.26,.22,.26,'nickel',(0,0,ang),(0,20.25,-19))
disc(0,20.25,-19.13,.46,.74,'gun')
box(0,20.25,-18.68,.42,.42,.18,'brass',(0,0,45))
bone('seats')
for z in [-14,10]:
    box(0,14.4,z,10,1.65,7.9,'leather')
    box(0,18.7,z+3.45,10,8.3,1.6,'wood2',(-6,0,0))
    for x in [-3.6,-1.8,0,1.8,3.6]:box(x,18.7,z+2.7,1.62,7.95,.58,'leather',(-6,0,0))
bone('bow')
# Armoured headlights, brackets, reflector bezels and tow eyes.
for s in [-1,1]:
    x=s*7.3
    box(x,17.85,-32.8,2.4,3.2,2,'green',(26,0,0))
    disc(x,18.5,-33.95,2.23,2.55,'olive')
    ring(x,18.5,-35.28,1.9,.55,.68,'gun',12)
    disc(x,18.5,-35.39,1.71,.31,'light')
    box(x,20.35,-35.42,3.7,.42,1.64,'snow')
    box(x,18.5,-35.71,.23,3.51,.22,'edge')
    box(x,18.5,-35.71,3.51,.23,.22,'edge')
    ring(s*6.8,11.8,-34.6,1.01,.44,.58,'metal',8)
for y in [17.5,18.6,19.7,20.8]:
    box(0,y,-32.5+(y-18.3)*.5,7,.66,.72,'gun',(26.565,0,0))
    box(0,y+.34,-32.85+(y-18.3)*.5,7.3,.31,.76,'shade',(26.565,0,0))
# Suspension. Four independent pins, springs and steering rods.
bone('underframe')
for z in [-24.5,24.5]:
    box(0,8.2,z,22.4,1.43,1.96,'gun')
    for s in [-1,1]:
        box(s*8.15,8.67,z,3.8,2.4,3.2,'olive')
        rod((s*9,8.3,z),(s*17.5,3.3,z),1.22,'metal')
        rod((s*8.5,8,z-math.copysign(8,z)),(s*17.5,3.25,z),.75,'gun')
        rod((s*10.8,8.2,z+2),(s*17.6,3.2,z+1.55),.46,'nickel')
        top=(s*10.6,19.5,z if z<0 else 15.1)
        bottom=(s*17.5,3.7,z)
        box(*top,2.6,3,2.9,'olive')
        box(s*11.92,19.5,top[2],.54,.9,.93,'nickel')
        def pt(t):return tuple(a+(b-a)*t for a,b in zip(top,bottom))
        rod(top,bottom,.88,'nickel')
        rod(pt(.1),pt(.54),1.45,'gun')
        for k in range(10):
            t=.11+k*.042
            rod(pt(t),pt(t+.017),1.94,'edge' if k%3 else 'metal')
        for t in [.065,.535,.8]:rod(pt(t),pt(t+.06),1.9,'green')
        box(s*17.5,3.15,z,2.35,2.7,2.91,'gun')
        box(s*18.77,3.29,z,.42,1.24,1.3,'nickel')
        for q in [-1,1]:box(s*17.5+q*1.1,3.28,z,.39,1.72,1.68,'olive')
for s in [-1,1]:
    box(s*6.86,7,0,1.67,1.8,51,'green')
    rod((s*7,8,24),(s*9.85,13,16),1.3,'metal')
    rod((s*7,8,24),(s*5.7,18,22),1.36,'metal')
    box(s*8.6,9,21,1.8,1.51,9.52,'olive')
    box(s*10.3,15.2,17.92,1.56,2,1.44,'gun')
    box(s*10.3,15.2,18.72,1.23,1.54,.34,'red')
for i in range(4):
    x=17.5 if i%2 else -17.5;z=24.5 if i<2 else -24.5
    bone('move_ski'+str(i),(x,2,z))
    # Laminated ash and a continuous black steel shoe.
    box(x,.39,z,5.32,.56,27.6,'gun')
    box(x,.89,z,5.17,.54,27.6,'wood')
    box(x,1.26,z,5.2,.31,27.59,'olive')
    for q in [-1,1]:
        box(x+q*2.39,1.43,z,.38,.28,27.6,'shade')
        box(x+q*.76,1.46,z,.56,.45,20.2,'wood2')
    box(x,1.88,z,2.83,.8,11.75,'metal')
    for k in [-10.65,-7.85,-4.8,4.8,7.85,10.65]:
        box(x,1.62,z+k,5.21,.38,.66,'green')
        for q in [-1,1]:box(x+q*1.96,1.86,z+k,.41,.18,.38,'nickel')
    for q in [-1,1]:
        rod((x,1.85,z+q*5.4),(x,3.18,z+q*1.2),.55,'gun')
    for a,b in [((-13.6,.78),(-16.75,1.48)),((-16.75,1.48),(-19.1,3.1)),((-19.1,3.1),(-20.3,5.35)),((13.5,.78),(15.2,1.14))]:
        for off,width,mat in [(-.31,5.28,'gun'),(.17,5.15,'wood'),(.51,5.12,'olive')]:
            rod((x,a[1]+off,z+a[0]),(x,b[1]+off,z+b[0]),width,mat,.63 if off<.4 else .29)
    box(x,5.28,z-20.19,5.18,1.28,.88,'snow',(27,0,0))
    rod((x,5.45,z-20.2),(x,1.55,z-10.4),.35,'metal')
# Five-cylinder M-11G radial engine, pushrods, fins, exhausts and magnetos.
bone('radial')
disc(0,21,20,5.4,5,'green')
disc(0,21,23,4.8,4.55,'metal')
disc(0,21,25.45,3.8,1.12,'edge')
ring(0,21,26.15,3.3,.57,.45,'gun')
disc(0,21,26.65,2.21,1.53,'nickel')
for i in range(5):
    ang=72*i; pivot=(0,21,22)
    def radial(x,r,z,w,h,d,m):
        box(x,21+r,z,w,h,d,m,(0,0,ang),pivot)
    radial(0,7.32,22.5,4.1,6.1,4.14,'black')
    for j in range(9):radial(0,5+j*.6,22.5,4.81,.27,4.88,'metal' if j%2 else 'edge')
    radial(0,10.81,22.5,5.24,1.42,5.41,'metal')
    for k in [-1,1]:
        radial(k*1.48,11.87,22.55,1.98,1.13,4.54,'gun')
        radial(k*1.48,12.42,22.52,1.56,.34,4,'edge')
        radial(k*1.56,7.46,25.24,.39,6.46,.44,'nickel')
        radial(k*1.56,10.41,25.3,.74,.85,.67,'brass')
        radial(k*1.56,4.88,25.3,.73,.92,.72,'gun')
        radial(k*1.15,2.72,26.36,.52,.56,.36,'brass')
    radial(0,10.71,19,1.4,1.46,2.37,'rust')
    radial(0,9.48,18.34,1.34,3.65,1.25,'wood2')
ring(0,21,18.49,8.1,.89,1.13,'rust',20)
for s in [-1,1]:
    rod((s*7,17,18.5),(s*10,13,21),1.47,'rust')
    rod((s*10,13,21),(s*11.35,11.2,25.5),1.54,'metal')
    disc(s*11.35,11.2,25.72,.7,.35,'black')
    for y in [12,26]:
        rod((s*8,y,17),(s*4,21,21),1,'green')
# Guard braces clear the propeller plane, with warning stripes at the extremities.
bone('cage')
for i in range(40):
    box(0,40,31.9,3.13,.61,.8,'red' if i%10 in [0,1,9] else 'metal',(0,0,i*9),(0,21,31.9))
for angle in (45,-45):
    box(0,21,32.42,.51,38.3,.44,'metal',(0,0,angle))
for s in [-1,1]:
    for y in [10.5,31.5]:
        rod((s*9.2,18 if y<20 else 29,16.9),(s*15.8,y,27.45),.63,'green')
        rod((s*15.8,y,27.45),(s*15.8,y,32.1),.64,'red')
    rod((s*15.8,10.5,27.45),(s*15.8,31.5,27.45),.45,'metal')
    rod((s*16,21,27.4),(s*19,21,31.9),.52,'red')
disc(0,21,32.62,1.22,.57,'red')
bone('move_propeller',(0,21,29.52))
disc(0,21,29.04,1.55,3.56,'gun')
for s in [-1,1]:
    for start,end,width,shift,m in [(1,4,1.64,0,'wood2'),(3.9,7,2.38,.22,'wood'),(6.9,12,2.91,.37,'wood'),(11.9,15.6,2.42,.41,'wood'),(15.5,16.6,2.16,.33,'white'),(16.5,17.72,1.82,.22,'red')]:
        box(s*shift,21+s*(start+end)/2,29.52,width,end-start,.79,m,(0,s*13,0))
    box(.96*s,21+s*9.45,29.96,.29,10.51,.19,'wood2')
disc(0,21,30.36,1.75,1.22,'brass')
# Turret and DT-29. The fixed collar closes the gap around the gunner.
bone('cupola')
disc(0,33.64,10,7.48,.76,'green','y')
disc(0,34,10,6.84,.77,'black','y')
ring(0,34.34,10,7.2,.86,1.58,'olive',24,'y')
ring(0,35.28,10,7.29,.89,.41,'shade',24,'y')
bone('turret',(0,42,10))
ring(0,35.7,10,6.88,.53,.45,'gun',24,'y')
for s in [-1,1]:
    rod((s*4,35.63,4.4),(s*1.24,41.5,5.4),.88,'metal')
    box(s*3.64,40.31,4.55,5.02,8.12,.86,'green',(0,-s*16,0))
    box(s*3.64,40.45,4.12,4.82,7.74,.34,'snow',(0,-s*16,0))
    box(s*3.64,44.31,4.25,5.19,.41,1.01,'olive',(0,-s*16,0))
    for k in [-1,1]:
        for y in [37.34,43.32]:box(s*(3.64+k*1.84),y,3.87+k*.52,.38,.38,.32,'metal')
    box(s*1.18,40.45,8.66,.47,3.8,2.76,'metal')
    disc(s*1.46,41.66,7.12,.59,.65,'gun')
box(0,37.67,4.14,3,3.65,1,'olive')
box(0,38.6,8.75,2.11,5.7,2.2,'gun')
box(0,36.16,6.5,2.3,.86,6.5,'metal')
bone('barrel',(0,42,10),'turret')
box(0,42,8,1.68,1.64,8.6,'gun')
box(0,42.84,8,1.81,.32,8.73,'metal')
box(0,42,.61,1.23,1.21,7.8,'black')
for j in range(9):box(0,42,3.56-j*.77,1.36,1.32,.27,'metal')
box(0,42,-5.27,.72,.72,4.25,'gun')
disc(0,42,-7.37,.57,1.38,'metal')
disc(0,42,-8.09,.34,.21,'black')
box(0,42.83,-6.2,.37,1.12,.48,'gun')
box(0,42,14.42,1.46,1.45,5,'wood2',(-7,0,0))
box(0,41.24,16.28,1.53,2.47,1.66,'wood')
box(0,41.24,17.21,1.58,2.53,.28,'rubber')
box(0,40.32,11,.95,2.3,1.27,'wood2',(-18,0,0))
disc(0,43.48,8.13,2.52,.8,'gun','y')
ring(0,43.85,8.13,2.44,.31,.23,'edge',16,'y')
disc(0,44.07,8.13,.76,.34,'metal','y')
tex=assets/'textures/bedrock/vehicle/nkl_26.png'
tex.parent.mkdir(parents=True,exist_ok=True);atlas.save(tex)
save(assets/'models/bedrock/vehicle/nkl_26.geo.json',{'format_version':'1.12.0','minecraft:geometry':[{
    'description':dict(identifier='geometry.nkl_26',texture_width=N,texture_height=N,visible_bounds_width=8,visible_bounds_height=5,visible_bounds_offset=[0,1.5,0]),'bones':bones}]})
save(root/'model/nkl_26.bbmodel',{'meta':dict(format_version='4.10',model_format='bedrock',box_uv=False),
    'name':'NKL-26','model_identifier':'nkl_26','resolution':dict(width=N,height=N),
    'elements':parts,'outliner':[nodes['root']],'textures':[dict(name=tex.name,id='0',uuid=uid('texture'),mode='bitmap',source='data:image/png;base64,'+base64.b64encode(tex.read_bytes()).decode())]})
print(len(parts),'cubes')
