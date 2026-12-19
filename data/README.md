# data — local data workspace

## `dict/` — the dictionary's text source of truth (git-tracked)

`schema.sql` (DDL + user_version) plus one INSERT file per table. This is
what the dictionary *is*; the SQLite asset
(`core/src/commonMain/composeResources/files/`, git-ignored) is a build
artifact: `scripts/build_asset.py` regenerates it from these files. Edit
rows here, rebuild, verify, ship — see `scripts/README.md`.

## Everything else (git-ignored — regenerable or personal)

- `JmdictFurigana.json` (31 MB) — kanji→reading dictionary (furigana
  source); re-downloadable from upstream.
- `user_data_prefill.db` (7.2 MB) — deck snapshot (`vocab_deck_entry` →
  `deck_map`: surface→word_id); the default `--deck-db` for
  `scripts/asset_check.py`. **Personal data** — derived from the user's
  device; rebuild via `scripts/manage_dict.py backfill-word-ids`.
