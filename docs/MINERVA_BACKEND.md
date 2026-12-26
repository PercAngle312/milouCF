# MiNERVA archive backend

Milou's MiNERVA integration uses the archive's public JSON search endpoint:

`GET https://minerva-archive.org/v1/api/rom/search`

Supported query parameters used by the client:

- `query`: optional title search
- `offset`: result offset (100-row API pages)
- `tokenised`: `false`
- `group`: empty unless a collection group is explicitly selected
- `console`: optional exact MiNERVA console filter
- `region`: `USA`

The response rows expose `id`, `full_path`, `magnet`, and `so_id`. The client preserves the exact `full_path` because it is required to select the intended file from the collection torrent.

## Region and release policy

The initial default library is NTSC-U only. A row must have an explicit `(USA...)` or `(US...)` marker in its filename. World-only, Europe-only, and Japan-only rows are not accepted. Releases marked hack, prototype/proto, beta, demo, translation, pirate, unlicensed, homebrew, or sample are excluded. Revision markers such as Rev 1 remain allowed.

This is a conservative filename-based policy, not a verified No-Intro DAT audit. A future catalog-quality pass should compare normalized filenames against trusted DAT metadata where available.

## Important torrent behavior

MiNERVA search results provide a magnet for a **collection torrent**, not a direct HTTP URL or a standalone torrent per game. Many result rows can share the same magnet. Milou must never pass that magnet to a generic download flow as though it represented one ROM.

To download one result, the app must:
1. Add/fetch the collection torrent metadata.
2. Match the result's exact `full_path` against the torrent's file list.
3. Set every other file priority to IGNORE and the matching file to DEFAULT.
4. Track and move only the selected file into the configured console folder.
5. Fail safely if the exact path cannot be matched; never fall back to downloading the whole collection.

The built-in libtorrent4j engine is the intended implementation target. qBittorrent-only selective magnet behavior is not assumed to work in Milou.

## Current implementation status

- MiNERVA API client and NTSC-U/release filtering: implemented.
- Parser and filtering unit tests: added.
- Home-screen catalog wiring: pending.
- Exact-path selective torrent download and end-to-end validation: pending.

No ROM files are bundled with Milou. The app stores catalog metadata and downloads only after the user explicitly selects an item.
