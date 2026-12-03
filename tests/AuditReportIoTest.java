package fr.bloquepub.app;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public final class AuditReportIoTest {
    static int checks;
    static void ok(boolean b){if(!b)throw new AssertionError("Report IO "+(checks+1));checks++;}
    public static void main(String[] args)throws Exception{
        ReportIo io=new ReportIo();CountDownLatch entered=new CountDownLatch(1), release=new CountDownLatch(1), done=new CountDownLatch(1);
        Thread caller=Thread.currentThread();AtomicReference<Thread> worker=new AtomicReference<>();AtomicBoolean success=new AtomicBoolean();ByteArrayOutputStream data=new ByteArrayOutputStream();
        try {
            ok(io.export("Pépouze\n",()->{worker.set(Thread.currentThread());entered.countDown();try{if(!release.await(5,TimeUnit.SECONDS))throw new IOException();}catch(InterruptedException e){throw new InterruptedIOException();}return data;},v->{success.set(v);done.countDown();}));
            ok(entered.await(5,TimeUnit.SECONDS));ok(worker.get()!=caller);ok(io.busy());ok(!io.export("autre",()->{throw new AssertionError();},v->{throw new AssertionError();}));
        }finally{release.countDown();}
        ok(done.await(5,TimeUnit.SECONDS));ok(success.get());ok(!io.busy());ok(data.toString(java.nio.charset.StandardCharsets.UTF_8).equals("Pépouze\n"));
        for(ReportIo.Destination destination:new ReportIo.Destination[]{()->null,()->{throw new IOException();},()->{throw new SecurityException();},()->new ByteArrayOutputStream(){@Override public void close()throws IOException{throw new IOException();}},()->new OutputStream(){public void write(int n)throws IOException{throw new IOException();}}}){
            CountDownLatch failed=new CountDownLatch(1);AtomicBoolean outcome=new AtomicBoolean(true);ok(io.export("x",destination,v->{outcome.set(v);failed.countDown();}));ok(failed.await(5,TimeUnit.SECONDS));ok(!outcome.get());ok(!io.busy());
        }
        Path dir=Files.createTempDirectory("bp-report-test");try{File base=dir.resolve("report.txt").toFile();ReportIo.requireAbsent(base);ok(true);for(String suffix:new String[]{"", ".bak", ".new"}){Path p=Path.of(base.getPath()+suffix);Files.writeString(p,"test");try{ReportIo.requireAbsent(base);throw new AssertionError();}catch(IOException expected){ok(true);}Files.delete(p);ReportIo.requireAbsent(base);ok(true);}}finally{Files.delete(dir);}
        System.out.println("Audit report IO: "+checks+" assertions OK");
    }
}
