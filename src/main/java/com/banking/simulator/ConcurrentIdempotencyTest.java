
package com.banking.simulator;

import com.banking.service.TransactionService;

import java.math.BigDecimal;
import java.util.concurrent.*;

public class ConcurrentIdempotencyTest {

    public static void main(String[] args) throws Exception {

        TransactionService service = new TransactionService();

        ThreadPoolManager poolManager = new ThreadPoolManager(2);
        ExecutorService executor = poolManager.getExecutorService();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        String transactionId = "CONCURRENT-DUPLICATE-001";

        Callable<String> depositTask = () -> {

            ready.countDown();
            start.await();

            try {
                service.depositWithTracking(
                        transactionId,
                        1,
                        new BigDecimal("250.00")
                );

                return "DEPOSIT SUCCESS";

            } catch (Exception e) {
                return "DEPOSIT REJECTED: " + e.getMessage();
            }
        };

        try {
            Future<String> future1 = executor.submit(depositTask);
            Future<String> future2 = executor.submit(depositTask);

            ready.await();
            start.countDown();

            System.out.println(future1.get());
            System.out.println(future2.get());

        } finally {
            poolManager.shutdown();
        }
    }
}
