# Curation TODO

Deferred dictionary fixes. Add an entry when deferring, remove it when applied.

- JLPT・N1 deck, 地形 (entry 1421030): the `vocab_deck_card` row in
  `data/dict/vocab_deck_card.sql` snapshots the archaic reading 地形【じぎょう】
  instead of the common 地形【ちけい】. Both are dictionary-attested readings of
  the entry (deck cards are denormalized kanji+kana snapshots), but N1 should
  carry the common form. Fix = set the row's kana to ちけい (or add both forms
  as separate cards), then `scripts/build_asset.py` + `scripts/asset_check.py
  verify`, and bump `AppAssets.AppDataDatabaseVersion`. Deferred 2026-12-20.