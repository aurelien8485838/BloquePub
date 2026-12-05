#!/usr/bin/env python3
"""Source-policy regression tests (not Android instrumentation)."""
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / 'app/src/main'
A = '{http://schemas.android.com/apk/res/android}'
JAVA = MAIN / 'java/fr/bloquepub/app'
PERMISSIONS = {'INTERNET', 'ACCESS_NETWORK_STATE', 'FOREGROUND_SERVICE',
               'FOREGROUND_SERVICE_SPECIAL_USE', 'POST_NOTIFICATIONS',
               'RECEIVE_BOOT_COMPLETED', 'REQUEST_INSTALL_PACKAGES'}
DOMAINS = {'root', 'file', 'database', 'sharedpref', 'external', 'device_root',
           'device_file', 'device_database', 'device_sharedpref'}


def check_manifest(manifest):
    assert {p.get(A+'name') for p in manifest.findall('uses-permission')} == {'android.permission.'+p for p in PERMISSIONS}
    assert all(p.tag == 'uses-permission' for p in manifest if p.tag.startswith('uses-permission'))
    assert len(manifest.findall('uses-permission')) == len(PERMISSIONS)
    assert all(set(p.attrib) == {A+'name'} and not list(p) for p in manifest.findall('uses-permission'))
    assert A+'sharedUserId' not in manifest.attrib and A+'sharedUserLabel' not in manifest.attrib
    app = manifest.find('application')
    for key, value in {'allowBackup':'false','fullBackupContent':'false',
                       'dataExtractionRules':'@xml/data_extraction_rules',
                       'usesCleartextTraffic':'false'}.items():
        assert app.get(A+key) == value, key
    expected = {'.MainActivity': ('activity','true',None),
                '.TestCenterActivity': ('activity','false',None),
                '.DnsVpn': ('service','true','android.permission.BIND_VPN_SERVICE'),
                '.RefreshJob': ('service','true','android.permission.BIND_JOB_SERVICE'),
                '.ApkProvider': ('provider','false',None)}
    actual = {c.get(A+'name'):(c.tag,c.get(A+'exported'),c.get(A+'permission'))
              for c in app if c.tag in {'activity','activity-alias','service','receiver','provider'}}
    assert actual == expected
    assert sum(c.tag in {'activity','activity-alias','service','receiver','provider'} for c in app) == len(expected)
    assert app.get(A+'networkSecurityConfig') is None
    assert app.get(A+'debuggable') in (None, 'false')
    p = app.find('provider')
    assert p.get(A+'authorities') == '${applicationId}.apk'
    assert p.get(A+'grantUriPermissions') == 'false'
    assert set(p.attrib) == {A+k for k in ('name','authorities','exported','grantUriPermissions')}
    assert [(g.tag,g.attrib) for g in p] == [('grant-uri-permission',{A+'path':'/BloquePub.apk'})]
    assert not list(p[0])


def check_backup(rules):
    assert rules.tag == 'data-extraction-rules' and not rules.attrib
    assert sorted(node.tag for node in rules) == ['cloud-backup','device-transfer']
    for node in rules:
        assert not node.attrib
        assert len(node) == len(DOMAINS)
        assert all(e.tag == 'exclude' and set(e.attrib) == {'domain','path'} and e.get('path') == '.' and not list(e) for e in node)
        assert {e.get('domain') for e in node} == DOMAINS


class PrivacyPolicy(unittest.TestCase):
    def manifest(self):
        return ET.parse(MAIN/'AndroidManifest.xml').getroot()
    def rules(self):
        return ET.parse(MAIN/'res/xml/data_extraction_rules.xml').getroot()
    def test_manifest(self):
        check_manifest(self.manifest())
    def test_backup(self):
        check_backup(self.rules())
    def test_permission_addition_rejected(self):
        m = self.manifest(); ET.SubElement(m,'uses-permission',{A+'name':'android.permission.READ_CONTACTS'})
        with self.assertRaises(AssertionError): check_manifest(m)
    def test_exported_test_center_rejected(self):
        m = self.manifest(); m.find("application/activity[@"+A+"name='.TestCenterActivity']").set(A+'exported','true')
        with self.assertRaises(AssertionError): check_manifest(m)
    def test_vpn_permission_removed_rejected(self):
        m = self.manifest(); del m.find('application/service').attrib[A+'permission']
        with self.assertRaises(AssertionError): check_manifest(m)
    def test_broad_uri_grant_rejected(self):
        m = self.manifest(); m.find('application/provider').set(A+'grantUriPermissions','true')
        with self.assertRaises(AssertionError): check_manifest(m)
    def test_prefix_grant_rejected(self):
        m = self.manifest(); p=m.find('application/provider/grant-uri-permission'); p.attrib={A+'pathPrefix':'/'}
        with self.assertRaises(AssertionError): check_manifest(m)
    def test_missing_transfer_exclusion_rejected(self):
        r=self.rules(); node=r.find('device-transfer'); node.remove(node.find("exclude[@domain='sharedpref']"))
        with self.assertRaises(AssertionError): check_backup(r)
    def test_cleartext_rejected(self):
        m=self.manifest();m.find('application').set(A+'usesCleartextTraffic','true')
        with self.assertRaises(AssertionError): check_manifest(m)
    def test_permission_attributes_rejected(self):
        for attribute, value in (('maxSdkVersion','32'), ('usesPermissionFlags','neverForLocation')):
            with self.subTest(attribute=attribute):
                m=self.manifest(); m.find('uses-permission').set(A+attribute,value)
                with self.assertRaises(AssertionError): check_manifest(m)
    def test_shared_uid_rejected(self):
        m=self.manifest(); m.set(A+'sharedUserId','fr.example.shared')
        with self.assertRaises(AssertionError): check_manifest(m)
    def test_debuggable_placeholder_rejected(self):
        m=self.manifest(); m.find('application').set(A+'debuggable','${debuggable}')
        with self.assertRaises(AssertionError): check_manifest(m)
    def test_provider_extra_path_permission_rejected(self):
        m=self.manifest(); ET.SubElement(m.find('application/provider'),'path-permission',{A+'pathPrefix':'/', A+'readPermission':'android.permission.INTERNET'})
        with self.assertRaises(AssertionError): check_manifest(m)
    def test_provider_extra_attributes_rejected(self):
        for key,value in (('multiprocess','true'),('readPermission','android.permission.INTERNET')):
            with self.subTest(key=key):
                m=self.manifest(); m.find('application/provider').set(A+key,value)
                with self.assertRaises(AssertionError): check_manifest(m)
    def test_duplicate_backup_section_rejected(self):
        r=self.rules(); node=ET.SubElement(r,'cloud-backup'); ET.SubElement(node,'include',{'domain':'file','path':'.'})
        with self.assertRaises(AssertionError): check_backup(r)
    def test_duplicate_backup_exclusion_rejected(self):
        r=self.rules(); ET.SubElement(r.find('device-transfer'),'exclude',{'domain':'file','path':'.'})
        with self.assertRaises(AssertionError): check_backup(r)
    def test_unexpected_backup_domain_rejected(self):
        r=self.rules(); ET.SubElement(r.find('cloud-backup'),'exclude',{'domain':'unknown','path':'other'})
        with self.assertRaises(AssertionError): check_backup(r)

    def test_report_state_source_contract(self):
        s=(JAVA/'TestCenterActivity.java').read_text()
        save=s.split('void onSaveInstanceState(Bundle out)',1)[1].split('void onActivityResult',1)[0]
        self.assertNotIn('putString(',save)
        for marker in ('PrivacyUi.privateInput(notes)', 'result.setSaveEnabled(false)',
                       'getLastNonConfigurationInstance()', 'setRecentsScreenshotEnabled(false)',
                       'PrivacyUi.copySensitive(this', 'openOutputStream(destination,"wt")'):
            self.assertIn(marker,s)
    def test_privacy_helpers_source_contract(self):
        s=(JAVA/'PrivacyUi.java').read_text()
        for marker in ('setSaveEnabled(false)', 'IMPORTANT_FOR_AUTOFILL_NO',
                       'IME_FLAG_NO_PERSONALIZED_LEARNING', 'android.content.extra.IS_SENSITIVE'):
            self.assertIn(marker,s)
        self.assertLess(s.index('clip.getDescription().setExtras(flags)'),s.index('clipboard.setPrimaryClip(clip)'))
        main=(JAVA/'MainActivity.java').read_text()
        self.assertIn('PrivacyUi.privateInput(e)',main)
        self.assertIn('PrivacyUi.copySensitive(this',main)
    def test_provider_read_only_source_contract(self):
        s=(JAVA/'ApkProvider.java').read_text()
        self.assertIn('!URI.equals(u)||!"r".equals(mode)',s)
        self.assertIn('Updates.openVerified(getContext())',s)
        self.assertIn('ParcelFileDescriptor.MODE_READ_ONLY',(JAVA/'Updates.java').read_text())
        self.assertEqual(s.count('throw new UnsupportedOperationException()'),3)

    def test_update_metadata_and_cache_contract(self):
        s=(JAVA/'Updates.java').read_text()
        for marker in ('if (asset != null) throw new IOException', 'string(asset, "digest")',
                       'string(asset, "browser_download_url")', 'integer(asset, "size")',
                       'r.same(saved(c)) && valid(c, apk(c), r)', 'Net.copy(in, out, r.size)'):
            self.assertIn(marker,s)
        self.assertNotIn('BloquePub.apk.sha256',s)
    def test_canonical_update_repository(self):
        updates=(JAVA/'Updates.java').read_text()
        policy=(JAVA/'UpdatePolicy.java').read_text()
        self.assertIn('static final String API = "https://api.github.com/repos/aurelien8485838/Pepouze/releases/latest";', updates)
        self.assertIn('static final String BASE = "https://github.com/aurelien8485838/Pepouze/releases/download/";', policy)
        self.assertNotIn('aurelien8485838/BloquePub', updates+policy)
        self.assertIn('static final String NAME = "BloquePub.apk";', policy)
        self.assertIn('Net.get(API, false, metadataBudget)', updates)
        self.assertIn('Net.get(r.url(), true, downloadBudget)', updates)

    def test_update_promotion_contract(self):
        s=(JAVA/'Updates.java').read_text()
        self.assertLess(s.index('if (!UpdatePolicy.matches(f, r))'),s.index('pm.getPackageArchiveInfo'))
        self.assertLess(s.index('if (!valid(c, tmp, r))'),s.index('tmp.renameTo(apk(c))'))
        self.assertLess(s.index('tmp.renameTo(apk(c))'),s.index('proof.renameTo(receipt(c))'))
        self.assertIn('finally { tmp.delete(); proof.delete(); }',s)
    def test_update_rechecked_at_handoff(self):
        s=(JAVA/'Updates.java').read_text()
        handoff=s.split('ParcelFileDescriptor openVerified',1)[1].split('private static void remove',1)[0]
        self.assertIn('!ready(c)',handoff)
        self.assertIn('return ParcelFileDescriptor.open',handoff)
        self.assertIn('Updates.ready(app)',(JAVA/'MainActivity.java').read_text())

    def test_export_is_worker_only_and_content_uri(self):
        s=(JAVA/'TestCenterActivity.java').read_text().split('void onActivityResult(',1)[1].split('void onResume()',1)[0]
        self.assertIn('Context app=getApplicationContext()',s)
        self.assertLess(s.index('"content".equals(destination.getScheme())'),s.index('REPORT_IO.exportBytes('))
        self.assertIn('()->app.getContentResolver().openOutputStream(destination,"wt")',s)
        self.assertNotIn('takePersistableUriPermission',s)
        self.assertNotIn('try(OutputStream',s)
    def test_report_deletion_checked(self):
        s=(JAVA/'EnduranceProbe.java').read_text().split('void clear()',1)[1].split('boolean isBusy()',1)[0]
        self.assertIn('checkpoint.delete();ReportIo.requireAbsent(checkpoint.getBaseFile())',s)
        self.assertIn('if(error.isEmpty()){log=null;previous="";}',s)
    def test_recovery_budget_wiring(self):
        s=(JAVA/'DnsVpn.java').read_text()
        self.assertIn('if(retry){recoverTunnel(reason);return recovering?START_STICKY:START_NOT_STICKY;}',s)
        self.assertIn('if(recovering)return START_STICKY;',s)
        self.assertIn('if(!stopping&&recovering&&tun==null)startTunnel(true);',s)
        self.assertIn('recovery.nextDelay(stopping||VpnService.prepare(this)!=null)',s)
    def test_recovery_notification_not_stale(self):
        s=(JAVA/'DnsVpn.java').read_text().split('void tunnelFailed(',1)[1].split('private volatile boolean stopping',1)[0]
        self.assertIn('recovering=true;updateTunnelNotification(R.string.protection_reconnecting);MAIN.postDelayed(recover',s)

    def test_vpn_stale_lifecycle_callbacks(self):
        s=(JAVA/'DnsVpn.java').read_text()
        self.assertIn('if(callback!=this||stopping)return;Resolver r=resolver',s)
        revoke=s.split('void onRevoke()',1)[1].split('private void closeTunnel()',1)[0]
        self.assertIn('MAIN.post(()->{if(destroyed)return;',revoke)
        self.assertIn('void onDestroy(){destroyed=true;',s)
        loop=s.split('private void loop(',1)[1].split('private byte[] resolveDns(',1)[0]
        self.assertNotIn('getSharedPreferences',loop)
        self.assertIn('MAIN.post(()->tunnelFailed(token,',loop)

    def test_dns_outage_does_not_close_tun(self):
        s=(JAVA/'DnsVpn.java').read_text()
        watchdog=s.split('private final Runnable watchdog=',1)[1].split('// All tunnel transitions',1)[0]
        self.assertIn('r.prolongedOutage()',watchdog)
        self.assertIn('refreshTunnelNotification()',watchdog)
        self.assertNotIn('tunnelFailed(',watchdog)
        self.assertNotIn('closeTunnel(',watchdog)
        self.assertIn('case DNS_OUTAGE: message=R.string.dns_outage',s)
        self.assertIn('case DNS_OUTAGE_UDP_ONLY: message=R.string.dns_outage_udp_only',s)
        self.assertIn('active=false;dnsOutage=false;resolver=null',s)

if __name__ == '__main__': unittest.main(verbosity=2)
