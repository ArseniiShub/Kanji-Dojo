#!/usr/bin/env python3
"""
Apply curated removals to a new data-asset version (homophone contamination fix).

Two curation feeds, both judgment-based (see each TSV header):
  curation/sense_removals.tsv  - delete individual senses that a homophone split
                                 copied onto a word that never carries them.
  curation/entry_removals.tsv  - delete whole phantom entries: headwords that are
                                 never read with the group's reading, where a
                                 correct entry for the real reading already exists.

Deletion cascades: a removed sense takes its child rows (gloss, part-of-speech,
example, note, ...) with it; a removed entry takes its kanji/kana/sense rows.
sentence_word has no foreign key, so its rows for a removed entry are deleted
explicitly.

Fail-closed: every sense must exist and belong to its entry; every entry must
exist; no removal may target an entry that is itself being removed; no target
sense may appear in the similarity graph (deleting one would silently drop a
similarity link). Any problem aborts before anything is written.

Usage:
  apply_data_removals.py SRC_ASSET DST_ASSET --version N [--apply]
                          [--sense-tsv PATH] [--entry-tsv PATH]

Dry-run by default (validates + reports only). --apply copies SRC to DST,
performs the removals, bumps user_version to N, and verifies integrity +
foreign keys + that every targeted row is gone.
"""
import argparse
import shutil
import sqlite3

DEFAULT_SENSE_TSV = "curation/sense_removals.tsv"
DEFAULT_ENTRY_TSV = "curation/entry_removals.tsv"


def load_sense_rows(path):
    rows = []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            parts = line.split("\t")
            if len(parts) != 4:
                raise SystemExit(
                    f"{path}:{lineno}: expected 4 tab-separated fields "
                    f"(entry_id, sense_id, gloss, belongs_to), got {len(parts)}")
            entry, sense, gloss, belongs = parts
            rows.append((int(entry), int(sense), gloss, belongs))
    return rows


def load_entry_rows(path):
    rows = []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            parts = line.split("\t")
            if len(parts) != 4:
                raise SystemExit(
                    f"{path}:{lineno}: expected 4 tab-separated fields "
                    f"(entry_id, headword, readings, rationale), got {len(parts)}")
            entry, headword, readings, rationale = parts
            rows.append((int(entry), headword, readings, rationale))
    return rows


def main():
    ap = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("src")
    ap.add_argument("dst")
    ap.add_argument("--version", type=int, required=True)
    ap.add_argument("--apply", action="store_true",
                    help="write DST (default: dry-run validate + report only)")
    ap.add_argument("--sense-tsv", default=DEFAULT_SENSE_TSV)
    ap.add_argument("--entry-tsv", default=DEFAULT_ENTRY_TSV)
    args = ap.parse_args()

    sense_rows = load_sense_rows(args.sense_tsv)
    entry_rows = load_entry_rows(args.entry_tsv)

    src = sqlite3.connect(args.src)
    problems = []
    removed_entries = {e for e, _, _, _ in entry_rows}

    seen_senses = set()
    for entry, sense, gloss, belongs in sense_rows:
        if sense in seen_senses:
            problems.append(f"duplicate sense removal for sense {sense}")
        seen_senses.add(sense)
        if entry in removed_entries:
            problems.append(
                f"sense {sense} removal targets entry {entry}, which is itself "
                f"being removed as a phantom entry")
            continue
        owner = src.execute(
            "SELECT entry_id FROM vocab_sense WHERE id=?", (sense,)).fetchone()
        if owner is None:
            problems.append(f"sense {sense} not in dictionary")
        elif owner[0] != entry:
            problems.append(
                f"sense {sense} belongs to entry {owner[0]}, not {entry}")
        sim = src.execute(
            "SELECT COUNT(*) FROM vocab_similarity_member "
            "WHERE group_sense_id=? OR member_sense_id=?",
            (sense, sense)).fetchone()[0]
        if sim:
            problems.append(
                f"sense {sense} is referenced by {sim} similarity_member row(s) "
                f"— removing it would drop a similarity link")

    for entry, headword, readings, rationale in entry_rows:
        exists = src.execute(
            "SELECT COUNT(*) FROM vocab_entry WHERE id=?", (entry,)).fetchone()[0]
        if not exists:
            problems.append(f"entry {entry} ({headword}) not in dictionary")

    if problems:
        raise SystemExit("VALIDATION FAILED:\n  " + "\n  ".join(problems))

    kanji_of = lambda e: "・".join(
        r[0] for r in src.execute(
            "SELECT reading FROM vocab_kanji_element WHERE entry_id=?", (e,))) or f"({e})"

    print(f"validated {len(sense_rows)} sense removals + "
          f"{len(entry_rows)} entry removals:\n")
    print("sense removals:")
    for entry, sense, gloss, belongs in sense_rows:
        print(f"  {kanji_of(entry)} sense {sense} [{belongs}]: {gloss}")
    print("\nentry removals:")
    for entry, headword, readings, rationale in entry_rows:
        sw = src.execute(
            "SELECT COUNT(*) FROM sentence_word WHERE entry_id=?",
            (entry,)).fetchone()[0]
        ns = src.execute(
            "SELECT COUNT(*) FROM vocab_sense WHERE entry_id=?",
            (entry,)).fetchone()[0]
        print(f"  {headword} entry {entry} readings={readings}: "
              f"{ns} senses + {sw} sentence_word rows will go")

    src.close()

    if not args.apply:
        print("\nDRY RUN — nothing written. Re-run with --apply.")
        return

    shutil.copyfile(args.src, args.dst)
    dst = sqlite3.connect(args.dst)
    dst.execute("PRAGMA foreign_keys=ON")
    try:
        dst.execute("BEGIN")
        for _entry, sense, _gloss, _belongs in sense_rows:
            dst.execute("DELETE FROM vocab_sense WHERE id=?", (sense,))
        for entry, _hw, _rd, _ra in entry_rows:
            dst.execute("DELETE FROM sentence_word WHERE entry_id=?", (entry,))
            dst.execute("DELETE FROM vocab_entry WHERE id=?", (entry,))
        dst.execute(f"PRAGMA user_version = {args.version}")
        dst.execute("COMMIT")
    except Exception:
        dst.execute("ROLLBACK")
        raise

    integrity = dst.execute("PRAGMA integrity_check").fetchone()[0]
    fk = dst.execute("PRAGMA foreign_key_check").fetchall()
    uv = dst.execute("PRAGMA user_version").fetchone()[0]
    gone_sense = all(
        dst.execute("SELECT COUNT(*) FROM vocab_sense WHERE id=?", (s,)).fetchone()[0] == 0
        for _e, s, _g, _b in sense_rows)
    gone_entry = all(
        dst.execute("SELECT COUNT(*) FROM vocab_entry WHERE id=?", (e,)).fetchone()[0] == 0
        and dst.execute("SELECT COUNT(*) FROM sentence_word WHERE entry_id=?", (e,)).fetchone()[0] == 0
        for e, _hw, _rd, _ra in entry_rows)
    dst.close()

    assert integrity == "ok", f"integrity_check failed: {integrity}"
    assert not fk, f"foreign_key_check violations: {fk[:5]}"
    assert uv == args.version, f"user_version is {uv}, expected {args.version}"
    assert gone_sense, "a targeted sense still exists after removal"
    assert gone_entry, "a targeted entry/sentence_word row still exists after removal"
    print(f"\nAPPLIED: removed {len(sense_rows)} senses + {len(entry_rows)} entries, "
          f"user_version={uv}, integrity=ok, fk=0 -> {args.dst}")


if __name__ == "__main__":
    main()
