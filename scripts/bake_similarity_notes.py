#!/usr/bin/env python3
"""
Bake the curated similarity content into a new data-asset version. Two tables
feed the word info screen's "Similar meanings" section:

  * vocab_sense_note — one curated description per (word, sense), shown as
    the group header on the word's own page and as the member row inside
    other words' groups (curation/sense_descriptions.tsv).
  * vocab_similarity_member — the similar words, as sense groups
    (curation/similarity_groups.tsv).

A "meaning" row is a similar-SENSE pair — an edge between two senses. A
group is the connected component of senses: every member's page lists every
other sense in the component (flat, all-pairwise, no star/leader structure).
A member row shows the examples curated for the member sense: the direct
pair's examples when the pair is curated, otherwise the member's own
examples from its first curated row. The group header shows the group
sense's own examples — the first curated example for that (entry, sense) —
stored redundantly on every row of the group as group_examples. The
"Homophones" section is not baked — the app derives it mechanically from
the dictionary at runtime.

Fail-closed: every entry and sense must exist and belong to the right entry,
examples must be non-empty, and every (entry, sense) a meaning row references
must have a description. Any problem aborts before anything is written.

Usage:
  bake_similarity_notes.py SRC_ASSET DST_ASSET --version N [--apply]
                              [--descriptions PATH] [--groups PATH]

Dry-run by default (validates + reports only). --apply copies SRC to DST,
replaces the similarity tables, bumps user_version to N, and verifies row
count + integrity + foreign keys.
"""
import argparse
import shutil
import sqlite3
from collections import OrderedDict

DEFAULT_DESCRIPTIONS = "curation/sense_descriptions.tsv"
DEFAULT_GROUPS = "curation/similarity_groups.tsv"

CREATE_SQL = [
    """CREATE TABLE vocab_sense_note (
        entry_id INTEGER NOT NULL,
        sense_id INTEGER NOT NULL,
        description TEXT NOT NULL,
        PRIMARY KEY (entry_id, sense_id),
        FOREIGN KEY (entry_id) REFERENCES vocab_entry(id) ON DELETE CASCADE,
        FOREIGN KEY (sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
    )""",
    """CREATE TABLE vocab_similarity_member (
        entry_id INTEGER NOT NULL,
        group_order INTEGER NOT NULL,
        member_order INTEGER NOT NULL,
        group_sense_id INTEGER NOT NULL,
        similar_entry_id INTEGER NOT NULL,
        member_sense_id INTEGER NOT NULL,
        examples TEXT,
        group_examples TEXT,
        PRIMARY KEY (entry_id, group_order, member_order),
        FOREIGN KEY (entry_id) REFERENCES vocab_entry(id) ON DELETE CASCADE,
        FOREIGN KEY (group_sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE,
        FOREIGN KEY (similar_entry_id) REFERENCES vocab_entry(id) ON DELETE CASCADE,
        FOREIGN KEY (member_sense_id) REFERENCES vocab_sense(id) ON DELETE CASCADE
    )""",
]


def load_descriptions(path):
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
                    f"(entry_id, sense_id, description), got {len(parts)}")
            entry, sense, desc = parts
            if not desc.strip():
                raise SystemExit(f"{path}:{lineno}: description must be non-empty")
            if chr(92) + "n" in desc:
                raise SystemExit(f"{path}:{lineno}: description must be single-line")
            rows.append((int(entry), int(sense), desc.strip()))
    return rows


def load_groups(path):
    """Returns the meaning rows: (entry_a, sense_a, entry_b, sense_b,
    example_a, example_b). Reading rows are obsolete — the Homophones section
    is mechanical — and are rejected with a hint."""
    meaning = []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            parts = line.split("\t")
            kind = parts[0].strip()
            if kind == "meaning":
                if len(parts) != 7:
                    raise SystemExit(
                        f"{path}:{lineno}: meaning row expects 7 fields "
                        f"(meaning, entry_a, sense_a, entry_b, sense_b, "
                        f"example_a, example_b), got {len(parts)}")
                _, ea, sa, eb, sb, xa, xb = parts
                for label, text in (("example_a", xa), ("example_b", xb)):
                    if not text.strip():
                        raise SystemExit(f"{path}:{lineno}: {label} must be non-empty")
                    if chr(92) + "n" in text:
                        raise SystemExit(f"{path}:{lineno}: {label} must be single-line")
                meaning.append((int(ea), int(sa), int(eb), int(sb),
                                xa.strip(), xb.strip()))
            elif kind == "reading":
                raise SystemExit(
                    f"{path}:{lineno}: reading rows are obsolete — the "
                    f"Homophones section is filled mechanically from the "
                    f"dictionary, not curated. Delete the row.")
            else:
                raise SystemExit(f"{path}:{lineno}: unknown row kind '{kind}'")
    return meaning


def main():
    ap = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("src")
    ap.add_argument("dst")
    ap.add_argument("--version", type=int, required=True)
    ap.add_argument("--apply", action="store_true",
                    help="write DST (default: dry-run validate + report only)")
    ap.add_argument("--descriptions", default=DEFAULT_DESCRIPTIONS)
    ap.add_argument("--groups", default=DEFAULT_GROUPS)
    args = ap.parse_args()

    desc_rows = load_descriptions(args.descriptions)
    meaning_rows = load_groups(args.groups)

    src = sqlite3.connect(args.src)
    existing = {r[0] for r in src.execute("SELECT id FROM vocab_entry")}
    problems = []

    # descriptions: unique per (entry, sense), existing entries, senses that
    # belong to their entry
    desc_by_key = {}
    for entry, sense, desc in desc_rows:
        key = (entry, sense)
        if key in desc_by_key:
            problems.append(f"duplicate description for entry {entry} sense {sense}")
        if entry not in existing:
            problems.append(f"description entry {entry} not in dictionary")
        owner = src.execute(
            "SELECT entry_id FROM vocab_sense WHERE id=?", (sense,)).fetchone()
        if owner is None:
            problems.append(f"description sense {sense} not in dictionary")
        elif owner[0] != entry:
            problems.append(
                f"description sense {sense} belongs to entry {owner[0]}, not {entry}")
        desc_by_key[key] = desc

    # meaning rows: entries exist and differ, senses exist and belong to the
    # right entry
    sense_owner = {}

    def owner_of(sense):
        if sense not in sense_owner:
            owner = src.execute(
                "SELECT entry_id FROM vocab_sense WHERE id=?", (sense,)).fetchone()
            sense_owner[sense] = owner[0] if owner else None
        return sense_owner[sense]

    for ea, sa, eb, sb, _xa, _xb in meaning_rows:
        if ea == eb:
            problems.append(f"meaning row {ea}->{eb}: entry_a must differ from entry_b")
        for entry, sense, label in ((ea, sa, "sense_a"), (eb, sb, "sense_b")):
            if entry not in existing:
                problems.append(f"meaning row {label} entry {entry} not in dictionary")
            owner = owner_of(sense)
            if owner is None:
                problems.append(f"meaning row {label} sense {sense} not in dictionary")
            elif owner != entry:
                problems.append(
                    f"meaning row {label} sense {sense} belongs to entry "
                    f"{owner}, not {entry}")

    # every (entry, sense) a meaning row references needs a description
    referenced = set()
    for ea, sa, eb, sb, _xa, _xb in meaning_rows:
        referenced.add((ea, sa))
        referenced.add((eb, sb))
    for key in sorted(referenced - set(desc_by_key)):
        problems.append(
            f"entry {key[0]} sense {key[1]} appears in a group but has no description")

    if problems:
        raise SystemExit("VALIDATION FAILED:\n  " + "\n  ".join(problems))

    # Build per-page groups. Meaning rows are edges; a group is the connected
    # component of senses, so every member's page lists every other sense in
    # the component. Group order is first-appearance; member order is
    # first-appearance within the component. pages[entry] =
    # OrderedDict{sense_id: [member,...]} where a member is
    # (similar_entry_id, member_sense_id, examples).
    parent = {}

    def find(key):
        parent.setdefault(key, key)
        while parent[key] != key:
            parent[key] = parent[parent[key]]
            key = parent[key]
        return key

    for ea, sa, eb, sb, _xa, _xb in meaning_rows:
        ra, rb = find((ea, sa)), find((eb, sb))
        if ra != rb:
            parent[ra] = rb

    comp_members = {}
    for ea, sa, eb, sb, _xa, _xb in meaning_rows:
        members = comp_members.setdefault(find((ea, sa)), [])
        for key in ((ea, sa), (eb, sb)):
            if key not in members:
                members.append(key)

    examples_by_pair = {}
    sense_examples = {}
    for ea, sa, eb, sb, xa, xb in meaning_rows:
        examples_by_pair[((ea, sa), (eb, sb))] = xb
        examples_by_pair[((eb, sb), (ea, sa))] = xa
        sense_examples.setdefault((ea, sa), xa)
        sense_examples.setdefault((eb, sb), xb)

    heads = OrderedDict()
    for ea, sa, eb, sb, _xa, _xb in meaning_rows:
        for entry, sense in ((ea, sa), (eb, sb)):
            heads.setdefault(entry, OrderedDict()).setdefault(sense, None)

    pages = OrderedDict()
    for entry, sense_heads in heads.items():
        groups = OrderedDict()
        for sense in sense_heads:
            members = [
                (m_entry, m_sense, examples_by_pair.get(
                    ((entry, sense), (m_entry, m_sense)))
                 or sense_examples[(m_entry, m_sense)])
                for m_entry, m_sense in comp_members[find((entry, sense))]
                if (m_entry, m_sense) != (entry, sense)
            ]
            groups[sense] = members
        pages[entry] = groups

    # Flatten to rows with group_order / member_order.
    out_rows = []
    for entry, groups in pages.items():
        for g_order, sense in enumerate(groups, 1):
            header_examples = sense_examples[(entry, sense)]
            for m_order, (sim, m_sense, examples) in enumerate(groups[sense], 1):
                out_rows.append((entry, g_order, m_order, sense, sim, m_sense,
                                 examples, header_examples))

    # Report
    kanji_of = lambda e: "・".join(
        r[0] for r in src.execute(
            "SELECT reading FROM vocab_kanji_element WHERE entry_id=?", (e,))) or f"({e})"
    gloss_of = lambda s: ", ".join(
        r[0] for r in src.execute(
            "SELECT gloss_text FROM vocab_sense_gloss WHERE sense_id=?", (s,))) or f"({s})"
    print(f"validated {len(desc_rows)} sense descriptions, {len(meaning_rows)} "
          f"meaning rows -> {len(out_rows)} member rows across {len(pages)} "
          f"word(s):")
    for entry, groups in pages.items():
        parts = []
        for sense, members in groups.items():
            member_names = "・".join(kanji_of(m[0]) for m in members)
            parts.append(f"[{gloss_of(sense)}: {member_names}]")
        print(f"  {entry} {kanji_of(entry)}: " + " ".join(parts))
    unused = set(desc_by_key) - referenced
    if unused:
        print(f"  note: {len(unused)} description(s) not referenced by any "
              f"meaning row: {sorted(unused)}")
    src.close()

    if not args.apply:
        print("\nDRY RUN — nothing written. Re-run with --apply.")
        return

    shutil.copyfile(args.src, args.dst)
    dst = sqlite3.connect(args.dst)
    try:
        dst.execute("BEGIN")
        dst.execute("DROP TABLE IF EXISTS vocab_similarity_note")
        dst.execute("DROP TABLE IF EXISTS vocab_word_note")
        dst.execute("DROP TABLE IF EXISTS vocab_sense_note")
        dst.execute("DROP TABLE IF EXISTS vocab_similarity_member")
        for sql in CREATE_SQL:
            dst.execute(sql)
        dst.executemany(
            "INSERT INTO vocab_sense_note (entry_id, sense_id, description) "
            "VALUES (?, ?, ?)",
            desc_rows)
        dst.executemany(
            "INSERT INTO vocab_similarity_member "
            "(entry_id, group_order, member_order, group_sense_id, "
            "similar_entry_id, member_sense_id, examples, group_examples) "
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            out_rows)
        dst.execute(f"PRAGMA user_version = {args.version}")
        dst.execute("COMMIT")
    except Exception:
        dst.execute("ROLLBACK")
        raise

    note_count = dst.execute("SELECT COUNT(*) FROM vocab_sense_note").fetchone()[0]
    member_count = dst.execute(
        "SELECT COUNT(*) FROM vocab_similarity_member").fetchone()[0]
    integrity = dst.execute("PRAGMA integrity_check").fetchone()[0]
    fk = dst.execute("PRAGMA foreign_key_check").fetchall()
    uv = dst.execute("PRAGMA user_version").fetchone()[0]
    dst.close()
    assert note_count == len(desc_rows), f"note mismatch: {note_count} != {len(desc_rows)}"
    assert member_count == len(out_rows), f"member mismatch: {member_count} != {len(out_rows)}"
    assert integrity == "ok", f"integrity_check failed: {integrity}"
    assert not fk, f"foreign_key_check violations: {fk[:5]}"
    assert uv == args.version, f"user_version is {uv}, expected {args.version}"
    print(f"\nAPPLIED: {note_count} sense notes, {member_count} member rows, "
          f"user_version={uv}, integrity=ok, fk=0 -> {args.dst}")


if __name__ == "__main__":
    main()