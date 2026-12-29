"""Builds Vailor-Installer.exe from the jars that `./gradlew :pack:assemblePack` collected.

    python tools/installer/build.py <version> <output folder> [--without arcana,kingdom]

Nothing is downloaded: the launcher itself fetches Fabric's libraries on the first start, checked by their sums.
"""
import argparse, base64, glob, io, json, os, re, shutil, subprocess, sys, tempfile, zipfile
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parents[2]
args = argparse.ArgumentParser()
args.add_argument('version'); args.add_argument('out'); args.add_argument('--without', default='arcana,kingdom')
args = args.parse_args()
pins = dict(line.split('=', 1) for line in (root / 'gradle.properties').read_text().splitlines() if re.match(r'\w+=', line))
minecraft, loader, api = pins['minecraft_version'], pins['loader_version'], pins['fabric_api_version']
cache = Path.home() / '.gradle/caches/modules-2/files-2.1'


def cached(group, name, version):
    found = list((cache / group / name / version).glob(f'*/{name}-{version}.jar'))
    if not found:
        sys.exit(f'{name} {version} is not in the Gradle cache: run ./gradlew build first')
    return found[0]


without = set(filter(None, args.without.split(',')))
jars = [p for p in sorted((root / 'mods/pack/build/modpack/mods').glob('*.jar')) if p.name.split('-')[1] not in without]
jars.append(cached('net.fabricmc.fabric-api', 'fabric-api', api))

# Every mod that is asked for must be there, and none twice.
ids, needs = {}, {}
for jar in jars:
    with zipfile.ZipFile(jar) as z:
        mod = json.loads(z.read('fabric.mod.json'), strict=False)
    if mod['id'] in ids:
        sys.exit(f"{mod['id']} is there twice: {ids[mod['id']]} and {jar.name}")
    ids[mod['id']] = jar.name
    needs[mod['id']] = [d for d in mod.get('depends', {}) if d.startswith('vailor_')]
missing = {m: [d for d in n if d not in ids] for m, n in needs.items() if any(d not in ids for d in n)}
if missing or 'vailor_core' not in ids:
    sys.exit(f'mods are missing: {missing or "vailor_core"}')

# The same version file that Fabric's own installer writes.
loader_jar = cached('net.fabricmc', 'fabric-loader', loader)
with zipfile.ZipFile(loader_jar) as z:
    fabric = json.loads(z.read('fabric-installer.json'))
version_id = f'fabric-loader-{loader}-{minecraft}'
stamp = '2026-01-01T00:00:00+0000'
version_json = {
    'id': version_id, 'inheritsFrom': minecraft, 'releaseTime': stamp, 'time': stamp, 'type': 'release',
    'mainClass': fabric['mainClass']['client'],
    'arguments': {'game': [], 'jvm': ['-XX:+UnlockDiagnosticVMOptions', '-XX:-UseBASE64Intrinsics', '-DFabricMcEmu= net.minecraft.client.main.Main ']},
    'libraries': fabric['libraries']['common'] + fabric['libraries']['client']
                 + [{'name': f'net.fabricmc:fabric-loader:{loader}', 'url': 'https://maven.fabricmc.net/'}]}

out = Path(args.out); out.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as t:
    t = Path(t)
    with zipfile.ZipFile(t / 'mods.zip', 'w', zipfile.ZIP_STORED) as z:
        for jar in jars:
            z.write(jar, jar.name)
    (t / 'version.json').write_text(json.dumps(version_json, separators=(',', ':')), encoding='utf8')
    (t / 'version-id.txt').write_text(version_id)
    (t / 'version.txt').write_text(args.version)
    art = Image.open(root / 'mods/guide/src/main/resources/assets/vailor_guide/textures/item/guide.png').convert('RGBA')
    art.resize((128, 128), Image.NEAREST).save(t / 'icon.png')
    art.resize((256, 256), Image.NEAREST).save(t / 'icon.ico', sizes=[(16, 16), (32, 32), (48, 48), (256, 256)])
    (t / 'app.manifest').write_text('''<?xml version="1.0" encoding="utf-8"?>
<assembly manifestVersion="1.0" xmlns="urn:schemas-microsoft-com:asm.v1">
<trustInfo xmlns="urn:schemas-microsoft-com:asm.v3"><security><requestedPrivileges><requestedExecutionLevel level="asInvoker" uiAccess="false"/></requestedPrivileges></security></trustInfo>
<application xmlns="urn:schemas-microsoft-com:asm.v3"><windowsSettings><dpiAware xmlns="http://schemas.microsoft.com/SMI/2005/WindowsSettings">true</dpiAware></windowsSettings></application>
</assembly>''')
    number = '.'.join((re.findall(r'\d+', args.version) + ['0'] * 4)[:4])
    (t / 'Version.cs').write_text(f'[assembly: System.Reflection.AssemblyVersion("{number}")]\n')
    exe = out / 'Vailor-Installer.exe'
    csc = Path(os.environ['WINDIR']) / 'Microsoft.NET/Framework64/v4.0.30319/csc.exe'
    run = subprocess.run([str(csc), '/nologo', '/target:winexe', '/platform:anycpu', '/optimize+', f'/out:{exe}', f"/win32icon:{t / 'icon.ico'}", f"/win32manifest:{t / 'app.manifest'}",
                          *[f'/resource:{t / n},{n}' for n in ('mods.zip', 'version.json', 'version-id.txt', 'version.txt', 'icon.png')],
                          '/r:System.Windows.Forms.dll', '/r:System.Drawing.dll', '/r:System.Web.Extensions.dll', '/r:System.IO.Compression.dll', '/r:System.IO.Compression.FileSystem.dll',
                          str(Path(__file__).with_name('Installer.cs')), str(t / 'Version.cs')], capture_output=True, text=True)
    print(run.stdout.strip())
    if run.returncode:
        sys.exit('the installer did not compile')
print(f'{exe} ({exe.stat().st_size / 1e6:.1f} MB)')
for mod, jar in ids.items():
    print(f'  {jar}')
