#!/usr/bin/env python3
"""Static check of the integrated Pépouze brand; not an Android build."""
from pathlib import Path
import re, struct, xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
res = root / 'app/src/main/res'
resources = set()
ns = '{http://schemas.android.com/apk/res/android}'
xmls = list(res.rglob('*.xml'))
for p in xmls:
    tree = ET.parse(p).getroot()
    kind = p.parent.name.split('-')[0]
    if kind == 'values':
        names = [(x.tag, x.get('name')) for x in tree if x.get('name')]
        if len(set(names)) != len(names):
            raise AssertionError(f'Duplicate resource in {p}')
        resources.update(names)
    else:
        resources.add((kind, p.stem))
for p in res.rglob('*.png'):
    data = p.read_bytes()
    assert data[:8] == b'\x89PNG\r\n\x1a\n' and data[12:16] == b'IHDR', p
    w, h = struct.unpack('>II', data[16:24])
    assert w > 0 and h > 0, p
    resources.add((p.parent.name.split('-')[0], p.stem))
manifest = root / 'app/src/main/AndroidManifest.xml'
app = ET.parse(manifest).getroot().find('application')
assert app.get(ns+'icon') == '@mipmap/ic_launcher'
assert app.get(ns+'roundIcon') == '@mipmap/ic_launcher_round'
assert app.get(ns+'label') == '${appLabel}'
strings = {x.get('name'): x.text for x in ET.parse(res/'values/strings.xml').getroot()}
assert strings['app_name'] == 'Pépouze' and strings['app_name_tcp'] == 'Pépouze TCP (test)'
assert strings['brand_slogan'] == 'Naviguez pépouze.'
for name in ['ic_launcher','ic_launcher_round']:
    for folder in ['mipmap-anydpi','mipmap-anydpi-v33']:
        node=ET.parse(res/folder/(name+'.xml')).getroot()
        assert node.tag == 'adaptive-icon'
        assert node.find('background') is not None and node.find('foreground') is not None
        if folder.endswith('v33'): assert node.find('monochrome') is not None
    for density in ['mdpi','hdpi','xhdpi','xxhdpi','xxxhdpi']:
        assert (res/('mipmap-'+density)/(name+'.png')).is_file()
for p in [manifest,*xmls,root/'app/build.gradle',*root.glob('app/src/main/java/**/*.java')]:
    for kind,name in re.findall(r'(?<!android:)@(drawable|mipmap|color|string|style|xml)/([\w.]+)',p.read_text()):
        assert (kind,name) in resources, (p,kind,name)
    for kind,name in re.findall(r'(?<!android\.)\bR\.(drawable|mipmap|color|string|style|xml)\.([\w]+)',p.read_text()):
        assert (kind,name) in resources, (p,kind,name)

# API 26 cannot request dark navigation icons; API 27+ themes can.
for folder in ['values','values-night']:
    old=ET.parse(res/folder/'styles.xml').getroot()
    new=ET.parse(res/(folder+'-v27')/'styles.xml').getroot()
    def nav(tree):
        return tree.find(".//item[@name='android:windowLightNavigationBar']")
    assert nav(old) is None
    assert nav(new).text == ('true' if folder=='values' else 'false')
    assert old.find(".//item[@name='android:navigationBarColor']").text == ('@color/pepouze_primary' if folder=='values' else '@color/pepouze_background')

def lum(color):
    rgb=[int(color[i:i+2],16)/255 for i in (1,3,5)]
    return sum(c*w for c,w in zip([v/12.92 if v<=.04045 else ((v+.055)/1.055)**2.4 for v in rgb],[.2126,.7152,.0722]))
for folder in ['values','values-night']:
    palette={c.get('name').removeprefix('pepouze_'):c.text for c in ET.parse(res/folder/'pepouze_colors.xml').getroot()}
    for fg,bg in [('onprimary','primary'),('onprimarycontainer','primarycontainer'),('onsurface','surface'),('onsurfacevariant','surface'),('onsurface','background'),('onsurfacevariant','background')]:
        a,b=sorted((lum(palette[fg]),lum(palette[bg])))
        ratio=(b+.05)/(a+.05)
        assert ratio>=4.5, (folder,fg,bg,ratio)
        print(f'{folder}: {fg}/{bg} {ratio:.2f}:1')
print(f'Branding static check OK: {len(xmls)} XML files; {len(list(res.rglob("*.png")))} PNG headers; names, resources, icons, contrast.')
