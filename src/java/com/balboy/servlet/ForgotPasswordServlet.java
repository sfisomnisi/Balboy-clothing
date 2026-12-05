package com.balboy.servlet;

import com.balboy.dao.UserDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;

public class ForgotPasswordServlet extends HttpServlet {
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String ctx = req.getContextPath();
        String email = req.getParameter("email"), np = req.getParameter("newPassword"), cp = req.getParameter("confirmPassword");
        if (np == null || !np.equals(cp)) { res.sendRedirect(ctx + "/forgot_password.jsp?error=Mismatch"); return; }
        if (np.length() < 6) { res.sendRedirect(ctx + "/forgot_password.jsp?error=TooShort"); return; }
        if (new UserDAO().updatePassword(email, np)) res.sendRedirect(ctx + "/login.jsp?msg=PasswordResetSuccess");
        else res.sendRedirect(ctx + "/forgot_password.jsp?error=EmailNotFound");
    }
}
