"""Verify the shipped geometry and package sources plus test evidence."""
import base64, json, zipfile, hashlib, re, struct
from pathlib import Path
root = Path(__file__).resolve().parents[1]
version = re.search(r"^version\s*=\s*'([^']+)'", (root/'build.gradle').read_text(encoding="utf8"), re.M)[1]
jar = root/f'build/libs/aerosani-{version}.jar'

def verify_atv(z):
    assets = 'assets/aerosani/'
    source = root/'model/atv_4x4'
    prefix = 'ru/svocraft/aerosani/'
    config = json.loads(z.read('aerosani.mixins.json'))
    for cls in ['Atv', 'AtvRenderer', 'AtvRider', 'AtvDrive', 'AtvSeats', 'AtvPanel',
                'AtvAudio', 'AtvAudio$Loop', 'AtvMotor', 'AtvMotor$Band']:
        assert prefix + cls + '.class' in z.namelist()
    for cls in config['mixins'] + config['client']:
        assert prefix + 'mixin/' + cls + '.class' in z.namelist()
    vehicle = json.loads(z.read('data/aerosani/sbw/vehicles/atv_4x4.json'))
    assert vehicle['MaxHealth'] == 48 and not vehicle['DestroyInfo']['NoWreck']
    assert vehicle['DamageModifiers'] == ['#minecraft:is_explosion * 1.5', 'superbwarfare:vehicle_strike * 1.75']
    assert vehicle['EngineSound'] == 'minecraft:intentionally_empty'
    assert vehicle['HornSound'] == 'superbwarfare:car_horn'
    sounds = json.loads(z.read(assets+'sounds.json'))
    for band in ['idle', 'load']:
        event = sounds['atv.'+band]
        assert event['subtitle'] == 'subtitles.aerosani.atv_engine'
        sample, = event['sounds']
        assert sample['name'] == 'aerosani:vehicle/atv/'+band
        assert sample['attenuation_distance'] == 48 and not sample.get('stream')
        ogg = z.read(assets+'sounds/vehicle/atv/'+band+'.ogg')
        assert ogg.startswith(b'OggS')
        head = ogg.index(b'\x01vorbis')
        assert struct.unpack_from('<BI', ogg, head+11) == (1, 48000)  # Mono for positional playback
    entries = json.loads(z.read(assets+'sbw/vehicles/atv_4x4.json'))['Models']
    assert [e.get('LODDistance', 0) for e in entries] == [0, 24, 54]
    texture = (source/'atv_4x4.png').read_bytes()
    pivots = {}
    triangles = []
    for lod, entry in enumerate(entries):
        path = 'assets/' + entry['Model'].replace(':', '/')
        folder = 'vehicle_lod' if lod else 'vehicle'
        assert path.startswith(assets + 'models/bedrock/' + folder + '/')
        assert z.read(path) == (source/Path(path).name).read_bytes()
        assert z.read('assets/' + entry['Texture'].replace(':', '/')) == texture
        model = json.loads(z.read(path))['minecraft:geometry'][0]
        bones = {b['name']: b for b in model['bones']}
        assert len(bones) == len(model['bones'])
        assert all(b.get('parent', 'root') in bones for b in bones.values())
        for name in ['move_control', 'wheelL0Turn', 'wheelR0Turn', 'wheelL1', 'wheelR1']:
            assert bones[name]['parent'] == ('body' if name == 'move_control' else 'Wheel')
            assert bones[name]['pivot'] == pivots.setdefault(name, bones[name]['pivot'])
        cubes = [c for b in bones.values() for c in b.get('cubes', [])]
        bb = json.loads((source/Path(path).name.replace('.geo.json', '.bbmodel')).read_text(encoding='utf8'))
        assert len(bb['elements']) == len(cubes)
        assert base64.b64decode(bb['textures'][0]['source'].split(',')[1]) == texture
        for c in cubes:
            assert min(c['size']) > 0 and c['uv']
            for f in c['uv'].values():
                for pos, span in zip(f['uv'], f['uv_size']):
                    assert 0 <= pos <= 512 and 0 <= pos + span <= 512 and span != 0
        triangles.append(2 * sum(len(c['uv']) for c in cubes))
    assert triangles == [5430, 2054, 1204], triangles
    print('ATV triangles by LOD', triangles)
    for path, size in [('bedrock/vehicle/atv_4x4.png', (512, 512)), ('bedrock/vehicle/atv_panel.png', (160, 96)),
                       ('vehicle_icon/atv_4x4_icon.png', (256, 64)), ('item/atv_4x4.png', (64, 64))]:
        assert struct.unpack('>II', z.read(assets+'textures/'+path)[16:24]) == size
    for locale in ['ru_ru', 'en_us']:
        lang = json.loads(z.read(assets+'lang/'+locale+'.json'))
        assert lang['entity.aerosani.atv_4x4'] and lang['item.aerosani.atv_4x4']
        assert lang['subtitles.aerosani.atv_engine']
    poses = json.loads(z.read(assets+'poses/atv_driver.json'))
    for key in ['body', 'inner', 'outer', 'slimInner', 'slimOuter']:
        assert len(poses[key]) == 13 and all(len(row) == 6 for row in poses[key])
    assert len(poses['leg']) == 6

with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
    assert not any('Trial' in p or p.endswith(('Test.class', '.bbmodel', '.glb')) for p in z.namelist())
    metadata = z.read('META-INF/neoforge.mods.toml').decode()
    assert f'version="{version}"' in metadata and 'config="aerosani.mixins.json"' in metadata
    for name in z.namelist():
        if name.endswith('.json'):json.loads(z.read(name))
    verify_atv(z)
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
out=jar.with_name(jar.stem+'-sources.zip')
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
    for folder in ['src','tools','gradle','docs','model']:
        for f in (root/folder).rglob('*'):
            if f.is_file() and '__pycache__' not in f.parts:z.write(f,f.relative_to(root))
    for f in ['gradlew','gradlew.bat','build.gradle','settings.gradle','README.md','TESTING.md','.gitignore']:
        z.write(root/f,f)
print(out)
