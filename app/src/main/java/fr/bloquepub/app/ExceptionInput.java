package fr.bloquepub.app;

/** Bounds only new UI edits; existing saved exceptions are never silently removed. */
final class ExceptionInput {
    /** Process-local edit identity. A successful older rebuild cannot acknowledge a newer edit.
     * Callers serialize preference snapshots/saves on this same monitor; no I/O in status reads. */
    static final class Revision {
        private Object current=new Object(), applied=current;
        synchronized Object saved(){current=new Object();return current;}
        synchronized Object current(){return current;}
        synchronized boolean isCurrent(Object expected){return current==expected;}
        synchronized void published(Object expected){if(current==expected)applied=expected;}
        synchronized boolean pending(){return current!=applied;}
    }
    static final int MAX_CHARS=32768, MAX_DOMAINS=1024;
    enum Result { OK, TOO_LARGE, INVALID }
    static boolean acceptsEdit(int existing,int replaced,int inserted){
        long length=(long)existing-replaced+inserted;
        return length<=MAX_CHARS || length<existing;
    }
    static Result validate(String raw){
        if(raw.length()>MAX_CHARS)return Result.TOO_LARGE;
        int count=0;
        for(String token:raw.split("[\\s,;]+")){
            if(token.isEmpty())continue;
            if(++count>MAX_DOMAINS)return Result.TOO_LARGE;
            if(RuleParser.domain(token)==null)return Result.INVALID;
        }
        return Result.OK;
    }
}
