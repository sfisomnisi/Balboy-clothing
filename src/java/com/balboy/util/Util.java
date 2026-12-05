package com.balboy.util;

import com.balboy.model.Product;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.*;

public final class Util {
    public static final String[] DEPARTMENTS = {"Mens", "Ladies", "Boys", "Girls"};
    public static final String[] CATEGORIES = {"Clothes", "T-Shirt", "Golf T-Shirt", "Jersey", "Hoodies", "Jacket",
        "Trouser", "Jeans", "Shorts", "Sneakers", "Sandals", "Cap", "Hat", "Other"};
    public static final String[] GROUPS = {"Quicklinks", "Policies", "Company"};

    // ---- size systems -------------------------------------------------------
    public static final String[] SIZES = {"S", "M", "L", "XL"};                       // letter sizes
    public static final String[] SIZE_NAMES = {"Small", "Medium", "Large", "Extra Large"};
    public static final String[] NUMBER_SIZES = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "10"}; // shoes, caps, hats
    public static final String[] ADULT_WAIST = {"26", "28", "30", "32", "34", "36", "38", "40"};     // adult jeans/shorts
    public static final String[] CHILD_SIZES = {"3-4Y", "5-6Y", "7-8Y", "9-10Y", "11-12Y", "13-14Y"}; // child jeans/shorts

    /** LETTER (S-XL), NUMBER (1-10) or BOTTOM (waist / child age) for a category. */
    public static String scheme(String category) {
        if (category == null) return "LETTER";
        switch (category) {
            case "Sneakers": case "Sandals": case "Cap": case "Hat": return "NUMBER";
            case "Trouser": case "Jeans": case "Shorts": return "BOTTOM";
            default: return "LETTER";
        }
    }

    public static String[] sizeOptions(String category, String audience) {
        switch (scheme(category)) {
            case "NUMBER": return NUMBER_SIZES;
            case "BOTTOM": return "CHILD".equals(audience) ? CHILD_SIZES : ADULT_WAIST;
            default: return SIZES;
        }
    }

    /** "3-4Y" -> "3-4 yrs", everything else unchanged. */
    public static String sizeLabel(String code) {
        if (code != null && code.endsWith("Y") && code.contains("-")) return code.substring(0, code.length() - 1) + " yrs";
        return code == null ? "" : code;
    }

    // ---- misc helpers ------------------------------------------------------
    private Util() {}

    /** HTML-escape. */
    public static String h(Object o) {
        if (o == null) return "";
        return o.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    /** JSON string escape (without the surrounding quotes). */
    public static String json(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': break;
                case '\t': b.append("\\t"); break;
                default: if (c < 0x20) b.append(' '); else b.append(c);
            }
        }
        return b.toString();
    }

    public static String money(double d) { return "R " + String.format(Locale.US, "%,.2f", d); }

    /** Date + time including milliseconds, South African time. */
    public static String date(Timestamp t) {
        if (t == null) return "";
        SimpleDateFormat f = new SimpleDateFormat("dd MMM yyyy HH:mm:ss.SSS");
        f.setTimeZone(TimeZone.getTimeZone("Africa/Johannesburg"));
        return f.format(t);
    }

    public static String enc(String s) { return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8); }

    public static boolean has(String[] arr, String v) {
        if (arr == null) return false;
        for (String a : arr) if (a.equalsIgnoreCase(v)) return true;
        return false;
    }

    public static boolean isEmpty(String s) { return s == null || s.trim().isEmpty(); }

    public static Double dbl(String s) {
        try { return isEmpty(s) ? null : Double.valueOf(s.trim()); } catch (Exception e) { return null; }
    }

    public static int intOr(String s, int d) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return d; }
    }

    /** "a, b ,c" -> [a, b, c] */
    public static List<String> csv(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        for (String p : s.split(",")) { p = p.trim(); if (!p.isEmpty()) out.add(p); }
        return out;
    }

    /** "Black ,  white,RED" -> "black,white,red" (stored form). */
    public static String normalizeColors(String s) {
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (String c : csv(s)) set.add(c.toLowerCase());
        return String.join(",", set);
    }

    /** "black" -> "Black" (display form; the customer never sees commas). */
    public static String title(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static String slug(String s) {
        String r = s == null ? "" : s.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return r.isEmpty() ? "page" : r;
    }

    public static String imgUrl(String ctx, int imageId) {
        return imageId > 0 ? ctx + "/image?id=" + imageId : ctx + "/img/no-image.svg";
    }

    /** Background picture class for a page (see newcss.css .bg1 ... .bg10). */
    public static String bg(String path) {
        if (path == null) return "bg1";
        if (path.startsWith("/admin/")) {
            if (path.contains("orders") || path.contains("messages")) return "bg8";
            if (path.contains("product")) return "bg10";
            return "bg5";
        }
        switch (path) {
            case "/index.jsp": return "bg1";
            case "/product.jsp": return "bg10";
            case "/cart.jsp": return "bg8";
            case "/checkout.jsp": return "bg5";
            case "/my_orders.jsp": case "/order_success.jsp": return "bg9";
            case "/page.jsp": return "bg3";
            case "/login.jsp": return "bg1";
            case "/register.jsp": return "bg7";
            case "/forgot_password.jsp": return "bg5";
            default: return "bg2";
        }
    }

    /** Query string of the current request without one parameter (used by the pager). */
    public static String qsExcept(Map<String, String[]> params, String skip) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String[]> e : params.entrySet()) {
            if (e.getKey().equals(skip)) continue;
            for (String v : e.getValue()) b.append(enc(e.getKey())).append('=').append(enc(v)).append('&');
        }
        return b.toString();
    }

    /** Google-style pager:  Previous 1 2 [3] 4 5 Next */
    public static String pager(String base, int cur, int total) {
        if (total <= 1) return "";
        StringBuilder b = new StringBuilder("<nav class=\"pager\" aria-label=\"Pages\">");
        b.append(cur > 1 ? "<a class=\"pg-nav\" href=\"" + base + "p=" + (cur - 1) + "\">&lsaquo; Previous</a>" : "<span class=\"pg-nav off\">&lsaquo; Previous</span>");
        int from = Math.max(1, cur - 3), to = Math.min(total, cur + 3);
        if (from > 1) { b.append("<a href=\"").append(base).append("p=1\">1</a>"); if (from > 2) b.append("<span class=\"dots\">&hellip;</span>"); }
        for (int i = from; i <= to; i++) {
            if (i == cur) b.append("<span class=\"cur\">").append(i).append("</span>");
            else b.append("<a href=\"").append(base).append("p=").append(i).append("\">").append(i).append("</a>");
        }
        if (to < total) { if (to < total - 1) b.append("<span class=\"dots\">&hellip;</span>"); b.append("<a href=\"").append(base).append("p=").append(total).append("\">").append(total).append("</a>"); }
        b.append(cur < total ? "<a class=\"pg-nav\" href=\"" + base + "p=" + (cur + 1) + "\">Next &rsaquo;</a>" : "<span class=\"pg-nav off\">Next &rsaquo;</span>");
        b.append("<div class=\"pg-info\">Page ").append(cur).append(" of ").append(total).append("</div></nav>");
        return b.toString();
    }

    /** Product card used on the storefront grid. */
    public static String card(Product p, String ctx) {
        String link = ctx + "/product.jsp?id=" + p.id;
        return "<div class=\"card\"><a class=\"card-img-wrapper\" href=\"" + link + "\"><img loading=\"lazy\" src=\""
            + imgUrl(ctx, p.mainImage) + "\" alt=\"" + h(p.name) + "\">"
            + (p.isNew ? "<span class=\"badge-new\">NEW</span>" : "")
            + "</a><div class=\"card-details\"><h3>" + h(p.name) + "</h3><p class=\"category\">Balboy &middot; " + h(p.category) + "</p>"
            + "<h4 class=\"price\">" + money(p.price) + "</h4>"
            + "<a href=\"" + link + "\" class=\"btn-add\">Shop Now</a></div></div>";
    }
}
