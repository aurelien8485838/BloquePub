package fr.bloquepub.app;

/** Bounds only new UI edits; existing saved exceptions are never silently removed. */
final class ExceptionInput {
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
