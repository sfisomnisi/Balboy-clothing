package com.balboy.servlet;

import com.balboy.dao.CartService;
import com.balboy.dao.ProductDAO;
import com.balboy.model.Product;
import com.balboy.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Locale;

/** AJAX cart API: POST /cart  action=add|update|remove. Works for guests (session cart) and signed-in customers (database cart). */
public class CartServlet extends HttpServlet {
    private void json(HttpServletResponse res, int status, String body) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write(body);
    }

    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(true);
        User u = (User) s.getAttribute("loggedUser");
        String action = req.getParameter("action") == null ? "" : req.getParameter("action");
        try {
            if (action.equals("add")) {
                Product p = new ProductDAO().get(Integer.parseInt(req.getParameter("productId")));
                if (p == null) { json(res, 404, "{\"ok\":false,\"msg\":\"Product not found\"}"); return; }
                String size = req.getParameter("size") == null ? "" : req.getParameter("size");
                String color = req.getParameter("color") == null ? "" : req.getParameter("color");
                if (!p.sizeList().isEmpty() && !p.sizeList().contains(size)) { json(res, 400, "{\"ok\":false,\"msg\":\"Please choose a size\"}"); return; }
                if (!p.colorList().isEmpty() && !p.colorList().contains(color.toLowerCase())) { json(res, 400, "{\"ok\":false,\"msg\":\"Please choose a colour\"}"); return; }
                int qty = Math.max(1, Math.min(20, Integer.parseInt(req.getParameter("qty") == null ? "1" : req.getParameter("qty"))));
                CartService.add(s, u, p, size, color.toLowerCase(), qty);
            } else if (action.equals("update")) {
                CartService.setQty(s, u, Integer.parseInt(req.getParameter("itemId")), Integer.parseInt(req.getParameter("qty")));
            } else if (action.equals("remove")) {
                CartService.setQty(s, u, Integer.parseInt(req.getParameter("itemId")), 0);
            } else { json(res, 400, "{\"ok\":false,\"msg\":\"Unknown action\"}"); return; }
            json(res, 200, String.format(Locale.US, "{\"ok\":true,\"count\":%d,\"total\":%.2f}", CartService.count(s, u), CartService.total(s, u)));
        } catch (NumberFormatException e) {
            json(res, 400, "{\"ok\":false,\"msg\":\"Bad request\"}");
        } catch (Exception e) {
            e.printStackTrace();
            json(res, 500, "{\"ok\":false,\"msg\":\"Server error\"}");
        }
    }
}
