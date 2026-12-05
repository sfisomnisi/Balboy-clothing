package com.balboy.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CartDAO {
    public static class Line implements java.io.Serializable {
        public int itemId, productId, qty, imageId;
        public String name, size, color;
        public double price;
        public double total() { return price * qty; }
    }

    private static final String SEL =
        "SELECT C.CART_ITEM_ID, C.PRODUCT_ID, C.SIZE_LABEL, C.COLOR_NAME, C.QUANTITY, P.NAME, P.PRICE, "
      + "(SELECT MIN(I.IMAGE_ID) FROM BALBOY.PRODUCT_IMAGES I WHERE I.PRODUCT_ID=P.PRODUCT_ID AND I.SORT_NO=0) AS IMG "
      + "FROM BALBOY.CART_ITEMS C JOIN BALBOY.PRODUCTS P ON P.PRODUCT_ID=C.PRODUCT_ID WHERE C.USER_ID=? ORDER BY C.CART_ITEM_ID";

    public List<Line> items(int userId) {
        try (Connection c = DBConnection.getConnection()) { return items(c, userId); }
        catch (Exception e) { e.printStackTrace(); return new ArrayList<>(); }
    }

    public List<Line> items(Connection c, int userId) throws SQLException {
        List<Line> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SEL)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Line l = new Line();
                    l.itemId = rs.getInt(1); l.productId = rs.getInt(2);
                    l.size = rs.getString(3); l.color = rs.getString(4); l.qty = rs.getInt(5);
                    l.name = rs.getString(6); l.price = rs.getDouble(7); l.imageId = rs.getInt(8);
                    list.add(l);
                }
            }
        }
        return list;
    }

    public int count(int userId) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT SUM(QUANTITY) FROM BALBOY.CART_ITEMS WHERE USER_ID=?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }

    public double total(int userId) {
        double t = 0;
        for (Line l : items(userId)) t += l.total();
        return t;
    }

    public void add(int userId, int productId, String size, String color, int qty) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            int existing = 0;
            try (PreparedStatement ps = c.prepareStatement(
                "SELECT CART_ITEM_ID FROM BALBOY.CART_ITEMS WHERE USER_ID=? AND PRODUCT_ID=? AND COALESCE(SIZE_LABEL,'')=? AND COALESCE(COLOR_NAME,'')=?")) {
                ps.setInt(1, userId); ps.setInt(2, productId);
                ps.setString(3, size == null ? "" : size); ps.setString(4, color == null ? "" : color);
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) existing = rs.getInt(1); }
            }
            if (existing > 0) {
                try (PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.CART_ITEMS SET QUANTITY=QUANTITY+? WHERE CART_ITEM_ID=?")) {
                    ps.setInt(1, qty); ps.setInt(2, existing); ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO BALBOY.CART_ITEMS (USER_ID,PRODUCT_ID,SIZE_LABEL,COLOR_NAME,QUANTITY) VALUES (?,?,?,?,?)")) {
                    ps.setInt(1, userId); ps.setInt(2, productId); ps.setString(3, size); ps.setString(4, color); ps.setInt(5, qty);
                    ps.executeUpdate();
                }
            }
        }
    }

    public void setQty(int userId, int itemId, int qty) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            String sql = qty <= 0 ? "DELETE FROM BALBOY.CART_ITEMS WHERE CART_ITEM_ID=? AND USER_ID=?"
                                  : "UPDATE BALBOY.CART_ITEMS SET QUANTITY=? WHERE CART_ITEM_ID=? AND USER_ID=?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                int i = 1;
                if (qty > 0) ps.setInt(i++, Math.min(qty, 20));
                ps.setInt(i++, itemId); ps.setInt(i, userId);
                ps.executeUpdate();
            }
        }
    }

    public void remove(int userId, int itemId) throws SQLException { setQty(userId, itemId, 0); }
}
