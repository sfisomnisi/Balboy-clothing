package com.balboy.servlet;

import com.balboy.dao.NotifyDAO;
import com.balboy.dao.UserDAO;
import com.balboy.model.User;
import com.balboy.util.Mailer;
import com.balboy.util.Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;

public class RegisterServlet extends HttpServlet {
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String ctx = req.getContextPath();
        String next = LoginServlet.safeNext(req.getParameter("next"));
        String n = next == null ? "" : "&next=" + Util.enc(next);
        String pass = req.getParameter("password"), confirm = req.getParameter("confirmPassword");
        if (pass == null || !pass.equals(confirm)) { res.sendRedirect(ctx + "/register.jsp?error=PasswordsDoNotMatch" + n); return; }
        if (pass.length() < 6) { res.sendRedirect(ctx + "/register.jsp?error=TooShort" + n); return; }
        User u = new User();
        u.setEmail(req.getParameter("email"));
        u.setPassword(pass);
        u.setFirstName(req.getParameter("firstName"));
        u.setSurname(req.getParameter("surname"));
        u.setMobile(req.getParameter("mobile"));
        if (new UserDAO().register(u)) {
            NotifyDAO.add("USER", "New customer registered", u.getFullName() + " (" + u.getEmail().toLowerCase() + ")", "customers.jsp");
            Mailer.send(u.getEmail().trim().toLowerCase(), "Welcome to Balboy", "Hi " + u.getFirstName() + ",\n\nYour Balboy account is ready. Sign in any time to shop and track your orders.\n\nSmart. African. Ambitious.\nBalboy");
            res.sendRedirect(ctx + "/login.jsp?msg=Registered" + n);
        } else res.sendRedirect(ctx + "/register.jsp?error=Failed" + n);
    }
}
