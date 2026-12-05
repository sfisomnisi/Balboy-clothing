package com.balboy.servlet;

import com.balboy.dao.CartDAO;
import com.balboy.dao.CartService;
import com.balboy.dao.LoginLogDAO;
import com.balboy.dao.NotifyDAO;
import com.balboy.dao.UserDAO;
import com.balboy.model.User;
import com.balboy.util.Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class LoginServlet extends HttpServlet {
    /** Only allow simple relative targets like "cart.jsp" or "product.jsp?id=3". */
    public static String safeNext(String n) {
        if (n == null || n.isEmpty() || !n.matches("[A-Za-z0-9_\\-./?=&%]+") || n.startsWith("/") || n.contains("//") || n.contains("..")) return null;
        return n;
    }

    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String ctx = req.getContextPath();
        String next = safeNext(req.getParameter("next"));
        User user = new UserDAO().login(req.getParameter("email"), req.getParameter("password"));
        if (user == null) {
            new LoginLogDAO().failed(req.getParameter("email"), LoginLogDAO.ip(req));   // security: wrong e-mail / password
            res.sendRedirect(ctx + "/login.jsp?error=InvalidCredentials" + (next == null ? "" : "&next=" + Util.enc(next)));
            return;
        }
        HttpSession old = req.getSession(false);
        List<CartDAO.Line> guestCart = new ArrayList<>(CartService.guestLines(old)); // keep what they added before signing in
        if (old != null) old.invalidate();           // new session id after login
        HttpSession session = req.getSession(true);
        session.setAttribute("loggedUser", user);
        session.setAttribute("role", user.getRole());
        CartService.mergeIntoUser(guestCart, user.getUserId());
        new LoginLogDAO().login(user, session.getId(), LoginLogDAO.ip(req));
        if ("ADMIN".equals(user.getRole())) NotifyDAO.add("SECURITY", "Staff sign-in: " + user.getFullName(), user.getEmail() + " from " + LoginLogDAO.ip(req), "activity.jsp");
        if (next != null) res.sendRedirect(ctx + "/" + next);
        else if ("ADMIN".equals(user.getRole())) res.sendRedirect(ctx + "/admin/dashboard.jsp");
        else res.sendRedirect(ctx + "/index.jsp");
    }
}
