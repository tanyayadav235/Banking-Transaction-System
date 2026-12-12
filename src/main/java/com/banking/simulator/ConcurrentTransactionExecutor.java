
package com.banking.simulator;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

public class ConcurrentTransactionExecutor {

    private final ExecutorService executorService;

    public ConcurrentTransactionExecutor(ExecutorService executorService) {
        this.executorService = executorService;
    }

    public <T> Future<T> submitTransaction(Callable<T> task) {
        return executorService.submit(task);
    }
}
