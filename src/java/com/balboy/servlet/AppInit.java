package com.balboy.servlet;

import com.balboy.dao.DBConnection;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

// No @WebListener annotation so Tomcat ignores it
public class AppInit implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println("[Balboy] AppInit started. Checking database...");
        try (java.sql.Connection c = DBConnection.getConnection()) {
            // We do nothing here because you already created the tables in DBeaver!
            // Doing nothing prevents the server from crashing on startup.
            System.out.println("[Balboy] Database connected successfully.");
        } catch (Exception e) {
            System.err.println("[Balboy] WARNING: Could not connect to database on startup: " + e.getMessage());
            // We catch the error so Tomcat does NOT crash
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // Empty
    }
}