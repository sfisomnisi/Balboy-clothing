<% String pageTitle = "Employees"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<% List<User> admins = new UserDAO().byRole("ADMIN"); %>
<h1>Employees (admin users)</h1>
<table class="tbl"><tr><th>Name</th><th>Email</th><th>Mobile</th><th></th></tr>
<% for (User a : admins) { %>
<tr><td><%= Util.h(a.getFirstName()) %> <%= Util.h(a.getSurname()) %></td><td><%= Util.h(a.getEmail()) %></td><td><%= Util.h(a.getMobile()) %></td>
<td><% if (a.getUserId() != me.getUserId()) { %><form method="POST" action="<%= ctx %>/admin/do/employee-remove" onsubmit="return confirm('Remove admin access?')"><input type="hidden" name="userId" value="<%= a.getUserId() %>"><button class="btn btn-sm btn-danger">Remove access</button></form><% } else { %><span class="muted">you</span><% } %></td></tr>
<% } %></table>
<h2>Add new employee</h2>
<form class="panel form-wide" method="POST" action="<%= ctx %>/admin/do/employee-add">
    <div class="two"><div><label>First name</label><input name="firstName" required></div><div><label>Surname</label><input name="surname"></div></div>
    <div class="two"><div><label>Email</label><input type="email" name="email" required></div><div><label>Mobile</label><input name="mobile"></div></div>
    <label>Temporary password (6+ characters)</label><input type="password" name="password" required minlength="6">
    <p class="muted">If the e-mail already belongs to a customer, that account is promoted to admin.</p>
    <button class="btn">Add employee</button>
</form>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
