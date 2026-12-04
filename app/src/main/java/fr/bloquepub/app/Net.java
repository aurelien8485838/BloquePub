package fr.bloquepub.app;
import java.io.*;
import java.net.*;
import java.util.function.LongSupplier;
import javax.net.ssl.HttpsURLConnection;

final class Net {
    static HttpsURLConnection open(String url) throws IOException {
        URL endpoint=new URL(url);
        if(!secureEndpoint(endpoint))throw new IOException("URL HTTPS non autorisée");
        HttpsURLConnection c=(HttpsURLConnection)endpoint.openConnection();
        c.setConnectTimeout(5000);c.setReadTimeout(7000);c.setInstanceFollowRedirects(false);c.setRequestProperty("User-Agent","Pepouze");c.setRequestProperty("Accept-Encoding","identity");return c;
    }
    static boolean secureEndpoint(URL u){return "https".equals(u.getProtocol())&&!u.getHost().isEmpty()&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&u.getRef()==null;}
    static boolean releaseRedirect(URL u){String h=u.getHost();return secureEndpoint(u)&&(h.equalsIgnoreCase("github.com")||h.equalsIgnoreCase("release-assets.githubusercontent.com")||h.equalsIgnoreCase("objects.githubusercontent.com"));}
    // Do not accept malformed Age as an implicit zero.
    static boolean freshAge(String value){return value==null||value.matches("0+");}
    // A monotonic cooperative budget, not a hard cancellation of platform I/O.
    static final class Budget {
        private final LongSupplier clock;
        private final long start, limit;
        Budget(int millis){this(millis,System::nanoTime);}
        Budget(int millis,LongSupplier clock){
            if(millis<=0)throw new IllegalArgumentException("Budget invalide");
            this.clock=clock;start=clock.getAsLong();limit=millis*1_000_000L;
        }
        int timeout(int cap)throws IOException{
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            long left=limit-(clock.getAsLong()-start);
            if(left<=0)throw new SocketTimeoutException("Budget HTTPS épuisé");
            return (int)Math.min(cap,(left+999_999L)/1_000_000L);
        }
        void check()throws IOException{timeout(Integer.MAX_VALUE);}
        void configure(HttpsURLConnection c,int connect,int read)throws IOException{
            c.setConnectTimeout(timeout(connect));c.setReadTimeout(timeout(read));
        }
    }
    // Do not mistake a syntactically valid prefix for a complete HTTP entity.
    static InputStream checkedBody(InputStream in,long length,Budget budget){
        if(length < -1)throw new IllegalArgumentException("Longueur invalide");
        return new InputStream(){
            private long count;
            private void accept(int n)throws IOException{
                budget.check();
                if(n==-1){if(length>=0&&count!=length)throw new EOFException("Corps HTTPS tronqué");return;}
                if(n<=0)throw new IOException("Lecture sans progression");
                if(length>=0&&n>length-count)throw new IOException("Longueur HTTPS dépassée");
                count+=n;
            }
            @Override public int read()throws IOException{budget.check();int n=in.read();if(n < -1 || n > 255)throw new IOException("Lecture invalide");accept(n==-1?-1:1);return n;}
            @Override public int read(byte[] b,int off,int len)throws IOException{
                if(off<0||len<0||off>b.length-len)throw new IndexOutOfBoundsException();
                if(len==0)return 0;budget.check();int n=in.read(b,off,len);
                if(n>len)throw new IOException("Lecture invalide");accept(n);return n;
            }
            @Override public void close()throws IOException{in.close();}
        };
    }
    static InputStream body(HttpsURLConnection c,Budget budget,int max)throws IOException{
        budget.check();
        String encoding=c.getHeaderField("Content-Encoding");
        if(encoding!=null&&!encoding.trim().equalsIgnoreCase("identity"))throw new IOException("Encodage HTTPS inattendu");
        String declared=c.getHeaderField("Content-Length");long length=-1;
        if(declared!=null){
            try{if(!declared.matches("[0-9]{1,19}"))throw new NumberFormatException();length=Long.parseLong(declared);}
            catch(NumberFormatException e){throw new IOException("Longueur HTTPS invalide",e);}
        }
        if(length>max)throw new IOException("Limite de taille");
        c.setReadTimeout(budget.timeout(c.getReadTimeout()>0?c.getReadTimeout():7000));
        return checkedBody(c.getInputStream(),length,budget);
    }
    static byte[] read(InputStream in,int max)throws IOException{
        try(InputStream s=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){copy(s,out,max);return out.toByteArray();}
    }
    static void copy(InputStream in,OutputStream out,int max)throws IOException{
        if(max<0)throw new IllegalArgumentException("Limite négative");
        byte[] b=new byte[(int)Math.min(8192L,(long)max+1)];int total=0;
        while(true){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            int requested=(int)Math.min(b.length,(long)max-total+1);
            int n=in.read(b,0,requested);
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if(n==-1)return;
            // A broken stream must not spin forever or bypass the byte budget.
            if(n<=0||n>requested)throw new IOException("Lecture sans progression ou invalide");
            if(n>max-total)throw new IOException("Limite de taille");
            total+=n;out.write(b,0,n);
        }
    }
    static byte[] resolve(byte[] q)throws IOException{
        IOException last=null;byte[] dnsFailure=null;Budget budget=new Budget(12000);
        for(String url:new String[]{"https://cloudflare-dns.com/dns-query","https://dns.google/dns-query"}){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            HttpsURLConnection c=null;try{budget.check();c=open(url);budget.configure(c,3000,4000);c.setUseCaches(false);c.setRequestProperty("Cache-Control","no-cache, no-store");c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/dns-message");c.setRequestProperty("Accept","application/dns-message");c.setFixedLengthStreamingMode(q.length);
                try(OutputStream o=c.getOutputStream()){o.write(q);}
                budget.check();if(c.getResponseCode()!=200)throw new IOException("DNS HTTPS");budget.check();
                String mime=c.getContentType();if(mime==null||!mime.split(";",2)[0].trim().equalsIgnoreCase("application/dns-message"))throw new IOException("Type DNS invalide");
                byte[] r=read(body(c,budget,65535),65535);if(!Dns.validResponse(q,r))throw new IOException("Réponse DNS invalide");if(!freshAge(c.getHeaderField("Age")))throw new IOException("Réponse HTTP vieillie non acceptée");if((r[3]&15)==2||(r[3]&15)==5){dnsFailure=r;continue;}return r;
            }catch(IOException e){last=e;}finally{if(c!=null)c.disconnect();}
        }if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();if(dnsFailure!=null)return dnsFailure;throw last==null?new IOException():last;
    }
    static final class HttpStatusException extends IOException {
        final int status;
        HttpStatusException(int status){super("HTTP "+status);this.status=status;}
    }
    static HttpsURLConnection get(String url,boolean redirect,Budget budget)throws IOException{
        for(int i=0;i<5;i++){budget.check();HttpsURLConnection c=open(url);int code;String next;try{budget.configure(c,5000,7000);c.setUseCaches(false);c.setRequestProperty("Cache-Control","no-cache, no-store");code=c.getResponseCode();budget.check();if(code==200)return c;next=c.getHeaderField("Location");}catch(IOException|RuntimeException e){c.disconnect();throw e;}c.disconnect();
            if(!redirect||code<300||code>=400||next==null)throw new HttpStatusException(code);
            URL u=new URL(next);if(!releaseRedirect(u))throw new IOException("Redirection refusée");url=next;
        }throw new IOException("Redirections excessives");
    }
}
