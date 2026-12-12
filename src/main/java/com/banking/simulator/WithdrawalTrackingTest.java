package com.banking.simulator;

import com.banking.service.TransactionService;
import java.math.BigDecimal;

public class WithdrawalTrackingTest {

    public static void main(String[] args) {

        TransactionService service = new TransactionService();

        try {
            String transactionId = service.withdrawWithTracking(
                    "TXN-WITHDRAW-1001",
                    1,
                    new BigDecimal("1000.00")

            );

            System.out.println("Transaction ID: " + transactionId);

        } catch (Exception e) {
            System.out.println("Withdrawal failed: " + e.getMessage());
        }
    }
}