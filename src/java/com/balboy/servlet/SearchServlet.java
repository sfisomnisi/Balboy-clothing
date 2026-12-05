package com.balboy.servlet;

import com.balboy.dao.ProductDAO;
import com.balboy.model.Product;
import com.balboy.util.Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;

/** Live search suggestions: GET /search?q=...  ->  JSON array. */
public class SearchServlet extends HttpServlet {
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String q = req.getParameter("q");
        res.setContentType("application/json;charset=UTF-8");
        StringBuilder b = new StringBuilder("[");
        if (!Util.isEmpty(q) && q.trim().length() >= 2) {
            List<Product> list = new ProductDAO().search(q, null, null, null, null, null, null, null, 6);
            String ctx = req.getContextPath();
            for (int i = 0; i < list.size(); i++) {
                Product p = list.get(i);
                if (i > 0) b.append(',');
                b.append("{\"id\":").append(p.id)
                 .append(",\"name\":\"").append(Util.json(p.name)).append("\"")
                 .append(",\"cat\":\"").append(Util.json(p.department + " · " + p.category)).append("\"")
                 .append(",\"price\":\"").append(Util.json(Util.money(p.price))).append("\"")
                 .append(",\"img\":\"").append(Util.json(Util.imgUrl(ctx, p.mainImage))).append("\"")
                 .append(",\"url\":\"").append(Util.json(ctx + "/product.jsp?id=" + p.id)).append("\"}");
            }
        }
        res.getWriter().write(b.append(']').toString());
    }
}
