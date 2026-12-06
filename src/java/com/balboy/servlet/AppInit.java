package com.balboy.servlet;

import com.balboy.dao.DBConnection;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

// No @WebListener annotation: it is registered in web.xml
public class AppInit implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println("[Balboy] AppInit started. Checking database...");
        try (java.sql.Connection c = DBConnection.getConnection();
             java.sql.Statement st = c.createStatement()) {
            System.out.println("[Balboy] Database connected successfully.");
            // sessions that were open when the server stopped can never log out
            int n = st.executeUpdate("UPDATE BALBOY.LOGIN_LOG SET LOGOUT_AT=CURRENT_TIMESTAMP, END_REASON='SERVER_RESTART' "
                  + "WHERE LOGOUT_AT IS NULL AND COALESCE(RESULT,'SUCCESS')='SUCCESS'");
            if (n > 0) System.out.println("[Balboy] Closed " + n + " old session(s).");
        } catch (Exception e) {
            System.err.println("[Balboy] WARNING: database not ready on startup: " + e.getMessage());   // never crash Tomcat
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) { }
}