package xyz.duckycash.chunkify.concurrent;

import xyz.duckycash.chunkify.Chunkify;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Bounded executor for preparation work that has been proven independent of
 * Minecraft's main-thread-owned state.
 *
 * Callers must never submit world mutations, registry mutations, chunk state
 * transitions, or other thread-affine Minecraft operations to this executor.
 */
public final class BackgroundPreparationExecutor implements AutoCloseable {
    private final ThreadPoolExecutor executor;

    public BackgroundPreparationExecutor(int threadCount, int queueCapacity) {
        if (threadCount < 1) {
            throw new IllegalArgumentException("threadCount must be at least 1");
        }
        if (queueCapacity < 1) {
            throw new IllegalArgumentException("queueCapacity must be at least 1");
        }

        this.executor = new ThreadPoolExecutor(
                threadCount,
                threadCount,
                30L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queueCapacity),
                new PreparationThreadFactory(),
                new ThreadPoolExecutor.AbortPolicy()
        );
        this.executor.allowCoreThreadTimeOut(true);
    }

    public <T> CompletableFuture<T> submit(Supplier<T> task) {
        CompletableFuture<T> result = new CompletableFuture<>();

        try {
            executor.execute(() -> {
                if (result.isCancelled()) {
                    return;
                }

                try {
                    result.complete(task.get());
                } catch (Throwable throwable) {
                    result.completeExceptionally(throwable);
                }
            });
        } catch (RuntimeException exception) {
            result.completeExceptionally(exception);
        }

        return result;
    }

    public Future<?> submit(Runnable task) {
        return executor.submit(task);
    }

    public int queuedTaskCount() {
        return executor.getQueue().size();
    }

    public int activeTaskCount() {
        return executor.getActiveCount();
    }

    public void shutdown() {
        executor.shutdown();
    }

    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return executor.awaitTermination(timeout, unit);
    }

    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException exception) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private static final class PreparationThreadFactory implements ThreadFactory {
        private static final AtomicInteger THREAD_IDS = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(
                    runnable,
                    "Chunkify-Preparation-" + THREAD_IDS.incrementAndGet()
            );
            thread.setDaemon(true);
            thread.setPriority(Thread.NORM_PRIORITY - 1);
            thread.setUncaughtExceptionHandler((failedThread, throwable) ->
                    Chunkify.LOGGER.error(
                            "Uncaught exception on {}.",
                            failedThread.getName(),
                            throwable
                    )
            );
            return thread;
        }
    }
}
