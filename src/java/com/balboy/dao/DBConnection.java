package com.balboy.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    // Fetch variables from Render
    private static final String URL = System.getenv("DB_URL");
    private static final String USER = System.getenv("DB_USER");
    private static final String PASS = System.getenv("DB_PASS");

    public static Connection getConnection() throws SQLException {
        try {
            // Force Tomcat to load the PostgreSQL driver
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) { 
            throw new SQLException("PostgreSQL Driver missing in Tomcat lib folder", e); 
        }
        return DriverManager.getConnection(URL, USER, PASS);
    }
}