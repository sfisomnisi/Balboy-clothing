package com.balboy.dao;

import com.balboy.dao.CartDAO.Line;
import com.balboy.model.Product;
import com.balboy.model.User;
import jakarta.servlet.http.HttpSession;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** One cart API for both guests (kept in the HTTP session) and signed-in customers (kept in the database). */
public class CartService {
    private static final String KEY = "guestCart", SEQ = "guestCartSeq";
    private static String nz(String s) { return s == null ? "" : s; }

    @SuppressWarnings("unchecked")
    public static List<Line> guestLines(HttpSession s) {
        if (s == null) return new ArrayList<>();
        Object o = s.getAttribute(KEY);
        return o == null ? new ArrayList<Line>() : (List<Line>) o;
    }

    public static List<Line> lines(HttpSession s, User u) {
        return u != null ? new CartDAO().items(u.getUserId()) : guestLines(s);
    }

    public static int count(HttpSession s, User u) {
        if (u != null) return new CartDAO().count(u.getUserId());
        int n = 0;
        for (Line l : guestLines(s)) n += l.qty;
        return n;
    }

    public static double total(HttpSession s, User u) {
        double t = 0;
        for (Line l : lines(s, u)) t += l.total();
        return t;
    }

    public static void add(HttpSession s, User u, Product p, String size, String color, int qty) throws SQLException {
        if (u != null) { new CartDAO().add(u.getUserId(), p.id, size, color, qty); return; }
        List<Line> list = guestLines(s);
        for (Line l : list) {
            if (l.productId == p.id && Objects.equals(nz(l.size), nz(size)) && Objects.equals(nz(l.color), nz(color))) {
                l.qty = Math.min(20, l.qty + qty);
                s.setAttribute(KEY, list);
                return;
            }
        }
        Integer seq = (Integer) s.getAttribute(SEQ);
        int id = seq == null ? 1 : seq + 1;
        s.setAttribute(SEQ, id);
        Line l = new Line();
        l.itemId = id; l.productId = p.id; l.name = p.name; l.price = p.price;
        l.size = size; l.color = color; l.qty = Math.min(20, qty); l.imageId = p.mainImage;
        list.add(l);
        s.setAttribute(KEY, list);
    }

    public static void setQty(HttpSession s, User u, int itemId, int qty) throws SQLException {
        if (u != null) { new CartDAO().setQty(u.getUserId(), itemId, qty); return; }
        List<Line> list = guestLines(s);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).itemId == itemId) {
                if (qty <= 0) list.remove(i); else list.get(i).qty = Math.min(20, qty);
                break;
            }
        }
        s.setAttribute(KEY, list);
    }

    /** Move a guest's cart into the database after sign-in. */
    public static void mergeIntoUser(List<Line> guest, int userId) {
        CartDAO dao = new CartDAO();
        for (Line l : guest) {
            try { dao.add(userId, l.productId, l.size, l.color, l.qty); } catch (Exception e) { e.printStackTrace(); }
        }
    }
}
