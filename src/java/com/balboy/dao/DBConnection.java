package com.balboy.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Settings can be overridden with environment variables (useful on Render):
 *   DB_URL  default jdbc:derby://localhost:1527/Balboy_DB
 *   DB_USER default balboy      DB_PASS default 123
 * Embedded Derby example: DB_URL=jdbc:derby:/var/data/balboydb;create=true
 */
public class DBConnection {
    private static String env(String k, String d) {
        String v = System.getenv(k);
        return (v == null || v.isEmpty()) ? d : v;
    }
    private static final String URL = env("DB_URL", "jdbc:derby://localhost:1527/Balboy_DB");
    private static final String USER = env("DB_USER", "balboy");
    private static final String PASS = env("DB_PASS", "123");

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName(URL.startsWith("jdbc:derby://")
                ? "org.apache.derby.jdbc.ClientDriver" : "org.apache.derby.jdbc.EmbeddedDriver");
        } catch (ClassNotFoundException e) { throw new SQLException("Derby driver missing", e); }
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
