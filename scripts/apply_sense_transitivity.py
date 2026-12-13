#!/usr/bin/env python3
"""
Apply curated transitivity tags (vt/vi) to a new data-asset version.

Feeds curation/sense_transitivity.tsv into vocab_sense_part_of_speech: one
row per tagged sense. The tag is appended after the dictionary's own codes,
so the info screen shows e.g. "expressions (phrases, clauses, etc.), suru
verb, transitive verb" — the JMdict class stays, the curation adds the
valency the source declined to judge.

Policy (see the TSV header): tag only senses whose argument pattern is
beyond doubt; auxiliaries, suffixal verbs and ambiguous senses stay
untouched. The script therefore refuses to tag a sense that already has
any vt/vi code — re-tagging is a deliberate edit of the TSV, not a re-run.

Fail-closed: every sense must exist, belong to its entry, carry at least
one verb code, and lack vt/vi. Any problem aborts before anything is
written.

Usage:
  apply_sense_transitivity.py SRC_ASSET DST_ASSET --version N [--apply]
                              [--tsv PATH]

Dry-run by default (validates + reports only). --apply copies SRC to DST,
inserts the tags, bumps user_version to N, and verifies row count +
integrity + foreign keys.
"""
import argparse
import shutil
import sqlite3

DEFAULT_TSV = "curation/sense_transitivity.tsv"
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
        key = (entry, sense)
        if key in seen:
            problems.append(f"duplicate row for entry {entry} sense {sense}")
        seen.add(key)
        owner = src.execute(
            "SELECT entry_id FROM vocab_sense WHERE id=?", (sense,)).fetchone()
        if owner is None:
            problems.append(f"sense {sense} not in dictionary")
        elif owner[0] != entry:
            problems.append(
                f"sense {sense} belongs to entry {owner[0]}, not {entry}")
            continue
        has_verb = src.execute(
            "SELECT COUNT(*) FROM vocab_sense_part_of_speech "
            "WHERE sense_id=? AND part_of_speech LIKE 'v%'", (sense,)).fetchone()[0]
        if not has_verb:
            problems.append(f"sense {sense} carries no verb code")
        existing = src.execute(
            "SELECT group_concat(part_of_speech, ',') FROM vocab_sense_part_of_speech "
            "WHERE sense_id=? AND part_of_speech IN ('vt','vi')", (sense,)).fetchone()[0]
        if existing:
            problems.append(
                f"sense {sense} already has transitivity tag '{existing}' — "
                f"remove the row or edit the dictionary code instead")

    if problems:
        raise SystemExit("VALIDATION FAILED:\n  " + "\n  ".join(problems))

    kanji_of = lambda e: "・".join(
        r[0] for r in src.execute(
            "SELECT reading FROM vocab_kanji_element WHERE entry_id=?", (e,))) or f"({e})"
    gloss_of = lambda s: ", ".join(
        r[0] for r in src.execute(
            "SELECT gloss_text FROM vocab_sense_gloss WHERE sense_id=?", (s,))) or f"({s})"
    vt = sum(1 for _, _, t in rows if t == "vt")
    print(f"validated {len(rows)} transitivity rows ({vt} vt, {len(rows) - vt} vi):")
    for entry, sense, tag in rows:
        print(f"  {entry} {kanji_of(entry)} sense {sense} [{tag}]: {gloss_of(sense)}")
    src.close()

    if not args.apply:
        print("\nDRY RUN — nothing written. Re-run with --apply.")
        return

    shutil.copyfile(args.src, args.dst)
    dst = sqlite3.connect(args.dst)
    try:
        dst.execute("BEGIN")
        dst.executemany(
            "INSERT INTO vocab_sense_part_of_speech (sense_id, part_of_speech) "
            "VALUES (?, ?)",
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
    dst.close()
    assert integrity == "ok", f"integrity_check failed: {integrity}"
    assert not fk, f"foreign_key_check violations: {fk[:5]}"
    assert uv == args.version, f"user_version is {uv}, expected {args.version}"
    print(f"\nAPPLIED: {len(rows)} tags inserted (table now {count} rows), "
          f"user_version={uv}, integrity=ok, fk=0 -> {args.dst}")


if __name__ == "__main__":
    main()
