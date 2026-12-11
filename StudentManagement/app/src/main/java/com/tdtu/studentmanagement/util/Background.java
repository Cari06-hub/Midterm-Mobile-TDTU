package com.tdtu.studentmanagement.util;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.Tasks;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Runs work that takes several steps (or reads files) on a background thread and returns a
 * Firebase {@link Task}, so the screens use the same addOnSuccessListener / addOnFailureListener
 * as for every other Firestore call. The listeners are called on the main thread.
 */
public final class Background {

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();

    private Background() {
    }

    public static <T> Task<T> run(Callable<T> work) {
        TaskCompletionSource<T> source = new TaskCompletionSource<>();
        EXECUTOR.execute(() -> {
            try {
                source.setResult(work.call());
            } catch (Exception e) {
                source.setException(e);
            }
        });
        return source.getTask();
    }

    /**
     * Waits for a Firebase task inside {@link #run}. Never call it on the main thread.
     * Throws the original error (for example FirebaseAuthInvalidCredentialsException).
     */
    public static <T> T await(Task<T> task) throws Exception {
        try {
            return Tasks.await(task);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception) throw (Exception) cause;
            throw e;
        }
    }
}
