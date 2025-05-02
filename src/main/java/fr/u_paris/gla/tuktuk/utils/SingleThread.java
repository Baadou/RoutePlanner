package fr.u_paris.gla.tuktuk.utils;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** A task runner that cann only run one task at a time. */
public final class SingleThread {
    private final ExecutorService service = Executors.newSingleThreadExecutor();
    private Future<?> current = null;

    public SingleThread() {}

    /** Run the given task, interrupting the one currently running if necessary.
     *
     * @param task the task to run
     * @return a Future representing pending completion of the task
     */
    public<T> Future<T> setTask(Callable<T> task) {
        Objects.requireNonNull(task);

        if (current != null) current.cancel(true);
        var res = service.submit(task);
        current = res;
        return res;
    }

    /** Run the given task, interrupting the one currently running if necessary.
     *
     * @param task the task to run
     * @return a Future representing pending completion of the task
     */
    public Future<Void> setTask(Runnable task) {
        return setTask(() -> {
            task.run();
            return null;
        });
    }
}
