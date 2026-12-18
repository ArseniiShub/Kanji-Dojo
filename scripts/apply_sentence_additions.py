#!/usr/bin/env python3
"""
Apply curated hand-written example sentences to a new data-asset version.

Feeds curation/sentence_additions.tsv: one row per example — entry_id,
sense_id, surface, sentence, translation, furigana JSON. For words with
zero corpus coverage (no sentence_word links AND no occurrence in any baked
sentence text) the sentences are written from scratch and linked through
both the curated tier (vocab_sense_example) and the lemma tier
(sentence_word), so the info screen serves them.

surface is the word's form as it occurs in the sentence; inflected forms
(verb past 組み上げた, continuous 組み上げている) are normal and the
dictionary form need not appear — the lemma is carried by entry_id.

Tatoeba ids are auto-assigned continuing the reserved 90000000+ range
(max existing id + 1, incrementing per row); score is fixed.

Fail-closed: the entry and sense must exist and the sense must belong to
the entry; the surface must occur in the sentence text; the furigana JSON
must parse as a list of {"t", "a"?} objects whose "t" fields concatenate to
the sentence EXACTLY, with every "a" a non-empty string; the sentence text
must not already exist in the sentence table; assigned ids must be free.
Any problem aborts before anything is written.

Usage:
  apply_sentence_additions.py SRC_ASSET DST_ASSET --version N [--apply]
                                    [--tsv PATH]

Dry-run by default (validates + reports only). --apply copies SRC to DST,
inserts the sentences and their links, bumps user_version to N, and
verifies integrity + foreign keys + that every row landed.
"""
import argparse
import json
import shutil
import sqlite3

DEFAULT_TSV = "curation/sentence_additions.tsv"
ADDED_SENTENCE_SCORE = 4.5


def load_rows(path):
    rows = []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            parts = line.split("\t")
            if len(parts) != 6:
                raise SystemExit(
                    f"{path}:{lineno}: expected 6 tab-separated fields "
                    f"(entry_id, sense_id, surface, sentence, translation, "
                    f"furigana_json), got {len(parts)}")
            entry_s, sense_s, surface, sentence, translation, furigana = parts
            rows.append((int(entry_s), int(sense_s), surface, sentence,
                         translation, furigana, lineno))
    return rows


def validate_furigana(path, lineno, furigana_raw, sentence):
    try:
        parts = json.loads(furigana_raw)
    except json.JSONDecodeError as e:
        raise SystemExit(f"{path}:{lineno}: furigana is not valid JSON: {e}")
    if not isinstance(parts, list) or not parts:
        raise SystemExit(f"{path}:{lineno}: furigana must be a non-empty list")
    for i, part in enumerate(parts):
        if not isinstance(part, dict) or "t" not in part or not isinstance(part["t"], str):
            raise SystemExit(
                f"{path}:{lineno}: furigana part {i} is not an object with a "
                f'"t" string')
        if "a" in part and (not isinstance(part["a"], str) or not part["a"]):
            raise SystemExit(
                f"{path}:{lineno}: furigana part {i} has an empty/non-string 'a'")
    concat = "".join(part["t"] for part in parts)
    if concat != sentence:
        raise SystemExit(
            f"{path}:{lineno}: furigana 't' fields do not concatenate to the "
            f"sentence exactly:\n  sentence: {sentence!r}\n  furigana:  {concat!r}")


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
    seen_sentences = set()
    for entry, sense, surface, sentence, translation, furigana_raw, lineno in rows:
        if sentence in seen_sentences:
            problems.append(f"line {lineno}: duplicate sentence text '{sentence}'")
        seen_sentences.add(sentence)
        owner = src.execute(
            "SELECT entry_id FROM vocab_sense WHERE id=?", (sense,)).fetchone()
        if owner is None:
            problems.append(f"line {lineno}: sense {sense} not in dictionary")
        elif owner[0] != entry:
            problems.append(
                f"line {lineno}: sense {sense} belongs to entry {owner[0]}, "
                f"not {entry}")
        if surface not in sentence:
            problems.append(
                f"line {lineno}: surface '{surface}' does not occur in the "
                f"sentence")
        if not translation.strip():
            problems.append(f"line {lineno}: empty translation")
        already = src.execute(
            "SELECT COUNT(*) FROM sentence WHERE sentence=?",
            (sentence,)).fetchone()[0]
        if already:
            problems.append(
                f"line {lineno}: sentence text already exists in the asset")
        try:
            validate_furigana(args.tsv, lineno, furigana_raw, sentence)
        except SystemExit as e:
            problems.append(str(e))

    if problems:
        raise SystemExit("VALIDATION FAILED:\n  " + "\n  ".join(problems))

    next_id = src.execute("SELECT MAX(tatoeba_id) FROM sentence").fetchone()[0] + 1
    id_free = src.execute(
        "SELECT COUNT(*) FROM sentence WHERE tatoeba_id >= ?",
        (next_id,)).fetchone()[0]
    if id_free:
        raise SystemExit(f"ids >= {next_id} are not free — refusing to assign")

    print(f"validated {len(rows)} hand-written sentences "
          f"(ids {next_id}..{next_id + len(rows) - 1}, "
          f"score {ADDED_SENTENCE_SCORE}):")
    for entry, sense, surface, sentence, translation, _f, _lineno in rows:
        print(f"  entry {entry} sense {sense} [{surface}]: {sentence}")
        print(f"    -> {translation}")
    src.close()

    if not args.apply:
        print("\nDRY RUN — nothing written. Re-run with --apply.")
        return

    shutil.copyfile(args.src, args.dst)
    dst = sqlite3.connect(args.dst)
    try:
        dst.execute("BEGIN")
        for i, (entry, sense, surface, sentence, translation,
                furigana, _lineno) in enumerate(rows):
            tatoeba_id = next_id + i
            dst.execute(
                "INSERT INTO sentence (tatoeba_id, sentence, translation, "
                "score, furigana) VALUES (?, ?, ?, ?, ?)",
                (tatoeba_id, sentence, translation, ADDED_SENTENCE_SCORE,
                 furigana))
            dst.execute(
                "INSERT INTO sentence_word (tatoeba_id, entry_id, surface) "
                "VALUES (?, ?, ?)",
                (tatoeba_id, entry, surface))
            dst.execute(
                "INSERT INTO vocab_sense_example (sense_id, reading, "
                "tatoeba_id) VALUES (?, ?, ?)",
                (sense, surface, tatoeba_id))
        dst.execute(f"PRAGMA user_version = {args.version}")
        dst.execute("COMMIT")
    except Exception:
        dst.execute("ROLLBACK")
        raise

    integrity = dst.execute("PRAGMA integrity_check").fetchone()[0]
    fk = dst.execute("PRAGMA foreign_key_check").fetchall()
    uv = dst.execute("PRAGMA user_version").fetchone()[0]
    landed = True
    for i, (entry, sense, surface, sentence, _t, _f, _l) in enumerate(rows):
        tatoeba_id = next_id + i
        n_s = dst.execute(
            "SELECT COUNT(*) FROM sentence WHERE tatoeba_id=? AND "
            "sentence=?", (tatoeba_id, sentence)).fetchone()[0]
        n_sw = dst.execute(
            "SELECT COUNT(*) FROM sentence_word WHERE tatoeba_id=? AND "
            "entry_id=? AND surface=?", (tatoeba_id, entry, surface)).fetchone()[0]
        n_ex = dst.execute(
            "SELECT COUNT(*) FROM vocab_sense_example WHERE sense_id=? AND "
            "reading=? AND tatoeba_id=?", (sense, surface, tatoeba_id)).fetchone()[0]
        if not (n_s == 1 and n_sw == 1 and n_ex == 1):
            landed = False
    dst.close()
    assert integrity == "ok", f"integrity_check failed: {integrity}"
    assert not fk, f"foreign_key_check violations: {fk[:5]}"
    assert uv == args.version, f"user_version is {uv}, expected {args.version}"
    assert landed, "a sentence or one of its links did not land"
    print(f"\nAPPLIED: {len(rows)} sentences + {len(rows)} sentence_word + "
          f"{len(rows)} vocab_sense_example rows, user_version={uv}, "
          f"integrity=ok, fk=0 -> {args.dst}")


if __name__ == "__main__":
    main()
