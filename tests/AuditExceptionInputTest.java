package fr.bloquepub.app;
public final class AuditExceptionInputTest {
    static int n;
    static void ok(boolean b){n++;if(!b)throw new AssertionError("case "+n);}
    public static void main(String[] args){
        ok(ExceptionInput.validate("")==ExceptionInput.Result.OK);
        ok(ExceptionInput.validate("a.fr, B.FR; c.fr\n") == ExceptionInput.Result.OK);
        ok(ExceptionInput.validate("https://a.fr") == ExceptionInput.Result.INVALID);
        ok(ExceptionInput.validate("a.fr\ninvalid") == ExceptionInput.Result.INVALID);
        ok(ExceptionInput.validate("a.fr ".repeat(1024)) == ExceptionInput.Result.OK);
        ok(ExceptionInput.validate("a.fr ".repeat(1025)) == ExceptionInput.Result.TOO_LARGE);
        ok(ExceptionInput.validate(" ".repeat(32768)) == ExceptionInput.Result.OK);
        ok(ExceptionInput.validate(" ".repeat(32769)) == ExceptionInput.Result.TOO_LARGE);
        ok(ExceptionInput.acceptsEdit(32767,0,1));
        ok(!ExceptionInput.acceptsEdit(32768,0,1));
        ok(ExceptionInput.acceptsEdit(32768,2,2));
        ok(!ExceptionInput.acceptsEdit(32768,1,2));
        ok(ExceptionInput.acceptsEdit(40000,10,0));
        ok(!ExceptionInput.acceptsEdit(40000,0,1));
        ok(!ExceptionInput.acceptsEdit(40000,1,1));
        ok(!ExceptionInput.acceptsEdit(Integer.MAX_VALUE,0,Integer.MAX_VALUE));
        ExceptionInput.Revision revision=new ExceptionInput.Revision();
        ok(!revision.pending());
        Object initial=revision.current();
        Object first=revision.saved();
        ok(revision.pending());ok(first!=initial);ok(revision.isCurrent(first));
        Object second=revision.saved();
        ok(second!=first);ok(!revision.isCurrent(first));
        revision.published(first);ok(revision.pending());
        revision.published(second);ok(!revision.pending());
        Object third=revision.saved();revision.published(initial);ok(revision.pending());
        revision.published(third);ok(!revision.pending());
        System.out.println("Audit exception input: "+n+" assertions OK");
    }
}
