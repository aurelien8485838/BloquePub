package fr.bloquepub.app;
import java.nio.file.*;
public final class SelfTestTest {
    public static void main(String[] args)throws Exception{
        SelfTest.Report report=new SelfTest.Report();
        RuleParser.Parsed p=RuleParser.parseBoth(Files.newInputStream(Paths.get("app/src/main/assets/domains.txt")));
        SelfTest.offline(report,p,n->p.deny.contains(n));
        SelfTest.network(report,q->{throw new AssertionError("network must not be used");},()->0,false);
        if(report.pass!=12||report.fail!=0||report.skip!=1)throw new AssertionError(report.text());
        SelfTest.Report n=new SelfTest.Report();SelfTest.network(n,SelfTest::answer,()->0,true);
        if(n.pass!=2||n.fail!=0)throw new AssertionError(n.text());
        SelfTest.Report bad=new SelfTest.Report();SelfTest.network(bad,q->new byte[0],()->0,true);
        if(bad.fail!=2)throw new AssertionError(bad.text());
        System.out.println("Self-test runner OK: offline suite, consent gate, simulated network pass/fail");
    }
}
