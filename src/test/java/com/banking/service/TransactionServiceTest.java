
package com.banking.service;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.banking.dao.TransactionDAO;
import com.banking.database.DBConnection;
import com.banking.model.Transaction;
import java.util.concurrent.*;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionServiceTest {

    private final TransactionService service = new TransactionService();

    @Test
    void depositShouldIncreaseBalanceAndSaveTransaction() throws Exception {

        long accountId = 1;
        String transactionId = "JUNIT-" + UUID.randomUUID();

        BigDecimal amount = new BigDecimal("100.00");

        BigDecimal before = getBalance(accountId);

        service.depositWithTracking(transactionId, accountId, amount);

        BigDecimal after = getBalance(accountId);

        assertEquals(0, before.add(amount).compareTo(after));

        try (Connection connection = DBConnection.getConnection()) {

            TransactionDAO dao = new TransactionDAO();

            Transaction transaction =
                    dao.findById(transactionId, connection).orElseThrow();

            assertEquals("SUCCESS", transaction.getStatus());
            assertEquals(0, amount.compareTo(transaction.getAmount()));
        }
    }

    private BigDecimal getBalance(long accountId) throws Exception {

        String sql = "SELECT balance FROM account WHERE account_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, accountId);

            try (ResultSet rs = statement.executeQuery()) {

                assertTrue(rs.next(), "Account must exist");

                return rs.getBigDecimal("balance");
            }
        }
    }

    @Test
    void withdrawalShouldDecreaseBalanceAndSaveTransaction() throws Exception {

        long accountId = 1;
        String transactionId = "JUNIT-WITHDRAW-" + UUID.randomUUID();

        BigDecimal amount = new BigDecimal("50.00");

        BigDecimal before = getBalance(accountId);

        service.withdrawWithTracking(transactionId, accountId, amount);

        BigDecimal after = getBalance(accountId);

        assertEquals(0, before.subtract(amount).compareTo(after));

        try (Connection connection = DBConnection.getConnection()) {

            TransactionDAO dao = new TransactionDAO();

            Transaction transaction =
                    dao.findById(transactionId, connection).orElseThrow();

            assertEquals("SUCCESS", transaction.getStatus());
            assertEquals(0, amount.compareTo(transaction.getAmount()));
        }
    }

    @Test
    void transferShouldUpdateBothBalancesAndSaveTransaction() throws Exception {

        long sourceAccountId = 1;
        long destinationAccountId = 2;

        String transactionId = "JUNIT-TRANSFER-" + UUID.randomUUID();

        BigDecimal amount = new BigDecimal("100.00");

        BigDecimal sourceBefore = getBalance(sourceAccountId);
        BigDecimal destinationBefore = getBalance(destinationAccountId);

        service.transferWithTracking(
                transactionId,
                sourceAccountId,
                destinationAccountId,
                amount
        );

        BigDecimal sourceAfter = getBalance(sourceAccountId);
        BigDecimal destinationAfter = getBalance(destinationAccountId);

        assertEquals(0, sourceBefore.subtract(amount).compareTo(sourceAfter));
        assertEquals(0, destinationBefore.add(amount).compareTo(destinationAfter));

        try (Connection connection = DBConnection.getConnection()) {

            TransactionDAO dao = new TransactionDAO();

            Transaction transaction =
                    dao.findById(transactionId, connection).orElseThrow();

            assertEquals("SUCCESS", transaction.getStatus());
            assertEquals(0, amount.compareTo(transaction.getAmount()));
        }
    }

    @Test
    void withdrawalShouldRejectInsufficientBalance() throws Exception {

        long accountId = 1;
        String transactionId = "JUNIT-INSUFFICIENT-" + UUID.randomUUID();

        BigDecimal amount = new BigDecimal("99999999.00");

        BigDecimal before = getBalance(accountId);

        assertThrows(
                com.banking.exception.InsufficientBalanceException.class,
                () -> service.withdrawWithTracking(
                        transactionId, accountId, amount
                )
        );

        BigDecimal after = getBalance(accountId);

        assertEquals(0, before.compareTo(after));

        try (Connection connection = DBConnection.getConnection()) {

            Transaction transaction =
                    new TransactionDAO()
                            .findById(transactionId, connection)
                            .orElseThrow();

            assertEquals("REJECTED", transaction.getStatus());
        }
    }

    @Test
    void depositShouldRejectInvalidAmount() {

        String transactionId = "JUNIT-INVALID-" + UUID.randomUUID();

        assertThrows(
                com.banking.exception.InvalidTransactionException.class,
                () -> service.depositWithTracking(
                        transactionId,
                        1,
                        new BigDecimal("-100.00")
                )
        );
    }

    @Test
    void duplicateTransactionIdShouldNotProcessDepositTwice() throws Exception {

        long accountId = 1;
        String transactionId = "JUNIT-DUPLICATE-" + UUID.randomUUID();

        BigDecimal amount = new BigDecimal("200.00");

        service.depositWithTracking(transactionId, accountId, amount);

        BigDecimal balanceAfterFirstDeposit = getBalance(accountId);

        assertThrows(
                com.banking.exception.InvalidTransactionException.class,
                () -> service.depositWithTracking(transactionId, accountId, amount)
        );

        BigDecimal balanceAfterSecondAttempt = getBalance(accountId);

        assertEquals(
                0,
                balanceAfterFirstDeposit.compareTo(balanceAfterSecondAttempt)
        );
    }

    @Test
    void concurrentWithdrawalsShouldNotCauseNegativeBalance() throws Exception {

        long accountId = 4;
        String id1 = "JUNIT-CONC-7000-" + UUID.randomUUID();
        String id2 = "JUNIT-CONC-5000-" + UUID.randomUUID();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE account SET balance = 10000.00 WHERE account_id = ?")) {
            statement.setLong(1, accountId);
            assertEquals(1, statement.executeUpdate());
        }

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Boolean> first = executor.submit(() -> {
                start.await();
                try {
                    service.withdrawWithTracking(
                            id1, accountId, new BigDecimal("7000.00"));
                    return true;
                } catch (com.banking.exception.InsufficientBalanceException e) {
                    return false;
                }
            });

            Future<Boolean> second = executor.submit(() -> {
                start.await();
                try {
                    service.withdrawWithTracking(
                            id2, accountId, new BigDecimal("5000.00"));
                    return true;
                } catch (com.banking.exception.InsufficientBalanceException e) {
                    return false;
                }
            });

            start.countDown();

            int successes = (first.get() ? 1 : 0) + (second.get() ? 1 : 0);

            assertEquals(1, successes);
            assertTrue(getBalance(accountId).compareTo(BigDecimal.ZERO) >= 0);

        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentDuplicateDepositsShouldProcessOnlyOnce() throws Exception {

        long accountId = 1;
        String transactionId = "JUNIT-CONCURRENT-" + UUID.randomUUID();
        BigDecimal amount = new BigDecimal("250.00");

        BigDecimal before = getBalance(accountId);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Callable<Boolean> task = () -> {
                start.await();

                try {
                    service.depositWithTracking(
                            transactionId, accountId, amount);
                    return true;
                } catch (com.banking.exception.InvalidTransactionException e) {
                    return false;
                }
            };

            Future<Boolean> first = executor.submit(task);
            Future<Boolean> second = executor.submit(task);

            start.countDown();

            int successes = (first.get() ? 1 : 0)
                    + (second.get() ? 1 : 0);

            assertEquals(1, successes);

        } finally {
            executor.shutdownNow();
        }

        BigDecimal after = getBalance(accountId);

        assertEquals(0, before.add(amount).compareTo(after));

        try (Connection connection = DBConnection.getConnection()) {

            String sql = """
                SELECT COUNT(*)
                FROM transactions
                WHERE transaction_id = ?
                """;

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, transactionId);

                try (ResultSet rs = statement.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals(1, rs.getInt(1));
                }
            }
        }
    }

}
