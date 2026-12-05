package com.balboy.dao;

import com.balboy.model.User;
import com.balboy.util.PasswordUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {
    private static String norm(String e) { return e == null ? "" : e.trim().toLowerCase(); }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getInt("USER_ID"));
        u.setEmail(rs.getString("EMAIL"));
        u.setFirstName(rs.getString("FIRST_NAME"));
        u.setSurname(rs.getString("SURNAME"));
        u.setMobile(rs.getString("MOBILE"));
        u.setRole(rs.getString("ROLE"));
        u.setAddress(opt(rs, "ADDRESS"));
        u.setCity(opt(rs, "CITY"));
        u.setPostalCode(opt(rs, "POSTAL_CODE"));
        return u;
    }

    /** Optional column: returns null instead of failing when the column does not exist (yet). */
    private static String opt(ResultSet rs, String col) {
        try { return rs.getString(col); } catch (SQLException e) { return null; }
    }

    public User login(String email, String password) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM BALBOY.USERS WHERE LOWER(EMAIL)=?")) {
            ps.setString(1, norm(email));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) { System.out.println("[Login] failed: no account for " + norm(email)); return null; }
                String stored = rs.getString("PASSWORD");
                if (!PasswordUtil.verify(password, stored)) { System.out.println("[Login] failed: wrong password for " + norm(email)); return null; }
                User u = map(rs);
                if (!PasswordUtil.isHashed(stored)) { // upgrade legacy plain-text password
                    try (PreparedStatement up = c.prepareStatement("UPDATE BALBOY.USERS SET PASSWORD=? WHERE USER_ID=?")) {
                        up.setString(1, PasswordUtil.hash(password));
                        up.setInt(2, u.getUserId());
                        up.executeUpdate();
                    }
                }
                return u;
            }
        } catch (Exception e) { e.printStackTrace(); return null; }
    }

    public boolean register(User u) { return insert(u, "CUSTOMER"); }

    private boolean insert(User u, String role) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO BALBOY.USERS (EMAIL, PASSWORD, FIRST_NAME, SURNAME, MOBILE, ROLE) VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, norm(u.getEmail()));
            ps.setString(2, PasswordUtil.hash(u.getPassword()));
            ps.setString(3, u.getFirstName());
            ps.setString(4, u.getSurname());
            ps.setString(5, u.getMobile());
            ps.setString(6, role);
            return ps.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public boolean updatePassword(String email, String newPassword) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.USERS SET PASSWORD=? WHERE LOWER(EMAIL)=?")) {
            ps.setString(1, PasswordUtil.hash(newPassword));
            ps.setString(2, norm(email));
            return ps.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    /** Creates a new admin/employee, or promotes an existing customer with that e-mail. */
    public boolean addAdmin(User u) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.USERS SET ROLE='ADMIN' WHERE LOWER(EMAIL)=?")) {
            ps.setString(1, norm(u.getEmail()));
            if (ps.executeUpdate() > 0) return true;
        } catch (Exception e) { e.printStackTrace(); return false; }
        return insert(u, "ADMIN");
    }

    public boolean setRole(int userId, String role) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.USERS SET ROLE=? WHERE USER_ID=?")) {
            ps.setString(1, role);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public List<User> byRole(String role) {
        List<User> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM BALBOY.USERS WHERE ROLE=? ORDER BY USER_ID")) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public User byId(int id) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM BALBOY.USERS WHERE USER_ID=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        } catch (Exception e) { e.printStackTrace(); return null; }
    }

    /** Remember delivery details for the customer's next order. */
    public void saveDetails(int userId, String mobile, String address, String city, String postal) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.USERS SET MOBILE=?, ADDRESS=?, CITY=?, POSTAL_CODE=? WHERE USER_ID=?")) {
            ps.setString(1, mobile); ps.setString(2, address); ps.setString(3, city); ps.setString(4, postal); ps.setInt(5, userId);
            ps.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }
}
