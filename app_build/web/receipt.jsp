<%
    if (me == null) { response.sendRedirect(ctx + "/login.jsp?next=my_orders.jsp"); return; }
    int rid = Util.intOr(request.getParameter("id"), 0);
    OrderDAO.Order r = rid > 0 ? new OrderDAO().get(rid) : null;
    boolean isAdmin = "ADMIN".equals(me.getRole());
    if (r != null && r.userId != me.getUserId() && !isAdmin) r = null;
%><!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><%= r == null ? "Receipt" : "Tax Invoice " + Util.h(r.invoiceNo) %> - Balboy</title>
<link rel="stylesheet" href="<%= ctx %>/css/newcss.css">
</head><body class="receipt-body">
<% if (r == null) { %><div class="receipt"><p>Receipt not found. <a href="<%= ctx %>/my_orders.jsp">Back</a></p></div>
<% } else { %>
<% if ("1".equals(request.getParameter("new"))) { %>
<div class="pay-ok no-print"><div class="tick">&#10003;</div><div><h2>Payment successful!</h2>
<p>Thank you, <%= Util.h(r.fullName) %>. Your order <strong>#<%= r.id %></strong> is <strong>waiting for approval</strong> by our support team. We e-mailed you a confirmation and will e-mail you again when it is approved and on its way.</p></div></div>
<% } %>
<div class="receipt-tools no-print">
    <button class="btn" onclick="window.print()">Print</button>
    <button class="btn btn-orange" onclick="window.print()">Download PDF</button>
    <a class="btn btn-light" href="<%= isAdmin ? ctx + "/admin/orders.jsp?q=" + r.id : ctx + "/my_orders.jsp" %>">Track my order</a>
    <a class="btn btn-light" href="<%= ctx %>/index.jsp">Keep shopping</a>
    <span class="muted">Tip: choose &ldquo;Save as PDF&rdquo; as the printer to download a PDF copy.</span>
</div>
<div class="receipt">
    <div class="rc-head">
        <div><img src="<%= ctx %>/img/balboy-logo-transparent-dark-text.png" height="56" alt="Balboy"><br>
            <strong>Balboy (Pty) Ltd</strong><br>12 Jan Smuts Avenue, Rosebank, Johannesburg, 2196<br>
            support@balboy.co.za &middot; 012 666 6564<br>VAT reg. no: 4123456789 <span class="muted">(demo)</span></div>
        <div class="rc-title"><h1>TAX INVOICE</h1>
            <table class="kv"><tr><td>Invoice no.</td><td><strong><%= Util.h(r.invoiceNo) %></strong></td></tr>
            <tr><td>Order no.</td><td><strong>#<%= r.id %></strong></td></tr>
            <tr><td>Date &amp; time</td><td><%= Util.date(r.date) %></td></tr>
            <tr><td>Payment</td><td><%= Util.h(r.payment) %><%= Util.isEmpty(r.last4) ? "" : " **** " + Util.h(r.last4) %></td></tr>
            <tr><td>Status</td><td><%= Util.h(OrderDAO.label(r.status)) %></td></tr></table></div>
    </div>
    <div class="rc-bill"><strong>Billed / delivered to</strong><br><%= Util.h(r.fullName) %><br><%= Util.h(r.address) %><br><%= Util.h(r.city) %> <%= Util.h(r.postal) %><br><%= Util.h(r.mobile) %> &middot; <%= Util.h(r.email) %></div>
    <table class="tbl rc-items">
        <tr><th>Description</th><th>Size / Colour</th><th class="num">Qty</th><th class="num">Unit price</th><th class="num">Amount</th></tr>
        <% for (OrderDAO.Item i : r.items) { %>
        <tr><td><span class="sum-item"><img class="sum-img" src="<%= Util.imgUrl(ctx, i.imageId) %>" alt=""><span><%= Util.h(i.name) %></span></span></td><td><%= Util.h(Util.sizeLabel(i.size)) %><%= !Util.isEmpty(i.size) && !Util.isEmpty(i.color) ? " / " : "" %><%= Util.h(Util.title(i.color)) %></td>
            <td class="num"><%= i.qty %></td><td class="num"><%= Util.money(i.price) %></td><td class="num"><%= Util.money(i.price * i.qty) %></td></tr>
        <% } %>
    </table>
    <table class="rc-totals">
        <tr><td>Subtotal (excl. VAT)</td><td class="num"><%= Util.money(r.subtotalExVat()) %></td></tr>
        <tr><td>VAT (15%)</td><td class="num"><%= Util.money(r.vat()) %></td></tr>
        <tr class="grand"><td>TOTAL PAID (ZAR)</td><td class="num"><%= Util.money(r.total) %></td></tr>
    </table>
    <p class="muted center">All amounts are in South African Rand (R) and include 15% VAT. Thank you for shopping with Balboy &ndash; Smart. African. Ambitious.</p>
    <p class="muted center"><%= isAdmin ? "Original copy &ndash; Balboy records" : "Customer copy" %></p>
</div>
<% } %>
</body></html>
