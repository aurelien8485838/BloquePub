#!/usr/bin/env python3
"""Collect review evidence, not a licence approval or proof of final linkage.
Python 3.11+. Archive bytes are checked against the committed Cargo.lock.
"""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import re
import tarfile
import tomllib

TARGETS = ('aarch64-linux-android', 'armv7-linux-androideabi',
           'i686-linux-android', 'x86_64-linux-android')
REGISTRY = 'registry+https://github.com/rust-lang/crates.io-index'
ROOT_NAME = 'bloquepub-tcp-spike'
MAX_FILE = 2 * 1024 * 1024
MAX_TOTAL = 16 * 1024 * 1024
NOTICE = re.compile(r'^(?:licen[cs]e|copying|copyright|notice|unlicense|authors)(?:$|[._-])', re.I)


def digest(data):
    return hashlib.sha256(data).hexdigest()


def file_digest(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def lock_entries(lock):
    entries = {}
    local = []
    for p in lock['package']:
        name, version = p['name'], p['version']
        if not re.fullmatch(r'[A-Za-z0-9_-]+', name) or not re.fullmatch(r'[A-Za-z0-9.+-]+', version):
            raise ValueError('Unsafe package name/version')
        if 'source' not in p:
            local.append((name, version))
            continue
        key = (name, version)
        if key in entries or p['source'] != REGISTRY or not re.fullmatch(r'[a-f0-9]{64}', p.get('checksum', '')):
            raise ValueError(f'Unapproved or ambiguous lock entry: {key}')
        entries[key] = p['checksum']
    if len(local) != 1 or local[0][0] != ROOT_NAME or not entries:
        raise ValueError('Unexpected workspace')
    return entries, local[0]


def graph_members(meta, entries, local):
    """All reachable resolve edges, deliberately including build/dev edges.
    Cargo metadata is not a linker map; never infer that every node ships.
    """
    packages = {}
    seen_keys = set()
    for p in meta['packages']:
        key = (p['name'], p['version'])
        if p['id'] in packages or key in seen_keys or (key != local and (key not in entries or p.get('source') != REGISTRY)):
            raise ValueError(f'Unknown or ambiguous metadata package: {key}')
        if key == local and p.get('source') is not None:
            raise ValueError('Local root has unexpected source')
        packages[p['id']] = key
        seen_keys.add(key)
    graph = meta['resolve']
    root = graph['root']
    if packages.get(root) != local or meta['workspace_members'] != [root]:
        raise ValueError('Unexpected graph root/workspace')
    nodes = {}
    for n in graph['nodes']:
        if n['id'] in nodes or n['id'] not in packages:
            raise ValueError('Unknown or duplicate graph node')
        nodes[n['id']] = n['dependencies']
    todo, seen = [root], set()
    while todo:
        node = todo.pop()
        if node in seen:
            continue
        if node not in nodes:
            raise ValueError('Missing graph node')
        seen.add(node)
        todo.extend(nodes[node])
    result = {packages[n] for n in seen} - {local}
    if not {n for n, _ in result}.issuperset({'jni', 'smoltcp'}):
        raise ValueError('Incomplete engine graph')
    return result


def safe_relative(name):
    p = PurePosixPath(name)
    if not name or '\\' in name or p.is_absolute() or '..' in p.parts or ':' in name or not p.parts:
        raise ValueError(f'Unsafe archive path: {name}')
    return p.as_posix()


def inspect_archive(archive, key, expected, destination):
    if file_digest(archive) != expected:
        raise ValueError(f'Archive checksum mismatch: {key}')
    prefix = '-'.join(key) + '/'
    with tarfile.open(archive, 'r:gz') as t:
        members = {}
        for member in t:
            name = safe_relative(member.name)
            if name == prefix[:-1] and member.isdir():
                continue
            if not name.startswith(prefix):
                raise ValueError('Archive outside package root')
            relative = safe_relative(name[len(prefix):])
            if relative in members:
                raise ValueError('Duplicate archive path')
            members[relative] = member
        def read(name):
            m = members[name]
            if not m.isfile() or not 0 < m.size <= MAX_FILE:
                raise ValueError(f'Nonregular, empty or oversized evidence: {name}')
            with t.extractfile(m) as stream:
                b = stream.read(MAX_FILE + 1)
            if len(b) != m.size:
                raise ValueError('Truncated evidence')
            return b
        manifest = read('Cargo.toml')
        p = tomllib.loads(manifest.decode('utf-8'))['package']
        if (p['name'], p['version']) != key:
            raise ValueError('Manifest identity mismatch')
        licence = p.get('license')
        licence_file = p.get('license-file')
        if licence is not None and (not isinstance(licence, str) or not licence.strip()):
            raise ValueError('Malformed licence expression')
        explicit = safe_relative(licence_file) if licence_file else None
        if explicit and explicit not in members:
            raise ValueError('Declared licence file absent')
        # Never extract arbitrary tar paths. Store evidence under numbered names.
        selected = sorted(n for n, m in members.items() if not m.isdir() and
                          (NOTICE.match(PurePosixPath(n).name) or n == explicit))
        files = []
        total = 0
        destination.mkdir(parents=True, exist_ok=False)
        for i, name in enumerate(selected):
            b = read(name)
            total += len(b)
            if total > MAX_TOTAL:
                raise ValueError('Evidence exceeds per-package budget')
            saved = f'{i:04d}.txt'
            (destination / saved).write_bytes(b)
            files.append({'archive_path': name, 'evidence_file': saved, 'sha256': digest(b), 'bytes': len(b)})
        (destination / 'Cargo.toml').write_bytes(manifest)
        return {'license': licence, 'license_file': licence_file,
                'manifest_sha256': digest(manifest), 'files': files,
                'evidence_status': 'review_required' if (licence or explicit) and files else 'missing_declaration_or_text'}


def collect(lock_path, metadata_dir, cache, out):
    lock_bytes = lock_path.read_bytes()
    entries, local = lock_entries(tomllib.loads(lock_bytes.decode('utf-8')))
    if out.exists():
        raise ValueError('Output directory must not already exist')
    graphs = {target: graph_members(json.loads((metadata_dir / (target + '.json')).read_text()), entries, local)
              for target in TARGETS}
    out.mkdir(parents=True)
    records = []
    for key, sha in sorted(entries.items()):
        filename = '-'.join(key) + '.crate'
        targets = [target for target in TARGETS if key in graphs[target]]
        # Cargo registry cache has one subdirectory per source. Only consider regular files.
        archives = sorted(p for p in cache.glob('*/' + filename) if p.is_file() and not p.is_symlink())
        record = {'name': key[0], 'version': key[1], 'lock_sha256': sha, 'resolved_targets': targets}
        if not archives:
            record['evidence_status'] = 'archive_unavailable'
        else:
            for archive in archives:
                if file_digest(archive) != sha:
                    raise ValueError(f'Archive checksum mismatch: {key}')
            record.update(inspect_archive(archives[0], key, sha, out / '-'.join(key)))
        records.append(record)
    report = {'schema': 1, 'cargo_lock_sha256': digest(lock_bytes),
              'scope': 'Reachable Cargo resolve graph per target, includes build/dev edges; not final binary linkage.',
              'legal_approval': False, 'targets': list(TARGETS), 'packages': records}
    (out / 'inventory.json').write_text(json.dumps(report, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
    gaps = [r for r in records if r['resolved_targets'] and r['evidence_status'] != 'review_required']
    print(f'Rust licence evidence: {len(records)} locked packages, {len(gaps)} reachable evidence gaps; legal review pending')
    return not gaps


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for field in ('lock', 'metadata', 'cache', 'out'):
        parser.add_argument(field, type=Path)
    args = parser.parse_args()
    if not collect(args.lock, args.metadata, args.cache, args.out):
        raise SystemExit(1)


if __name__ == '__main__':
    main()
