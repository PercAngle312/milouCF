# MilouCF direct repositories

In Settings, enter trusted HTTPS index directories, one per line. The optional free µCity download uses the publisher’s version 1.3 HTTPS release and a pinned SHA-256 digest. No commercial repository is enabled by default. Use only files you are authorized to access. The app tries providers in order. A missing record, incorrect release, network failure or failed checksum advances to the next provider. An Internet Archive file can be used with its authorized direct HTTPS URL. Login pages and torrent links are not file URLs.

Each index directory serves one small `<id>.json` file per available game. See [the test record](tools/fixtures/00000000000000000000000000000000.json). The test payload is plain text. It is not a game. No ROMs are committed.

## Preparing records

Open the APK as a ZIP. Each line under `assets/catalog/<system>.jsonl` is a JSON array containing ID, release filename, title, serial, publisher, year, genre, source SHA-1, source size, artwork URL and artwork version. Matched Internet Archive entries retain the original filename and extension. Unmatched records default to a .zip display suffix. Remove the final extension for the release field, retaining the exact region and revision.

Prepare a private JSON array of authorized entries. Each object needs the fields `id`, `release`, `path` (local file relative to the JSON), and `url` (direct HTTPS link). Run with Python 3.11 or newer.

```sh
python tools/provider.py MilouCF.apk approved.json indexes
```

Host only the generated records at the trusted HTTPS index directory. Do not commit private file paths or URLs. A provider controls both its file and checksum. The checksum detects transfer corruption and does not establish ownership or trust.

Stopping a direct transfer retains its partial data for retry. Removing the paused item discards it. A server that ignores Range requests restarts at byte zero. Extraction requires internal free space for the archive and its expanded contents before copying to the selected ROMs folder.

## Catalog builds

The Android workflow checks out the pinned Libretro database under database/ and runs tools/catalog.py with Python msgpack installed before packaging the app. The catalog contains reference URLs only. Candidate artwork links do not certify image availability or rights to redistribute images.


## Internet Archive names

The metadata snapshot is derived from the Game cube, nds, PSP and Sony - PS1 directories of [ultimate-rom-collection](https://archive.org/download/ultimate-rom-collection). Rebuild with `python tools/archive_names.py offline-catalog.zip names.json`, where names.json maps console IDs to arrays of leaf filenames. The join excludes conflicting editions and ambiguous matches. A filename match does not confer permission or prove file contents. For authorized files use the individual HTTPS URL in the approved record. Never map a system-wide archive to one game.
