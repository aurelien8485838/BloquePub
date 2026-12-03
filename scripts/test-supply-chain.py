#!/usr/bin/env python3
import importlib.util
import pathlib
import unittest
import copy
p=pathlib.Path(__file__).with_name('check-supply-chain.py')
spec=importlib.util.spec_from_file_location('policy',p)
m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
class Policy(unittest.TestCase):
    def setUp(self):
        self.sha='a'*40
        self.pins={'actions/checkout':{'sha':self.sha,'runtime':'node24'}}
        self.line='      - uses: actions/checkout@'+self.sha+' # v5'
        self.lock={'package':[{'name':'bloquepub-tcp-spike'},{'name':'dep','source':m.REGISTRY,'checksum':'b'*64}]}
    def test_pinned(self): self.assertEqual(m.check_workflow(self.line,self.pins),1)
    def test_tag(self):
        with self.assertRaises(ValueError): m.check_workflow(self.line.replace(self.sha,'v5'),self.pins)
    def test_wrong_sha(self):
        with self.assertRaises(ValueError): m.check_workflow(self.line.replace(self.sha,'c'*40),self.pins)
    def test_unknown_action(self):
        with self.assertRaises(ValueError): m.check_workflow(self.line.replace('checkout','unknown'),self.pins)
    def test_missing_action(self):
        with self.assertRaises(ValueError): m.check_workflow('',self.pins)
    def test_lock(self): self.assertEqual(m.check_lock(self.lock),1)
    def test_git_source(self):
        self.lock['package'][1]['source']='git+https://example.invalid/repo'
        with self.assertRaises(ValueError): m.check_lock(self.lock)
    def test_no_checksum(self):
        del self.lock['package'][1]['checksum']
        with self.assertRaises(ValueError): m.check_lock(self.lock)
    def test_extra_local(self):
        self.lock['package'].append({'name':'other'})
        with self.assertRaises(ValueError): m.check_lock(self.lock)
class WindowsBuildPolicy(unittest.TestCase):
    def test_debug_only(self):
        # Static regression for the supported Windows build entry point.
        text = (p.parent / 'build-windows.ps1').read_text(encoding='utf-8')
        commands = [line.strip() for line in text.splitlines() if '& gradle ' in line.lower()]
        self.assertEqual(commands, ['$gradleVersion = & gradle --version',
                                    '& gradle --no-daemon :app:lintDebug :app:assembleDebug'])
        self.assertNotIn('BP_KEYSTORE', text)
        self.assertNotIn('Copy-Item', text)

if __name__=='__main__': unittest.main(verbosity=2)
