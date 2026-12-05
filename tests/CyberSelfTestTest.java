package fr.bloquepub.app;
import java.util.*;
public final class CyberSelfTestTest {
    private static int checks;
    private static void ok(boolean b){if(!b)throw new AssertionError("CyberSelfTest "+checks);checks++;}
    public static void main(String[] args){
        SelfTest.Report r=CyberSelfTest.run();
        ok(r.pass==CyberSelfTest.EXPECTED&&r.fail==0&&r.skip==0);
        Set<String> ids=new HashSet<>();
        for(SelfTest.Report.Entry e:r.snapshot()){ok(ids.add(e.id)&&e.scope==SelfTest.Scope.SYNTHETIC&&e.status==SelfTest.Status.PASS);}
        ok(ids.size()==CyberSelfTest.EXPECTED);
        ok(ids.containsAll(Arrays.asList("CYBER-SIGNATURE","CYBER-SIGNATURE-REJECT","CYBER-SEQUENCE","CYBER-INTEGRITY","CYBER-REFRESH-RECOVERY")));ok(!AuditCampaign.complete(r));
        String report=CyberSelfTest.report(r);ok(report.contains("format 1")&&report.contains("sans réseau")&&report.contains("Ne prouve"));
        ok(report.contains("aucun stockage persistant")&&report.contains("plancher fourni"));
        ok(!report.contains("bad.example.test")&&!report.contains("ads.example.test"));
        Thread.currentThread().interrupt();try{SelfTest.Report cancelled=CyberSelfTest.run();ok(cancelled.skip==CyberSelfTest.EXPECTED&&cancelled.pass==0&&cancelled.fail==0);ok(Thread.currentThread().isInterrupted());}finally{Thread.interrupted();}
        System.out.println("CyberSelfTest: "+checks+" assertions OK");
    }
}
