package com.balboy.dao;

import com.balboy.model.Product;
import com.balboy.util.Util;
import java.sql.*;
import java.util.*;

public class ProductDAO {
    /** Uploaded picture held in memory until saved. */
    public static class Img { public String type; public byte[] data; }

    private static final String BASE =
        "SELECT P.*, (SELECT MIN(I.IMAGE_ID) FROM BALBOY.PRODUCT_IMAGES I WHERE I.PRODUCT_ID=P.PRODUCT_ID AND I.SORT_NO=0) AS MAIN_IMG "
      + "FROM BALBOY.PRODUCTS P";

    private Product map(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.id = rs.getInt("PRODUCT_ID");
        p.sku = rs.getString("SKU");
        p.name = rs.getString("NAME");
        p.description = rs.getString("DESCRIPTION");
        p.price = rs.getDouble("PRICE");
        p.department = rs.getString("DEPARTMENT");
        p.category = rs.getString("CATEGORY");
        p.sizes = rs.getString("SIZES") == null ? "" : rs.getString("SIZES");
        p.colors = rs.getString("COLORS") == null ? "" : rs.getString("COLORS");
        p.material = rs.getString("MATERIAL");
        p.audience = rs.getString("AUDIENCE");
        p.isNew = rs.getInt("IS_NEW") == 1;
        p.createdAt = rs.getTimestamp("CREATED_AT");
        p.mainImage = rs.getInt("MAIN_IMG"); // 0 when NULL
        return p;
    }

    private void in(StringBuilder sql, List<Object> params, String col, String[] vals) {
        if (vals == null || vals.length == 0) return;
        sql.append(" AND ").append(col).append(" IN (");
        for (int i = 0; i < vals.length; i++) { sql.append(i == 0 ? "?" : ",?"); params.add(vals[i]); }
        sql.append(")");
    }

    /** Storefront search / filter. limit 0 = no limit. Newest products first. */
    public List<Product> search(String q, String[] depts, String[] cats, String[] sizes, String[] colors,
                                Double min, Double max, Boolean onlyNew, int limit) {
        StringBuilder sql = new StringBuilder(BASE + " WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (!Util.isEmpty(q)) {
            String l = "%" + q.trim().toLowerCase() + "%";
            sql.append(" AND (LOWER(P.NAME) LIKE ? OR LOWER(P.CATEGORY) LIKE ? OR LOWER(P.DESCRIPTION) LIKE ? OR LOWER(P.COLORS) LIKE ? OR LOWER(P.DEPARTMENT) LIKE ?)");
            for (int i = 0; i < 5; i++) params.add(l);
        }
        in(sql, params, "P.DEPARTMENT", depts);
        in(sql, params, "P.CATEGORY", cats);
        if (sizes != null && sizes.length > 0) {
            sql.append(" AND (");
            for (int i = 0; i < sizes.length; i++) {
                sql.append(i == 0 ? "" : " OR ").append("(',' || P.SIZES || ',') LIKE ?");
                params.add("%," + sizes[i] + ",%");
            }
            sql.append(")");
        }
        if (colors != null && colors.length > 0) {
            sql.append(" AND (");
            for (int i = 0; i < colors.length; i++) {
                sql.append(i == 0 ? "" : " OR ").append("LOWER(P.COLORS) LIKE ?");
                params.add("%" + colors[i].toLowerCase() + "%");
            }
            sql.append(")");
        }
        if (onlyNew != null) { sql.append(" AND P.IS_NEW = ").append(onlyNew ? 1 : 0); }
        if (min != null) { sql.append(" AND P.PRICE >= ?"); params.add(min); }
        if (max != null) { sql.append(" AND P.PRICE <= ?"); params.add(max); }
        sql.append(" ORDER BY P.CREATED_AT DESC, P.PRODUCT_ID DESC");
        if (limit > 0) sql.append(" FETCH FIRST ").append(limit).append(" ROWS ONLY");

        List<Product> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public List<Product> all() { return search(null, null, null, null, null, null, null, null, 0); }

    /** Full product with all its picture ids. */
    public Product get(int id) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE + " WHERE P.PRODUCT_ID=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Product p = map(rs);
                try (PreparedStatement pi = c.prepareStatement(
                        "SELECT IMAGE_ID, SORT_NO FROM BALBOY.PRODUCT_IMAGES WHERE PRODUCT_ID=? ORDER BY SORT_NO")) {
                    pi.setInt(1, id);
                    try (ResultSet ir = pi.executeQuery()) {
                        while (ir.next()) { p.images.add(ir.getInt(1)); p.slots.add(ir.getInt(2)); }
                    }
                }
                return p;
            }
        } catch (Exception e) { e.printStackTrace(); return null; }
    }

    /** Distinct colours used across all products (for the filter menu). */
    public SortedSet<String> allColors() {
        SortedSet<String> set = new TreeSet<>();
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COLORS FROM BALBOY.PRODUCTS")) {
            while (rs.next()) for (String s : Util.csv(rs.getString(1))) set.add(s.toLowerCase());
        } catch (Exception e) { e.printStackTrace(); }
        return set;
    }

    /**
     * Insert (p.id == 0) or update a product.
     * imgs: slot (0 = main, 1..3 = alternative) -> new picture; removeSlots: alternative slots to delete.
     */
    public int save(Product p, Map<Integer, Img> imgs, Set<Integer> removeSlots) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (p.id == 0) {
                    try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO BALBOY.PRODUCTS (SKU,NAME,DESCRIPTION,PRICE,DEPARTMENT,CATEGORY,SIZES,COLORS,MATERIAL,AUDIENCE,IS_NEW) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                        bind(ps, p);
                        ps.executeUpdate();
                        try (ResultSet k = ps.getGeneratedKeys()) { k.next(); p.id = k.getInt(1); }
                    }
                    if (Util.isEmpty(p.sku)) {
                        try (PreparedStatement ps = c.prepareStatement("UPDATE BALBOY.PRODUCTS SET SKU=? WHERE PRODUCT_ID=?")) {
                            ps.setString(1, String.format("BAL-%05d", p.id));
                            ps.setInt(2, p.id);
                            ps.executeUpdate();
                        }
                    }
                } else {
                    try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE BALBOY.PRODUCTS SET SKU=?,NAME=?,DESCRIPTION=?,PRICE=?,DEPARTMENT=?,CATEGORY=?,SIZES=?,COLORS=?,MATERIAL=?,AUDIENCE=?,IS_NEW=? WHERE PRODUCT_ID=?")) {
                        bind(ps, p);
                        ps.setInt(12, p.id);
                        ps.executeUpdate();
                    }
                }
                for (Integer slot : removeSlots) if (!imgs.containsKey(slot)) deleteSlot(c, p.id, slot);
                for (Map.Entry<Integer, Img> e : imgs.entrySet()) {
                    deleteSlot(c, p.id, e.getKey());
                    try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO BALBOY.PRODUCT_IMAGES (PRODUCT_ID,SORT_NO,CONTENT_TYPE,DATA) VALUES (?,?,?,?)")) {
                        ps.setInt(1, p.id);
                        ps.setInt(2, e.getKey());
                        ps.setString(3, e.getValue().type);
                        ps.setBytes(4, e.getValue().data);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return p.id;
            } catch (SQLException | RuntimeException ex) { c.rollback(); throw ex; }
        }
    }

    private void bind(PreparedStatement ps, Product p) throws SQLException {
        ps.setString(1, Util.isEmpty(p.sku) ? null : p.sku.trim());
        ps.setString(2, p.name);
        ps.setString(3, p.description);
        ps.setDouble(4, p.price);
        ps.setString(5, p.department);
        ps.setString(6, p.category);
        ps.setString(7, p.sizes);
        ps.setString(8, p.colors);
        ps.setString(9, p.material);
        ps.setString(10, p.audience);
        ps.setInt(11, p.isNew ? 1 : 0);
    }

    private void deleteSlot(Connection c, int productId, int slot) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM BALBOY.PRODUCT_IMAGES WHERE PRODUCT_ID=? AND SORT_NO=?")) {
            ps.setInt(1, productId);
            ps.setInt(2, slot);
            ps.executeUpdate();
        }
    }

    public boolean delete(int id) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM BALBOY.PRODUCTS WHERE PRODUCT_ID=?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }
}
