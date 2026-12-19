
package com.banking.simulator;

import com.banking.service.TransactionService;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import com.banking.database.DBConnection;

public class PerformanceBenchmark {

    private static final long[] ACCOUNT_IDS = {5, 8, 9, 10};
    private static final int TOTAL_TRANSACTIONS = 50000;

    public static void main(String[] args) throws InterruptedException {
        int[] threadCounts = {1, 5, 10, 20};

        try {
            for (int threads : threadCounts) {
                runBenchmark(threads);
            }
        } finally {
            DBConnection.closePool();
        }
    }

    private static void runBenchmark(int numberOfThreads)
            throws InterruptedException {

        System.out.println("\n==================================");
        System.out.println("Threads: " + numberOfThreads);
        System.out.println("Transactions: " + TOTAL_TRANSACTIONS);
        System.out.println("==================================");

        TransactionService transactionService = new TransactionService();
        ThreadPoolManager poolManager =
                new ThreadPoolManager(numberOfThreads);

        ExecutorService executor =
                poolManager.getExecutorService();

        AtomicInteger successful = new AtomicInteger(0);
        AtomicInteger failed = new AtomicInteger(0);

        CountDownLatch latch =
                new CountDownLatch(TOTAL_TRANSACTIONS);

        String runId = UUID.randomUUID().toString();
        System.out.println("Run ID: " + runId);

        long startTime = System.nanoTime();

        for (int i = 1; i <= TOTAL_TRANSACTIONS; i++) {

            final int transactionNumber = i;

            executor.execute(() -> {
                try {
                    String transactionId =
                            "PERF-" + numberOfThreads + "-"
                                    + runId + "-" + transactionNumber;

                    long accountId = ACCOUNT_IDS[
                            (transactionNumber - 1) % ACCOUNT_IDS.length
                            ];

                    transactionService.depositWithTracking(
                            transactionId,
                            accountId,
                            BigDecimal.ONE
                    );

                    successful.incrementAndGet();

                } catch (Exception e) {
                    failed.incrementAndGet();

                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();

        long endTime = System.nanoTime();

        poolManager.shutdown();
        poolManager.getExecutorService()
                .awaitTermination(1, TimeUnit.MINUTES);

        double totalTime =
                (endTime - startTime) / 1_000_000_000.0;

        double tps = successful.get() / totalTime;

        System.out.println("Successful: " + successful.get());
        System.out.println("Failed: " + failed.get());
        System.out.printf("Execution Time: %.2f seconds%n", totalTime);
        System.out.printf("Transactions Per Second: %.2f%n", tps);
    }
}