package com.balboy.servlet;

import com.balboy.dao.MessageDAO;
import com.balboy.dao.NotifyDAO;
import com.balboy.util.Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;

/** Admin pop-up notifications: GET /admin/notify?after=LAST_ID -> JSON. Protected by AdminFilter. */
public class NotifyServlet extends HttpServlet {
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        long after = 0;
        try { after = Long.parseLong(req.getParameter("after")); } catch (Exception ignore) { }
        NotifyDAO dao = new NotifyDAO();
        List<NotifyDAO.N> items = dao.after(after);
        if ("1".equals(req.getParameter("open"))) dao.markAllRead();   // the Notifications page is open: nothing stays "unread"
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        StringBuilder b = new StringBuilder("{\"unread\":").append(dao.unread()).append(",\"messages\":").append(new MessageDAO().unread()).append(",\"items\":[");
        for (int i = 0; i < items.size(); i++) {
            NotifyDAO.N n = items.get(i);
            if (i > 0) b.append(',');
            b.append("{\"id\":").append(n.id).append(",\"kind\":\"").append(Util.json(n.kind)).append("\",\"title\":\"").append(Util.json(n.title))
             .append("\",\"body\":\"").append(Util.json(n.body)).append("\",\"link\":\"").append(Util.json(n.link)).append("\",\"time\":\"").append(Util.json(Util.date(n.at))).append("\"}");
        }
        res.getWriter().write(b.append("]}").toString());
    }
}
