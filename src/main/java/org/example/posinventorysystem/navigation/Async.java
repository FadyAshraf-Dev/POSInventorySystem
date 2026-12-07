package org.example.posinventorysystem.navigation;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Runs service calls (which hit the database) off the JavaFX thread so the window never freezes,
 * then delivers the result back on the JavaFX thread.
 */
public final class Async {
    private Async() { }

    public static <T> void run(Callable<T> work, Consumer<T> onSuccess) {
        run(work, onSuccess, Ui::error);
    }

    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(task.getException()));
        Thread t = new Thread(task, "pos-db");
        t.setDaemon(true);
        t.start();
    }

    /** For calls with no result (save, delete...). */
    public static void runVoid(Runnable work, Runnable onSuccess) {
        run(() -> { work.run(); return Boolean.TRUE; }, ok -> onSuccess.run());
    }

    public static void runVoid(Runnable work, Runnable onSuccess, Consumer<Throwable> onError) {
        run(() -> { work.run(); return Boolean.TRUE; }, ok -> onSuccess.run(), onError);
    }
}
