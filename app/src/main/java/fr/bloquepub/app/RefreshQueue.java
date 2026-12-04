package fr.bloquepub.app;

import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Serial refresh executor; cancellation also releases queued tasks immediately. */
final class RefreshQueue extends ThreadPoolExecutor {
    RefreshQueue() { super(1,1,0L,TimeUnit.MILLISECONDS,new LinkedBlockingQueue<>()); }
    void cancel(FutureTask<?> task) {
        if(task==null)return;
        try { task.cancel(true); }
        finally { remove(task); }
    }
}
