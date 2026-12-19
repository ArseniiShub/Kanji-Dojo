import glob, sqlite3, csv, sys
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

# Resolve the current data asset (PrepareAssetsTask prunes every non-current
# kanji-dojo-data-base-vN.sql, so exactly one exists at a time).
_assets = glob.glob(str(ROOT / 'core/src/commonMain/composeResources/files/kanji-dojo-data-base-v*.sql'))
if len(_assets) != 1:
    raise SystemExit(f'expected exactly one data asset, found: {_assets}')
asset = sqlite3.connect(f'file:{_assets[0]}?mode=ro', uri=True)
ac = asset.cursor()

forms = defaultdict(set)
for eid, r in ac.execute("SELECT entry_id, reading FROM vocab_kanji_element"):
    forms[eid].add(r)
e2s = defaultdict(list)
for sid, e in ac.execute("SELECT id, entry_id FROM vocab_sense"):
    e2s[e].append(sid)
kr = defaultdict(set)
for sid, r in ac.execute("SELECT sense_id, reading FROM vocab_sense_kanji_restriction"):
    kr[sid].add(r)

rows = [l.rstrip('\n').split('\t') for l in open(ROOT / 'curation/sense_kanji_restrictions.tsv') if l.strip()]
print(f"judgment rows: {len(rows)}")

errors = []
new_restrictions = defaultdict(lambda: defaultdict(set))
for e, s, sp in rows:
    e, s = int(e), int(s)
    if s not in e2s.get(e, []):
        errors.append(f"BAD SENSE: entry {e} sense {s} not in entry")
        continue
    if sp not in forms[e]:
        errors.append(f"MISSING SPELLING: entry {e} sense {s} -> '{sp}' not in {sorted(forms[e])}")
        continue
    if kr[s] and sp not in kr[s]:
        errors.append(f"CONFLICT: sense {s} already restricted to {sorted(kr[s])}, new '{sp}'")
        continue
    new_restrictions[e][s].add(sp)

# guardrail: no card of a touched entry loses all senses (reuse deck backup if present)
import os
bk_path = sys.argv[1] if len(sys.argv) > 1 else ''
problems = []
if bk_path and os.path.exists(bk_path):
    bk = sqlite3.connect(f'file:{bk_path}?mode=ro', uri=True)
    deck = defaultdict(set)
    for k, ka, w in bk.execute("SELECT kanji_reading, kana_reading, word_id FROM vocab_deck_entry"):
        deck[w].add(k if k is not None else ('KANA', ka))
    for e, senses in new_restrictions.items():
        for card in deck.get(e, set()):
            visible = 0
            for s in e2s[e]:
                eff = kr[s] | new_restrictions[e].get(s, set())
                if not eff:
                    visible += 1
                elif isinstance(card, tuple):
                    pass
                elif card in eff:
                    visible += 1
            if visible == 0:
                problems.append(f"EMPTY CARD: entry {e} card {card}")

print(f"entries touched: {len(new_restrictions)}")
print(f"senses restricted: {sum(len(v) for v in new_restrictions.values())}")
print(f"restriction rows to insert: {sum(len(sp) for v in new_restrictions.values() for sp in v.values())}")
print(f"errors: {len(errors)}")
for x in errors: print(" ", x)
print(f"guardrail problems: {len(problems)}")
for x in problems: print(" ", x)
