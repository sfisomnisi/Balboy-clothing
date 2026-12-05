<%
    if (me == null) { response.sendRedirect(ctx + "/login.jsp?next=my_orders.jsp"); return; }
    String pageTitle = "My Orders";
    List<OrderDAO.Order> orders = new OrderDAO().forUser(me.getUserId());
    String[] steps = {"PENDING_APPROVAL", "APPROVED", "PACKED", "ON_THE_WAY", "DELIVERED"};
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container-wide">
    <div class="product-header"><h1>My Orders</h1></div>
    <% if (orders.isEmpty()) { %><p class="muted">You have not placed any orders yet.</p><% } %>
    <% for (OrderDAO.Order o : orders) {
           int reached = -1;
           for (int i = 0; i < steps.length; i++) if (steps[i].equals(o.status)) reached = i;
           if ("PAID".equals(o.status)) reached = 0; %>
    <div class="panel order">
        <div class="order-head"><strong>Order #<%= o.id %></strong><span><%= Util.date(o.date) %></span><span class="status s-<%= Util.h(o.status) %>"><%= Util.h(OrderDAO.label(o.status)) %></span><strong><%= Util.money(o.total) %></strong>
            <a class="btn btn-sm" href="<%= ctx %>/receipt.jsp?id=<%= o.id %>" target="_blank">Receipt</a></div>
        <% if (!"CANCELLED".equals(o.status)) { %>
        <ol class="track">
            <% for (int i = 0; i < steps.length; i++) { %><li class="<%= i <= reached ? "done" : "" %>"><span><%= Util.h(OrderDAO.label(steps[i])) %></span></li><% } %>
        </ol>
        <% } %>
        <% for (OrderDAO.Item i : o.items) { %>
        <div class="sum-row"><span class="sum-item"><img class="sum-img" src="<%= Util.imgUrl(ctx, i.imageId) %>" alt=""><span class="sum-name"><%= i.qty %> &times; <%= Util.h(i.name) %> <span class="muted"><%= Util.isEmpty(i.size) ? "" : "(" + Util.h(Util.sizeLabel(i.size)) %><%= Util.isEmpty(i.size) ? "" : Util.isEmpty(i.color) ? ")" : ", " + Util.h(Util.title(i.color)) + ")" %></span></span></span><span class="nowrap"><%= Util.money(i.price * i.qty) %></span></div>
        <% } %>
        <p class="muted">Paid with <%= Util.h(o.payment) %><%= Util.isEmpty(o.last4) ? "" : " ending " + Util.h(o.last4) %> &middot; Deliver to <%= Util.h(o.address) %>, <%= Util.h(o.city) %></p>
        <details class="history"><summary>Tracking history</summary>
            <% for (OrderDAO.Event ev : o.events) { %><div class="ev"><strong><%= Util.h(OrderDAO.label(ev.status)) %></strong> &middot; <%= Util.date(ev.at) %><br><span class="muted"><%= Util.h(ev.note) %></span></div><% } %>
        </details>
    </div>
    <% } %>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
