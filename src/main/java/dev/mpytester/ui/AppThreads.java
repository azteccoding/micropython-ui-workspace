package dev.mpytester.ui;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javafx.application.Platform;

/**
 * The two execution contexts used by the view models.
 *
 * <p>View models never touch {@link Platform} or create threads themselves: slow work is
 * submitted to {@code background} and results are published through {@code ui}. Unit tests
 * replace both with a same-thread executor, which makes the view models synchronous and
 * testable without starting the JavaFX toolkit.
 *
 * @param ui         runs tasks on the JavaFX Application Thread
 * @param background runs blocking tasks (serial I/O, network, external processes)
 */
public record AppThreads(Executor ui, Executor background) {

    /** Production configuration: JavaFX thread plus a pool of daemon worker threads. */
    public static AppThreads forJavaFx() {
        ExecutorService workers = Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "background-worker");
            thread.setDaemon(true);
            return thread;
        });
        return new AppThreads(Platform::runLater, workers);
    }

    /** Test configuration: everything runs immediately on the calling thread. */
    public static AppThreads sameThread() {
        return new AppThreads(Runnable::run, Runnable::run);
    }
}
