package com.balboy.servlet;

import com.balboy.dao.*;
import com.balboy.model.Product;
import com.balboy.model.User;
import com.balboy.util.Mailer;
import com.balboy.util.Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/** All admin actions: POST /admin/do/<action>. Protected by AdminFilter (/admin/*). */
public class AdminServlet extends HttpServlet {

    private static String who(HttpServletRequest r) {
        HttpSession se = r.getSession(false);
        User u = se == null ? null : (User) se.getAttribute("loggedUser");
        return u == null ? "admin" : u.getEmail();
    }

    private static String p(HttpServletRequest r, String k) { String v = r.getParameter(k); return v == null ? "" : v.trim(); }

    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String a = req.getPathInfo() == null ? "" : req.getPathInfo();
        try {
            switch (a) {
                case "/product-save": productSave(req, res); break;
                case "/product-delete": productDelete(req, res); break;
                case "/order-status": orderStatus(req, res); break;
                case "/message-reply": messageReply(req, res); break;
                case "/notif-readall": new NotifyDAO().markAllRead(); res.sendRedirect(req.getContextPath() + "/admin/notifications.jsp"); break;
                case "/employee-add": employeeAdd(req, res); break;
                case "/employee-remove": employeeRemove(req, res); break;
                case "/footer-save": footerSave(req, res); break;
                case "/footer-delete": footerDelete(req, res); break;
                default: res.sendError(404);
            }
        } catch (IllegalStateException e) {   // upload larger than the limit in web.xml
            res.sendRedirect(req.getContextPath() + "/error.jsp?code=upload");
        } catch (IOException | ServletException e) { throw e; }
        catch (Exception e) { throw new ServletException(e); }
    }

    private void productSave(HttpServletRequest req, HttpServletResponse res) throws Exception {
        String ctx = req.getContextPath();
        int id = 0;
        try { id = Integer.parseInt(p(req, "id")); } catch (Exception ignore) { }
        String back = ctx + "/admin/product_form.jsp" + (id > 0 ? "?id=" + id + "&" : "?");

        Product pr = new Product();
        pr.id = id;
        pr.name = p(req, "name");
        pr.sku = p(req, "sku");
        pr.description = p(req, "description");
        pr.material = p(req, "material");
        pr.department = Util.has(Util.DEPARTMENTS, p(req, "department")) ? p(req, "department") : "Mens";
        pr.category = Util.has(Util.CATEGORIES, p(req, "category")) ? p(req, "category") : "Other";
        try { pr.price = Double.parseDouble(p(req, "price")); } catch (Exception e) { res.sendRedirect(back + "error=" + Util.enc("Enter a valid price.")); return; }
        if (pr.name.isEmpty() || pr.price < 0) { res.sendRedirect(back + "error=" + Util.enc("Name and price are required.")); return; }
        if (pr.description.length() > 2000) pr.description = pr.description.substring(0, 2000);

        if (!"NEW".equals(p(req, "listing")) && !"GENERAL".equals(p(req, "listing"))) {
            res.sendRedirect(back + "error=" + Util.enc("Please choose: is this a NEW arrival or a GENERAL product?")); return;
        }
        pr.isNew = "NEW".equals(p(req, "listing"));
        pr.audience = "BOTTOM".equals(Util.scheme(pr.category)) ? ("CHILD".equals(p(req, "audience")) ? "CHILD" : "ADULT") : null;
        String[] sz = req.getParameterValues("sizes");
        List<String> chosen = new ArrayList<>();
        for (String s : Util.sizeOptions(pr.category, pr.audience)) if (Util.has(sz, s)) chosen.add(s);   // only ticked sizes of this category are stored
        pr.sizes = String.join(",", chosen);
        pr.colors = Util.normalizeColors(p(req, "colors"));

        Map<Integer, ProductDAO.Img> imgs = new HashMap<>();
        Set<Integer> remove = new HashSet<>();
        for (int slot = 0; slot <= 3; slot++) {
            Part part = req.getPart("image" + slot);
            if (part != null && part.getSize() > 0) {
                String type = part.getContentType();
                if (type == null || !type.startsWith("image/")) { res.sendRedirect(back + "error=" + Util.enc("Only image files can be uploaded.")); return; }
                ProductDAO.Img img = new ProductDAO.Img();
                img.type = type;
                try (InputStream in = part.getInputStream()) { img.data = in.readAllBytes(); }
                imgs.put(slot, img);
            } else if (slot > 0 && "1".equals(p(req, "remove" + slot))) {
                remove.add(slot);
            }
        }
        if (id == 0 && !imgs.containsKey(0)) { res.sendRedirect(back + "error=" + Util.enc("Please upload a main image.")); return; }

        new ProductDAO().save(pr, imgs, remove);
        NotifyDAO.add("PRODUCT", (id == 0 ? "New product added: " : "Product updated: ") + pr.name, "By " + who(req), "products.jsp");
        res.sendRedirect(ctx + "/admin/products.jsp?msg=Saved");
    }

    private void productDelete(HttpServletRequest req, HttpServletResponse res) throws Exception {
        int pid = Integer.parseInt(p(req, "id"));
        Product gone = new ProductDAO().get(pid);
        new ProductDAO().delete(pid);
        NotifyDAO.add("PRODUCT", "Product deleted: " + (gone == null ? "#" + pid : gone.name), "By " + who(req), "products.jsp");
        res.sendRedirect(req.getContextPath() + "/admin/products.jsp?msg=Deleted");
    }

    private void orderStatus(HttpServletRequest req, HttpServletResponse res) throws Exception {
        String st = p(req, "status"), note = p(req, "note");
        int id = Integer.parseInt(p(req, "orderId"));
        User me = (User) req.getSession().getAttribute("loggedUser");
        if (Util.has(OrderDAO.STATUSES, st)) {
            st = st.toUpperCase();
            OrderDAO dao = new OrderDAO();
            dao.setStatus(id, st, Util.isEmpty(note) ? OrderDAO.label(st) : note, me.getEmail());
            NotifyDAO.add("UPDATE", "Order #" + id + " is now: " + OrderDAO.label(st), "Updated by " + me.getEmail() + (Util.isEmpty(note) ? "" : " - " + note), "orders.jsp?q=" + id);
            OrderDAO.Order o = dao.get(id);
            String base = CheckoutServlet.baseUrl(req);
            String msg = null, subj = null;
            switch (st) {
                case "APPROVED": subj = "approved"; msg = "Good news! Your order has been approved by our support team and we are getting it ready."; break;
                case "PACKED": subj = "packed"; msg = "Your order has been packed and is ready to leave our warehouse."; break;
                case "ON_THE_WAY": subj = "is on the way"; msg = "Your order is on the way to you!"; break;
                case "DELIVERED": subj = "delivered"; msg = "Your order was delivered. We hope you love it!"; break;
                case "CANCELLED": subj = "cancelled"; msg = "Your order was cancelled. Please contact us if you have any questions."; break;
                default: break;
            }
            if (o != null && msg != null) {
                Mailer.send(o.email, "Balboy order #" + id + " " + subj,
                    "Hi " + o.fullName + ",\n\n" + msg + (Util.isEmpty(note) ? "" : "\n\nNote from our team: " + note)
                    + "\n\nOrder number: #" + id + "\nStatus: " + OrderDAO.label(st) + "\nTrack your order: " + base + "/my_orders.jsp\n\nSmart. African. Ambitious.\nBalboy");
            }
        }
        res.sendRedirect(req.getContextPath() + "/admin/orders.jsp?msg=Updated&q=" + id);
    }

    private void messageReply(HttpServletRequest req, HttpServletResponse res) throws Exception {
        int id = Integer.parseInt(p(req, "id"));
        String text = p(req, "reply");
        User me = (User) req.getSession().getAttribute("loggedUser");
        MessageDAO dao = new MessageDAO();
        MessageDAO.Msg m = dao.get(id);
        if (m == null || text.isEmpty()) { res.sendRedirect(req.getContextPath() + "/admin/messages.jsp?error=" + Util.enc("Write a reply first.")); return; }
        if (text.length() > 2000) text = text.substring(0, 2000);
        dao.reply(id, text, me.getEmail());
        NotifyDAO.add("MESSAGE", "Reply sent to " + m.name, m.email + " - answered by " + me.getEmail(), "messages.jsp?id=" + id);
        Mailer.send(m.email, "Re: your message to Balboy", "Hi " + m.name + ",\n\n" + text + "\n\n-- \nBalboy Support\nsupport@balboy.co.za\n\nYour message:\n" + m.body);
        res.sendRedirect(req.getContextPath() + "/admin/messages.jsp?id=" + id + "&msg=Reply+sent");
    }

    private void employeeAdd(HttpServletRequest req, HttpServletResponse res) throws Exception {
        String ctx = req.getContextPath();
        String email = p(req, "email"), pass = p(req, "password");
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || pass.length() < 6 || p(req, "firstName").isEmpty()) {
            res.sendRedirect(ctx + "/admin/employees.jsp?error=" + Util.enc("Enter a name, valid e-mail and a password of 6+ characters.")); return;
        }
        User u = new User();
        u.setEmail(email); u.setPassword(pass); u.setFirstName(p(req, "firstName")); u.setSurname(p(req, "surname")); u.setMobile(p(req, "mobile"));
        boolean ok = new UserDAO().addAdmin(u);
        if (ok) NotifyDAO.add("STAFF", "Employee added: " + email.toLowerCase(), "By " + who(req), "employees.jsp");
        res.sendRedirect(ctx + "/admin/employees.jsp?" + (ok ? "msg=Added" : "error=" + Util.enc("Could not add employee.")));
    }

    private void employeeRemove(HttpServletRequest req, HttpServletResponse res) throws Exception {
        User me = (User) req.getSession().getAttribute("loggedUser");
        int id = Integer.parseInt(p(req, "userId"));
        if (id != me.getUserId()) {
            new UserDAO().setRole(id, "CUSTOMER");   // you cannot remove yourself
            NotifyDAO.add("STAFF", "Employee access removed (user #" + id + ")", "By " + me.getEmail(), "employees.jsp");
        }
        res.sendRedirect(req.getContextPath() + "/admin/employees.jsp?msg=Removed");
    }

    private void footerSave(HttpServletRequest req, HttpServletResponse res) throws Exception {
        String title = p(req, "title"), content = req.getParameter("content") == null ? "" : req.getParameter("content");
        String group = Util.has(Util.GROUPS, p(req, "group")) ? p(req, "group") : "Company";
        int sort = 0;
        try { sort = Integer.parseInt(p(req, "sort")); } catch (Exception ignore) { }
        if (title.isEmpty()) { res.sendRedirect(req.getContextPath() + "/admin/footer_pages.jsp?error=" + Util.enc("Title is required.")); return; }
        if (content.length() > 32000) content = content.substring(0, 32000);
        String slug = new SiteDAO().savePage(p(req, "oldSlug"), title, group, sort, content);
        NotifyDAO.add("PAGE", "Footer page saved: " + title, "By " + who(req), "footer_pages.jsp?slug=" + Util.enc(slug));
        res.sendRedirect(req.getContextPath() + "/admin/footer_pages.jsp?msg=Saved&slug=" + Util.enc(slug));
    }

    private void footerDelete(HttpServletRequest req, HttpServletResponse res) throws Exception {
        new SiteDAO().deletePage(p(req, "slug"));
        NotifyDAO.add("PAGE", "Footer page deleted: " + p(req, "slug"), "By " + who(req), "footer_pages.jsp");
        res.sendRedirect(req.getContextPath() + "/admin/footer_pages.jsp?msg=Deleted");
    }
}
