"""Write a static, textured GLB for inspection. Run with numpy, Pillow and trimesh."""
from model import root,atlas,solids,bones,N
import numpy as np
import trimesh
from trimesh.visual import TextureVisuals
from trimesh.visual.material import PBRMaterial
from trimesh.transformations import euler_matrix

scene=trimesh.Scene()
material=PBRMaterial(name='Winter paint',baseColorTexture=atlas,metallicFactor=.06,roughnessFactor=.79)
it=iter(solids)
for bone in bones:
    vertices=[]; uvs=[]; triangles=[]
    for cube in bone['cubes']:
        a,size,p,rot,rect=next(it)
        matrix=euler_matrix(*np.radians(rot))[:3,:3]
        corners=np.array([[a[i]+size[i]*((k>>i)&1) for i in range(3)] for k in range(8)])
        v=((corners-p)@matrix.T+p)/16
        for axis in range(3):
            for high in [0,1]:
                face=[['west','east'],['down','up'],['north','south']][axis][high]
                x0,y0,x1,y1=rect[face]['uv']
                # Duplicate the four vertices so that each panel has hard edges.
                k=high<<axis
                i=len(vertices)
                for f,g in [(0,0),(1,0),(1,1),(0,1)]:
                    vertices.append(v[k^(f<<((axis+1)%3))^(g<<((axis+2)%3))])
                    s,t=(g,f) if axis!=2 else (f,g)
                    if (axis==0 and high) or (axis==2 and not high):s=1-s
                    uvs.append([(x0+(x1-x0)*s)/N,1-(y0+(y1-y0)*(1-t))/N])
                for inds in [(i,i+1,i+2),(i,i+2,i+3)]:
                    triangles.append(inds if high else inds[::-1])
    if not vertices:continue
    mesh=trimesh.Trimesh(vertices,triangles,process=False,visual=TextureVisuals(uv=uvs,material=material))
    assert np.all(mesh.area_faces>0)
    scene.add_geometry(mesh,node_name=bone['name'],geom_name=bone['name'])
out=root/'model/nkl_26.glb'
scene.export(out,include_normals=True)
readback=trimesh.load_scene(out)
assert sum(len(m.faces) for m in readback.geometry.values())==12*len(solids)
assert all(m.visual.material.baseColorTexture is not None for m in readback.geometry.values())
print('GLB verified',len(readback.geometry),'meshes',len(solids)*12,'triangles')
