<% String pageTitle = "Customers"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<% List<User> cs = new UserDAO().byRole("CUSTOMER"); %>
<h1>Customers (<%= cs.size() %>)</h1>
<p class="muted">Saved details are used to pre-fill the checkout for the customer's next order.</p>
<table class="tbl"><tr><th>#</th><th>Name</th><th>E-mail</th><th>Mobile</th><th>Saved address</th></tr>
<% for (User c : cs) { %>
<tr><td><%= c.getUserId() %></td><td><%= Util.h(c.getFullName()) %></td><td><%= Util.h(c.getEmail()) %></td><td><%= Util.h(c.getMobile()) %></td>
<td><%= Util.h(c.getAddress()) %><%= Util.isEmpty(c.getCity()) ? "" : ", " + Util.h(c.getCity()) %> <%= Util.h(c.getPostalCode()) %></td></tr>
<% } if (cs.isEmpty()) { %><tr><td colspan="5" class="muted">No customers yet.</td></tr><% } %>
</table>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
