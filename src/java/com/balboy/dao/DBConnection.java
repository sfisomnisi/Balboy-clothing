package com.balboy.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    // This checks if you are on Render (using Env Vars). If not, it uses local Derby.
    private static final String URL = System.getenv("DB_URL") != null 
            ? System.getenv("DB_URL") 
            : "jdbc:derby://localhost:1527/Balboy_DB";
            
    private static final String USER = System.getenv("DB_USER") != null 
            ? System.getenv("DB_USER") 
            : "balboy";
            
    private static final String PASS = System.getenv("DB_PASS") != null 
            ? System.getenv("DB_PASS") 
            : "123";

    public static Connection getConnection() throws SQLException {
        try {
            if (URL.contains("postgresql") || URL.contains("postgres")) {
                Class.forName("org.postgresql.Driver");
            } else if (URL.contains("jdbc:derby://")) {
                Class.forName("org.apache.derby.jdbc.ClientDriver");
            } else if (URL.contains("jdbc:derby:")) {
                Class.forName("org.apache.derby.jdbc.EmbeddedDriver");
            }
        } catch (ClassNotFoundException e) { 
            throw new SQLException("Database driver missing", e); 
        }
        return DriverManager.getConnection(URL, USER, PASS);
    }
}