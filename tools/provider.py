"""Generate HTTPS provider records from explicitly approved local files."""
import argparse, hashlib, json, zipfile
from pathlib import Path
from urllib.parse import urlsplit

def generate(apk, manifest, output):
    catalog = {}
    with zipfile.ZipFile(apk) as z:
        for path in z.namelist():
            if path.startswith('assets/catalog/') and path.endswith('.jsonl'):
                for row in map(json.loads,z.read(path).splitlines()):
                    catalog[row[0]] = row
    output.mkdir(exist_ok=True, parents=True)
    for item in json.loads(manifest.read_text(encoding='utf-8')):
        row = catalog[item['id']]
        url = urlsplit(item['url'])
        path = manifest.parent / item['path']
        ext = path.suffix[1:].lower()
        if url.scheme != 'https' or not url.hostname or url.username or url.password:
            raise ValueError('Expected HTTPS file URL without embedded credentials')
        if ext not in 'zip 7z chd iso rvz nds 3ds nes sfc gba gb gbc sms md z64 n64 cso gcm bin'.split():
            raise ValueError('Unsupported file type')
        if item['release'] != Path(row[1]).stem:
            raise ValueError('Check region and revision for '+row[0])
        with path.open('rb') as stream:
            digest = hashlib.file_digest(stream,'sha256').hexdigest()
        record = dict(id=row[0], release=item['release'], url=item['url'],
                      extension=ext, bytes=path.stat().st_size, sha256=digest)
        (output/(row[0]+'.json')).write_text(json.dumps(record),encoding='utf-8')

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for arg in ['apk','manifest','output']:
        parser.add_argument(arg, type=Path)
    args = parser.parse_args()
    generate(args.apk,args.manifest,args.output)
