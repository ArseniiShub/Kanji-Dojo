#!/usr/bin/env python3
"""
Apply curated sense additions and gloss fixes to a new data-asset version.

Two feeds (both judgment-based; JMdict is the hint, judgment decides):
  curation/sense_additions.tsv  - new senses for existing entries: senses the
                                  word genuinely carries that the app lacks
                                  (the v51/v52 contamination removals left
                                  挙がる/揚がる stripped to their core).
  curation/gloss_fixes.tsv      - gloss-line fixes for existing senses:
                                  append the glosses the app trimmed, or
                                  replace the whole gloss set in canonical
                                  order (fail-closed: replace requires every
                                  existing gloss to appear verbatim in the
                                  new list, so it can complete/reorder but
                                  never drop content).

New senses carry no reading restrictions (they apply to every reading pair of
the entry, like the entries' unrestricted senses) and no examples (matching
the entries' current state).

Fail-closed: entries must exist; new sense ids must be free; sense_order must
not collide within an entry; pos codes must exist in vocab_entity; gloss
fields must be non-empty; append glosses must not already exist on the
sense. Any problem aborts before anything is written.

Usage:
  apply_sense_additions.py SRC_ASSET DST_ASSET --version N [--apply]
                           [--additions-tsv PATH] [--gloss-tsv PATH]

Dry-run by default (validates + reports only). --apply copies SRC to DST,
performs the writes, bumps user_version to N, and verifies integrity +
foreign keys + that every added row is present in the right order.
"""
import argparse
import shutil
import sqlite3

DEFAULT_ADDITIONS_TSV = "curation/sense_additions.tsv"
DEFAULT_GLOSS_TSV = "curation/gloss_fixes.tsv"
GLOSS_SEP = ";"
VALID_MODES = ("append", "replace")


def load_additions(path):
    rows = []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            parts = line.split("\t")
            if len(parts) != 5:
                raise SystemExit(
                    f"{path}:{lineno}: expected 5 tab-separated fields "
                    f"(entry_id, sense_id, sense_order, pos, glosses), "
                    f"got {len(parts)}")
            entry, sense, order, pos, glosses = parts
            pos_codes = [p for p in pos.split(",") if p]
            gloss_list = [g for g in glosses.split(GLOSS_SEP) if g]
            if not pos_codes:
                raise SystemExit(f"{path}:{lineno}: pos field is empty")
            if not gloss_list:
                raise SystemExit(f"{path}:{lineno}: glosses field is empty")
            rows.append((int(entry), int(sense), int(order), pos_codes, gloss_list))
    return rows


def load_gloss_fixes(path):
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
                    f"(sense_id, append|replace, glosses), got {len(parts)}")
            sense, mode, glosses = parts
            if mode not in VALID_MODES:
                raise SystemExit(
                    f"{path}:{lineno}: mode must be one of {VALID_MODES}, "
                    f"got '{mode}'")
            gloss_list = [g for g in glosses.split(GLOSS_SEP) if g]
            if not gloss_list:
                raise SystemExit(f"{path}:{lineno}: glosses field is empty")
            rows.append((int(sense), mode, gloss_list))
    return rows


def main():
    ap = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("src")
    ap.add_argument("dst")
    ap.add_argument("--version", type=int, required=True)
    ap.add_argument("--apply", action="store_true",
                    help="write DST (default: dry-run validate + report only)")
    ap.add_argument("--additions-tsv", default=DEFAULT_ADDITIONS_TSV)
    ap.add_argument("--gloss-tsv", default=DEFAULT_GLOSS_TSV)
    args = ap.parse_args()

    additions = load_additions(args.additions_tsv)
    gloss_fixes = load_gloss_fixes(args.gloss_tsv)

    src = sqlite3.connect(args.src)
    problems = []

    kanji_of = lambda e: "・".join(
        r[0] for r in src.execute(
            "SELECT reading FROM vocab_kanji_element WHERE entry_id=?", (e,)).fetchall()) or f"({e})"
    gloss_of = lambda s: " | ".join(
        r[0] for r in src.execute(
            "SELECT gloss_text FROM vocab_sense_gloss WHERE sense_id=? ORDER BY rowid",
            (s,)).fetchall()) or f"({s})"

    seen_senses = set()
    seen_orders = {}
    for entry, sense, order, pos_codes, gloss_list in additions:
        if sense in seen_senses:
            problems.append(f"duplicate new sense id {sense} in additions feed")
        seen_senses.add(sense)
        key = (entry, order)
        if key in seen_orders:
            problems.append(
                f"duplicate sense_order {order} for entry {entry} in additions feed")
        seen_orders[key] = True
        if not src.execute(
                "SELECT COUNT(*) FROM vocab_entry WHERE id=?", (entry,)).fetchone()[0]:
            problems.append(f"entry {entry} not in dictionary")
            continue
        if src.execute(
                "SELECT COUNT(*) FROM vocab_sense WHERE id=?", (sense,)).fetchone()[0]:
            problems.append(f"new sense id {sense} already exists")
            continue
        clash = src.execute(
            "SELECT COUNT(*) FROM vocab_sense WHERE entry_id=? AND sense_order=?",
            (entry, order)).fetchone()[0]
        if clash:
            problems.append(
                f"entry {entry} already has a sense with order {order}")
        for code in pos_codes:
            if not src.execute(
                    "SELECT COUNT(*) FROM vocab_entity WHERE name=?",
                    (code,)).fetchone()[0]:
                problems.append(
                    f"pos code '{code}' (new sense {sense}) not in vocab_entity")

    seen_fix_senses = set()
    fix_before = {}
    for sense, mode, gloss_list in gloss_fixes:
        if sense in seen_fix_senses:
            problems.append(f"duplicate gloss-fix row for sense {sense}")
        seen_fix_senses.add(sense)
        if not src.execute(
                "SELECT COUNT(*) FROM vocab_sense WHERE id=?", (sense,)).fetchone()[0]:
            problems.append(f"gloss-fix sense {sense} not in dictionary")
            continue
        fix_before[sense] = [r[0] for r in src.execute(
            "SELECT gloss_text FROM vocab_sense_gloss "
            "WHERE sense_id=? ORDER BY rowid", (sense,)).fetchall()]
        if mode == "append":
            for g in gloss_list:
                exists = src.execute(
                    "SELECT COUNT(*) FROM vocab_sense_gloss "
                    "WHERE sense_id=? AND gloss_text=?", (sense, g)).fetchone()[0]
                if exists:
                    problems.append(
                        f"sense {sense} already has gloss '{g}' — nothing to append")
        else:
            existing = [r[0] for r in src.execute(
                "SELECT gloss_text FROM vocab_sense_gloss "
                "WHERE sense_id=? ORDER BY rowid", (sense,)).fetchall()]
            missing = [g for g in existing if g not in gloss_list]
            if missing:
                problems.append(
                    f"replace for sense {sense} would drop existing gloss(es): "
                    + "; ".join(repr(m) for m in missing))

    if problems:
        raise SystemExit("VALIDATION FAILED:\n  " + "\n  ".join(problems))

    print(f"validated {len(additions)} sense additions + {len(gloss_fixes)} gloss fixes:\n")
    print("sense additions:")
    for entry, sense, order, pos_codes, gloss_list in additions:
        print(f"  {kanji_of(entry)} entry {entry}: NEW sense {sense} "
              f"[{','.join(pos_codes)}] order={order}: {' | '.join(gloss_list)}")
    print("\ngloss fixes:")
    for sense, mode, gloss_list in gloss_fixes:
        owner = src.execute(
            "SELECT entry_id FROM vocab_sense WHERE id=?", (sense,)).fetchone()[0]
        before = gloss_of(sense)
        print(f"  {kanji_of(owner)} sense {sense} [{mode}]:")
        print(f"      before: {before}")
        print(f"      after:  {' | '.join(gloss_list)}")
    src.close()

    if not args.apply:
        print("\nDRY RUN — nothing written. Re-run with --apply.")
        return

    shutil.copyfile(args.src, args.dst)
    dst = sqlite3.connect(args.dst)
    try:
        dst.execute("BEGIN")
        for entry, sense, order, pos_codes, gloss_list in additions:
            dst.execute(
                "INSERT INTO vocab_sense (id, entry_id, sense_order) "
                "VALUES (?, ?, ?)", (sense, entry, order))
            dst.executemany(
                "INSERT INTO vocab_sense_gloss (sense_id, gloss_text) VALUES (?, ?)",
                [(sense, g) for g in gloss_list])
            dst.executemany(
                "INSERT INTO vocab_sense_part_of_speech (sense_id, part_of_speech) "
                "VALUES (?, ?)",
                [(sense, p) for p in pos_codes])
        for sense, mode, gloss_list in gloss_fixes:
            if mode == "replace":
                dst.execute(
                    "DELETE FROM vocab_sense_gloss WHERE sense_id=?", (sense,))
            dst.executemany(
                "INSERT INTO vocab_sense_gloss (sense_id, gloss_text) VALUES (?, ?)",
                [(sense, g) for g in gloss_list])
        dst.execute(f"PRAGMA user_version = {args.version}")
        dst.execute("COMMIT")
    except Exception:
        dst.execute("ROLLBACK")
        raise

    integrity = dst.execute("PRAGMA integrity_check").fetchone()[0]
    fk = dst.execute("PRAGMA foreign_key_check").fetchall()
    uv = dst.execute("PRAGMA user_version").fetchone()[0]

    ok_senses = True
    for entry, sense, order, pos_codes, gloss_list in additions:
        row = dst.execute(
            "SELECT entry_id, sense_order FROM vocab_sense WHERE id=?",
            (sense,)).fetchone()
        if row != (entry, order):
            ok_senses = False
        got_gloss = [r[0] for r in dst.execute(
            "SELECT gloss_text FROM vocab_sense_gloss "
            "WHERE sense_id=? ORDER BY rowid", (sense,)).fetchall()]
        if got_gloss != gloss_list:
            ok_senses = False
        got_pos = [r[0] for r in dst.execute(
            "SELECT part_of_speech FROM vocab_sense_part_of_speech "
            "WHERE sense_id=? ORDER BY rowid", (sense,)).fetchall()]
        if got_pos != pos_codes:
            ok_senses = False
    ok_fixes = True
    for sense, mode, gloss_list in gloss_fixes:
        got = [r[0] for r in dst.execute(
            "SELECT gloss_text FROM vocab_sense_gloss "
            "WHERE sense_id=? ORDER BY rowid", (sense,)).fetchall()]
        expected = gloss_list if mode == "replace" else fix_before[sense] + gloss_list
        if got != expected:
            ok_fixes = False
    dst.close()

    assert integrity == "ok", f"integrity_check failed: {integrity}"
    assert not fk, f"foreign_key_check violations: {fk[:5]}"
    assert uv == args.version, f"user_version is {uv}, expected {args.version}"
    assert ok_senses, "an added sense/gloss/pos row does not match the feed"
    assert ok_fixes, "a gloss fix does not match the feed"
    print(f"\nAPPLIED: {len(additions)} senses + {len(gloss_fixes)} gloss fixes, "
          f"user_version={uv}, integrity=ok, fk=0 -> {args.dst}")


if __name__ == "__main__":
    main()
