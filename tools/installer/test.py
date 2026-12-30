"""Tests Vailor-Installer.exe on a copy of this PC's launcher list, never on the real one.
    python tools/installer/test.py <Vailor-Installer.exe> <empty folder>"""
import subprocess,json,os,sys,shutil,zipfile,hashlib
exe=sys.argv[1]; S=os.path.abspath(sys.argv[2]); mc=S+r'\mc'; game=S+r'\game folder'
os.makedirs(mc)
for f in ('launcher_profiles.json','options.txt'): shutil.copy(os.path.expandvars('%APPDATA%\\.minecraft\\'+f),mc)
def run(what):
    subprocess.run([exe,'/'+what,'/minecraft:'+mc,'/game:'+game,'/log:'+S+r'\log.txt'],timeout=60); return open(S+r'\log.txt',encoding='utf8').read()
P=mc+r'\launcher_profiles.json'
load=lambda p=P: json.load(open(p,encoding='utf8'))
before=load(); bad=0
def ok(name,c):
    global bad; bad+=not c; print('ok  ' if c else 'BAD ',name)
ok('install',run('install')=='ok')
a=load(); v=a['profiles'].pop('vailor')
ok('other profiles and settings untouched',a==before); print({k:(x if k!='icon' else x[:40]) for k,x in v.items()})
ok('backup is the old list',load(P+'.before-vailor')==before)
mods=sorted(os.listdir(game+r'\mods')); print(mods); ok('eleven jars',len(mods)==11)
ok('jars intact',all(zipfile.ZipFile(game+'\\mods\\'+m).testzip() is None for m in mods))
i=v['lastVersionId']; mine=load(f'{mc}\\versions\\{i}\\{i}.json'); real=load(os.path.expandvars(f'%APPDATA%\\.minecraft\\versions\\{i}\\{i}.json'))
for d in (mine,real): d.pop('time');d.pop('releaseTime')
ok('version file equals the one of Fabric',mine==real)
ok('settings came along',os.path.exists(game+r'\options.txt')==os.path.exists(mc+r'\options.txt'))
# the player's own things
open(game+r'\mods\sodium.jar','w').write('mine'); os.makedirs(game+r'\saves\World'); open(game+r'\saves\World\level.dat','w').write('w'); open(game+r'\options.txt','a').write('mine')
d=load(); d['profiles']['vailor'].update(name='My Vailor',javaArgs='-Xmx6G'); json.dump(d,open(P,'w',encoding='utf8'))
# an update from a version with another jar
L=game+r'\vailor-installed.txt'; t=open(L,encoding='utf8').read().split('\n'); open(game+r'\mods\vailor-wilds-0.1.0.jar','w').write('old'); open(L,'w',encoding='utf8').write('0.1.0\n'+'\n'.join(t[1:])+'vailor-wilds-0.1.0.jar\n')
ok('update',run('install')=='ok'); now=sorted(os.listdir(game+r'\mods'))
ok('old jar gone, own mod kept',now==sorted(mods+['sodium.jar']))
v=load()['profiles']['vailor']; ok('own name and memory kept',v['name']=='My Vailor' and v['javaArgs']=='-Xmx6G')
ok('own settings kept',open(game+r'\options.txt').read().endswith('mine'))
# game running
import ctypes
h=ctypes.windll.kernel32.CreateFileW(game+'\\mods\\'+mods[-1],0x80000000,1,None,3,0,None)
r=run('install'); ok('locked: refused, nothing changed: '+r.split('\n')[0],'running' in r and sorted(os.listdir(game+r'\mods'))==now); ctypes.windll.kernel32.CloseHandle(h)
ok('remove',run('remove')=='ok'); ok('only own mod left',os.listdir(game+r'\mods')==['sodium.jar']); ok('world kept',os.path.exists(game+r'\saves\World\level.dat')); ok('list as before',load()==before)
ok('install again',run('install')=='ok')
b=open(P,'rb').read(); open(P,'w').write('{broken'); r=run('install'); ok('broken list: '+r.split('\n')[0],r!='ok' and open(P).read()=='{broken'); open(P,'wb').write(b)
os.remove(P); r=run('install'); ok('no launcher: '+r.split('\n')[0],'not found' in r)
print('BAD:',bad)
