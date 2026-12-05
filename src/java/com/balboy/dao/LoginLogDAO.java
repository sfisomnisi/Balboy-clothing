package com.balboy.dao;

import com.balboy.model.User;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Security log: who signed in (or tried to), from which IP, when, and when they signed out
 * (logout button, session time-out or server restart).
 */
public class LoginLogDAO {
    public static class Row {
        public String email, name, role, ip, result, reason;
        public Timestamp in, out;
        public boolean failed() { return "FAILED".equals(result); }
    }

    private static String cut(String s, int n) { return s == null ? null : (s.length() > n ? s.substring(0, n) : s); }

    /** Real client address (works behind a proxy such as Render). */
    public static String ip(HttpServletRequest req) {
        String f = req.getHeader("X-Forwarded-For");
        if (f != null && !f.trim().isEmpty()) return cut(f.split(",")[0].trim(), 60);
        return cut(req.getRemoteAddr(), 60);
    }

    /** Successful sign-in. */
    public void login(User u, String sessionId, String ip) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO BALBOY.LOGIN_LOG (USER_ID,EMAIL,FULL_NAME,ROLE,SESSION_ID,IP,RESULT) VALUES (?,?,?,?,?,?,'SUCCESS')")) {
            ps.setInt(1, u.getUserId()); ps.setString(2, cut(u.getEmail(), 150)); ps.setString(3, cut(u.getFullName(), 150));
            ps.setString(4, u.getRole()); ps.setString(5, sessionId); ps.setString(6, cut(ip, 60));
            ps.executeUpdate();
        } catch (Exception e) { System.err.println("[LoginLog] could not record sign-in: " + e); e.printStackTrace(); }
    }

    /** Wrong e-mail or password (kept for security monitoring). */
    public void failed(String email, String ip) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO BALBOY.LOGIN_LOG (USER_ID,EMAIL,IP,RESULT,END_REASON) VALUES (?,?,?,'FAILED','FAILED')")) {
            ps.setNull(1, Types.INTEGER); ps.setString(2, cut(email == null ? "" : email.trim().toLowerCase(), 150)); ps.setString(3, cut(ip, 60));
            ps.executeUpdate();
        } catch (Exception e) { System.err.println("[LoginLog] could not record failed sign-in: " + e); }
    }

    /** reason: LOGOUT (button) or TIMEOUT (session expired). Only the first ending of a session counts. */
    public void logout(String sessionId, String reason) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE BALBOY.LOGIN_LOG SET LOGOUT_AT=CURRENT_TIMESTAMP, END_REASON=? WHERE SESSION_ID=? AND LOGOUT_AT IS NULL AND COALESCE(RESULT,'SUCCESS')='SUCCESS'")) {
            ps.setString(1, reason); ps.setString(2, sessionId);
            ps.executeUpdate();
        } catch (Exception e) { /* DB may already be closed on shutdown */ }
    }

    public void logout(String sessionId) { logout(sessionId, "TIMEOUT"); }

    public List<Row> recent() {
        List<Row> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT EMAIL,FULL_NAME,ROLE,IP,LOGIN_AT,LOGOUT_AT,RESULT,END_REASON FROM BALBOY.LOGIN_LOG ORDER BY LOG_ID DESC FETCH FIRST 500 ROWS ONLY")) {
            while (rs.next()) {
                Row r = new Row();
                r.email = rs.getString(1); r.name = rs.getString(2); r.role = rs.getString(3); r.ip = rs.getString(4);
                r.in = rs.getTimestamp(5); r.out = rs.getTimestamp(6);
                r.result = rs.getString(7) == null ? "SUCCESS" : rs.getString(7); r.reason = rs.getString(8);
                list.add(r);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }
}
