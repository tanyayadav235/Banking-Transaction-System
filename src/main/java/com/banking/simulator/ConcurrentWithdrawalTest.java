
package com.banking.simulator;

import com.banking.service.TransactionService;

import java.math.BigDecimal;
import java.util.concurrent.*;

public class ConcurrentWithdrawalTest {

    public static void main(String[] args) throws Exception {

        TransactionService service = new TransactionService();

        ThreadPoolManager poolManager = new ThreadPoolManager(2);

        ConcurrentTransactionExecutor executor =
                new ConcurrentTransactionExecutor(
                        poolManager.getExecutorService());

        long accountId = 4;

        Callable<String> withdrawal1 = () -> {
            service.withdrawWithTracking(
                    "CONC-WITHDRAW-7000",
                    accountId,
                    new BigDecimal("7000.00")
            );
            return "₹7,000 withdrawal SUCCESS";
        };

        Callable<String> withdrawal2 = () -> {
            service.withdrawWithTracking(
                    "CONC-WITHDRAW-5000",
                    accountId,
                    new BigDecimal("5000.00")
            );
            return "₹5,000 withdrawal SUCCESS";
        };

        Future<String> future1 =
                executor.submitTransaction(withdrawal1);

        Future<String> future2 =
                executor.submitTransaction(withdrawal2);

        checkResult(future1);
        checkResult(future2);

        poolManager.shutdown();
    }

    private static void checkResult(Future<String> future) {

        try {
            System.out.println(future.get());
        } catch (ExecutionException e) {
            System.out.println(
                    "Withdrawal FAILED: " + e.getCause().getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Test interrupted.");
        }
    }
}
