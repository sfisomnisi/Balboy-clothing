package com.balboy.filter;

import com.balboy.model.User;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;

/** Everything under /admin/ is for ADMIN users only (pages and actions). */
public class AdminFilter implements Filter {
    @Override
    public void doFilter(ServletRequest rq, ServletResponse rs, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) rq;
        HttpServletResponse res = (HttpServletResponse) rs;
        HttpSession s = req.getSession(false);
        User u = s == null ? null : (User) s.getAttribute("loggedUser");
        if (u == null || !"ADMIN".equals(u.getRole())) {
            res.sendRedirect(req.getContextPath() + "/login.jsp?error=AdminOnly");
            return;
        }
        res.setHeader("Cache-Control", "no-store");
        chain.doFilter(rq, rs);
    }
}
