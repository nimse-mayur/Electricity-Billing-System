package com.ebs;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class database implements AutoCloseable {
    public final Connection c;
    public final Statement s;

    public database() throws SQLException {
        String databaseUser = AppConfig.get("EBS_DB_USER", null);
        String databasePassword = AppConfig.get("EBS_DB_PASSWORD", null);
        if (databaseUser == null || databaseUser.trim().isEmpty() || databasePassword == null) {
            throw new SQLException("Set EBS_DB_USER and EBS_DB_PASSWORD before connecting to the database.");
        }
        String databaseUrl = AppConfig.get(
                "EBS_DB_URL",
                "jdbc:mysql://localhost:3306/bill_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
        );
        c = DriverManager.getConnection(
                databaseUrl,
                databaseUser.trim(),
                databasePassword
        );
        s = c.createStatement();
    }

    @Override
    public void close() throws SQLException {
        c.close();
    }
}
