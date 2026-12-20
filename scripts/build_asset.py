#!/usr/bin/env python3
"""
Build the dictionary asset from the text SQL in data/dict/.

schema.sql creates the tables, every <table>.sql inserts its rows; the file
order is irrelevant (foreign keys are validated afterwards, not enforced
during load). Fails closed: integrity_check and foreign_key_check must come
back clean, otherwise nothing is written. The output is built in a temp file
and moved into place only after validation passes.
"""
import argparse
import hashlib
import os
import re
import shutil
import sqlite3
import tempfile

DICT_DIR = os.path.join(
    os.path.dirname(os.path.abspath(__file__)), '..', 'data', 'dict'
)


def sidecar_path(asset_path):
    # Same stem as the asset, .sha256 instead of the data extension; the app
    # reads it at launch to decide whether the extracted DB is stale.
    return os.path.splitext(asset_path)[0] + '.sha256'


def write_hash_sidecar(asset_path):
    digest = hashlib.sha256()
    with open(asset_path, 'rb') as f:
        for chunk in iter(lambda: f.read(1 << 20), b''):
            digest.update(chunk)
    hex_digest = digest.hexdigest()
    sidecar = sidecar_path(asset_path)
    tmp = sidecar + '.tmp'
    with open(tmp, 'w', encoding='utf-8') as f:
        f.write(hex_digest)
    os.replace(tmp, sidecar)
    return hex_digest


def app_data_version():
    # The constant is the SQLDelight schema version; SQLDelight validates it
    # when the extracted DB opens, so the asset must carry exactly this value.
    path = os.path.join(
        os.path.dirname(os.path.abspath(__file__)), '..',
        'buildSrc', 'src', 'main', 'kotlin', 'AppAssets.kt',
    )
    match = re.search(
        r'APP_DATA_DATABASE_VERSION\s*=\s*(\d+)',
        open(path, encoding='utf-8').read(),
    )
    if not match:
        raise SystemExit('APP_DATA_DATABASE_VERSION not found in AppAssets.kt')
    return int(match.group(1))


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n')[1])
    ap.add_argument('out', help='asset file to write')
    ap.add_argument('--dict-dir', default=DICT_DIR)
    args = ap.parse_args()

    schema = open(os.path.join(args.dict_dir, 'schema.sql'), encoding='utf-8').read()
    table_files = sorted(
        f for f in os.listdir(args.dict_dir) if f.endswith('.sql') and f != 'schema.sql'
    )

    # build in the system temp dir, not next to the output: Gradle's asset
    # task prunes unknown files from the output directory and would delete
    # an in-place temp file mid-build
    fd, tmp = tempfile.mkstemp(suffix='.sql')
    os.close(fd)
    try:
        con = sqlite3.connect(tmp)
        con.executescript(schema)
        con.execute(f'PRAGMA user_version = {app_data_version()}')
        total = 0
        for name in table_files:
            sql = open(os.path.join(args.dict_dir, name), encoding='utf-8').read()
            con.executescript(sql)
            total += con.execute(
                f'SELECT COUNT(*) FROM "{name[:-4]}"').fetchone()[0]
        integrity = con.execute('PRAGMA integrity_check').fetchone()[0]
        fk = con.execute('PRAGMA foreign_key_check').fetchall()
        con.close()
        if integrity != 'ok':
            raise SystemExit(f'integrity_check failed: {integrity}')
        if fk:
            raise SystemExit(f'foreign_key_check violations: {fk[:5]}')
        os.makedirs(os.path.dirname(os.path.abspath(args.out)), exist_ok=True)
        shutil.move(tmp, args.out)
        digest = write_hash_sidecar(args.out)
        print(f'built {args.out}: {total} rows in {len(table_files)} tables, '
              f'integrity=ok, fk=0, sha256={digest}')
    finally:
        if os.path.exists(tmp):
            os.remove(tmp)


if __name__ == '__main__':
    main()
