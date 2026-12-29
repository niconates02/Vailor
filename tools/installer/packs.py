"""Writes the downloads beside the installer: the modpack for launcher apps, the mods as a plain zip, and the server package.

    python tools/installer/packs.py <version> <"test version 1"> <folder with exactly the jars to ship> <output folder>
"""
import json, re, sys, zipfile
from pathlib import Path

version, spoken, mods, out = sys.argv[1], sys.argv[2], Path(sys.argv[3]), Path(sys.argv[4])
here = Path(__file__).parent
pins = dict(line.split('=', 1) for line in (here.parents[1] / 'gradle.properties').read_text().splitlines() if re.match(r'\w+=', line))
minecraft, loader = pins['minecraft_version'], pins['loader_version']
jars = sorted(mods.glob('*.jar'))
icon = here.parents[1] / 'mods/guide/src/main/resources/assets/vailor_guide/textures/item/guide.png'

BY_HAND = f'''VAILOR, {spoken}  (Minecraft {minecraft})

EASIEST ON WINDOWS: use Vailor-Installer.exe instead of this file.

BY HAND
1. Install Fabric Loader {loader} or newer for Minecraft {minecraft}: https://fabricmc.net/use/installer/
2. In the Minecraft launcher, under Installations, give the Fabric entry a game folder of its own, so that your other worlds and mods stay apart.
3. Copy the "mods" folder from here into that game folder.
4. Give the game 4 GB of memory: More Options, JVM Arguments, -Xmx4G
5. Play. You get the guide book when you enter a world.

To join a server everybody needs the same version of Vailor.
This is a test version. Use a world you can afford to lose.
Not an official Minecraft product. Not associated with Mojang or Microsoft.
'''


def write(name, folder, texts):
    with zipfile.ZipFile(out / name, 'w', zipfile.ZIP_DEFLATED) as z:
        for title, text in texts.items():
            z.writestr(title, text)
        for jar in jars:
            z.write(jar, f'{folder}/{jar.name}')
        if name.endswith('.mrpack'):
            z.write(icon, 'overrides/icon.png')
    print(f'{name}: {len(jars)} mods, {(out / name).stat().st_size / 1e6:.1f} MB')


index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': version, 'name': 'Vailor',
         'summary': 'Animals, cooking, mills and machines, house elves and bad nights.',
         'files': [], 'dependencies': {'minecraft': minecraft, 'fabric-loader': loader}}
write('Vailor-Modpack.mrpack', 'overrides/mods', {'modrinth.index.json': json.dumps(index, indent=2)})
write('Vailor-Mods.zip', 'mods', {'READ ME FIRST.txt': BY_HAND.replace('\n', '\r\n')})


def fill(name):
    text = (here / name).read_text(encoding='utf8')
    for key, value in {'version': spoken, 'minecraft': minecraft, 'loader': loader, 'fabric_installer': '2.0.1'}.items():
        text = text.replace('{' + key + '}', value)
    return text


def windows(name):
    return fill(name).replace('\n', '\r\n')


write('Vailor-Server.zip', 'mods', {
    'READ ME FIRST.txt': windows('server-readme.txt'), 'Start Server.bat': windows('server/Start Server.bat'),
    'starter/start.ps1': windows('server/start.ps1'), 'start-server.sh': fill('server/start-server.sh'),
    'server.properties': fill('server/server.properties')})
