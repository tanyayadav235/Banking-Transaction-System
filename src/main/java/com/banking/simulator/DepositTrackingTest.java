package com.banking.simulator;

import com.banking.service.TransactionService;
import java.math.BigDecimal;

public class DepositTrackingTest {

    public static void main(String[] args) {

        TransactionService service = new TransactionService();

        try {
            String transactionId = service.depositWithTracking(
                    "TXN-1001",
                    1,
                    new BigDecimal("500.00")
            );
        

            System.out.println("Transaction ID: " + transactionId);

        } catch (Exception e) {
            System.out.println("Deposit failed: " + e.getMessage());
        }
    }
}