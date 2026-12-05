package com.balboy.servlet;

import com.balboy.dao.NotifyDAO;
import com.balboy.dao.OrderDAO;
import com.balboy.dao.UserDAO;
import com.balboy.model.User;
import com.balboy.util.Mailer;
import com.balboy.util.Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.YearMonth;

/**
 * Checkout (Visa, Apple Pay, Google Pay). Customers must be signed in to pay.
 * NOTE: payment is SIMULATED - card details are validated and the order is recorded as paid, but no bank is charged.
 * Only the last 4 card digits are stored. Connect a gateway (PayFast / Stripe / Peach Payments) at the marked spot.
 */
public class CheckoutServlet extends HttpServlet {
    static boolean luhn(String n) {
        int sum = 0; boolean alt = false;
        for (int i = n.length() - 1; i >= 0; i--) {
            int d = n.charAt(i) - '0';
            if (alt) { d *= 2; if (d > 9) d -= 9; }
            sum += d; alt = !alt;
        }
        return sum % 10 == 0;
    }

    private void fail(HttpServletRequest req, HttpServletResponse res, String msg) throws IOException {
        res.sendRedirect(req.getContextPath() + "/checkout.jsp?error=" + Util.enc(msg));
    }

    static String baseUrl(HttpServletRequest req) {
        int port = req.getServerPort();
        boolean std = (port == 80 && "http".equals(req.getScheme())) || (port == 443 && "https".equals(req.getScheme()));
        return req.getScheme() + "://" + req.getServerName() + (std ? "" : ":" + port) + req.getContextPath();
    }

    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        User u = s == null ? null : (User) s.getAttribute("loggedUser");
        if (u == null) { res.sendRedirect(req.getContextPath() + "/login.jsp?msg=SignInToPay&next=checkout.jsp"); return; }

        String name = req.getParameter("fullName"), mobile = req.getParameter("mobile"), address = req.getParameter("address"),
               city = req.getParameter("city"), postal = req.getParameter("postal");
        if (Util.isEmpty(name) || Util.isEmpty(mobile) || Util.isEmpty(address) || Util.isEmpty(city) || Util.isEmpty(postal)) {
            fail(req, res, "Please fill in all delivery details."); return;
        }
        String m = req.getParameter("method") == null ? "VISA" : req.getParameter("method");
        String method, last4 = null;
        switch (m) {
            case "APPLE": method = "APPLE PAY"; break;
            case "GOOGLE": method = "GOOGLE PAY"; break;
            default:
                method = "VISA";
                String card = req.getParameter("cardNumber") == null ? "" : req.getParameter("cardNumber").replaceAll("[\\s-]", "");
                if (!card.matches("\\d{13,19}") || !card.startsWith("4") || !luhn(card)) { fail(req, res, "Please enter a valid Visa card number."); return; }
                if (Util.isEmpty(req.getParameter("cardName"))) { fail(req, res, "Please enter the name on the card."); return; }
                String cvv = req.getParameter("cvv") == null ? "" : req.getParameter("cvv").trim();
                if (!cvv.matches("\\d{3}")) { fail(req, res, "CVV must be 3 digits."); return; }
                String exp = req.getParameter("expiry") == null ? "" : req.getParameter("expiry").trim();
                try {
                    String[] e = exp.split("/");
                    YearMonth ym = YearMonth.of(2000 + Integer.parseInt(e[1].trim()), Integer.parseInt(e[0].trim()));
                    if (ym.isBefore(YearMonth.now())) { fail(req, res, "That card has expired."); return; }
                } catch (Exception ex) { fail(req, res, "Expiry must look like MM/YY."); return; }
                last4 = card.substring(card.length() - 4);
        }

        // >>> Payment gateway hook: charge the card / wallet here (PayFast / Stripe / Peach) before creating the order. <<<

        int orderId;
        try {
            orderId = new OrderDAO().createFromCart(u.getUserId(), name.trim(), mobile.trim(), address.trim(),
                    city.trim(), postal.trim(), method, last4);
        } catch (Exception e) {
            // The database transaction was rolled back: no order, no invoice, the cart is kept.
            System.err.println("[Checkout] TRANSACTION ABORTED for " + u.getEmail() + ": " + e);
            for (Throwable t = e; t != null; t = t.getCause())
                if (t instanceof java.sql.SQLException)
                    for (java.sql.SQLException n = ((java.sql.SQLException) t).getNextException(); n != null; n = n.getNextException())
                        System.err.println("[Checkout]   reason: " + n);
            e.printStackTrace();
            NotifyDAO.add("PAYMENT", "Payment transaction aborted", u.getEmail() + " - no order was created, the cart was kept", "orders.jsp");
            res.sendRedirect(req.getContextPath() + "/error.jsp?code=txn");
            return;
        }
        if (orderId == 0) { res.sendRedirect(req.getContextPath() + "/cart.jsp"); return; }

        // From here the order is saved and paid. Whatever goes wrong below, the customer must still reach the receipt.
        try {
            if (req.getParameter("saveDetails") != null) new UserDAO().saveDetails(u.getUserId(), mobile.trim(), address.trim(), city.trim(), postal.trim());
            OrderDAO.Order o = new OrderDAO().get(orderId);
            String money = o == null ? "" : Util.money(o.total);
            NotifyDAO.add("ORDER", "New order #" + orderId + " - waiting for approval", name.trim() + " - " + money, "orders.jsp?q=" + orderId);
            NotifyDAO.add("PAYMENT", "Payment received for order #" + orderId, money + " paid via " + method, "orders.jsp?q=" + orderId);
            if (o != null) {
                StringBuilder lines = new StringBuilder();
                for (OrderDAO.Item it : o.items) {
                    lines.append(" - ").append(it.qty).append(" x ").append(it.name);
                    if (!Util.isEmpty(it.size) || !Util.isEmpty(it.color))
                        lines.append(" (").append(Util.isEmpty(it.size) ? "" : "size " + Util.sizeLabel(it.size)).append(!Util.isEmpty(it.size) && !Util.isEmpty(it.color) ? ", " : "")
                             .append(Util.isEmpty(it.color) ? "" : Util.title(it.color)).append(")");
                    lines.append("  ").append(Util.money(it.price * it.qty)).append("\n");
                }
                String base = baseUrl(req);
                Mailer.send(u.getEmail(), "Balboy order #" + orderId + " received - waiting for approval",
                    "Hi " + u.getFirstName() + ",\n\nThank you for your order! We received your payment of " + money + " (" + method + ").\n\n"
                    + "Order number: #" + orderId + "\nTax invoice: " + o.invoiceNo + "\n\nYour items:\n" + lines
                    + "\nSubtotal (excl. VAT): " + Util.money(o.subtotalExVat()) + "\nVAT (15%): " + Util.money(o.vat()) + "\nTotal paid: " + money + "\n\n"
                    + "Your order is now waiting for approval by our support team. We will e-mail you again when it is approved and when it is on its way.\n\n"
                    + "Track your order and download your receipt: " + base + "/my_orders.jsp\n\nSmart. African. Ambitious.\nBalboy");
            }
        } catch (Exception e) {
            System.err.println("[Checkout] order #" + orderId + " saved, but notification/e-mail failed: " + e);
            e.printStackTrace();
        }
        res.sendRedirect(req.getContextPath() + "/receipt.jsp?id=" + orderId + "&new=1");
    }
}
