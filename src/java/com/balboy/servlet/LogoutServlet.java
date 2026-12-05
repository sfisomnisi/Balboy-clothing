package com.balboy.servlet;

import com.balboy.dao.LoginLogDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;

public class LogoutServlet extends HttpServlet {
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            new LoginLogDAO().logout(session.getId(), "LOGOUT");   // record the sign-out time before the session is destroyed
            session.invalidate();
        }
        res.sendRedirect(req.getContextPath() + "/index.jsp");
    }
}
