package com.balboy.servlet;

import com.balboy.dao.MessageDAO;
import com.balboy.dao.NotifyDAO;
import com.balboy.util.Mailer;
import com.balboy.util.Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;

/** "Contact us" form. The same logic is used by this servlet and directly by page.jsp (so it works with any web.xml mapping). */
public class ContactServlet extends HttpServlet {

    /** Saves the message for the admin (Messages page), raises a notification and confirms by e-mail. true = saved. */
    public static boolean submit(HttpServletRequest req) throws IOException {
        req.setCharacterEncoding("UTF-8");
        if (!Util.isEmpty(req.getParameter("website"))) return true;   // hidden trap field: only robots fill it in
        String name = Util.isEmpty(req.getParameter("name")) ? "" : req.getParameter("name").trim();
        String email = Util.isEmpty(req.getParameter("email")) ? "" : req.getParameter("email").trim().toLowerCase();
        String msg = Util.isEmpty(req.getParameter("message")) ? "" : req.getParameter("message").trim();
        String topic = Util.isEmpty(req.getParameter("topic")) ? "General enquiry" : req.getParameter("topic").trim();
        if (!("Order support".equals(topic) || "Deliveries & tracking".equals(topic) || "General enquiry".equals(topic))) topic = "General enquiry";
        if (name.isEmpty() || msg.isEmpty() || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) return false;
        if (name.length() > 100) name = name.substring(0, 100);
        if (msg.length() > 1900) msg = msg.substring(0, 1900);
        int id = new MessageDAO().add(name, email, "[" + topic + "]\n" + msg);
        if (id == 0) return false;
        NotifyDAO.add("MESSAGE", "New message from " + name + " (" + topic + ")", msg.length() > 120 ? msg.substring(0, 120) + "..." : msg, "messages.jsp?id=" + id);
        Mailer.send(email, "We received your message - Balboy",
            "Hi " + name + ",\n\nThank you for contacting Balboy. We received your message and our team will reply to this e-mail address soon.\n\n"
            + "Topic: " + topic + "\nYour message:\n" + msg + "\n\nSmart. African. Ambitious.\nBalboy");
        return true;
    }

    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        boolean ok = submit(req);
        res.sendRedirect(req.getContextPath() + "/page.jsp?slug=contact-us&sent=" + (ok ? "1" : "0"));
    }
}
