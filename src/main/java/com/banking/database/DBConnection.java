
package com.banking.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    private static final HikariDataSource dataSource;

    static {
        try {
            Properties properties = new Properties();

            properties.load(
                    new FileInputStream("db.properties")
            );

            HikariConfig config = new HikariConfig();

            config.setJdbcUrl(
                    "jdbc:postgresql://localhost:5432/banking_system"
            );

            config.setUsername(properties.getProperty("db.user"));
            config.setPassword(properties.getProperty("db.password"));

            config.setMaximumPoolSize(20);
            config.setMinimumIdle(5);
            config.setConnectionTimeout(30000);

            dataSource = new HikariDataSource(config);

        } catch (IOException e) {
            throw new RuntimeException(
                    "Could not load db.properties", e
            );
        }
    }

    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public static void closePool() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
