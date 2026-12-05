<% String pageTitle = "Messages"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<%
    MessageDAO mdao = new MessageDAO();
    int mid = Util.intOr(request.getParameter("id"), 0);
    MessageDAO.Msg cur = mid > 0 ? mdao.get(mid) : null;
    if (cur != null) { mdao.markRead(mid); }
    List<MessageDAO.Msg> msgs = mdao.all();
%>
<h1>Customer messages</h1>
<% if (cur != null) { %>
<div class="panel">
    <h3>Message from <%= Util.h(cur.name) %> &lt;<%= Util.h(cur.email) %>&gt;</h3>
    <p class="muted"><%= Util.date(cur.at) %></p>
    <p class="msg-body"><%= Util.h(cur.body).replace("\n", "<br>") %></p>
    <% if (cur.reply != null) { %>
    <div class="reply-box"><strong>Your reply</strong> <span class="muted">(<%= Util.h(cur.repliedBy) %>, <%= Util.date(cur.repliedAt) %>)</span><br><%= Util.h(cur.reply).replace("\n", "<br>") %></div>
    <% } %>
    <form method="POST" action="<%= ctx %>/admin/do/message-reply">
        <input type="hidden" name="id" value="<%= cur.id %>">
        <label><%= cur.reply == null ? "Reply to customer" : "Send another reply" %> (sent to <%= Util.h(cur.email) %>)</label>
        <textarea name="reply" rows="5" required maxlength="2000"></textarea>
        <p><button class="btn">Send reply</button></p>
    </form>
</div>
<% } %>
<table class="tbl"><tr><th>#</th><th>Date &amp; time</th><th>From</th><th>Message</th><th>Status</th><th></th></tr>
<% for (MessageDAO.Msg m : msgs) { %>
<tr class="<%= "NEW".equals(m.status) ? "unread" : "" %>"><td><%= m.id %></td><td class="nowrap"><%= Util.date(m.at) %></td><td><%= Util.h(m.name) %><br><span class="muted"><%= Util.h(m.email) %></span></td>
<td><%= Util.h(m.body.length() > 90 ? m.body.substring(0, 90) + "..." : m.body) %></td><td><span class="status s-<%= Util.h(m.status) %>"><%= Util.h(m.status) %></span></td>
<td><a class="btn btn-sm" href="?id=<%= m.id %>">Open / Reply</a></td></tr>
<% } if (msgs.isEmpty()) { %><tr><td colspan="6" class="muted">No messages yet.</td></tr><% } %>
</table>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
