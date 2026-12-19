
package com.banking.dao;

import com.banking.database.DBConnection;
import com.banking.model.Transaction;

import java.util.Optional;
import java.sql.ResultSet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class TransactionDAO {

    public void save(Transaction transaction) {

        String sql = """
                INSERT INTO transactions (
                    transaction_id,
                    source_account_id,
                    destination_account_id,
                    amount,
                    transaction_type,
                    status,
                    created_at,
                    processed_at,
                    failure_reason
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, transaction.getTransactionId());

            if (transaction.getSourceAccountId() != null) {
                statement.setLong(2, transaction.getSourceAccountId());
            } else {
                statement.setNull(2, java.sql.Types.BIGINT);
            }

            if (transaction.getDestinationAccountId() != null) {
                statement.setLong(3, transaction.getDestinationAccountId());
            } else {
                statement.setNull(3, java.sql.Types.BIGINT);
            }

            statement.setBigDecimal(4, transaction.getAmount());
            statement.setString(5, transaction.getTransactionType());
            statement.setString(6, transaction.getStatus());

            statement.setTimestamp(
                    7, Timestamp.valueOf(transaction.getCreatedAt()));

            if (transaction.getProcessedAt() != null) {
                statement.setTimestamp(
                        8, Timestamp.valueOf(transaction.getProcessedAt()));
            } else {
                statement.setNull(8, java.sql.Types.TIMESTAMP);
            }

            statement.setString(9, transaction.getFailureReason());

            statement.executeUpdate();

            System.out.println("Transaction saved successfully!");

        } catch (SQLException e) {
            throw new RuntimeException("Error saving transaction", e);
        }
    }

    public void save(Transaction transaction, Connection connection)
            throws SQLException {

        String sql = """
            INSERT INTO transactions (
                transaction_id,
                source_account_id,
                destination_account_id,
                amount,
                transaction_type,
                status,
                created_at,
                processed_at,
                failure_reason
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transaction.getTransactionId());

            if (transaction.getSourceAccountId() != null) {
                statement.setLong(2, transaction.getSourceAccountId());
            } else {
                statement.setNull(2, java.sql.Types.BIGINT);
            }

            if (transaction.getDestinationAccountId() != null) {
                statement.setLong(3, transaction.getDestinationAccountId());
            } else {
                statement.setNull(3, java.sql.Types.BIGINT);
            }

            statement.setBigDecimal(4, transaction.getAmount());
            statement.setString(5, transaction.getTransactionType());
            statement.setString(6, transaction.getStatus());

            statement.setTimestamp(
                    7, Timestamp.valueOf(transaction.getCreatedAt()));

            if (transaction.getProcessedAt() != null) {
                statement.setTimestamp(
                        8, Timestamp.valueOf(transaction.getProcessedAt()));
            } else {
                statement.setNull(8, java.sql.Types.TIMESTAMP);
            }

            statement.setString(9, transaction.getFailureReason());

            statement.executeUpdate();
        }
    }

    public void updateStatus(
            String transactionId,
            String status,
            LocalDateTime processedAt,
            String failureReason,
            Connection connection
    ) throws SQLException {

        String sql = """
            UPDATE transactions
            SET status = ?,
                processed_at = ?,
                failure_reason = ?
            WHERE transaction_id = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status);

            if (processedAt != null) {
                statement.setTimestamp(
                        2, Timestamp.valueOf(processedAt));
            } else {
                statement.setNull(2, java.sql.Types.TIMESTAMP);
            }

            statement.setString(3, failureReason);
            statement.setString(4, transactionId);

            int rowsUpdated = statement.executeUpdate();

            if (rowsUpdated == 0) {
                throw new SQLException(
                        "Transaction not found: " + transactionId);
            }
        }
    }
    public Optional<Transaction> findById(
            String transactionId,
            Connection connection
    ) throws SQLException {

        String sql = """
            SELECT *
            FROM transactions
            WHERE transaction_id = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transactionId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    Transaction transaction = new Transaction(
                            resultSet.getString("transaction_id"),
                            resultSet.getObject("source_account_id", Long.class),
                            resultSet.getObject("destination_account_id", Long.class),
                            resultSet.getBigDecimal("amount"),
                            resultSet.getString("transaction_type"),
                            resultSet.getString("status"),
                            resultSet.getTimestamp("created_at").toLocalDateTime(),
                            resultSet.getTimestamp("processed_at") != null
                                    ? resultSet.getTimestamp("processed_at").toLocalDateTime()
                                    : null,
                            resultSet.getString("failure_reason")
                    );

                    return Optional.of(transaction);
                }
            }
        }

        return Optional.empty();
    }

    public boolean saveIfAbsent(Transaction transaction, Connection connection)
            throws SQLException {

        String sql = """
        INSERT INTO transactions (
            transaction_id,
            source_account_id,
            destination_account_id,
            amount,
            transaction_type,
            status,
            created_at,
            processed_at,
            failure_reason
        )
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT (transaction_id) DO NOTHING
        """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transaction.getTransactionId());

            if (transaction.getSourceAccountId() != null) {
                statement.setLong(2, transaction.getSourceAccountId());
            } else {
                statement.setNull(2, java.sql.Types.BIGINT);
            }

            if (transaction.getDestinationAccountId() != null) {
                statement.setLong(3, transaction.getDestinationAccountId());
            } else {
                statement.setNull(3, java.sql.Types.BIGINT);
            }

            statement.setBigDecimal(4, transaction.getAmount());
            statement.setString(5, transaction.getTransactionType());
            statement.setString(6, transaction.getStatus());

            statement.setTimestamp(
                    7, Timestamp.valueOf(transaction.getCreatedAt())
            );

            if (transaction.getProcessedAt() != null) {
                statement.setTimestamp(
                        8, Timestamp.valueOf(transaction.getProcessedAt())
                );
            } else {
                statement.setNull(8, java.sql.Types.TIMESTAMP);
            }

            statement.setString(9, transaction.getFailureReason());

            return statement.executeUpdate() == 1;
        }
    }

    public java.util.List<Transaction> findAll() {

        String sql = """
            SELECT transaction_id, source_account_id,
                   destination_account_id, amount,
                   transaction_type, status, created_at,
                   processed_at, failure_reason
            FROM transactions
            ORDER BY created_at DESC
            """;

        java.util.List<Transaction> transactions =
                new java.util.ArrayList<>();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                Transaction transaction = new Transaction(
                        resultSet.getString("transaction_id"),
                        resultSet.getObject("source_account_id", Long.class),
                        resultSet.getObject("destination_account_id", Long.class),
                        resultSet.getBigDecimal("amount"),
                        resultSet.getString("transaction_type"),
                        resultSet.getString("status"),
                        resultSet.getTimestamp("created_at").toLocalDateTime(),
                        resultSet.getTimestamp("processed_at") != null
                                ? resultSet.getTimestamp("processed_at").toLocalDateTime()
                                : null,
                        resultSet.getString("failure_reason")
                );

                transactions.add(transaction);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving transactions", e);
        }

        return transactions;
    }

}
