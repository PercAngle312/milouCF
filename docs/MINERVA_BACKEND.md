# MiNERVA archive backend

Milou's MiNERVA integration uses the archive's public JSON search endpoint:

`GET https://minerva-archive.org/v1/api/rom/search`

Supported query parameters used by the client:

- `query`: optional title search
- `offset`: result offset (100-row API pages)
- `tokenised`: `false`
- `group`: empty unless a collection group is explicitly selected
- `console`: exact MiNERVA console filter; Milou maps its bundled console IDs to MiNERVA's verified filter names, including alternate names where one platform has multiple archive labels
- `region`: `USA`

The response rows expose `id`, `full_path`, `magnet`, and `so_id`. The client preserves the exact `full_path` because it is required to select the intended file from the collection torrent.

## Region and release policy

The initial default library is NTSC-U only. A row must have an explicit `(USA...)` or `(US...)` marker in its filename. World-only, Europe-only, and Japan-only rows are not accepted. Releases marked hack(s), proto/prototype(s), beta(s), demo(s), translation(s), translated, pirate(d), unlicensed, homebrew, sample(s), or unofficial are excluded. Revision markers such as Rev 1 remain allowed.

This is a conservative filename-based policy, not a verified No-Intro DAT audit. A future catalog-quality pass should compare normalized filenames against trusted DAT metadata where available.

## Important torrent behavior

MiNERVA search results provide a magnet for a **collection torrent**, not a direct HTTP URL or a standalone torrent per game. Many result rows can share the same magnet. Milou must never pass that magnet to a generic download flow as though it represented one ROM.

The resolver now fetches torrent metadata through Milou's existing `TorrentMetadataFetcher`, matches the exact archive path (accepting case-insensitive matches only when unique), and creates the existing `DownloadableFileEntity` with the selected torrent file index. Milou's existing `TorrentDownloadService` then sets unselected files to IGNORE and only prioritizes actively selected file indexes. A missing or ambiguous path fails closed.

The home screen now has a separate MiNERVA NTSC-U source. It uses the existing console filter and requires exactly one selected system, then searches with that console's configured name. Selecting a result resolves its exact archive path to a torrent file index before passing the entity to Milou's existing download service. End-to-end behavior still needs a successful CI build and real-device test.

## Current implementation status

- MiNERVA API client, per-console multi-alias filter mapping, pagination, and NTSC-U/release filtering: implemented.
- Parser and filtering unit tests: added.
- Exact-path torrent metadata resolver and path-selection tests: implemented.
- Reuse of existing selective torrent priority engine: wired at the download-entity boundary; end-to-end validation pending.
- Separate home-screen MiNERVA catalog and per-console search: implemented; CI validation pending.
- Real-device download and storage validation: pending.

No ROM files are bundled with Milou. The app stores catalog metadata and downloads only after the user explicitly selects an item.
