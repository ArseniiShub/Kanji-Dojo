import glob, sqlite3, sys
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

e2s = defaultdict(list)
for sid, e in ac.execute("SELECT id, entry_id FROM vocab_sense"):
    e2s[e].append(sid)
entry_ids = {e for e in e2s}

def check(path, label):
    rows = [l.rstrip('\n').split('\t') for l in open(path) if l.strip()]
    errors = []
    per_word = defaultdict(dict)
    for wid, sid, order in rows:
        wid = wid.lstrip('W'); sid = sid.lstrip('s')
        if not (wid.isdigit() and sid.isdigit() and order.isdigit()):
            errors.append(f"BAD FORMAT: {wid} {sid} {order}")
            continue
        wid, sid, order = int(wid), int(sid), int(order)
        if wid not in entry_ids:
            errors.append(f"BAD ENTRY: {wid}")
            continue
        if sid not in e2s[wid]:
            errors.append(f"BAD SENSE: entry {wid} sense {sid} not in entry (has {sorted(e2s[wid])})")
            continue
        if sid in per_word[wid]:
            errors.append(f"DUPLICATE: entry {wid} sense {sid}")
        per_word[wid][sid] = order
    # completeness: each touched word must have a full 1..N permutation of ALL its senses
    for wid, m in sorted(per_word.items()):
        all_senses = sorted(e2s[wid])
        if sorted(m.keys()) != all_senses:
            errors.append(f"INCOMPLETE: entry {wid} overridden {sorted(m.keys())} vs all {all_senses}")
        if sorted(m.values()) != list(range(1, len(all_senses) + 1)):
            errors.append(f"BAD ORDER SET: entry {wid} orders {sorted(m.values())} for N={len(all_senses)}")
    print(f"[{label}] rows={len(rows)} words={len(per_word)} errors={len(errors)}")
    for x in errors:
        print("  ", x)
    return len(errors)

total = 0
total += check(ROOT / 'curation/sense_order_overrides.tsv', 'deck (committed)')
total += check(ROOT / 'curation/sense_order_overrides_nondeck.tsv', 'non-deck (committed)')
print("TOTAL ERRORS:", total)
sys.exit(1 if total else 0)
