#!/usr/bin/env python3
"""
Insert missing label rows into vocab_entity.

Feeds curation/entity_additions.tsv into vocab_entity: one row per
(name, explanation) label that senses reference but the label table lacks.
The app resolves a sense's gray POS line with INNER JOIN vocab_entity, so
an unlabeled code silently renders as no POS line at all.

Additive only: vocab_sense_part_of_speech rows are never touched — the
senses keep their codes, the label table learns them.

Fail-closed: a name that already exists in vocab_entity aborts (re-labeling
is a deliberate edit, not an addition); explanations must be non-empty and
single-line; duplicate names within the feed abort. Any problem aborts
before anything is written.

Usage:
  apply_entity_additions.py SRC_ASSET DST_ASSET --version N [--apply]
                                   [--tsv PATH]

Dry-run by default (validates + reports only). --apply copies SRC to DST,
inserts the rows, bumps user_version to N, and verifies integrity + foreign
keys + that every name is present exactly once.
"""
import argparse
import shutil
import sqlite3

DEFAULT_TSV = "curation/entity_additions.tsv"


def load_rows(path):
    rows = []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            # Comment: bare "#" or "#" followed by a space. A data row whose
            # name is "#" starts with "#<TAB>" and is NOT a comment.
            if not line.strip() or line == "#" or line.startswith("# "):
                continue
            parts = line.split("\t")
            if len(parts) != 2:
                raise SystemExit(
                    f"{path}:{lineno}: expected 2 tab-separated fields "
                    f"(name, explanation), got {len(parts)}")
            name, explanation = parts
            if not name.strip():
                raise SystemExit(f"{path}:{lineno}: empty name")
            if not explanation.strip():
                raise SystemExit(
                    f"{path}:{lineno}: empty explanation for name '{name}'")
            if any(ord(ch) < 32 for ch in explanation):
                raise SystemExit(
                    f"{path}:{lineno}: explanation must be single-line "
                    f"(control characters not allowed)")
            rows.append((name, explanation))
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
    if not rows:
        raise SystemExit(f"{args.tsv}: no data rows — nothing to do")

    src = sqlite3.connect(args.src)
    problems = []
    seen = set()
    for name, explanation in rows:
        if name in seen:
            problems.append(f"duplicate row for name '{name}'")
        seen.add(name)
        existing = src.execute(
            "SELECT explanation FROM vocab_entity WHERE name=?",
            (name,)).fetchall()
        if existing:
            problems.append(
                f"name '{name}' already in vocab_entity "
                f"({', '.join(e[0] for e in existing)}) — nothing to add")

    if problems:
        raise SystemExit("VALIDATION FAILED:\n  " + "\n  ".join(problems))

    print(f"validated {len(rows)} entity label additions:")
    for name, explanation in rows:
        used = src.execute(
            "SELECT COUNT(*) FROM vocab_sense_part_of_speech "
            "WHERE part_of_speech=?", (name,)).fetchone()[0]
        print(f"  '{name}' -> '{explanation}' (used by {used} sense(s))")
    src.close()

    if not args.apply:
        print("\nDRY RUN — nothing written. Re-run with --apply.")
        return

    shutil.copyfile(args.src, args.dst)
    dst = sqlite3.connect(args.dst)
    try:
        dst.execute("BEGIN")
        dst.executemany(
            "INSERT INTO vocab_entity (name, explanation) VALUES (?, ?)",
            rows)
        dst.execute(f"PRAGMA user_version = {args.version}")
        dst.execute("COMMIT")
    except Exception:
        dst.execute("ROLLBACK")
        raise

    count = dst.execute("SELECT COUNT(*) FROM vocab_entity").fetchone()[0]
    integrity = dst.execute("PRAGMA integrity_check").fetchone()[0]
    fk = dst.execute("PRAGMA foreign_key_check").fetchall()
    uv = dst.execute("PRAGMA user_version").fetchone()[0]
    present = all(
        dst.execute(
            "SELECT COUNT(*) FROM vocab_entity WHERE name=?", (n,)).fetchone()[0] == 1
        for n, _e in rows)
    dst.close()
    assert integrity == "ok", f"integrity_check failed: {integrity}"
    assert not fk, f"foreign_key_check violations: {fk[:5]}"
    assert uv == args.version, f"user_version is {uv}, expected {args.version}"
    assert present, "an added name is missing or duplicated after insert"
    print(f"\nAPPLIED: {len(rows)} labels added (table now {count} rows), "
          f"user_version={uv}, integrity=ok, fk=0 -> {args.dst}")


if __name__ == "__main__":
    main()
