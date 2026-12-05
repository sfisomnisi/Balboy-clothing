package com.balboy.servlet;

import com.balboy.dao.LoginLogDAO;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

/** Records the logout time when a session ends (logout button = LOGOUT, expired session = TIMEOUT). */
public class SessionTracker implements HttpSessionListener {
    @Override
    public void sessionDestroyed(HttpSessionEvent e) {
        new LoginLogDAO().logout(e.getSession().getId(), "TIMEOUT");
    }
}
