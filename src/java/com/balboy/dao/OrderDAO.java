package com.balboy.dao;

import com.balboy.dao.CartDAO.Line;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrderDAO {
    public static class Item { public String name, size, color; public int qty, productId, imageId; public double price; }
    public static class Event { public String status, note, by; public Timestamp at; }
    public static class Order {
        public int id, userId;
        public Timestamp date;
        public double total;
        public String status, payment, last4, fullName, mobile, address, city, postal, email, invoiceNo;
        public List<Item> items = new ArrayList<>();
        public List<Event> events = new ArrayList<>();
        /** SA VAT (15%) contained in the VAT-inclusive total. */
        public double vat() { return Math.round(total * 15.0 / 115.0 * 100.0) / 100.0; }
        public double subtotalExVat() { return Math.round((total - vat()) * 100.0) / 100.0; }
    }

    public static final String[] STATUSES = {"PENDING_APPROVAL", "APPROVED", "PACKED", "ON_THE_WAY", "DELIVERED", "CANCELLED"};

    public static String label(String s) {
        if (s == null) return "";
        switch (s) {
            case "PENDING_APPROVAL": return "Waiting for approval";
            case "APPROVED": return "Approved";
            case "PACKED": return "Packed";
            case "ON_THE_WAY": return "On the way";
            case "DELIVERED": return "Delivered";
            case "CANCELLED": return "Cancelled";
            case "PAID": return "Paid";
            default: return s;
        }
    }

    private static void event(Connection c, int orderId, String status, String note, String by) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO BALBOY.ORDER_EVENTS (ORDER_ID,STATUS,NOTE,BY_WHO) VALUES (?,?,?,?)")) {
            ps.setInt(1, orderId); ps.setString(2, status); ps.setString(3, note); ps.setString(4, by);
            ps.executeUpdate();
        }
    }

    /**
     * Turns the user's cart into an order, records the payment, the tax invoice and the first tracking events
     * (one transaction). Returns the order id, or 0 if the cart is empty.
     */
    public int createFromCart(int userId, String name, String mobile, String address, String city, String postal,
                              String method, String last4) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                List<Line> lines = new CartDAO().items(c, userId);
                if (lines.isEmpty()) { c.rollback(); return 0; }
                double total = 0;
                for (Line l : lines) total += l.total();
                int orderId;
                try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO BALBOY.ORDERS (USER_ID,TOTAL_AMOUNT,STATUS,PAYMENT_METHOD,CARD_LAST4,FULL_NAME,MOBILE,ADDRESS,CITY,POSTAL_CODE) VALUES (?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, userId); ps.setDouble(2, total); ps.setString(3, "PENDING_APPROVAL"); ps.setString(4, method);
                    ps.setString(5, last4); ps.setString(6, name); ps.setString(7, mobile);
                    ps.setString(8, address); ps.setString(9, city); ps.setString(10, postal);
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) { k.next(); orderId = k.getInt(1); }
                }
                try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO BALBOY.ORDER_ITEMS (ORDER_ID,PRODUCT_ID,PRODUCT_NAME,SIZE_LABEL,COLOR_NAME,QUANTITY,PRICE_AT_PURCHASE) VALUES (?,?,?,?,?,?,?)")) {
                    for (Line l : lines) {
                        ps.setInt(1, orderId); ps.setInt(2, l.productId); ps.setString(3, l.name);
                        ps.setString(4, l.size); ps.setString(5, l.color); ps.setInt(6, l.qty); ps.setDouble(7, l.price);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                double vat = Math.round(total * 15.0 / 115.0 * 100.0) / 100.0;
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO BALBOY.INVOICES (INVOICE_NO,ORDER_ID,SUBTOTAL,VAT,TOTAL) VALUES (?,?,?,?,?)")) {
                    ps.setString(1, String.format("INV-%06d", orderId)); ps.setInt(2, orderId);
                    ps.setDouble(3, Math.round((total - vat) * 100.0) / 100.0); ps.setDouble(4, vat); ps.setDouble(5, total);
                    ps.executeUpdate();
                }
                event(c, orderId, "PAID", "Payment received via " + method, "system");
                event(c, orderId, "PENDING_APPROVAL", "Order received - waiting for approval by our support team", "system");
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM BALBOY.CART_ITEMS WHERE USER_ID=?")) {
                    ps.setInt(1, userId); ps.executeUpdate();
                }
                c.commit();
                return orderId;
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }

    private List<Order> query(String where, Integer param) {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT O.*, U.EMAIL, I.INVOICE_NO FROM BALBOY.ORDERS O JOIN BALBOY.USERS U ON U.USER_ID=O.USER_ID "
                   + "LEFT JOIN BALBOY.INVOICES I ON I.ORDER_ID=O.ORDER_ID "
                   + where + " ORDER BY O.ORDER_DATE DESC, O.ORDER_ID DESC";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Order o = new Order();
                    o.id = rs.getInt("ORDER_ID"); o.userId = rs.getInt("USER_ID"); o.date = rs.getTimestamp("ORDER_DATE");
                    o.total = rs.getDouble("TOTAL_AMOUNT"); o.status = rs.getString("STATUS");
                    o.payment = rs.getString("PAYMENT_METHOD"); o.last4 = rs.getString("CARD_LAST4");
                    o.fullName = rs.getString("FULL_NAME"); o.mobile = rs.getString("MOBILE");
                    o.address = rs.getString("ADDRESS"); o.city = rs.getString("CITY"); o.postal = rs.getString("POSTAL_CODE");
                    o.email = rs.getString("EMAIL"); o.invoiceNo = rs.getString("INVOICE_NO");
                    if (o.invoiceNo == null) o.invoiceNo = String.format("INV-%06d", o.id);
                    list.add(o);
                }
            }
            try (PreparedStatement pi = c.prepareStatement(
                    "SELECT OI.PRODUCT_ID,OI.PRODUCT_NAME,OI.SIZE_LABEL,OI.COLOR_NAME,OI.QUANTITY,OI.PRICE_AT_PURCHASE, "
                  + "(SELECT MIN(I.IMAGE_ID) FROM BALBOY.PRODUCT_IMAGES I WHERE I.PRODUCT_ID=OI.PRODUCT_ID AND I.SORT_NO=0) "
                  + "FROM BALBOY.ORDER_ITEMS OI WHERE OI.ORDER_ID=?");
                 PreparedStatement pe = c.prepareStatement(
                    "SELECT STATUS,NOTE,BY_WHO,CREATED_AT FROM BALBOY.ORDER_EVENTS WHERE ORDER_ID=? ORDER BY EVENT_ID")) {
                for (Order o : list) {
                    pi.setInt(1, o.id);
                    try (ResultSet rs = pi.executeQuery()) {
                        while (rs.next()) {
                            Item i = new Item();
                            i.productId = rs.getInt(1); i.name = rs.getString(2); i.size = rs.getString(3);
                            i.color = rs.getString(4); i.qty = rs.getInt(5); i.price = rs.getDouble(6); i.imageId = rs.getInt(7);
                            o.items.add(i);
                        }
                    }
                    pe.setInt(1, o.id);
                    try (ResultSet rs = pe.executeQuery()) {
                        while (rs.next()) {
                            Event e = new Event();
                            e.status = rs.getString(1); e.note = rs.getString(2); e.by = rs.getString(3); e.at = rs.getTimestamp(4);
                            o.events.add(e);
                        }
                    }
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public List<Order> forUser(int userId) { return query("WHERE O.USER_ID=?", userId); }
    public List<Order> all() { return query("", null); }
    public Order get(int orderId) {
        List<Order> l = query("WHERE O.ORDER_ID=?", orderId);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Changes the status and writes a tracking event (with date, time and milliseconds). */
    public void setStatus(int orderId, String status, String note, String by) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.ORDERS SET STATUS=? WHERE ORDER_ID=?")) {
                    ps.setString(1, status); ps.setInt(2, orderId); ps.executeUpdate();
                }
                event(c, orderId, status, note, by);
                c.commit();
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }

    public double revenue() {
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT SUM(TOTAL_AMOUNT) FROM BALBOY.ORDERS WHERE STATUS<>'CANCELLED'")) {
            return rs.next() ? rs.getDouble(1) : 0;
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }

    public int countStatus(String status) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM BALBOY.ORDERS WHERE STATUS=?")) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }
}
