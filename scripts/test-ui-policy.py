#!/usr/bin/env python3
"""Static source-policy checks, not UI instrumentation or a TalkBack certification."""
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / 'app/src/main'
JAVA = MAIN / 'java/fr/bloquepub/app'
RES = MAIN / 'res'

def source(name):
    return (JAVA / (name + '.java')).read_text()

def contrast(a, b):
    def lum(s):
        rgb = [int(s[i:i+2],16)/255 for i in (1,3,5)]
        return sum(w*(c/12.92 if c <= .04045 else ((c+.055)/1.055)**2.4) for w,c in zip((.2126,.7152,.0722),rgb))
    low, high = sorted((lum(a), lum(b)))
    return (high+.05)/(low+.05)

class UiPolicy(unittest.TestCase):
    def test_security_status_distinct_from_tunnel(self):
        s=source('MainActivity')
        self.assertIn('securityStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE)',s)
        self.assertIn('setIfChanged(securityStatus,Rules.current().homeProtectionText(state.full()))',s)
        self.assertIn('R.string.ui_security_status',s)
        self.assertIn('protection==Protection.ACTIVE&&!tunnelReady',source('SecurityRulePublication'))
    def test_shared_security_diagnostics_entry_points(self):
        main=source('MainActivity'); center=source('TestCenterActivity'); shared=source('SecurityDiagnosticActivity')
        for host in (main,center):
            self.assertIn('extends SecurityDiagnosticActivity',host)
            self.assertIn('getString(R.string.ui_device_security)',host)
            self.assertIn('super.onResume()',host)
            self.assertIn('super.onPause()',host)
            self.assertIn('super.onActivityResult(',host)
            self.assertNotIn('getActiveAdmins()',host)
        self.assertIn('this::deviceSecurity',main)
        self.assertIn('if(!resumed||operationBlocked())return;deviceSecurity();',center)
        self.assertIn('if(request==SECURITY_EXPORT)receiveSecurityExport(code,data);',shared)
        self.assertIn('securityResumed=false;permissionsRequest++;super.onPause();',shared)
        self.assertIn('!securityResumed||request!=permissionsRequest',shared)
        self.assertNotIn('SecurityDiagnosticActivity',(MAIN/'AndroidManifest.xml').read_text())
        self.assertIn('private static final int SECURITY_EXPORT=12;',shared)
        self.assertIn('private static final int EXPORT=41, IMPORT=42;',center)
    def test_exception_status_tracks_applied_revision(self):
        s=source('MainActivity')
        r=source('Rules')
        self.assertIn('Rules.exceptionsPending()?View.VISIBLE:View.GONE',s)
        self.assertIn('Rules.isCurrentExceptionEdit(edit)',s)
        self.assertIn('applied&&!Rules.exceptionsPending()',s)
        self.assertEqual(r.count('exceptionRevision.published(merged.revision)'),2)
        self.assertEqual(r.count('synchronized(exceptionRevision)'),2)
        self.assertLess(r.index('putString("exceptions",raw)'),r.index('return exceptionRevision.saved()'))
        self.assertIn('revision=exceptionRevision.current()',r)
    def test_shared_native_style(self):
        for name in ('MainActivity','TestCenterActivity'):
            self.assertIn('BrandUi.content(scroll)',source(name))
            self.assertIn('BrandUi.button(',source(name))
        self.assertIn('scroll.setFillViewport(true)',source('BrandUi'))
    def test_headings_guarded(self):
        self.assertIn('if (Build.VERSION.SDK_INT >= 28) v.setAccessibilityHeading(true)',source('BrandUi'))
    def test_touch_target_and_text_wrap(self):
        s=source('BrandUi')
        for marker in ('b.setMinimumHeight(dp(c, 48))','b.setSingleLine(false)','b.setMaxLines(Integer.MAX_VALUE)','b.setTextSize(16)','new LinearLayout.LayoutParams(-1, -2)'):
            self.assertIn(marker,s)
        t=source('TestCenterActivity')
        self.assertIn('network.setMinHeight(dp(48))',t)
        self.assertIn('s.setMinimumHeight(dp(48))',t)
    def test_focus_and_disabled_states(self):
        s=source('BrandUi')
        for marker in ('-android.R.attr.state_enabled','android.R.attr.state_focused','focused.setStroke(dp(c, 3)','new RippleDrawable'):
            self.assertIn(marker,s)
    def test_color_pairs_both_themes(self):
        for folder in ('values','values-night'):
            p={x.get('name').removeprefix('pepouze_'):x.text for x in ET.parse(RES/folder/'pepouze_colors.xml').getroot()}
            for fg,bg in (('onprimary','primary'),('onsurface','surface'),('onsurfacevariant','background'),('onprimarycontainer','primarycontainer')):
                self.assertGreaterEqual(contrast(p[fg],p[bg]),4.5,(folder,fg,bg))
    def test_home_sections_ordered(self):
        s=source('MainActivity')
        positions=[s.index('BrandUi.heading(l,R.string.ui_activity)')]+[s.index('BrandUi.heading(options,R.string.'+name+')') for name in ('ui_updates','ui_filter_settings','ui_diagnostics','ui_limits')]
        self.assertEqual(positions,sorted(positions))
    def test_status_announcement_only_when_changed(self):
        s=source('MainActivity')
        self.assertEqual(s.count('ACCESSIBILITY_LIVE_REGION_POLITE'),2)
        self.assertIn('securityStatus.setAccessibilityLiveRegion',s)
        self.assertIn('setIfChanged(securityStatus,',s)
        self.assertIn('status.setAccessibilityLiveRegion',s)
        self.assertIn('if(!android.text.TextUtils.equals(v.getText(),value))v.setText(value)',s)
        self.assertIn('setIfChanged(status,',s)
        self.assertIn('mascot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO)',s)
    def test_manual_labels_and_state(self):
        s=source('TestCenterActivity')
        for marker in ('label.setLabelFor(s.getId())','notesLabel.setLabelFor(notes.getId())','s.setSaveEnabled(false)','out.putIntArray("manual",a)','PrivacyUi.privateInput(notes)','result.setSaveEnabled(false)'):
            self.assertIn(marker,s)
        self.assertNotIn('s.setContentDescription(MANUAL[i])',s)
    def test_install_handoff_guard(self):
        s=source('MainActivity').split('private void installUpdate()',1)[1]
        for marker in ('if(checkingInstall)return','Updates.ready(app)','if(isFinishing()||isDestroyed())return','if(!resumed)return','Intent.FLAG_GRANT_READ_URI_PERMISSION'):
            self.assertIn(marker,s)
        self.assertLess(s.index('if(!resumed)return'),s.index('startActivity('))
    def test_release_and_resources(self):
        workflow=(ROOT/'.github/workflows/android.yml').read_text()
        self.assertIn('codex/preparation-1.8.0',workflow)
        self.assertIn('python3 scripts/test-ui-policy.py',workflow)
        self.assertIn('if: ${{ false }}',workflow)
        strings={x.get('name'):x.text for x in ET.parse(RES/'values/strings.xml').getroot()}
        self.assertEqual(strings['brand_slogan'],'Naviguez pépouze.')
        self.assertEqual(strings['protection_active'],'Filtrage DNS actif')
        self.assertEqual(strings['app_name'],'Pépouze')

    def test_outline_error_and_primary_contrast(self):
        for folder in ('values','values-night'):
            p={x.get('name').removeprefix('pepouze_'):x.text for x in ET.parse(RES/folder/'pepouze_colors.xml').getroot()}
            for fg,bg,limit in (('outline','background',3),('outline','surface',3),('error','surface',4.5),('primary','primarycontainer',3),('primary','surface',3)):
                self.assertGreaterEqual(contrast(p[fg],p[bg]),limit,(folder,fg,bg))
    def test_palette_matches_original_charter(self):
        import json
        tokens=json.loads((ROOT/'docs/branding/05-design-system/tokens.json').read_text())['colors']
        for folder,mode in (('values','light'),('values-night','dark')):
            p={x.get('name').removeprefix('pepouze_'):x.text for x in ET.parse(RES/folder/'pepouze_colors.xml').getroot()}
            for name,color in p.items():
                original={k.lower():v for k,v in tokens[mode].items()}
                self.assertEqual(color,original[name],(mode,name))
    def test_disclosure_is_explicit_and_hidden_by_default(self):
        s=source('BrandUi')
        for marker in ('setExpanded(false)','body.setVisibility(value ? View.VISIBLE : View.GONE)','R.string.ui_collapse : R.string.ui_expand','() -> setExpanded(!expanded)'):
            self.assertIn(marker,s)
    def test_settings_disclosure_preserves_actions(self):
        s=source('MainActivity')
        self.assertIn('LinearLayout options=settings.body',s)
        for marker in ('RefreshJob.manual(this)','this::exceptions','this::appExceptions','Settings.ACTION_VPN_SETTINGS','Settings.ACTION_APP_NOTIFICATION_SETTINGS','this::diagnostic','TestCenterActivity.class','R.string.brand_limits'):
            self.assertIn(marker,s)
        self.assertLess(s.index('install=button(l,'),s.index('settings=new BrandUi.Section'))
        self.assertIn('out.putBoolean("settings_open",settings.isExpanded())',s)
        self.assertIn('settings.setExpanded(b.getBoolean("settings_open"))',s)
    def test_ready_only_mint_and_noncolor_state(self):
        s=source('MainActivity')
        for marker in ('HomeUiState.resolve(active,recovering,tcp,!error.isEmpty(),DnsVpn.dnsOutage)','boolean full=state.full()','full?R.color.pepouze_primarycontainer:R.color.pepouze_surface','state.warning()?R.color.pepouze_error','case DNS_OUTAGE: title=R.string.dns_outage','case DNS_OUTAGE_UDP_ONLY: title=R.string.dns_outage_udp_only','case DEGRADED: title=R.string.tcp_degraded','case INCIDENT: title=R.string.error_title','case TRANSITION: title=R.string.ui_transition','setIfChanged(status,title)'):
            self.assertIn(marker,s)
    def test_home_counter_and_limit(self):
        s=source('MainActivity')
        for marker in ('R.string.ui_blocked_label','DnsVpn.diagnostics.blocked()','R.string.ui_count_value','R.string.ui_current_tunnel:R.string.ui_last_tunnel','R.string.ui_short_limits','if(blocked!=lastBlocked)'):
            self.assertIn(marker,s)
        self.assertNotIn('new Random(',s)
    def test_notification_prompt_not_on_launch(self):
        s=source('MainActivity');create=s.split('void onCreate(Bundle b)',1)[1].split('void onSaveInstanceState',1)[0]
        self.assertNotIn('requestPermissions(',create)
        self.assertNotIn('maybeAskNotifications()',create)
        self.assertIn('maybeAskNotifications();',s.split('private void startVpn()',1)[1].split('private void maybeAskNotifications()',1)[0])
        self.assertIn('!prefs.getBoolean("notifications_prompted",false)',s)
        self.assertLess(s.index('putBoolean("notifications_prompted",true)'),s.index('requestPermissions('))
    def test_advanced_tests_and_export(self):
        s=source('TestCenterActivity')
        for name in ('memory','endurance','manual'):
            self.assertIn(name+'Section=new BrandUi.Section',s)
            self.assertIn('out.putBoolean("'+name+'_open",'+name+'Section.isExpanded())',s)
            self.assertIn(name+'Section.setExpanded(state.getBoolean("'+name+'_open"))',s)
        self.assertIn('run=primary(l,',s)
        self.assertIn('cancel.setVisibility(b?View.VISIBLE:View.GONE)',s)
        self.assertIn('BrandUi.heading(l,R.string.ui_export)',s)
        self.assertIn('save=button(l,',s)
        self.assertIn('SelfTest.network(r,Net::resolve,SystemClock::elapsedRealtime,consent)',s)
    def test_system_font_and_button_outline(self):
        s=source('BrandUi')
        for marker in ('Typeface.create("sans-serif-medium", Typeface.NORMAL)','b.setLetterSpacing(0f)','normal.setStroke(dp(c, 1), c.getColor(R.color.pepouze_outline))','b.setCompoundDrawableTintList(b.getTextColors())'):
            self.assertIn(marker,s)
        self.assertFalse(any(RES.rglob('*.ttf')))
        self.assertFalse(any(RES.rglob('*.otf')))
    def test_exception_field_label_and_privacy(self):
        s=source('MainActivity').split('private void exceptions()',1)[1].split('private void appExceptions()',1)[0]
        for marker in ('label.setLabelFor(e.getId())','R.string.ui_domain_help','TYPE_TEXT_FLAG_NO_SUGGESTIONS','PrivacyUi.privateInput(e)','R.string.ui_domain_hint'):
            self.assertIn(marker,s)

    def test_domain_validation_keeps_dialog_open(self):
        s=source('MainActivity').split('private void exceptions()',1)[1].split('private void appExceptions()',1)[0]
        self.assertIn('ExceptionInput.validate(raw)',s)
        self.assertLess(s.index('e.setError('),s.index('Rules.saveExceptions(app,raw)'))
        self.assertIn('setPositiveButton("Enregistrer",null)',s)
        self.assertIn('R.string.ui_exceptions_pending',s)
    def test_destructive_report_actions_confirmed(self):
        s=source('TestCenterActivity')
        for marker in ('this::confirmClearEndurance','if(endurance().hasReport())','R.string.ui_replace_report_detail','R.string.ui_clear_report_detail','setPositiveButton("Effacer",(d,w)->{if(endurance().isBusy())'):
            self.assertIn(marker,s)
    def test_scroll_state_has_stable_id(self):
        self.assertIn('scroll.setId(R.id.ui_scroll)',source('BrandUi'))
        self.assertIsNotNone(ET.parse(RES/'values/ids.xml').getroot().find("item[@type='id'][@name='ui_scroll']"))

    def test_spinner_choices_wrap_and_keep_native_semantics(self):
        s=source('TestCenterActivity')
        for marker in ('Spinner.MODE_DIALOG','s.setPrompt(MANUAL[i])','choiceAdapter()','t.setSingleLine(false)','t.setMaxLines(Integer.MAX_VALUE)','t.setMinimumHeight(dp(48))','getDropDownView(int position'):
            self.assertIn(marker,s)

    def test_domain_edit_bound(self):
        s=source('MainActivity').split('private void exceptions()',1)[1].split('private void appExceptions()',1)[0]
        self.assertIn('ExceptionInput.acceptsEdit',s)
        self.assertIn('return dest.subSequence(dstart,dend)',s)
        self.assertLess(s.index('ExceptionInput.validate(raw)'),s.index('Rules.saveExceptions(app,raw)'))
    def test_app_inventory_background(self):
        s=source('MainActivity').split('private void appExceptions()',1)[1].split('private void showAppExceptions',1)[0]
        self.assertLess(s.index('new Thread('),s.index('queryIntentActivities'))
        self.assertLess(s.index('runOnUiThread'),s.index('showAppExceptions('))
        for marker in ('if(!appsButton.isEnabled())return','if(!resumed)return','if(isFinishing()||isDestroyed())return','byPackage.containsKey(pkg)','request!=appsRequest||!settings.isExpanded()'):
            self.assertIn(marker,s)
    def test_saved_exclusions_remain_visible(self):
        s=source('MainActivity')
        self.assertIn('AppExclusionList.build(byPackage,chosen',s)
        self.assertIn('java.util.Set<String> chosen=choices.selected',s)
        self.assertIn('R.string.ui_apps_reload_failed',s)
    def test_install_permission_explicit(self):
        s=source('MainActivity').split('private void installUpdate()',1)[1]
        self.assertIn('R.string.ui_install_permission_title',s)
        self.assertIn('if(request!=installRequest)return',s)
        self.assertIn('ActivityNotFoundException|SecurityException',s)
        self.assertIn('setPositiveButton(R.string.ui_install_open_settings',s)

    def test_report_preparation_off_main_thread(self):
        s=source('TestCenterActivity')
        prepare=s.split('private void prepareReport(',1)[1].split('private void deliverReport(',1)[0]
        capture,worker=prepare.split('new Thread(',1)
        for marker in ('notes.getText().toString()', 'manual[i].getSelectedItemPosition()', 'probe().report()', 'getApplicationContext()'):
            self.assertIn(marker,capture)
            self.assertNotIn(marker,worker)
        self.assertIn('String text=report(app,',worker)
        self.assertLess(worker.index('String text=report(app,'),worker.index('runOnUiThread('))
        self.assertLess(worker.index('AuditExport.prepare(action,text,structured)'),worker.index('runOnUiThread('))
        report=s.split('private static String report(',1)[1].split('void onSaveInstanceState',1)[0]
        for marker in ('Debug.getPss()', 'memoryDetails()', 'enduranceProbe().report()', 'connectivity(app)', 'battery(app)'):
            self.assertIn(marker,report)
        for marker in ('notes.getText()', 'manual[i]', 'probe().report()'):
            self.assertNotIn(marker,report)

    def test_report_preparation_lifecycle_and_concurrency(self):
        s=source('TestCenterActivity')
        prepare=s.split('private void prepareReport(',1)[1].split('private void deliverReport(',1)[0]
        for marker in ('!resumed||running||preparingReport||pendingExport!=null', 'REPORT_PREPARATION.compareAndSet(false,true)', 'finally{REPORT_PREPARATION.set(false);}', 'isFinishing()||isDestroyed()', '!resumed||token!=reportGeneration', 'if(output==null)', 'updateReportButtons()'):
            self.assertIn(marker,prepare)
        self.assertLess(prepare.index('!resumed||token!=reportGeneration'),prepare.index('deliverReport(action,output)'))
        self.assertIn('onPause(){resumed=false;reportGeneration++;',s)
        self.assertIn('if(running||preparingReport)return;',s)
        for i in range(2): self.assertIn('()->prepareReport('+str(i)+')',s)
        self.assertIn("this::chooseExport",s)

    def test_diagnostic_result_invalidated_on_pause(self):
        s=source('MainActivity')
        pause=s.split('void onPause()',1)[1].split('}',1)[0]
        diagnostic=s.split('private void diagnostic()',1)[1].split('private void showDiagnostic(',1)[0]
        self.assertIn('diagnosticRequest++',pause)
        self.assertIn('if(!resumed||!diagnosticButton.isEnabled())return',diagnostic)
        self.assertIn('final long request=++diagnosticRequest',diagnostic)
        self.assertIn('if(resumed&&request==diagnosticRequest)showDiagnostic',diagnostic)

    def test_pending_export_button_state(self):
        s=source('TestCenterActivity')
        state=s.split('private void updateReportButtons()',1)[1].split('}',1)[0]
        self.assertIn('pendingExport==null',state)
        create=s.split('void onCreate(Bundle state)',1)[1].split('private ArrayAdapter',1)[0]
        self.assertLess(create.index('pendingExport=draft.pending'),create.index('updateReportButtons()'))
        deliver=s.split('private void deliverReport(',1)[1].split('private static String report(',1)[0]
        self.assertIn('pendingExport=output.bytes;updateReportButtons();',deliver)
        self.assertIn('pendingExport=null;updateReportButtons();',deliver)
        result=s.split('void onActivityResult(',1)[1].split('void onResume()',1)[0]
        self.assertIn('pendingExport=null;updateReportButtons();',result)
        self.assertLess(result.index('updateReportButtons()'),result.index('if(code!=RESULT_OK)return'))

    def test_export_preview_and_binary_contract(self):
        s=source('TestCenterActivity')
        preview=s.split('private void deliverReport(',1)[1].split('private void commitExport(',1)[0]
        self.assertIn('setPositiveButton(',preview)
        self.assertIn('commitExport(action,output)',preview)
        self.assertNotIn('ACTION_CREATE_DOCUMENT',preview)
        for marker in ('completedReport=draft.completed','cancelled?null:r','REPORT_IO.exportBytes(value,','setType(output.mime)','if(previewDialog!=null)previewDialog.dismiss()'):
            self.assertIn(marker,s)

    def test_audit_rotation_retains_measurement_context(self):
        s=source('TestCenterActivity')
        retain=s.split('Object onRetainNonConfigurationInstance()',1)[1].split('private int dp',1)[0]
        for marker in ('startStats,startSnapshot,startAt,startBattery','completedOrInterrupted()'):
            self.assertIn(marker,retain)
        create=s.split('void onCreate(Bundle state)',1)[1].split('private ArrayAdapter',1)[0]
        for marker in ('startStats=draft.stats','startSnapshot=draft.snapshot','startAt=draft.at','startBattery=draft.battery','else {captureBaseline();'):
            self.assertIn(marker,create)
        self.assertEqual(create.count('captureBaseline()'),1)

    def test_audit_process_death_requires_new_consent(self):
        s=source('TestCenterActivity')
        create=s.split('void onCreate(Bundle state)',1)[1].split('private ArrayAdapter',1)[0]
        self.assertIn('retained instanceof Draft && state.getBoolean("network")',create)
        self.assertIn("network.setSaveEnabled(false)",create)
        self.assertIn('retained instanceof Draft?state.getIntArray("manual"):null',create)
        self.assertIn('Brouillon précédent indisponible',create)
        save=s.split('void onSaveInstanceState(Bundle out)',1)[1].split('void onActivityResult',1)[0]
        self.assertNotIn('putString(',save)

    def test_audit_operations_guard_shared_workers(self):
        s=source('TestCenterActivity')
        guard=s.split('private boolean operationBlocked()',1)[1].split('private void confirmStartEndurance',1)[0]
        for marker in ('CAMPAIGN.busy()','REPORT_PREPARATION.get()','pendingExport!=null','REPORT_IO.busy()'):
            self.assertIn(marker,guard)
        for method in ('private void start()','private void confirmStartEndurance(int minutes)','private void startEndurance(int minutes)','private void prepareReport(int action)'):
            self.assertIn('if(operationBlocked())return;',s.split(method,1)[1].split('private ',1)[0])
        clear=s.split('private void confirmClearEndurance()',1)[1].split('private void startEndurance',1)[0]
        self.assertEqual(clear.count('if(operationBlocked())return;'),2)
        self.assertIn('if(operationBlocked())return;probe().arm()',s)

    def test_audit_report_deltas_checked(self):
        s=source('TestCenterActivity')
        self.assertIn('if(same)b.append(" delta_total=").append(AuditCampaign.delta(startSnapshot.rows[i][0],x[0]))',s)
        self.assertIn('AuditCampaign.delta(startSnapshot.rows[i][1],x[1])',s)

    def test_portable_import_lifecycle(self):
        s=source('TestCenterActivity')
        choose=s.split('private void chooseImport()',1)[1].split('private void receiveImport',1)[0]
        receive=s.split('private void receiveImport(',1)[1].split('private void chooseExport',1)[0]
        for marker in ('operationBlocked()', 'current==null', 'pendingImport=true', 'Intent.ACTION_OPEN_DOCUMENT', 'Intent.CATEGORY_OPENABLE'):
            self.assertIn(marker,choose)
        for marker in ('pendingImport=false', '!expected||current==null', '"content".equals(source.getScheme())', 'REPORT_PREPARATION.compareAndSet(false,true)', 'new Thread', 'try(InputStream input=', 'finally{REPORT_PREPARATION.set(false);}', '!resumed||token!=reportGeneration||current!=local', 'deliverReport(7,output)'):
            self.assertIn(marker,receive)
        self.assertNotIn('takePersistableUriPermission',receive)
        self.assertLess(receive.index('new Thread'),receive.index('openInputStream'))
        self.assertLess(receive.index('!resumed||token!=reportGeneration||current!=local'),receive.index('deliverReport(7,output)'))

    def test_import_interrupt_keeps_guard_until_worker_finishes(self):
        s=source('TestCenterActivity')
        pause=s.split('protected void onPause()',1)[1].split('protected void onDestroy()',1)[0]
        destroy=s.split('protected void onDestroy()',1)[1]
        self.assertIn('if(importWorker!=null)importWorker.interrupt()',pause)
        self.assertIn('if(importWorker!=null)importWorker.interrupt()',destroy)
        self.assertNotIn('REPORT_PREPARATION.set(false)',pause+destroy)
        self.assertIn('fichier éventuellement incomplet',s)

if __name__ == '__main__': unittest.main(verbosity=2)
