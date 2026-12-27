"""Join filenames only, never use the archive listing as a download allowlist."""
import collections
import json
import re
import unicodedata
from pathlib import Path

def edition(filename):
    stem = Path(filename).stem
    title, sep, suffix = stem.partition(' (USA')
    if not sep or re.search(r'\[|\b(?:Hack|Prototype|Proto|Demo|Beta|Sample|Promo|Kiosk|Unl|Unlicensed)\b', suffix, re.I):
        return None
    title = unicodedata.normalize('NFC', title.casefold()).replace(': ', ' - ')
    tags = re.findall(r'\(([^()]*)\)', ' (USA'+suffix)
    # Language lists are metadata. Region, revision, disc and edition must agree.
    return title, tuple(t.casefold() for t in tags if not re.fullmatch(r'[A-Z][a-z](?:,[A-Z][a-z])*',t))

def match(rows, names):
    index = collections.defaultdict(set)
    for name in names:
        if Path(name).name == name and edition(name):
            index[edition(name)].add(name)
    result = {}
    counts = collections.Counter(edition(row[1]) for row in rows)
    for row in rows:
        k = edition(row[1])
        if k and counts[k]==1 and len(index[k])==1:
            result[row[0]] = next(iter(index[k]))
    return result

if __name__ == '__main__':
    import sys, zipfile
    with zipfile.ZipFile(sys.argv[1]) as catalog:
        results = {}
        for system, names in json.loads(Path(sys.argv[2]).read_text()).items():
            rows = list(map(json.loads,catalog.read(system+'.jsonl').splitlines()))
            mapped = match(rows,names)
            print(system,len(mapped),'of',len(names))
            results.update(mapped)
        Path('tools/archive-names.json').write_text(json.dumps(results,indent=2,sort_keys=True)+'\n')
