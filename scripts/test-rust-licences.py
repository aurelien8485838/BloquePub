#!/usr/bin/env python3
import copy
import importlib.util
import io
import json
from pathlib import Path
import tarfile
import tempfile
import unittest

spec = importlib.util.spec_from_file_location('collector', Path(__file__).with_name('collect-rust-licences.py'))
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)


class Evidence(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.cache = self.root / 'cache' / 'registry'
        self.cache.mkdir(parents=True)
        self.meta_dir = self.root / 'metadata'
        self.meta_dir.mkdir()
        self.local = (m.ROOT_NAME, '0.1.0')
        self.entries = {}
        for name in ('jni', 'smoltcp', 'inactive'):
            self.archive(name)
        self.meta = {
            'workspace_members': ['root'],
            'packages': [{'id': 'root', 'name': self.local[0], 'version': self.local[1], 'source': None}] +
                        [{'id': n, 'name': n, 'version': '1.0.0', 'source': m.REGISTRY} for n in ('jni', 'smoltcp', 'inactive')],
            'resolve': {'root': 'root', 'nodes': [{'id': 'root', 'dependencies': ['jni', 'smoltcp']},
                                               {'id': 'jni', 'dependencies': []}, {'id': 'smoltcp', 'dependencies': []},
                                               {'id': 'inactive', 'dependencies': []}]}}
        self.write_inputs()

    def archive(self, name, declaration='license = "MIT OR Apache-2.0"', files=None):
        version = '1.0.0'
        path = self.cache / f'{name}-{version}.crate'
        manifest = f'[package]\nname = "{name}"\nversion = "{version}"\n{declaration}\n'.encode()
        with tarfile.open(path, 'w:gz') as t:
            for k, v in [('Cargo.toml', manifest)] + (files if files is not None else [('LICENSE-MIT', b'Example MIT text')]):
                info = tarfile.TarInfo(f'{name}-{version}/{k}')
                info.size = len(v)
                t.addfile(info, io.BytesIO(v))
        self.entries[(name, version)] = m.digest(path.read_bytes())
        return path

    def write_inputs(self):
        self.lock = self.root / 'Cargo.lock'
        text = f'version = 4\n[[package]]\nname = "{self.local[0]}"\nversion = "{self.local[1]}"\n'
        for (n, v), sha in self.entries.items():
            text += f'[[package]]\nname = "{n}"\nversion = "{v}"\nsource = "{m.REGISTRY}"\nchecksum = "{sha}"\n'
        self.lock.write_text(text)
        for target in m.TARGETS:
            (self.meta_dir / (target + '.json')).write_text(json.dumps(self.meta))

    def collect(self):
        return m.collect(self.lock, self.meta_dir, self.cache.parent, self.root / 'out')

    def report(self):
        return json.loads((self.root / 'out' / 'inventory.json').read_text())

    def test_inventory_all_lock_entries_and_scope(self):
        self.assertTrue(self.collect())
        report = self.report()
        self.assertFalse(report['legal_approval'])
        self.assertEqual(len(report['packages']), 3)
        self.assertEqual(report['packages'][0]['resolved_targets'], [])
        self.assertEqual(report['packages'][1]['resolved_targets'], list(m.TARGETS))
        self.assertEqual(report['packages'][1]['license'], 'MIT OR Apache-2.0')
        self.assertEqual(report['packages'][1]['files'][0]['sha256'], m.digest(b'Example MIT text'))

    def test_checksum_mismatch(self):
        (self.cache / 'jni-1.0.0.crate').write_bytes(b'tampered')
        with self.assertRaisesRegex(ValueError, 'checksum mismatch'):
            self.collect()

    def test_missing_reachable_archive_blocks(self):
        (self.cache / 'jni-1.0.0.crate').unlink()
        self.assertFalse(self.collect())
        self.assertEqual(self.report()['packages'][1]['evidence_status'], 'archive_unavailable')

    def test_missing_inactive_archive_reported(self):
        (self.cache / 'inactive-1.0.0.crate').unlink()
        self.assertTrue(self.collect())
        self.assertEqual(self.report()['packages'][0]['evidence_status'], 'archive_unavailable')

    def test_missing_licence_text_blocks(self):
        self.archive('jni', files=[])
        self.write_inputs()
        self.assertFalse(self.collect())

    def test_explicit_licence_file(self):
        self.archive('jni', declaration='license-file = "legal/terms.txt"', files=[('legal/terms.txt', b'Custom text')])
        self.write_inputs()
        self.assertTrue(self.collect())
        self.assertEqual(self.report()['packages'][1]['files'][0]['archive_path'], 'legal/terms.txt')

    def test_missing_explicit_file_rejected(self):
        self.archive('jni', declaration='license-file = "terms.txt"')
        self.write_inputs()
        with self.assertRaisesRegex(ValueError, 'absent'):
            self.collect()

    def test_traversal_rejected(self):
        self.archive('jni', files=[('../LICENSE', b'unsafe')])
        self.write_inputs()
        with self.assertRaisesRegex(ValueError, 'Unsafe archive path'):
            self.collect()

    def test_duplicate_archive_entry_rejected(self):
        self.archive('jni', files=[('LICENSE', b'a'), ('LICENSE', b'b')])
        self.write_inputs()
        with self.assertRaisesRegex(ValueError, 'Duplicate archive path'):
            self.collect()

    def test_duplicate_metadata_identity_rejected(self):
        dup = copy.deepcopy(self.meta['packages'][1])
        dup['id'] = 'another-id'
        self.meta['packages'].append(dup)
        self.write_inputs()
        with self.assertRaisesRegex(ValueError, 'Unknown or ambiguous'):
            self.collect()

    def test_missing_declaration_blocks(self):
        self.archive('jni', declaration='')
        self.write_inputs()
        self.assertFalse(self.collect())

    def test_workflow_independent_and_locked(self):
        text = (Path(__file__).resolve().parents[1] / '.github/workflows/android.yml').read_text()
        job = text.split('  license-evidence:\n', 1)[1].split('  host-test:\n', 1)[0]
        self.assertNotIn('needs:', job)
        self.assertIn('metadata --locked --offline', job)
        self.assertIn('if: always()', job)
        self.assertIn('test-rust-licences.py', job)
        self.assertIn('needs: [android-build, dependency-audit, license-evidence]', text)
        self.assertIn('if: ${{ false }}', text)

    def test_missing_graph_node_rejected(self):
        self.meta['resolve']['nodes'].pop(1)
        self.write_inputs()
        with self.assertRaisesRegex(ValueError, 'Missing graph node'):
            self.collect()

    def test_unknown_package_rejected(self):
        self.meta['packages'][1]['version'] = '9.9.9'
        self.write_inputs()
        with self.assertRaisesRegex(ValueError, 'Unknown or ambiguous'):
            self.collect()

    def test_missing_target_rejected(self):
        (self.meta_dir / (m.TARGETS[0] + '.json')).unlink()
        with self.assertRaises(FileNotFoundError):
            self.collect()

    def test_target_specific_reachability(self):
        meta = copy.deepcopy(self.meta)
        meta['resolve']['nodes'][1]['dependencies'] = ['inactive']
        (self.meta_dir / (m.TARGETS[0] + '.json')).write_text(json.dumps(meta))
        self.assertTrue(self.collect())
        self.assertEqual(self.report()['packages'][0]['resolved_targets'], [m.TARGETS[0]])


if __name__ == '__main__':
    unittest.main(verbosity=2)
