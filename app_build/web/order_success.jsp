<%
    String pageTitle = "Order placed";
    int oid = Util.intOr(request.getParameter("id"), 0);
    OrderDAO.Order ord = (me != null && oid > 0) ? new OrderDAO().get(oid) : null;
    if (ord != null && ord.userId != me.getUserId()) ord = null;
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container-wide center">
    <h1>Thank you for your order!</h1>
    <% if (ord != null) { %>
    <p>Your order number is <strong>#<%= ord.id %></strong> &middot; Tax invoice <strong><%= Util.h(ord.invoiceNo) %></strong></p>
    <p>We received your payment of <strong><%= Util.money(ord.total) %></strong> (<%= Util.h(ord.payment) %>).</p>
    <p>Your order is <strong>waiting for approval</strong> by our support team. We e-mailed you a confirmation and will e-mail you again when it is approved and when it is on its way.</p>
    <p>
        <a class="btn btn-orange" href="<%= ctx %>/receipt.jsp?id=<%= ord.id %>" target="_blank">View / print receipt</a>
        <a class="btn" href="<%= ctx %>/my_orders.jsp">Track my order</a>
        <a class="btn btn-light" href="<%= ctx %>/index.jsp">Keep shopping</a>
    </p>
    <% } else { %><p><a class="btn" href="<%= ctx %>/my_orders.jsp">View my orders</a></p><% } %>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
