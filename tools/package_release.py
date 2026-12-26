"""Verify the shipped geometry and package sources plus test evidence."""
import base64, json, zipfile, hashlib
from pathlib import Path
root = Path(__file__).resolve().parents[1]
jar = root/'build/libs/aerosani-1.1.1.jar'
with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
    assert not any('Trial' in p or 'GlideTest' in p for p in z.namelist())
    for name in z.namelist():
        if name.endswith('.json'):json.loads(z.read(name))
    model=json.loads(z.read('assets/aerosani/models/bedrock/vehicle/nkl_26.geo.json'))['minecraft:geometry'][0]
    names={b['name'] for b in model['bones']}
    assert {'move_ski0','move_ski1','move_ski2','move_ski3','move_propeller','turret','barrel'}<=names
    assert all(b.get('parent','root') in names for b in model['bones'])
    bb=json.loads((root/'model/nkl_26.bbmodel').read_text(encoding='utf8'))
    assert len(bb['elements'])==sum(len(b['cubes']) for b in model['bones'])
    assert base64.b64decode(bb['textures'][0]['source'].split(',')[1])==z.read('assets/aerosani/textures/bedrock/vehicle/nkl_26.png')
    assert {'move_glass','move_speed','move_course','move_hull','move_wheel'}<=names
    vehicle=json.loads(z.read('data/aerosani/sbw/vehicles/nkl_26.json'))
    icon=vehicle['VehicleIcon'].replace(':','/')
    assert z.read('assets/'+icon)[16:24]==bytes.fromhex('00000100 00000040')
    hull=next(b['cubes'] for b in model['bones'] if b['name']=='monocoque')
    for side in (-1,1):
        panels=[c for c in hull if c['size'][0] in (1.5,1.84) and
                abs(c['origin'][0]+c['size'][0]/2-side*10.25)<.11]
        assert len(panels)==6
        for i,a in enumerate(panels):
            for b in panels[:i]:
                assert any(abs(a['origin'][k]+a['size'][k]/2-b['origin'][k]-b['size'][k]/2)
                           >= (a['size'][k]+b['size'][k])/2-1e-5 for k in (1,2))
    for bone in model['bones']:
        for cube in bone['cubes']:
            assert min(cube['size'])>0 and len(cube['uv'])==6
            for f in cube['uv'].values():
                for pos,span in zip(f['uv'],f['uv_size']):
                    assert 0<=pos<=1024 and 0<=pos+span<=1024 and span!=0
    print(len(bb['elements']),'cubes',hashlib.sha256(jar.read_bytes()).hexdigest())
out=root/'build/libs/aerosani-1.1.1-sources.zip'
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
    for folder in ['src','tools','gradle','docs','model']:
        for f in (root/folder).rglob('*'):
            if f.is_file() and '__pycache__' not in f.parts:z.write(f,f.relative_to(root))
    for f in ['gradlew','gradlew.bat','build.gradle','settings.gradle','README.md','TESTING.md','.gitignore']:
        z.write(root/f,f)
print(out)
