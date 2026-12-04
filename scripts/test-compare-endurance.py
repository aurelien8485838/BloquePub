import importlib.util
from pathlib import Path
import tempfile
import unittest
spec=importlib.util.spec_from_file_location('compare',Path(__file__).with_name('compare-endurance.py'))
m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)

class Test(unittest.TestCase):
    def report(self, pss=40000, charging='false', last=60000, status='TERMINÉE (durée cible atteinte)'):
        def row(t,p): return f'{t};{t};{t//100};{p};1;2;3;4;0;90;{charging};true;false;READY;1;0;0;0;0;0;0;0'
        return '\n'.join(['ENDURANCE LOCALE v1','Version: 1.9.6',f'État: {status}','Durée cible ms: 60000','Intervalle cible ms: 60000','Échantillons: 2','Erreurs de prélèvement: 0',m.HEADER,row(0,pss),row(last,pss+100),'Limites: test'])
    def parse(self,s):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'r.txt';p.write_text(s,encoding='utf-8');return m.parse(p)
    def test_comparison(self):
        a=self.parse(self.report());b=self.parse(self.report(30000));r=m.compare(a,b)
        self.assertEqual(r['delta_candidate_minus_reference']['pss_median_kib'],-10000);self.assertEqual(a['pss_p95_kib'],40100);self.assertTrue(r['comparable_on_recorded_indicators'])
    def test_charging(self):
        a=self.parse(self.report(charging='true'));self.assertIsNone(a['battery_drop_points']);self.assertTrue(a['warnings'])
    def test_incomplete(self): self.assertTrue(self.parse(self.report(last=30000))['warnings'])
    def test_interrupted(self): self.assertTrue(self.parse(self.report(status='EN COURS'))['warnings'])
    def test_missing_pss(self): self.assertTrue(self.parse(self.report(pss=-1))['warnings'])
    def test_bad_rows(self):
        for s in (self.report().replace('Échantillons: 2','Échantillons: 3'),self.report().replace('Limites: test',''),self.report().replace(';READY;',';READY;extra;'),self.report(last=-1)):
            with self.assertRaises(ValueError): self.parse(s)
    def test_bound(self):
        with self.assertRaises(ValueError): self.parse('x'*(m.LIMIT+1))
if __name__=='__main__': unittest.main(verbosity=2)
