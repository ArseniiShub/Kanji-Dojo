#!/usr/bin/env python3
"""
Dump a dictionary asset to text SQL in data/dict/.

Writes schema.sql (the DDL verbatim plus user_version) and one <table>.sql
file of plain INSERT statements per table — the git-tracked source of truth
the asset is built from. Strings are escaped SQLite-style (''); NULL stays
NULL. Run once per data change that originates in the binary; afterwards the
text files are edited directly and scripts/build_asset.py regenerates the
asset.
"""
import argparse
import os
import sqlite3

DICT_DIR = os.path.join(
    os.path.dirname(os.path.abspath(__file__)), '..', 'data', 'dict'
)


def sql_literal(value):
    if value is None:
        return 'NULL'
    if isinstance(value, str):
        return "'" + value.replace("'", "''") + "'"
    return repr(value)


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n')[1])
    ap.add_argument('asset')
    ap.add_argument('--out-dir', default=DICT_DIR)
    args = ap.parse_args()

    con = sqlite3.connect(f'file:{args.asset}?mode=ro&immutable=1', uri=True)
    os.makedirs(args.out_dir, exist_ok=True)

    uv = con.execute('PRAGMA user_version').fetchone()[0]
    tables = [r[0] for r in con.execute(
        "SELECT name FROM sqlite_master WHERE type='table' "
        "AND name NOT LIKE 'sqlite_%' ORDER BY name")]

    with open(os.path.join(args.out_dir, 'schema.sql'), 'w', encoding='utf-8') as fh:
        fh.write(f'PRAGMA user_version = {uv};\n')
        for ddl in con.execute(
                "SELECT sql FROM sqlite_master WHERE type='table' "
                "AND name NOT LIKE 'sqlite_%' ORDER BY name"):
            fh.write(ddl[0].strip() + ';\n\n')

    for table in tables:
        cols = [c[1] for c in con.execute(f'PRAGMA table_info("{table}")')]
        rows = con.execute(f'SELECT * FROM "{table}"').fetchall()
        path = os.path.join(args.out_dir, f'{table}.sql')
        with open(path, 'w', encoding='utf-8') as fh:
            fh.write(f'-- {table} ({len(rows)} rows), columns: {", ".join(cols)}\n')
            for row in rows:
                values = ', '.join(sql_literal(v) for v in row)
                fh.write(f'INSERT INTO {table} VALUES ({values});\n')
        print(f'{table}: {len(rows)} rows')

    con.close()
    print(f'wrote {len(tables)} table files + schema.sql to {args.out_dir}')


if __name__ == '__main__':
    main()
