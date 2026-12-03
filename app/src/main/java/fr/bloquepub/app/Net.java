package fr.bloquepub.app;
import java.io.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;

final class Net {
    static HttpsURLConnection open(String url) throws IOException {
        URL endpoint=new URL(url);
        if(!secureEndpoint(endpoint))throw new IOException("URL HTTPS non autorisée");
        HttpsURLConnection c=(HttpsURLConnection)endpoint.openConnection();
        c.setConnectTimeout(5000);c.setReadTimeout(7000);c.setInstanceFollowRedirects(false);c.setRequestProperty("User-Agent","Pepouze/1.6.0");return c;
    }
    static boolean secureEndpoint(URL u){return "https".equals(u.getProtocol())&&!u.getHost().isEmpty()&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&u.getRef()==null;}
    static boolean releaseRedirect(URL u){String h=u.getHost();return secureEndpoint(u)&&(h.equalsIgnoreCase("github.com")||h.equalsIgnoreCase("release-assets.githubusercontent.com")||h.equalsIgnoreCase("objects.githubusercontent.com"));}
    // Do not accept malformed Age as an implicit zero.
    static boolean freshAge(String value){return value==null||value.matches("0+");}
    static byte[] read(InputStream in,int max)throws IOException{
        try(InputStream s=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){copy(s,out,max);return out.toByteArray();}
    }
    static void copy(InputStream in,OutputStream out,int max)throws IOException{
        if(max<0)throw new IllegalArgumentException("Limite négative");
        byte[] b=new byte[8192];int total=0;
        while(true){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            int n=in.read(b);
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if(n==-1)return;
            // A broken stream must not spin forever or bypass the byte budget.
            if(n<=0||n>b.length)throw new IOException("Lecture sans progression ou invalide");
            if(n>max-total)throw new IOException("Limite de taille");
            total+=n;out.write(b,0,n);
        }
    }
    static byte[] resolve(byte[] q)throws IOException{
        IOException last=null;byte[] dnsFailure=null;
        for(String url:new String[]{"https://cloudflare-dns.com/dns-query","https://dns.google/dns-query"}){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            HttpsURLConnection c=null;try{c=open(url);c.setConnectTimeout(3000);c.setReadTimeout(4000);c.setUseCaches(false);c.setRequestProperty("Cache-Control","no-cache, no-store");c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/dns-message");c.setRequestProperty("Accept","application/dns-message");c.setFixedLengthStreamingMode(q.length);
                try(OutputStream o=c.getOutputStream()){o.write(q);}
                if(c.getResponseCode()!=200)throw new IOException("DNS HTTPS");
                String mime=c.getContentType();if(mime==null||!mime.split(";",2)[0].trim().equalsIgnoreCase("application/dns-message"))throw new IOException("Type DNS invalide");
                byte[] r=read(c.getInputStream(),65535);if(!Dns.validResponse(q,r))throw new IOException("Réponse DNS invalide");if(!freshAge(c.getHeaderField("Age")))throw new IOException("Réponse HTTP vieillie non acceptée");if((r[3]&15)==2||(r[3]&15)==5){dnsFailure=r;continue;}return r;
            }catch(IOException e){last=e;}finally{if(c!=null)c.disconnect();}
        }if(dnsFailure!=null)return dnsFailure;throw last==null?new IOException():last;
    }
    static final class HttpStatusException extends IOException {
        final int status;
        HttpStatusException(int status){super("HTTP "+status);this.status=status;}
    }
    static HttpsURLConnection get(String url,boolean redirect)throws IOException{
        for(int i=0;i<5;i++){HttpsURLConnection c=open(url);int code;String next;try{code=c.getResponseCode();if(code==200)return c;next=c.getHeaderField("Location");}catch(IOException|RuntimeException e){c.disconnect();throw e;}c.disconnect();
            if(!redirect||code<300||code>=400||next==null)throw new HttpStatusException(code);
            URL u=new URL(next);if(!releaseRedirect(u))throw new IOException("Redirection refusée");url=next;
        }throw new IOException("Redirections excessives");
    }
}
