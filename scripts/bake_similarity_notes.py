#!/usr/bin/env python3
"""
Bake the hand-written similarity-difference notes (curation/
similarity_differences.tsv) into a new data-asset version as the table
vocab_similarity_note, which the word info screen's "Similar words" section
reads.

Each row is one difference note shown under a viewed word:
  * a CROSS-word note (variant_form empty) points at another vocab_entry and
    renders that word's furigana form + reading, clickable;
  * a SAME-word spelling-VARIANT note (variant_form set, e.g. 昇る) points at
    the viewed entry itself and renders just that kanji form + the note.

The row's headline meaning comes from the curated sense_id: the glosses of
that sense, joined and truncated by the UI. Cross-word rows must point their
sense at the similar entry, variant rows at the viewed entry.

Fail-closed: every entry_id / similar_entry_id / sense_id must exist, the
sense must belong to the entry the row illustrates, a variant_form must be a
real kanji element of its entry, cross-word notes must point at a different
entry, ranks must be unique per entry, and notes must be non-empty. Any
problem aborts before anything is written.

Usage:
  bake_similarity_notes.py SRC_ASSET DST_ASSET --version N [--apply]

Dry-run by default (validates + reports only). --apply copies SRC to DST,
creates + fills vocab_similarity_note, bumps user_version to N, and verifies
row count + integrity + foreign keys.
"""
import argparse
import shutil
import sqlite3
from collections import defaultdict

DEFAULT_TSV = "curation/similarity_differences.tsv"

CREATE_SQL = """CREATE TABLE vocab_similarity_note (
    entry_id INTEGER NOT NULL,
    similar_entry_id INTEGER NOT NULL,
    variant_form TEXT,
    display_order INTEGER NOT NULL,
    note TEXT NOT NULL,
    examples TEXT,
    sense_id INTEGER,
    PRIMARY KEY (entry_id, display_order),
    FOREIGN KEY (entry_id) REFERENCES vocab_entry(id) ON DELETE CASCADE,
    FOREIGN KEY (similar_entry_id) REFERENCES vocab_entry(id) ON DELETE CASCADE,
    FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
)"""


def load_tsv(path):
    rows = []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            parts = line.split("\t", 6)
            if len(parts) != 7:
                raise SystemExit(
                    f"{path}:{lineno}: expected 7 tab-separated fields "
                    f"(entry_id, similar_entry_id, variant_form, rank, note, "
                    f"examples, sense_id), got {len(parts)}")
            entry, sim, var, order, note, examples, sense = parts
            # A literal "\n" (backslash-n) in the TSV becomes a real line
            # break, so a note's contrast clause renders on its own line.
            note = note.replace("\\n", "\n")
            rows.append((int(entry), int(sim), var or None, int(order), note,
                         examples or None, int(sense) if sense.strip() else None))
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

    rows = load_tsv(args.tsv)
    if not rows:
        raise SystemExit(f"{args.tsv}: no note rows")

    src = sqlite3.connect(args.src)
    existing = {r[0] for r in src.execute("SELECT id FROM vocab_entry")}
    problems = []
    seen = set()
    for entry, sim, var, order, note, _examples, sense in rows:
        if entry not in existing:
            problems.append(f"entry {entry} not in dictionary")
        if sim not in existing:
            problems.append(f"similar entry {sim} not in dictionary")
        if sense is not None:
            owner = src.execute(
                "SELECT entry_id FROM vocab_sense WHERE id=?", (sense,)).fetchone()
            if owner is None:
                problems.append(f"sense {sense} not in dictionary")
            elif owner[0] != (entry if var else sim):
                problems.append(
                    f"sense {sense} belongs to entry {owner[0]}, but row "
                    f"{entry}/{var or sim} illustrates "
                    f"{'the viewed entry' if var else 'the similar entry'}")
        if var:
            if sim != entry:
                problems.append(
                    f"variant row {entry}/{var}: similar_entry_id must equal entry_id")
            hit = src.execute(
                "SELECT 1 FROM vocab_kanji_element WHERE entry_id=? AND reading=?",
                (entry, var)).fetchone()
            if not hit:
                problems.append(f"variant '{var}' is not a kanji of entry {entry}")
        elif sim == entry:
            problems.append(
                f"cross-word row {entry}->{sim}: set variant_form for same-word notes")
        if (entry, order) in seen:
            problems.append(f"duplicate rank {order} for entry {entry}")
        seen.add((entry, order))
        if not note.strip():
            problems.append(f"empty note for {entry}/{sim or var}")
    if problems:
        raise SystemExit("VALIDATION FAILED:\n  " + "\n  ".join(problems))

    by_entry = defaultdict(list)
    for r in rows:
        by_entry[r[0]].append(r)
    print(f"validated {len(rows)} note rows across {len(by_entry)} word(s):")
    for e, rs in sorted(by_entry.items()):
        kanji = [r[0] for r in src.execute(
            "SELECT reading FROM vocab_kanji_element WHERE entry_id=?", (e,))]
        orders = sorted(x[3] for x in rs)
        assert orders == list(range(1, len(rs) + 1)), \
            f"entry {e}: ranks must be contiguous 1..N, got {orders}"
        print(f"  entry {e} ({'・'.join(kanji)}): {len(rs)} notes, ranks {orders}")
    src.close()

    if not args.apply:
        print("\nDRY RUN — nothing written. Re-run with --apply.")
        return

    shutil.copyfile(args.src, args.dst)
    dst = sqlite3.connect(args.dst)
    try:
        dst.execute("BEGIN")
        dst.execute("DROP TABLE IF EXISTS vocab_similarity_note")
        dst.execute(CREATE_SQL)
        dst.executemany(
            "INSERT INTO vocab_similarity_note "
            "(entry_id, similar_entry_id, variant_form, display_order, note, "
            "examples, sense_id) VALUES (?, ?, ?, ?, ?, ?, ?)", rows)
        dst.execute(f"PRAGMA user_version = {args.version}")
        dst.execute("COMMIT")
    except Exception:
        dst.execute("ROLLBACK")
        raise

    count = dst.execute("SELECT COUNT(*) FROM vocab_similarity_note").fetchone()[0]
    integrity = dst.execute("PRAGMA integrity_check").fetchone()[0]
    fk = dst.execute("PRAGMA foreign_key_check").fetchall()
    uv = dst.execute("PRAGMA user_version").fetchone()[0]
    dst.close()
    assert count == len(rows), f"row mismatch: {count} != {len(rows)}"
    assert integrity == "ok", f"integrity_check failed: {integrity}"
    assert not fk, f"foreign_key_check violations: {fk[:5]}"
    assert uv == args.version, f"user_version is {uv}, expected {args.version}"
    print(f"\nAPPLIED: {count} notes, user_version={uv}, integrity=ok, fk=0 -> {args.dst}")


if __name__ == "__main__":
    main()