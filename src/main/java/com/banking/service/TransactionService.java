package com.banking.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.banking.dao.TransactionDAO;
import com.banking.dao.TransactionAuditDAO;
import com.banking.dao.FailedTransactionDAO;

import com.banking.database.DBConnection;



import com.banking.exception.InsufficientBalanceException;
import com.banking.exception.AccountNotFoundException;
import com.banking.exception.InvalidTransactionException;

import com.banking.model.Transaction;
import com.banking.model.TransactionAudit;
import com.banking.model.FailedTransaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.time.LocalDateTime;
import java.util.UUID;

public class TransactionService {
    private static final Logger logger =
            LoggerFactory.getLogger(TransactionService.class);
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final TransactionAuditDAO auditDAO = new TransactionAuditDAO();
    private final FailedTransactionDAO failedTransactionDAO =
            new FailedTransactionDAO();

    public void deposit(long accountId, BigDecimal amount) {

        // Validate amount
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException(
                    "Deposit amount must be greater than zero"
            );
        }

        String sql = """
                UPDATE account
                SET balance = balance + ?
                WHERE account_id = ?
                AND status = 'ACTIVE'
                """;

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setBigDecimal(1, amount);
                statement.setLong(2, accountId);

                int rowsUpdated = statement.executeUpdate();

                if (rowsUpdated == 0) {
                    throw new AccountNotFoundException(
                            "Account not found or account is not active: "
                                    + accountId
                    );
                }

                connection.commit();

                System.out.println("Deposit successful!");
                System.out.println("Deposited amount: ₹" + amount);

            } catch (Exception e) {

                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Deposit failed", e);
        }
    }


    public void withdraw(long accountId, BigDecimal amount) {

        // 1. Validate withdrawal amount
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException(
                    "Withdrawal amount must be greater than zero"
            );
        }

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                // 2. Lock the account row and retrieve its balance
                String selectSql = """
                    SELECT balance, status
                    FROM account
                    WHERE account_id = ?
                    FOR UPDATE
                    """;

                BigDecimal currentBalance;
                String status;

                try (PreparedStatement selectStatement =
                             connection.prepareStatement(selectSql)) {

                    selectStatement.setLong(1, accountId);

                    try (ResultSet resultSet = selectStatement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new AccountNotFoundException(
                                    "Account not found: " + accountId
                            );
                        }

                        currentBalance = resultSet.getBigDecimal("balance");
                        status = resultSet.getString("status");
                    }
                }

                // 3. Check account status
                if (!"ACTIVE".equals(status)) {
                    throw new InvalidTransactionException(
                            "Account is not active"
                    );
                }

                // 4. Check sufficient balance
                if (currentBalance.compareTo(amount) < 0) {
                    throw new InsufficientBalanceException(
                            "Insufficient balance! Available: ₹"
                                    + currentBalance
                    );
                }

                // 5. Deduct the amount
                String updateSql = """
                    UPDATE account
                    SET balance = balance - ?
                    WHERE account_id = ?
                    """;

                try (PreparedStatement updateStatement =
                             connection.prepareStatement(updateSql)) {

                    updateStatement.setBigDecimal(1, amount);
                    updateStatement.setLong(2, accountId);

                    updateStatement.executeUpdate();
                }

                // 6. Commit transaction
                connection.commit();

                System.out.println("Withdrawal successful!");
                System.out.println("Withdrawn amount: ₹" + amount);

            } catch (Exception e) {

                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Withdrawal failed", e);
        }
    }


    public void transfer(long sourceAccountId,
                         long destinationAccountId,
                         BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException(
                    "Transfer amount must be greater than zero"
            );
        }

        if (sourceAccountId == destinationAccountId) {
            throw new InvalidTransactionException(
                    "Source and destination accounts cannot be the same"
            );
        }

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                String selectSql = """
                    SELECT account_id, balance, status
                    FROM account
                    WHERE account_id IN (?, ?)
                    ORDER BY account_id
                    FOR UPDATE
                    """;

                BigDecimal sourceBalance = null;
                int foundAccounts = 0;

                try (PreparedStatement statement =
                             connection.prepareStatement(selectSql)) {

                    statement.setLong(1, sourceAccountId);
                    statement.setLong(2, destinationAccountId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        while (resultSet.next()) {

                            foundAccounts++;

                            long id = resultSet.getLong("account_id");
                            BigDecimal balance =
                                    resultSet.getBigDecimal("balance");
                            String status = resultSet.getString("status");

                            if (!"ACTIVE".equals(status)) {
                                throw new InvalidTransactionException(
                                        "Account is not active: " + id
                                );
                            }

                            if (id == sourceAccountId) {
                                sourceBalance = balance;
                            }
                        }
                    }
                }

                if (foundAccounts != 2) {
                    throw new AccountNotFoundException(
                            "Source or destination account not found"
                    );
                }

                if (sourceBalance.compareTo(amount) < 0) {
                    throw new InsufficientBalanceException(
                            "Insufficient balance! Available: ₹"
                                    + sourceBalance
                    );
                }

                String debitSql = """
                    UPDATE account
                    SET balance = balance - ?
                    WHERE account_id = ?
                    """;

                try (PreparedStatement statement =
                             connection.prepareStatement(debitSql)) {

                    statement.setBigDecimal(1, amount);
                    statement.setLong(2, sourceAccountId);
                    statement.executeUpdate();
                }

                String creditSql = """
                    UPDATE account
                    SET balance = balance + ?
                    WHERE account_id = ?
                    """;

                try (PreparedStatement statement =
                             connection.prepareStatement(creditSql)) {

                    statement.setBigDecimal(1, amount);
                    statement.setLong(2, destinationAccountId);
                    statement.executeUpdate();
                }

                connection.commit();

                System.out.println("Transfer successful!");
                System.out.println("Transferred amount: ₹" + amount);

            } catch (Exception e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Transfer failed", e);
        }
    }
    public String depositWithTracking(
            String transactionId,
            long accountId,
            BigDecimal amount) {

        logger.info("Transaction started | ID: {} | Operation: DEPOSIT | Account: {}",
                transactionId, accountId);

        long startTime = System.currentTimeMillis();

        LocalDateTime now = LocalDateTime.now();
        if (transactionId == null || transactionId.isBlank()) {
            throw new InvalidTransactionException(
                    "Transaction ID cannot be empty");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException(
                    "Deposit amount must be greater than zero");
        }

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            Transaction transaction = new Transaction(
                    transactionId,
                    null,
                    accountId,
                    amount,
                    "DEPOSIT",
                    "PENDING",
                    now,
                    null,
                    null
            );

            boolean inserted = transactionDAO.saveIfAbsent(transaction, connection);

            if (!inserted) {
                connection.rollback();
                throw new InvalidTransactionException(
                        "Duplicate transaction ID: " + transactionId
                );
            }
            try {

                // 2. Update account balance
                String sql = """
                    UPDATE account
                    SET balance = balance + ?
                    WHERE account_id = ?
                    AND status = 'ACTIVE'
                    """;

                try (PreparedStatement statement = connection.prepareStatement(sql)) {

                    statement.setBigDecimal(1, amount);
                    statement.setLong(2, accountId);

                    int rowsUpdated = statement.executeUpdate();

                    if (rowsUpdated == 0) {
                        throw new AccountNotFoundException(
                                "Account not found or inactive: " + accountId);
                    }
                }

                // 3. Update transaction status
                transactionDAO.updateStatus(
                        transactionId,
                        "SUCCESS",
                        LocalDateTime.now(),
                        null,
                        connection
                );

                // 4. Insert audit record
                long processingTime = System.currentTimeMillis() - startTime;

                TransactionAudit audit = new TransactionAudit(
                        0,
                        transactionId,
                        Thread.currentThread().getName(),
                        "DEPOSIT",
                        "SUCCESS",
                        processingTime,
                        LocalDateTime.now(),
                        "Deposit completed successfully"
                );

                auditDAO.save(audit, connection);



                // 5. Commit everything
                connection.commit();

                logger.info("Transaction successful | ID: {} | Operation: DEPOSIT",
                        transactionId);

//                System.out.println("Deposit successful!");
//                System.out.println("Transaction ID: " + transactionId);

                return transactionId;

            } catch (Exception e) {
                logger.error("Deposit failed | ID: {} | Reason: {}",
                        transactionId, e.getMessage());

                connection.rollback();

                // Record failure separately after rollback
                try (Connection failureConnection = DBConnection.getConnection()) {

                    failureConnection.setAutoCommit(false);

                    try {
                        Transaction failed = new Transaction(
                                transactionId,
                                null,
                                accountId,
                                amount,
                                "DEPOSIT",
                                "REJECTED",
                                now,
                                LocalDateTime.now(),
                                e.getMessage()
                        );

                        transactionDAO.save(failed, failureConnection);

                        FailedTransaction failure = new FailedTransaction(
                                0,
                                transactionId,
                                accountId,
                                e.getMessage(),
                                e.getClass().getSimpleName(),
                                LocalDateTime.now()
                        );

                        failedTransactionDAO.save(failure, failureConnection);

                        TransactionAudit audit = new TransactionAudit(
                                0,
                                transactionId,
                                Thread.currentThread().getName(),
                                "DEPOSIT",
                                "REJECTED",
                                System.currentTimeMillis() - startTime,
                                LocalDateTime.now(),
                                e.getMessage()
                        );

                        auditDAO.save(audit, failureConnection);

                        failureConnection.commit();

                    } catch (Exception failureError) {
                        failureConnection.rollback();
                        e.addSuppressed(failureError);
                    }
                }

                throw e;
            }

        } catch (SQLException e) {
            logger.error("Transaction failed | ID: {} | Reason: {}",
                    transactionId, e.getMessage());
            throw new RuntimeException("Deposit processing failed", e);
        }
    }


    public String withdrawWithTracking(
            String transactionId,
            long accountId,
            BigDecimal amount) {

        logger.info("Transaction started | ID: {} | Operation: WITHDRAWAL | Account: {}",
                transactionId, accountId);

        long startTime = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();

        if (transactionId == null || transactionId.isBlank()) {
            throw new InvalidTransactionException(
                    "Transaction ID cannot be empty");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException(
                    "Withdrawal amount must be greater than zero");
        }

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            // 1. Lock account BEFORE inserting transaction
            String selectSql = """
                SELECT balance, status
                FROM account
                WHERE account_id = ?
                FOR UPDATE
                """;

            BigDecimal balance;
            String status;

            try (PreparedStatement statement =
                         connection.prepareStatement(selectSql)) {

                statement.setLong(1, accountId);

                try (ResultSet rs = statement.executeQuery()) {

                    if (!rs.next()) {
                        throw new AccountNotFoundException(
                                "Account not found: " + accountId);
                    }

                    balance = rs.getBigDecimal("balance");
                    status = rs.getString("status");
                }
            }

            // 2. Insert transaction only if ID is new
            Transaction transaction = new Transaction(
                    transactionId,
                    accountId,
                    null,
                    amount,
                    "WITHDRAWAL",
                    "PENDING",
                    now,
                    null,
                    null
            );

            boolean inserted =
                    transactionDAO.saveIfAbsent(transaction, connection);

            if (!inserted) {
                connection.rollback();

                throw new InvalidTransactionException(
                        "Duplicate transaction ID: " + transactionId);
            }

            try {

                // 3. Validate account
                if (!"ACTIVE".equals(status)) {
                    throw new InvalidTransactionException(
                            "Account is not active");
                }

                // 4. Check sufficient balance
                if (balance.compareTo(amount) < 0) {
                    throw new InsufficientBalanceException(
                            "Insufficient balance! Available: ₹" + balance);
                }

                // 5. Deduct amount
                String updateSql = """
                    UPDATE account
                    SET balance = balance - ?
                    WHERE account_id = ?
                    """;

                try (PreparedStatement statement =
                             connection.prepareStatement(updateSql)) {

                    statement.setBigDecimal(1, amount);
                    statement.setLong(2, accountId);
                    statement.executeUpdate();
                }

                // 6. Update transaction status
                transactionDAO.updateStatus(
                        transactionId,
                        "SUCCESS",
                        LocalDateTime.now(),
                        null,
                        connection
                );

                // 7. Save audit
                TransactionAudit audit = new TransactionAudit(
                        0,
                        transactionId,
                        Thread.currentThread().getName(),
                        "WITHDRAWAL",
                        "SUCCESS",
                        System.currentTimeMillis() - startTime,
                        LocalDateTime.now(),
                        "Withdrawal completed successfully"
                );

                auditDAO.save(audit, connection);

                // 8. Commit
                connection.commit();
                logger.info("Transaction successful | ID: {} | Operation: WITHDRAWAL",
                        transactionId);

//                System.out.println("Withdrawal successful!");
//                System.out.println("Transaction ID: " + transactionId);

                return transactionId;

            } catch (Exception e) {
                logger.error("Withdrawal failed | ID: {} | Reason: {}",
                        transactionId, e.getMessage());

                connection.rollback();

                // Record failure separately
                try (Connection failureConnection =
                             DBConnection.getConnection()) {

                    failureConnection.setAutoCommit(false);

                    try {
                        Transaction failed = new Transaction(
                                transactionId,
                                accountId,
                                null,
                                amount,
                                "WITHDRAWAL",
                                "REJECTED",
                                now,
                                LocalDateTime.now(),
                                e.getMessage()
                        );

                        transactionDAO.save(failed, failureConnection);

                        FailedTransaction failure = new FailedTransaction(
                                0,
                                transactionId,
                                accountId,
                                e.getMessage(),
                                e.getClass().getSimpleName(),
                                LocalDateTime.now()
                        );

                        failedTransactionDAO.save(
                                failure, failureConnection);

                        TransactionAudit failureAudit = new TransactionAudit(
                                0,
                                transactionId,
                                Thread.currentThread().getName(),
                                "WITHDRAWAL",
                                "REJECTED",
                                System.currentTimeMillis() - startTime,
                                LocalDateTime.now(),
                                e.getMessage()
                        );

                        auditDAO.save(failureAudit, failureConnection);

                        failureConnection.commit();

                    } catch (Exception failureError) {
                        failureConnection.rollback();
                        e.addSuppressed(failureError);
                    }
                }

                throw e;
            }

        } catch (SQLException e) {
            logger.error("Withdrawal database error | ID: {} | Reason: {}",
                    transactionId, e.getMessage());
            throw new RuntimeException("Withdrawal processing failed", e);
        }
    }


    public String transferWithTracking(
            String transactionId,
            long sourceAccountId,
            long destinationAccountId,
            BigDecimal amount) {
        logger.info("Transaction started | ID: {} | Operation: TRANSFER | From: {} | To: {}",
                transactionId, sourceAccountId, destinationAccountId);

        long startTime = System.currentTimeMillis();

        LocalDateTime now = LocalDateTime.now();
        if (transactionId == null || transactionId.isBlank()) {
            throw new InvalidTransactionException(
                    "Transaction ID cannot be empty");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException(
                    "Transfer amount must be greater than zero");
        }

        if (sourceAccountId == destinationAccountId) {
            throw new InvalidTransactionException(
                    "Source and destination accounts cannot be the same");
        }

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);

            Transaction transaction = new Transaction(
                    transactionId,
                    sourceAccountId,
                    destinationAccountId,
                    amount,
                    "TRANSFER",
                    "PENDING",
                    now,
                    null,
                    null
            );

            boolean inserted = transactionDAO.saveIfAbsent(transaction, connection);

            if (!inserted) {
                connection.rollback();
                throw new InvalidTransactionException(
                        "Duplicate transaction ID: " + transactionId
                );
            }

            try {


                // 2. Lock both accounts in ascending order
                String selectSql = """
                    SELECT account_id, balance, status
                    FROM account
                    WHERE account_id IN (?, ?)
                    ORDER BY account_id
                    FOR UPDATE
                    """;

                BigDecimal sourceBalance = null;
                int foundAccounts = 0;

                try (PreparedStatement statement =
                             connection.prepareStatement(selectSql)) {

                    statement.setLong(1, sourceAccountId);
                    statement.setLong(2, destinationAccountId);

                    try (ResultSet rs = statement.executeQuery()) {

                        while (rs.next()) {

                            foundAccounts++;

                            long id = rs.getLong("account_id");
                            BigDecimal balance = rs.getBigDecimal("balance");
                            String status = rs.getString("status");

                            if (!"ACTIVE".equals(status)) {
                                throw new InvalidTransactionException(
                                        "Account is not active: " + id);
                            }

                            if (id == sourceAccountId) {
                                sourceBalance = balance;
                            }
                        }
                    }
                }

                if (foundAccounts != 2) {
                    throw new AccountNotFoundException(
                            "Source or destination account not found");
                }

                // 3. Check sufficient balance
                if (sourceBalance.compareTo(amount) < 0) {
                    throw new InsufficientBalanceException(
                            "Insufficient balance! Available: ₹"
                                    + sourceBalance);
                }

                // 4. Debit source account
                String debitSql = """
                    UPDATE account
                    SET balance = balance - ?
                    WHERE account_id = ?
                    """;

                try (PreparedStatement statement =
                             connection.prepareStatement(debitSql)) {

                    statement.setBigDecimal(1, amount);
                    statement.setLong(2, sourceAccountId);

                    statement.executeUpdate();
                }

                // 5. Credit destination account
                String creditSql = """
                    UPDATE account
                    SET balance = balance + ?
                    WHERE account_id = ?
                    """;

                try (PreparedStatement statement =
                             connection.prepareStatement(creditSql)) {

                    statement.setBigDecimal(1, amount);
                    statement.setLong(2, destinationAccountId);

                    statement.executeUpdate();
                }

                // 6. Update transaction status
                transactionDAO.updateStatus(
                        transactionId,
                        "SUCCESS",
                        LocalDateTime.now(),
                        null,
                        connection
                );

                // 7. Save audit record
                TransactionAudit audit = new TransactionAudit(
                        0,
                        transactionId,
                        Thread.currentThread().getName(),
                        "TRANSFER",
                        "SUCCESS",
                        System.currentTimeMillis() - startTime,
                        LocalDateTime.now(),
                        "Transfer completed successfully"
                );

                auditDAO.save(audit, connection);

                // 8. Commit
                connection.commit();
                logger.info("Transaction successful | ID: {} | Operation: TRANSFER",
                        transactionId);

//                System.out.println("Transfer successful!");
//                System.out.println("Transaction ID: " + transactionId);

                return transactionId;

            } catch (Exception e) {
                logger.error("Transfer failed | ID: {} | Reason: {}",
                        transactionId, e.getMessage());

                connection.rollback();

                // Save failure information separately
                try (Connection failureConnection =
                             DBConnection.getConnection()) {

                    failureConnection.setAutoCommit(false);

                    try {
                        Transaction failed = new Transaction(
                                transactionId,
                                sourceAccountId,
                                destinationAccountId,
                                amount,
                                "TRANSFER",
                                "REJECTED",
                                now,
                                LocalDateTime.now(),
                                e.getMessage()
                        );

                        transactionDAO.save(failed, failureConnection);

                        FailedTransaction failure = new FailedTransaction(
                                0,
                                transactionId,
                                sourceAccountId,
                                e.getMessage(),
                                e.getClass().getSimpleName(),
                                LocalDateTime.now()
                        );

                        failedTransactionDAO.save(
                                failure, failureConnection);

                        TransactionAudit audit = new TransactionAudit(
                                0,
                                transactionId,
                                Thread.currentThread().getName(),
                                "TRANSFER",
                                "REJECTED",
                                System.currentTimeMillis() - startTime,
                                LocalDateTime.now(),
                                e.getMessage()
                        );

                        auditDAO.save(audit, failureConnection);

                        failureConnection.commit();

                    } catch (Exception failureError) {
                        failureConnection.rollback();
                        e.addSuppressed(failureError);
                    }
                }

                throw e;
            }

        } catch (SQLException e) {
            logger.error("Transfer database error | ID: {} | Reason: {}",
                    transactionId, e.getMessage());
            throw new RuntimeException("Transfer processing failed", e);
        }
    }

}
