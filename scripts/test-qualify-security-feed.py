import importlib.util
import pathlib
import tempfile
import unittest

spec = importlib.util.spec_from_file_location('qualify', pathlib.Path(__file__).with_name('qualify-security-feed.py'))
q = importlib.util.module_from_spec(spec)
spec.loader.exec_module(q)

class Preflight(unittest.TestCase):
    def inspect(self, data):
        with tempfile.TemporaryDirectory() as d:
            p = pathlib.Path(d) / 'feed.txt'
            p.write_bytes(data)
            return q.inspect(p)

    def test_valid(self):
        r = self.inspect(b'# synthetic\r\nBAD.example\r\nbad.example\nother.example')
        self.assertEqual(r['unique_domains'], 2)
        self.assertEqual(r['duplicate_rows'], 1)
        self.assertEqual(r['approval'], 'not_assessed')
        self.assertNotIn('bad.example', str(r))

    def test_invalid(self):
        for data in (b'', b'# only', b'bad.example\r', b'https://bad.example', b'@@||bad.example^', b'bad..example', b'127.0.0.1', b'a_b.example', b'bad.example ', b'LOCALHOST.localdomain', b'x'*255, b'\xff'):
            with self.subTest(data=data), self.assertRaises(ValueError):
                self.inspect(data)

    def test_limits(self):
        with self.assertRaises(ValueError):
            self.inspect(b'x'*(q.MAX_BYTES+1))
        with self.assertRaises(ValueError):
            self.inspect(b''.join(f'd{i}.example\n'.encode() for i in range(q.MAX_DOMAINS+1)))

if __name__ == '__main__':
    unittest.main()
