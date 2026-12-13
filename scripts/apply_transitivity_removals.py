#!/usr/bin/env python3
"""
Apply curated transitivity tag REMOVALS to a new data-asset version.

Feeds curation/transitivity_removals.tsv into vocab_sense_part_of_speech: one
row per (sense, code) to delete. The dictionary source sometimes tags a
mono-valent verb with both vt and vi; judgment — corroborated by the entry's
sibling senses — says one code is wrong and must go.

This is the mirror image of apply_sense_transitivity.py, which only inserts
and refuses senses that already carry vt/vi; removals therefore need their
own fail-closed feed.

Fail-closed: every sense must exist, belong to its entry, carry the code to
remove, and still carry at least one part-of-speech code afterwards (a sense
is never left untagged). Any problem aborts before anything is written.

Usage:
  apply_transitivity_removals.py SRC_ASSET DST_ASSET --version N [--apply]
                                 [--tsv PATH]

Dry-run by default (validates + reports only). --apply copies SRC to DST,
deletes the tags, bumps user_version to N, and verifies integrity + foreign
keys + that every targeted tag is gone and no sense lost all its codes.
"""
import argparse
import shutil
import sqlite3

DEFAULT_TSV = "curation/transitivity_removals.tsv"
VALID_TAGS = ("vt", "vi")


def load_rows(path):
    rows = []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            parts = line.split("\t")
            if len(parts) != 3:
                raise SystemExit(
                    f"{path}:{lineno}: expected 3 tab-separated fields "
                    f"(entry_id, sense_id, vt|vi), got {len(parts)}")
            entry, sense, tag = parts
            if tag not in VALID_TAGS:
                raise SystemExit(
                    f"{path}:{lineno}: tag must be one of {VALID_TAGS}, got '{tag}'")
            rows.append((int(entry), int(sense), tag))
    return rows


def main():
    ap = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("src")
    ap.add_argument("dst")
    ap.add_argument("--version", type=int, required=True)
    ap.add_argument("--apply", action="store_true",
                    help="write DST (default: dry-run validate + report only)")
    ap.add_argument("--tsv", default=DEFAULT_TSV)
    args = ap.parse_args()

    rows = load_rows(args.tsv)

    src = sqlite3.connect(args.src)
    problems = []
    seen = set()
    for entry, sense, tag in rows:
        key = (sense, tag)
        if key in seen:
            problems.append(f"duplicate row for sense {sense} code '{tag}'")
        seen.add(key)
        owner = src.execute(
            "SELECT entry_id FROM vocab_sense WHERE id=?", (sense,)).fetchone()
        if owner is None:
            problems.append(f"sense {sense} not in dictionary")
        elif owner[0] != entry:
            problems.append(
                f"sense {sense} belongs to entry {owner[0]}, not {entry}")
            continue
        has_tag = src.execute(
            "SELECT COUNT(*) FROM vocab_sense_part_of_speech "
            "WHERE sense_id=? AND part_of_speech=?", (sense, tag)).fetchone()[0]
        if not has_tag:
            problems.append(
                f"sense {sense} does not carry '{tag}' — nothing to remove")
            continue
        remaining = src.execute(
            "SELECT COUNT(*) FROM vocab_sense_part_of_speech "
            "WHERE sense_id=? AND part_of_speech<>?", (sense, tag)).fetchone()[0]
        if not remaining:
            problems.append(
                f"sense {sense} would be left with no part-of-speech codes")

    if problems:
        raise SystemExit("VALIDATION FAILED:\n  " + "\n  ".join(problems))

    kanji_of = lambda e: "・".join(
        r[0] for r in src.execute(
            "SELECT reading FROM vocab_kanji_element WHERE entry_id=?", (e,))) or f"({e})"
    gloss_of = lambda s: ", ".join(
        r[0] for r in src.execute(
            "SELECT gloss_text FROM vocab_sense_gloss WHERE sense_id=?", (s,))) or f"({s})"
    pos_of = lambda s: ",".join(
        r[0] for r in src.execute(
            "SELECT part_of_speech FROM vocab_sense_part_of_speech "
            "WHERE sense_id=? ORDER BY rowid", (s,)))
    print(f"validated {len(rows)} transitivity removals:")
    for entry, sense, tag in rows:
        print(f"  {entry} {kanji_of(entry)} sense {sense} [-{tag}] "
              f"[{pos_of(sense)}]: {gloss_of(sense)}")
    src.close()

    if not args.apply:
        print("\nDRY RUN — nothing written. Re-run with --apply.")
        return

    shutil.copyfile(args.src, args.dst)
    dst = sqlite3.connect(args.dst)
    try:
        dst.execute("BEGIN")
        dst.executemany(
            "DELETE FROM vocab_sense_part_of_speech "
            "WHERE sense_id=? AND part_of_speech=?",
            [(sense, tag) for _entry, sense, tag in rows])
        dst.execute(f"PRAGMA user_version = {args.version}")
        dst.execute("COMMIT")
    except Exception:
        dst.execute("ROLLBACK")
        raise

    count = dst.execute("SELECT COUNT(*) FROM vocab_sense_part_of_speech").fetchone()[0]
    integrity = dst.execute("PRAGMA integrity_check").fetchone()[0]
    fk = dst.execute("PRAGMA foreign_key_check").fetchall()
    uv = dst.execute("PRAGMA user_version").fetchone()[0]
    gone = all(
        dst.execute(
            "SELECT COUNT(*) FROM vocab_sense_part_of_speech "
            "WHERE sense_id=? AND part_of_speech=?", (s, t)).fetchone()[0] == 0
        for _e, s, t in rows)
    still_tagged = all(
        dst.execute(
            "SELECT COUNT(*) FROM vocab_sense_part_of_speech WHERE sense_id=?",
            (s,)).fetchone()[0] > 0
        for _e, s, _t in rows)
    dst.close()
    assert integrity == "ok", f"integrity_check failed: {integrity}"
    assert not fk, f"foreign_key_check violations: {fk[:5]}"
    assert uv == args.version, f"user_version is {uv}, expected {args.version}"
    assert gone, "a targeted transitivity tag still exists after removal"
    assert still_tagged, "a sense was left without any part-of-speech codes"
    print(f"\nAPPLIED: {len(rows)} tags removed (table now {count} rows), "
          f"user_version={uv}, integrity=ok, fk=0 -> {args.dst}")


if __name__ == "__main__":
    main()
