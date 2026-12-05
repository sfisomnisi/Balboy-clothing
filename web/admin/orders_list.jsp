<%
    if (me == null || !"ADMIN".equals(me.getRole())) { response.sendError(403); return; }
    response.setHeader("Cache-Control", "no-store");
    List<OrderDAO.Order> olist = new OrderDAO().all();
    String openId = request.getParameter("open") != null ? request.getParameter("open") : request.getParameter("q");
%>
<% if (olist.isEmpty()) { %><p class="muted" id="noOrders">No orders yet.</p><% } %>
<% for (OrderDAO.Order o : olist) {
       int pieces = 0; for (OrderDAO.Item i : o.items) pieces += i.qty; %>
<details class="panel order fold" data-id="<%= o.id %>" <%= String.valueOf(o.id).equals(openId) ? "open" : "" %>>
    <summary>
        <span class="chev" aria-hidden="true"></span>
        <span class="fold-main"><strong>Order #<%= o.id %></strong><small class="muted"><%= Util.date(o.date) %></small></span>
        <span class="fold-cust"><%= Util.h(o.fullName) %><small class="muted"><%= Util.h(o.email) %></small></span>
        <span class="thumbs"><% int shown = 0; for (OrderDAO.Item i : o.items) { if (shown++ >= 4) break; %><img src="<%= Util.imgUrl(ctx, i.imageId) %>" alt=""><% } %><small class="muted"><%= pieces %> item<%= pieces == 1 ? "" : "s" %></small></span>
        <span class="status s-<%= Util.h(o.status) %>"><%= Util.h(OrderDAO.label(o.status)) %></span>
        <strong class="fold-total"><%= Util.money(o.total) %></strong>
    </summary>
    <div class="fold-body">
        <p><a class="btn btn-sm" href="<%= ctx %>/receipt.jsp?id=<%= o.id %>" target="_blank">Receipt / Invoice <%= Util.h(o.invoiceNo) %></a></p>
        <div class="two">
            <div><strong>Customer</strong><br><%= Util.h(o.fullName) %><br><%= Util.h(o.email) %><br><%= Util.h(o.mobile) %><br><%= Util.h(o.address) %>, <%= Util.h(o.city) %> <%= Util.h(o.postal) %></div>
            <div><strong>Payment</strong><br><%= Util.h(o.payment) %><%= Util.isEmpty(o.last4) ? "" : " &middot; card ending " + Util.h(o.last4) %> &middot; <%= Util.money(o.total) %>
                <form method="POST" action="<%= ctx %>/admin/do/order-status" class="inline-form">
                    <input type="hidden" name="orderId" value="<%= o.id %>">
                    <select name="status"><% for (String st : OrderDAO.STATUSES) { %><option value="<%= st %>" <%= st.equals(o.status) ? "selected" : "" %>><%= OrderDAO.label(st) %></option><% } %></select>
                    <input name="note" placeholder="Note for the customer (optional)" maxlength="250">
                    <button class="btn btn-sm">Update &amp; e-mail customer</button>
                </form></div>
        </div>
        <div class="table-wrap"><table class="tbl"><tr><th>Item</th><th>Size</th><th>Colour</th><th>Qty</th><th>Price</th></tr>
        <% for (OrderDAO.Item i : o.items) { %><tr><td><span class="sum-item"><img class="sum-img" src="<%= Util.imgUrl(ctx, i.imageId) %>" alt=""><span><%= Util.h(i.name) %></span></span></td><td><%= Util.h(Util.sizeLabel(i.size)) %></td><td><%= Util.h(Util.title(i.color)) %></td><td><%= i.qty %></td><td><%= Util.money(i.price) %></td></tr><% } %>
        </table></div>
        <details class="history"><summary>Tracking history (<%= o.events.size() %>)</summary>
            <% for (OrderDAO.Event ev : o.events) { %><div class="ev"><strong><%= Util.h(OrderDAO.label(ev.status)) %></strong> &middot; <%= Util.date(ev.at) %> &middot; <%= Util.h(ev.by) %><br><span class="muted"><%= Util.h(ev.note) %></span></div><% } %>
        </details>
    </div>
</details>
<% } %>
