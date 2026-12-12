
package com.banking.simulator;

import com.banking.service.TransactionService;
import java.math.BigDecimal;
import java.util.concurrent.*;

public class CompletableFutureTransactionTest {

    public static void main(String[] args) {

        TransactionService service = new TransactionService();

        ThreadPoolManager poolManager = new ThreadPoolManager(2);
        ExecutorService executor = poolManager.getExecutorService();

        try {
            CompletableFuture<Void> task1 =
                    CompletableFuture.runAsync(() -> {
                        service.depositWithTracking(
                                "CF-DEPOSIT-1001",
                                1,
                                new BigDecimal("500.00")
                        );
                        System.out.println("Deposit task completed");
                    }, executor);

            CompletableFuture<Void> task2 =
                    CompletableFuture.runAsync(() -> {
                        service.depositWithTracking(
                                "CF-DEPOSIT-1002",
                                2,
                                new BigDecimal("1000.00")
                        );
                        System.out.println("Second deposit task completed");
                    }, executor);

            CompletableFuture.allOf(task1, task2).join();

            System.out.println("All asynchronous transactions completed.");

        } catch (CompletionException e) {
            System.out.println("Transaction failed: " + e.getCause().getMessage());
        } finally {
            poolManager.shutdown();
        }
    }
}
