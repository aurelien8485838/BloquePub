#!/usr/bin/env python3
"""Validate packaging of the experimental (or native-free ordinary) debug APK."""
import argparse
import struct
import zipfile

ABIS = {'arm64-v8a': (2, 183), 'armeabi-v7a': (1, 40), 'x86': (1, 3), 'x86_64': (2, 62)}

def check(apk, ordinary=False):
    with zipfile.ZipFile(apk) as z:
        names = z.namelist()
        if len(names) != len(set(names)):
            raise ValueError('Duplicate APK entries')
        if any(n.startswith('/') or '\\' in n or '..' in n.split('/') for n in names):
            raise ValueError('Unsafe APK entry path')
        if z.testzip() is not None:
            raise ValueError('Corrupt APK')
        libs = [n for n in names if n.startswith('lib/') and n.endswith('.so')]
        if ordinary:
            if libs:
                raise ValueError('Unexpected native code in ordinary APK')
            return
        expected = {f'lib/{abi}/libbloquepub_tcp_spike.so' for abi in ABIS}
        if set(libs) != expected or len(libs) != len(expected):
            raise ValueError('Missing, duplicate or unexpected native libraries')
        for path in libs:
            abi = path.split('/')[1]
            cls, machine = ABIS[abi]
            with z.open(path) as f:
                h = f.read(64)
            if len(h) < 52 or h[:4] != b'\x7fELF' or h[4] != cls or h[5] != 1 or struct.unpack_from('<H', h, 18)[0] != machine:
                raise ValueError(f'ELF architecture mismatch: {path}')

if __name__ == '__main__':
    p = argparse.ArgumentParser()
    p.add_argument('--ordinary', action='store_true')
    p.add_argument('apk')
    a = p.parse_args()
    check(a.apk, a.ordinary)
    print('APK packaging OK')
