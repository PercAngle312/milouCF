"""Build offline release metadata. No ROM or image binaries are bundled."""
import hashlib, io, json, os, re, time
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.parse import quote
import msgpack
from archive_names import edition
archive_names=json.loads(Path('tools/archive-names.json').read_text())

rev = '75b018f679a938334ef4e3c4981e53ecfa6341fc'
base = 'https://raw.githubusercontent.com/libretro/libretro-database/'+rev+'/'
out = Path('app/src/main/assets/catalog')
out.mkdir(parents=True, exist_ok=True)
systems = re.findall(r'"(\w+)" to "(\w+_-_[\w-]+)"', Path('app/src/main/java/com/santiifm/milou/util/CoverArtUrl.kt').read_text())
assert len(systems)==16
def get(url, api=False):
    headers = {'Authorization':'Bearer '+os.environ['GH_TOKEN']} if api and os.getenv('GH_TOKEN') else {}
    for i in range(3):
        try:
            with urlopen(Request(url,headers=headers),timeout=45) as r:
                return r.read()
        except OSError:
            if i==2: raise
            time.sleep(2)
def key(name):
    return re.split(r' \((?:USA|World|Europe, USA|Japan, USA|US\))',name)[0].strip().casefold()
def art(repo):
    api='https://api.github.com/repos/libretro-thumbnails/'+repo
    commit=json.loads(get(api+'/commits/master',True))['sha']
    data=json.loads(get(api+'/git/trees/'+commit+'?recursive=1',True))
    assert not data['truncated']
    paths={}
    for item in data['tree']:
        path=item['path']
        if path.startswith('Named_Boxarts/') and path.endswith('.png') and region.search(path):
            paths[path[14:-4]]=item['sha']
    return paths,commit
region = re.compile(r'\((?:USA|US|World|[^()]*, USA)(?:[, )])')
bad = re.compile(r'\((?:Beta|Prototype|Proto|Demo|Sample|Hack|Unl|Debug|Pirate|Homebrew|Preview|Alpha|Virtual Console|Bonus Disc|Kiosk|Aftermarket|Test Program|Promo|Trial|Not for Resale|Disc [2-9])\b',re.I)
(out/'NOTICE.txt').write_text('Adapted from https://github.com/libretro/libretro-database/tree/'+rev+' by Libretro contributors. USA retail selection, normalized and indexed. CC BY-SA 4.0 https://creativecommons.org/licenses/by-sa/4.0/\n')
from retail import allowed
from serial_art import serial_index, psp_index
serials=serial_index(get)
print('Indexed serials',len(serials),flush=True)
def normalized(n):
    t=key(n)
    article=re.fullmatch(r'(.+), (the|a|an)', t)
    if article: t=article[2]+' '+article[1]
    return re.sub(r"[ .:_!?’'\-]",'',t)
psp=psp_index(get,normalized)
print('PSP US index',len(psp),flush=True)
for sys,repo in systems:
    raw=(Path('database/rdb')/(repo.replace('_',' ')+'.rdb')).read_bytes()
    assert raw[:8]==b'RARCHDB\0'
    rows={}
    aliases={}
    paths,tree=art(repo)
    def clean(n):
        return re.sub(r'[&*/:`<>?\\|"]','_',n)
    bytitle={}
    for n in sorted(paths,key=lambda x: ('(USA' not in x,len(x),x)):
        if not bad.search(n) and not re.search(r'\b(?:Demo|Kiosk|Sampler|Preview|Trade Demo)\b',n,re.I):
            bytitle.setdefault(key(n),n)
    loose={}
    for title,original in bytitle.items():
        loose.setdefault(normalized(title),set()).add(original)
    for r in msgpack.Unpacker(io.BytesIO(raw[16:int.from_bytes(raw[8:16],"big")]),raw=True,strict_map_key=False):
        if not r: break
        def field(k):
            v=r.get(k.encode(),b'')
            return v.decode(errors='replace').strip('\0 ') if isinstance(v,bytes) else str(v)
        name=field('name')
        if not region.search(name) or ("(World)" in name and not field("publisher") and not field("serial")) or bad.search(name) or re.search(r"\[|Virtual Console|Bootleg|Pirate|Compilation Disc|Competition Cart|Fan (?:Port|Hack)|\bUnl\)|\(Hack|\(Homebrew",name,re.I): continue
        title=region.split(name)[0].strip()
        title=re.sub(r' Rev (?:PRG)?(?:[A-Z]|[0-9]+)$','',title,flags=re.I)
        serial=field('serial')
        if not allowed(sys,name,serial,field('publisher')): continue
        identity=re.sub(r" rev (?:prg)?(?:[a-z]|[0-9]+)$","",key(name))
        if sys=='nintendo_gamecube':
            if re.search(r'Service Disc|Interactive Multi-Game|Preview Disc|Kiosk|Demo Disc|\(Bonus',name,re.I): continue
            if serial.startswith('DL-DOL-'): identity=serial[7:11]
            elif len(serial)==6: identity=serial[:4]
        elif sys in ('nintendo_nintendo_ds','nintendo_nintendo_3ds'):
            if serial.startswith('WUP-') or not serial: continue
            identity=serial[-4:]
        elif sys=='sony_playstation_portable' and serial.startswith('NP'): continue
        ident=hashlib.sha256((sys+'|'+identity).encode()).hexdigest()[:32]
        n=clean(name)
        match=n if n in paths else bytitle.get(key(n)) or bytitle.get(key(clean(name.replace(': ', ' - '))))
        if not match: match=bytitle.get(key(clean(title)))
        if not match and sys not in ('nintendo_gamecube','nintendo_nintendo_ds'):
            options=loose.get(normalized(n),set())
            if len(options)==1: match=next(iter(options))
        if match: aliases.setdefault(ident,match)
        score=(not re.search(r'\((?:LodgeNet|Sega Channel|Switch Online|Switch|Nintendo Gateway System|Atari Flashback|Evercade)\)',name),sys=='nintendo_gamecube' and len(serial)==6,'(USA' in name,int(re.search(r'Rev (\d+)',name)[1]) if re.search(r'Rev (\d+)',name) else 0,name)
        if ident in rows and score<=rows[ident][0]: continue
        rows[ident]=(score,[ident,name+'.zip',title,field('serial'),field('publisher'),field('releaseyear'),field('genre'),(r.get(b'sha1') or b'').hex(),field('size')])
    # Collapse equivalent US display titles recorded with alternate serials.
    unique={}
    for score,row in sorted(rows.values(),key=lambda item:item[0],reverse=True):
        label=row[2].casefold().replace(': ', ' - ')
        if label not in unique:
            unique[label]=(score,row)
        elif row[0] in aliases:
            aliases.setdefault(unique[label][1][0],aliases[row[0]])
    rows=unique
    assert rows,sys
    print(sys,len(rows),flush=True)
    missing=0
    with (out/(sys+'.jsonl')).open('w') as f:
        for _,row in sorted(rows.values(),key=lambda v:v[1][2].casefold()):
            match=aliases.get(row[0])
            url=''
            version=''
            serial=re.sub(r'^([SU][LC]US-[0-9]{5})(?:GH|CE|-[0-9F]|[A-Z])$',r'\1',row[3].upper())
            if match:
                url='https://raw.githubusercontent.com/libretro-thumbnails/'+repo+'/'+tree+'/Named_Boxarts/'+quote(match)+'.png'
            elif (sys,serial) in serials:
                url,version=serials[sys,serial]
            elif sys=='sony_playstation_portable' and normalized(row[2]) in psp:
                url,version=psp[normalized(row[2])]
            elif sys=='nintendo_gamecube' and re.fullmatch('[A-Z0-9]{6}',row[3]):
                url='https://art.gametdb.com/wii/cover/US/'+row[3]+'.png'
            elif sys=='nintendo_nintendo_ds' and re.fullmatch('[A-Z0-9]{4}',row[3]):
                url='https://art.gametdb.com/ds/cover/US/'+row[3]+'.png'
            else: missing+=1
            archived=archive_names.get(row[0])
            if archived and edition(archived) and edition(archived)==edition(row[1]):
                row[1]=archived
                row[2]=archived.partition(' (USA')[0]
            print(json.dumps(row+[url,version or paths.get(match,url)],ensure_ascii=False),file=f)
    print('unmatched',missing,flush=True)
