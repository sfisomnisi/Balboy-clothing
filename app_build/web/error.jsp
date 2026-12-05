<%@ page isErrorPage="true" %>
<%
    // ---- what happened? (real server error, or ?code=... so the page can be previewed) ----
    Object sc = request.getAttribute("jakarta.servlet.error.status_code");
    Throwable ex = (Throwable) request.getAttribute("jakarta.servlet.error.exception");
    String kind = request.getParameter("code");
    int code = sc instanceof Integer ? (Integer) sc : 0;
    String shown = "";                 // the big number (empty for friendly non-HTTP situations)
    if (kind != null && kind.matches("\\d{3}")) code = Integer.parseInt(kind);

    // database problems -> friendly wording
    boolean txn = "txn".equalsIgnoreCase(kind), db = "db".equalsIgnoreCase(kind), expired = "expired".equalsIgnoreCase(kind), big = "upload".equalsIgnoreCase(kind);
    for (Throwable t = ex; t != null; t = t.getCause()) {
        if (t instanceof java.sql.SQLException) {
            String st = ((java.sql.SQLException) t).getSQLState();
            if (st != null && st.startsWith("40")) txn = true;                   // deadlock / lock timeout: transaction rolled back
            else if (st != null && (st.startsWith("08") || st.startsWith("XJ04"))) db = true;   // cannot reach the database
            if (t.getMessage() != null && t.getMessage().contains("Connection refused")) db = true;
        }
    }
    if (code == 0 && ex != null) code = 500;
    if (code == 0 && kind == null) code = 500;

    String title, msg, tip, icon, bgc;
    String again = null, againLabel = null;           // "try again" button
    if (txn) {
        title = "Transaction aborted"; bgc = "bg5"; icon = "stop"; shown = "";
        msg = "Your payment could not be completed, so we stopped it. <strong>You were not charged and no order was created.</strong> Your cart is still saved.";
        tip = "Please check your details and try again in a minute. If it keeps happening, contact us and we will help you.";
        again = "/checkout.jsp"; againLabel = "Try payment again";
    } else if (db) {
        title = "We cannot reach our system"; bgc = "bg9"; icon = "wrench";
        msg = "Our shop cannot connect to its database right now. This is on our side, not yours.";
        tip = "Please wait a minute and refresh the page. Nothing you did caused this.";
    } else if (expired) {
        title = "Your session ended"; bgc = "bg5"; icon = "lock";
        msg = "For your safety you were signed out after being away for a while.";
        tip = "Please sign in again. Items in your cart are saved.";
        again = "/login.jsp"; againLabel = "Sign in";
    } else if (big || code == 413) {
        title = "That file is too big"; bgc = "bg2"; icon = "warn"; shown = code == 413 ? "413" : "";
        msg = "The picture or file you tried to upload is larger than we allow.";
        tip = "Please choose a smaller picture (under 5 MB is safest) and try again.";
    } else switch (code) {
        case 404: title = "Page not found"; bgc = "bg4"; icon = "compass"; shown = "404";
            msg = "Oops! The page you are looking for has moved, been removed or never existed.";
            tip = "Check the web address for spelling mistakes, or use the buttons below."; break;
        case 403: title = "Access denied"; bgc = "bg5"; icon = "lock"; shown = "403";
            msg = "You do not have permission to open this page.";
            tip = "If you are staff, sign in with your admin account. If you are a customer, this area is only for the Balboy team."; break;
        case 401: title = "Please sign in"; bgc = "bg5"; icon = "lock"; shown = "401";
            msg = "You need to sign in to see this page."; tip = "Sign in, and we will take you back."; again = "/login.jsp"; againLabel = "Sign in"; break;
        case 400: title = "That request did not look right"; bgc = "bg2"; icon = "warn"; shown = "400";
            msg = "Something was missing or wrong in what was sent (for example an empty field or a broken link)."; tip = "Please go back, check what you typed and try again."; break;
        case 405: title = "Action not allowed"; bgc = "bg2"; icon = "warn"; shown = "405";
            msg = "This page cannot be opened that way."; tip = "Please use the buttons and links on the site instead of typing the address."; break;
        case 408: title = "That took too long"; bgc = "bg2"; icon = "clock"; shown = "408";
            msg = "Your connection was too slow or was interrupted, so the request timed out."; tip = "Check your internet or mobile data and try again."; break;
        case 414: title = "That link is too long"; bgc = "bg2"; icon = "warn"; shown = "414";
            msg = "The address you used is too long for us to read."; tip = "Please go back to the shop and use the menu or search box instead."; break;
        case 415: title = "File type not supported"; bgc = "bg2"; icon = "warn"; shown = "415";
            msg = "We cannot use that type of file."; tip = "For pictures please use JPG, PNG or WEBP files."; break;
        case 429: title = "Slow down a little"; bgc = "bg2"; icon = "clock"; shown = "429";
            msg = "Too many requests were sent in a short time."; tip = "Please wait a minute and try again."; break;
        case 502: case 504: title = "Connection problem"; bgc = "bg9"; icon = "wrench"; shown = String.valueOf(code);
            msg = "Part of our system did not answer in time. This is on our side."; tip = "Please wait a minute and refresh the page."; break;
        case 503: title = "We'll be right back"; bgc = "bg9"; icon = "wrench"; shown = "503";
            msg = "Balboy is taking a short break for maintenance or is very busy."; tip = "Please try again in a few minutes."; break;
        default: title = "Something went wrong"; bgc = "bg6"; icon = "wrench"; shown = "500";
            msg = "Sorry, something went wrong on our side. It is not your fault and your information is safe.";
            tip = "Please try again in a moment. If it keeps happening, contact us and tell us what you were doing.";
    }
    boolean staff = me != null && "ADMIN".equals(me.getRole());
    String reqUri = (String) request.getAttribute("jakarta.servlet.error.request_uri");
%><!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title><%= shown.isEmpty() ? "" : shown + " - " %><%= title %> - Balboy</title>
    <link rel="stylesheet" href="<%= ctx %>/css/newcss.css">
</head>
<body class="bgimg <%= bgc %> auth-page">
    <div class="err-box">
        <div class="err-icon">
        <% String sv = "viewBox=\"0 0 24 24\" width=\"76\" height=\"76\" fill=\"none\" stroke=\"#FF6B35\" stroke-width=\"1.6\" stroke-linecap=\"round\" stroke-linejoin=\"round\""; %>
        <% if ("compass".equals(icon)) { %><svg <%= sv %>><circle cx="12" cy="12" r="10"/><polygon points="16.2 7.8 14.1 14.1 7.8 16.2 9.9 9.9 16.2 7.8"/></svg>
        <% } else if ("lock".equals(icon)) { %><svg <%= sv %>><rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/></svg>
        <% } else if ("wrench".equals(icon)) { %><svg <%= sv %>><path d="M14.7 6.3a4 4 0 0 0-5.4 5.4L3 18l3 3 6.3-6.3a4 4 0 0 0 5.4-5.4l-2.8 2.8-2.4-.6-.6-2.4z"/></svg>
        <% } else if ("stop".equals(icon)) { %><svg <%= sv %>><circle cx="12" cy="12" r="10"/><line x1="8" y1="8" x2="16" y2="16"/><line x1="16" y1="8" x2="8" y2="16"/></svg>
        <% } else if ("clock".equals(icon)) { %><svg <%= sv %>><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
        <% } else { %><svg <%= sv %>><path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>
        <% } %>
        </div>
        <% if (!shown.isEmpty()) { %><div class="err-code"><%= shown %></div><% } %>
        <h1><%= title %></h1>
        <p><%= msg %></p>
        <p class="err-tip"><%= tip %></p>
        <div class="err-actions">
            <% if (again != null) { %><a class="btn btn-orange" href="<%= ctx %><%= again %>"><%= againLabel %></a><% } %>
            <a class="btn <%= again == null ? "btn-orange" : "" %>" href="<%= ctx %>/index.jsp">Back to shop</a>
            <a class="btn btn-light" href="javascript:history.back()">Go back</a>
            <a class="btn btn-light" href="<%= ctx %>/page.jsp?slug=contact-us">Contact us</a>
        </div>
        <% if (staff) { %>
        <details class="err-staff"><summary>Staff only: technical details</summary>
            <p><a href="<%= ctx %>/admin/dashboard.jsp">Open the admin dashboard</a></p>
            <p><strong>Page:</strong> <%= Util.h(reqUri) %></p>
            <% if (ex != null) { %><p><strong>Error:</strong> <%= Util.h(ex.getClass().getSimpleName()) %> - <%= Util.h(ex.getMessage()) %></p><% } %>
            <p class="muted">The full details are in the GlassFish server log (look for the line that starts with the date and the word SEVERE or [Checkout]).</p>
        </details>
        <% } else { %>
        <div class="err-links">
            <a href="<%= ctx %>/index.jsp?new=1">New in</a><a href="<%= ctx %>/index.jsp?dept=Mens">Mens</a><a href="<%= ctx %>/index.jsp?dept=Ladies">Ladies</a>
            <a href="<%= ctx %>/index.jsp?dept=Boys">Boys</a><a href="<%= ctx %>/index.jsp?dept=Girls">Girls</a><a href="<%= ctx %>/page.jsp?slug=faqs">FAQ's</a>
        </div>
        <% } %>
        <img class="err-logo" src="<%= ctx %>/img/balboy-logo-transparent-dark-text.png" alt="Balboy">
    </div>
</body>
</html>
