#!/usr/bin/env python3
import importlib.util
import pathlib
import struct
import tempfile
import unittest
import zipfile

ROOT=pathlib.Path(__file__).parent

def load(name):
    spec=importlib.util.spec_from_file_location(name,ROOT/(name+'.py'))
    m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m

elf=load('check-elf-alignment');apk=load('check-tcp-apk')

class Checks(unittest.TestCase):
    def test_alignment(self):
        self.assertEqual(elf.verify(' LOAD 0x004000 0x008000 0x008000 0x100 0x100 R E 0x4000'),1)
    def test_small_alignment(self):
        with self.assertRaises(ValueError):elf.verify('LOAD 0x0 0x0 0x0 0x10 0x10 R 0x1000')
    def test_incongruent(self):
        with self.assertRaises(ValueError):elf.verify('LOAD 0x1000 0x0 0x0 0x10 0x10 R 0x4000')
    def test_no_load(self):
        with self.assertRaises(ValueError):elf.verify('DYNAMIC foo')
    def make_apk(self,p,abis):
        with zipfile.ZipFile(p,'w') as z:
            z.writestr('classes.dex',b'dex\n')
            for abi,(cls,machine) in abis.items():
                b=bytearray(64);b[:4]=b'\x7fELF';b[4]=cls;b[5]=1;struct.pack_into('<H',b,18,machine)
                z.writestr(f'lib/{abi}/libbloquepub_tcp_spike.so',b)
    def test_apk_native_free(self):
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d)/'app.apk';self.make_apk(p,{});apk.check(p,True)
    def test_apk_four_abis(self):
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d)/'app.apk';self.make_apk(p,apk.ABIS);apk.check(p)
            with self.assertRaises(ValueError):apk.check(p,True)
    def test_apk_missing_abi(self):
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d)/'app.apk';self.make_apk(p,{'x86':apk.ABIS['x86']})
            with self.assertRaises(ValueError):apk.check(p)
    def test_apk_wrong_arch(self):
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d)/'app.apk';abis=dict(apk.ABIS);abis['arm64-v8a']=(2,62);self.make_apk(p,abis)
            with self.assertRaises(ValueError):apk.check(p)

    def test_duplicate_non_native_entry(self):
        import warnings
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d)/'app.apk';self.make_apk(p,apk.ABIS)
            with warnings.catch_warnings():
                warnings.simplefilter('ignore', UserWarning)
                with zipfile.ZipFile(p,'a') as z:z.writestr('classes.dex',b'different')
            with self.assertRaisesRegex(ValueError,'Duplicate'):apk.check(p)
    def test_unsafe_paths(self):
        for name in ('../outside','assets/../../outside','/absolute','assets\\outside'):
            with self.subTest(name=name), tempfile.TemporaryDirectory() as d:
                p=pathlib.Path(d)/'app.apk';self.make_apk(p,apk.ABIS)
                with zipfile.ZipFile(p,'a') as z:z.writestr(name,b'x')
                with self.assertRaisesRegex(ValueError,'Unsafe'):apk.check(p)

if __name__=='__main__':unittest.main(verbosity=2)
