package com.balboy.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** "Contact us" messages and the admin's replies. */
public class MessageDAO {
    public static class Msg {
        public int id;
        public String name, email, body, status, reply, repliedBy;
        public Timestamp at, repliedAt;
    }

    private Msg map(ResultSet rs) throws SQLException {
        Msg m = new Msg();
        m.id = rs.getInt("MSG_ID"); m.name = rs.getString("NAME"); m.email = rs.getString("EMAIL"); m.body = rs.getString("BODY");
        m.at = rs.getTimestamp("CREATED_AT"); m.status = rs.getString("STATUS"); m.reply = rs.getString("REPLY");
        m.repliedAt = rs.getTimestamp("REPLIED_AT"); m.repliedBy = rs.getString("REPLIED_BY");
        return m;
    }

    public int add(String name, String email, String body) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO BALBOY.MESSAGES (NAME,EMAIL,BODY) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name); ps.setString(2, email); ps.setString(3, body);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { return k.next() ? k.getInt(1) : 0; }
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }

    public List<Msg> all() {
        List<Msg> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM BALBOY.MESSAGES ORDER BY MSG_ID DESC")) {
            while (rs.next()) list.add(map(rs));
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public Msg get(int id) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM BALBOY.MESSAGES WHERE MSG_ID=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        } catch (Exception e) { e.printStackTrace(); return null; }
    }

    public void markRead(int id) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.MESSAGES SET STATUS='READ' WHERE MSG_ID=? AND STATUS='NEW'")) {
            ps.setInt(1, id); ps.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void reply(int id, String text, String by) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.MESSAGES SET REPLY=?, STATUS='REPLIED', REPLIED_AT=CURRENT_TIMESTAMP, REPLIED_BY=? WHERE MSG_ID=?")) {
            ps.setString(1, text); ps.setString(2, by); ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    public int unread() {
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM BALBOY.MESSAGES WHERE STATUS='NEW'")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }
}
