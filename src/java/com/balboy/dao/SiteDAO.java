package com.balboy.dao;

import com.balboy.util.Util;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Footer pages (editable by admin), newsletter subscribers and dashboard counters. */
public class SiteDAO {
    public static class Page { public String slug, title, group, content; public int groupNo, sortNo; }
    public static class Sub { public String email; public Timestamp at; }

    private Page map(ResultSet rs) throws SQLException {
        Page p = new Page();
        p.slug = rs.getString("SLUG"); p.title = rs.getString("TITLE"); p.group = rs.getString("GROUP_NAME");
        p.groupNo = rs.getInt("GROUP_NO"); p.sortNo = rs.getInt("SORT_NO"); p.content = rs.getString("CONTENT");
        return p;
    }

    public List<Page> pages() {
        List<Page> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM BALBOY.FOOTER_PAGES ORDER BY GROUP_NO, SORT_NO, TITLE")) {
            while (rs.next()) list.add(map(rs));
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public Page page(String slug) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM BALBOY.FOOTER_PAGES WHERE SLUG=?")) {
            ps.setString(1, slug);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        } catch (Exception e) { e.printStackTrace(); return null; }
    }

    private static int groupNo(String g) {
        for (int i = 0; i < Util.GROUPS.length; i++) if (Util.GROUPS[i].equals(g)) return i + 1;
        return 3;
    }

    /** oldSlug empty = create new page. Returns the slug used. */
    public String savePage(String oldSlug, String title, String group, int sortNo, String content) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            if (!Util.isEmpty(oldSlug)) {
                try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE BALBOY.FOOTER_PAGES SET TITLE=?,GROUP_NAME=?,GROUP_NO=?,SORT_NO=?,CONTENT=? WHERE SLUG=?")) {
                    ps.setString(1, title); ps.setString(2, group); ps.setInt(3, groupNo(group));
                    ps.setInt(4, sortNo); ps.setString(5, content); ps.setString(6, oldSlug);
                    ps.executeUpdate();
                }
                return oldSlug;
            }
            String base = Util.slug(title), slug = base;
            for (int n = 2; page(slug) != null; n++) slug = base + "-" + n;
            try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO BALBOY.FOOTER_PAGES (SLUG,TITLE,GROUP_NAME,GROUP_NO,SORT_NO,CONTENT) VALUES (?,?,?,?,?,?)")) {
                ps.setString(1, slug); ps.setString(2, title); ps.setString(3, group); ps.setInt(4, groupNo(group));
                ps.setInt(5, sortNo); ps.setString(6, content);
                ps.executeUpdate();
            }
            return slug;
        }
    }

    public void deletePage(String slug) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM BALBOY.FOOTER_PAGES WHERE SLUG=?")) {
            ps.setString(1, slug); ps.executeUpdate();
        }
    }

    /** true = subscribed (or already subscribed). */
    public boolean subscribe(String email) {
        try (Connection c = DBConnection.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM BALBOY.SUBSCRIBERS WHERE EMAIL=?")) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return true; }
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO BALBOY.SUBSCRIBERS (EMAIL) VALUES (?)")) {
                ps.setString(1, email); ps.executeUpdate(); return true;
            }
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public List<Sub> subscribers() {
        List<Sub> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT EMAIL, SUBSCRIBED_AT FROM BALBOY.SUBSCRIBERS ORDER BY SUB_ID DESC")) {
            while (rs.next()) { Sub s = new Sub(); s.email = rs.getString(1); s.at = rs.getTimestamp(2); list.add(s); }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    /** Row count of a fixed set of tables (dashboard). */
    public int count(String table) {
        String sql;
        switch (table) {
            case "PRODUCTS": case "ORDERS": case "SUBSCRIBERS": sql = "SELECT COUNT(*) FROM BALBOY." + table; break;
            case "CUSTOMERS": sql = "SELECT COUNT(*) FROM BALBOY.USERS WHERE ROLE='CUSTOMER'"; break;
            default: return 0;
        }
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) { return rs.next() ? rs.getInt(1) : 0; }
        catch (Exception e) { e.printStackTrace(); return 0; }
    }
}
