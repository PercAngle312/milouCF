"""Use pinned tree metadata only. Never redistribute the image files."""
import json
import re

def serial_index(get):
    indexes = {}
    def add(system, repo, commit, directory):
        def tree(ref, recursive=False):
            url=f'https://api.github.com/repos/{repo}/git/trees/{ref}'
            data=json.loads(get(url+('?recursive=1' if recursive else ''), True))
            if data['truncated']:
                raise ValueError('Truncated cover tree')
            return data['tree']
        ref=commit
        for part in directory.split('/'):
            ref=next(entry['sha'] for entry in tree(ref) if entry['path']==part)
        for entry in tree(ref, True):
            path=entry['path']
            serial=path.split('/')[-1].split('.')[0]
            if re.fullmatch(r'(?:SLUS|SCUS|ULUS|UCUS)-[0-9]{5}',serial) and path.endswith('.jpg'):
                url=f'https://raw.githubusercontent.com/{repo}/{commit}/{directory}/{path}'
                key=('sony_playstation_portable' if serial.startswith('U') else system, serial)
                indexes.setdefault(key,(url,entry['sha']))
    for args in [
        ('sony_playstation','xlenore/psx-covers','2cf4ba0b378f0f18e09783e7e48eb26f0bb6f0fd','covers/default'),
        ('sony_playstation_2','xlenore/ps2-covers','08a8734ee31aca74a7471425f73384f16e29ecbc','covers/default'),
        ('sony_playstation','jamescook/psx-artwork','d5719652cea6f7a28b965359ae78cc55e453da5c','covers')
    ]:
        try:
            add(*args)
        except (OSError, ValueError, StopIteration, KeyError) as e:
            print('Optional artwork index unavailable',args[1],type(e).__name__)
    return indexes

def psp_index(get, normalized):
    """Prefer US covers with a unique normalized title, retaining pinned Git blob IDs."""
    from urllib.parse import quote
    result={}
    for repo,commit in [
        ('igiteam/psp-covers','691ce10aabe59bb2b6df7d2c64390dda0d6c2876'),
        ('dipubadatya/psp-covers-hd','dd13df1a7d6e39f57febb9202d355bd9932d891f')
    ]:
        try:
            tree=json.loads(get(f'https://api.github.com/repos/{repo}/git/trees/{commit}?recursive=1',True))
            grouped={}
            for item in tree['tree']:
                path=item['path']
                if not re.fullmatch(r'covers/[^/]+ \(USA[,)].*\.(?:png|jpg)',path): continue
                if re.search(r'\b(?:Demo|Sample|Promo|Kiosk|Beta|Preview)\b',path,re.I): continue
                url=f'https://raw.githubusercontent.com/{repo}/{commit}/'+quote(path)
                grouped.setdefault(normalized(path[7:]),[]).append((url,item['sha']))
            for name, options in grouped.items():
                if len(set(digest for _,digest in options))==1:
                    result.setdefault(name,options[0])
        except (OSError,ValueError,KeyError):
            print('Optional PSP artwork unavailable',repo)
    return result
