
package com.banking.api;

import com.banking.service.TransactionService;

import com.banking.dao.TransactionDAO;
import com.banking.model.Transaction;


import java.math.BigDecimal;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.banking.dao.AccountDAO;
import com.banking.model.Account;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class BankingHttpServer {

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0
        );

        server.createContext("/api/accounts", exchange -> {

            addCorsHeaders(exchange);

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            try {
                AccountDAO accountDAO = new AccountDAO();
                List<Account> accounts = accountDAO.findAll();

                StringBuilder json = new StringBuilder("[");

                for (int i = 0; i < accounts.size(); i++) {
                    Account account = accounts.get(i);

                    if (i > 0) {
                        json.append(",");
                    }

                    json.append("{")
                            .append("\"accountId\":").append(account.getAccountId()).append(",")
                            .append("\"customerId\":").append(account.getCustomerId()).append(",")
                            .append("\"accountNumber\":\"").append(escape(account.getAccountNumber())).append("\",")
                            .append("\"balance\":").append(account.getBalance().toPlainString()).append(",")
                            .append("\"status\":\"").append(escape(account.getStatus())).append("\"")
                            .append("}");
                }

                json.append("]");
                sendResponse(exchange, 200, json.toString());

            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500,
                        "{\"error\":\"Unable to retrieve accounts\"}");
            }
        });


        server.createContext("/api/transactions/history", exchange -> {

            addCorsHeaders(exchange);

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            try {
                TransactionDAO transactionDAO = new TransactionDAO();
                List<Transaction> transactions = transactionDAO.findAll();

                StringBuilder json = new StringBuilder("[");

                for (int i = 0; i < transactions.size(); i++) {

                    Transaction tx = transactions.get(i);

                    if (i > 0) {
                        json.append(",");
                    }

                    json.append("{")
                            .append("\"id\":\"").append(escape(tx.getTransactionId())).append("\",")
                            .append("\"type\":\"").append(escape(tx.getTransactionType())).append("\",")
                            .append("\"sourceAccountId\":").append(tx.getSourceAccountId()).append(",")
                            .append("\"destinationAccountId\":")
                            .append(tx.getDestinationAccountId() == null
                                    ? "null" : tx.getDestinationAccountId()).append(",")
                            .append("\"amount\":").append(tx.getAmount().toPlainString()).append(",")
                            .append("\"status\":\"").append(escape(tx.getStatus())).append("\",")
                            .append("\"createdAt\":\"").append(tx.getCreatedAt()).append("\"")
                            .append("}");
                }

                json.append("]");
                sendResponse(exchange, 200, json.toString());

            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500,
                        "{\"error\":\"Unable to retrieve transaction history\"}");
            }
        });



        server.createContext("/api/transactions", exchange -> {

            addCorsHeaders(exchange);

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            try {
                String body = new String(
                        exchange.getRequestBody().readAllBytes(),
                        StandardCharsets.UTF_8
                );

                Map<String, String> params = new HashMap<>();

                for (String pair : body.split("&")) {
                    String[] parts = pair.split("=", 2);

                    if (parts.length == 2) {
                        params.put(
                                URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                                URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                        );
                    }
                }

                String type = params.get("type");
                long accountId = Long.parseLong(params.get("accountId"));
                BigDecimal amount = new BigDecimal(params.get("amount"));

                String transactionId = UUID.randomUUID().toString();

                TransactionService service = new TransactionService();

                switch (type) {
                    case "DEPOSIT" ->
                            service.depositWithTracking(
                                    transactionId, accountId, amount
                            );

                    case "WITHDRAWAL" ->
                            service.withdrawWithTracking(
                                    transactionId, accountId, amount
                            );

                    case "TRANSFER" -> {
                        long destinationId = Long.parseLong(
                                params.get("destinationAccountId")
                        );

                        service.transferWithTracking(
                                transactionId, accountId, destinationId, amount
                        );
                    }

                    default -> throw new IllegalArgumentException(
                            "Invalid transaction type"
                    );
                }

                sendResponse(exchange, 200,
                        "{\"message\":\"Transaction successful\","
                                + "\"transactionId\":\"" + transactionId + "\"}");

            } catch (Exception e) {
                String error = e.getMessage() == null
                        ? "Transaction failed"
                        : e.getMessage();

                sendResponse(exchange, 400,
                        "{\"error\":\"" + escape(error) + "\"}");
            }
        });


        server.createContext("/", exchange -> {
            String response = "Banking API is running!";
            sendResponse(exchange, 200, response);
        });

        server.start();

        System.out.println(
                "Banking API running at http://localhost:8080"
        );
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin", "*"
        );
        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods", "GET, POST, OPTIONS"
        );
        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers", "Content-Type"
        );
    }

    private static void sendResponse(
            HttpExchange exchange, int status, String response
    ) throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private static String escape(String value) {
        return value == null ? "" :
                value.replace("\\", "\\\\")
                        .replace("\"", "\\\"");
    }
}
