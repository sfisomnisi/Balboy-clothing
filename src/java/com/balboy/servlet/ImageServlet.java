package com.balboy.servlet;

import com.balboy.dao.DBConnection;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.*;

/** Serves product pictures stored in the database: /image?id=IMAGE_ID (works on Render - no disk needed). */
public class ImageServlet extends HttpServlet {
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        int id;
        try { id = Integer.parseInt(req.getParameter("id")); } catch (Exception e) { res.sendError(404); return; }
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT CONTENT_TYPE, DATA FROM BALBOY.PRODUCT_IMAGES WHERE IMAGE_ID=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) { res.sendError(404); return; }
                res.setContentType(rs.getString(1) == null ? "image/jpeg" : rs.getString(1));
                res.setHeader("Cache-Control", "public, max-age=86400"); // a replaced picture gets a new id
                try (InputStream in = rs.getBinaryStream(2); OutputStream out = res.getOutputStream()) { in.transferTo(out); }
            }
        } catch (SQLException e) { throw new ServletException(e); }
    }
}
