package com.banking.simulator;

import java.util.concurrent.*;

public class ThreadPoolManager {

    private final ThreadPoolExecutor executorService;

    public ThreadPoolManager(int numberOfThreads) {

        if (numberOfThreads <= 0) {
            throw new IllegalArgumentException(
                    "Number of threads must be positive"
            );
        }

        executorService = new ThreadPoolExecutor(
                numberOfThreads,
                numberOfThreads,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(100),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    public ExecutorService getExecutorService() {
        return executorService;
    }

    public void shutdown() {
        executorService.shutdown();
    }
}