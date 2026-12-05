package com.balboy.servlet;

import com.balboy.dao.NotifyDAO;
import com.balboy.dao.SiteDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;

public class SubscribeServlet extends HttpServlet {
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String email = req.getParameter("email") == null ? "" : req.getParameter("email").trim().toLowerCase();
        boolean ok = email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") && email.length() <= 100 && new SiteDAO().subscribe(email);
        if (ok) NotifyDAO.add("SUBSCRIBER", "New newsletter subscriber", email, "subscribers.jsp");
        res.sendRedirect(req.getContextPath() + "/index.jsp?sub=" + (ok ? "ok" : "fail") + "#newsletter");
    }
}
