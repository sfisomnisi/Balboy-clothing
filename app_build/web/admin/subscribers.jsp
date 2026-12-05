<% String pageTitle = "Subscribers"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<% List<SiteDAO.Sub> subs = new SiteDAO().subscribers(); %>
<h1>Newsletter subscribers (<%= subs.size() %>)</h1>
<table class="tbl"><tr><th>Email</th><th>Subscribed</th></tr>
<% for (SiteDAO.Sub s : subs) { %><tr><td><%= Util.h(s.email) %></td><td><%= Util.date(s.at) %></td></tr><% } %>
<% if (subs.isEmpty()) { %><tr><td colspan="2" class="muted">Nobody has subscribed yet.</td></tr><% } %></table>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
