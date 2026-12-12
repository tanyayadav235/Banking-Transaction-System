package com.banking.simulator;

import com.banking.service.TransactionService;
import java.math.BigDecimal;

public class TransferTrackingTest {

    public static void main(String[] args) {

        TransactionService service = new TransactionService();

        try {
            String transactionId = service.transferWithTracking(
                    "TXN-TRANSFER-1001",
                    1,
                    2,
                    new BigDecimal("500.00")

            );

            System.out.println("Transaction ID: " + transactionId);

        } catch (Exception e) {
            System.out.println("Transfer failed: " + e.getMessage());
        }
    }
}