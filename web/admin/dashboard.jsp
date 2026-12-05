<% String pageTitle = "Dashboard"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<%
    SiteDAO site = new SiteDAO(); OrderDAO odao = new OrderDAO();
    List<OrderDAO.Order> recent = odao.all();
%>
<h1>Welcome, <%= Util.h(me.getFirstName()) %></h1>
<div class="stats">
    <div class="stat"><span><%= odao.countStatus("PENDING_APPROVAL") %></span>Orders waiting approval</div>
    <div class="stat"><span><%= unreadMsgs %></span>Unread messages</div>
    <div class="stat"><span><%= site.count("ORDERS") %></span>Orders</div>
    <div class="stat"><span><%= Util.money(odao.revenue()) %></span>Revenue</div>
    <div class="stat"><span><%= site.count("PRODUCTS") %></span>Products</div>
    <div class="stat"><span><%= site.count("CUSTOMERS") %></span>Customers</div>
    <div class="stat"><span><%= site.count("SUBSCRIBERS") %></span>Subscribers</div>
</div>
<p>
    <a class="btn" href="<%= ctx %>/admin/product_form.jsp">+ Add New Product</a>
    <a class="btn" href="<%= ctx %>/admin/orders.jsp">Orders</a>
    <a class="btn" href="<%= ctx %>/admin/messages.jsp">Messages</a>
    <a class="btn" href="<%= ctx %>/admin/activity.jsp">Who is logged in</a>
</p>
<h2>Latest orders</h2>
<table class="tbl"><tr><th>#</th><th>Date &amp; time</th><th>Customer</th><th>Total</th><th>Status</th></tr>
<% int shown = 0; for (OrderDAO.Order o : recent) { if (shown++ >= 6) break; %>
<tr><td><a href="<%= ctx %>/admin/orders.jsp?q=<%= o.id %>"><%= o.id %></a></td><td><%= Util.date(o.date) %></td><td><%= Util.h(o.fullName) %> (<%= Util.h(o.email) %>)</td><td><%= Util.money(o.total) %></td><td><%= Util.h(OrderDAO.label(o.status)) %></td></tr>
<% } if (recent.isEmpty()) { %><tr><td colspan="5" class="muted">No orders yet.</td></tr><% } %>
</table>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
