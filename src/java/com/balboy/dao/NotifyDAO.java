package com.balboy.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Admin notifications (new order, payment, contact message ...). */
public class NotifyDAO {
    public static class N { public int id; public String kind, title, body, link; public boolean read; public Timestamp at; }

    public static void add(String kind, String title, String body, String link) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO BALBOY.NOTIFICATIONS (KIND,TITLE,BODY,LINK) VALUES (?,?,?,?)")) {
            ps.setString(1, kind); ps.setString(2, cut(title, 150)); ps.setString(3, cut(body, 500)); ps.setString(4, link);
            ps.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static String cut(String s, int n) { return s == null ? null : (s.length() > n ? s.substring(0, n) : s); }

    private List<N> query(String sql, long param) {
        List<N> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (sql.contains("?")) ps.setLong(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    N n = new N();
                    n.id = rs.getInt("NOTIF_ID"); n.kind = rs.getString("KIND"); n.title = rs.getString("TITLE");
                    n.body = rs.getString("BODY"); n.link = rs.getString("LINK"); n.read = rs.getInt("IS_READ") == 1;
                    n.at = rs.getTimestamp("CREATED_AT");
                    list.add(n);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public List<N> after(long id) { return query("SELECT * FROM BALBOY.NOTIFICATIONS WHERE NOTIF_ID > ? ORDER BY NOTIF_ID FETCH FIRST 10 ROWS ONLY", id); }
    public List<N> recent() { return query("SELECT * FROM BALBOY.NOTIFICATIONS ORDER BY NOTIF_ID DESC FETCH FIRST 200 ROWS ONLY", 0); }

    private long scalar(String sql) {
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }
    public long maxId() { return scalar("SELECT COALESCE(MAX(NOTIF_ID),0) FROM BALBOY.NOTIFICATIONS"); }
    public int unread() { return (int) scalar("SELECT COUNT(*) FROM BALBOY.NOTIFICATIONS WHERE IS_READ=0"); }

    public void markAllRead() {
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("UPDATE BALBOY.NOTIFICATIONS SET IS_READ=1 WHERE IS_READ=0");
        } catch (Exception e) { e.printStackTrace(); }
    }
}
