<% String pageTitle = "Emails"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<% List<com.balboy.util.Mailer.Mail> mails = com.balboy.util.Mailer.recent(); %>
<h1>E-mails sent to customers</h1>
<p class="muted">Every e-mail is saved here. &ldquo;Delivered&rdquo; means it was also sent through SMTP (set the SMTP_HOST, SMTP_USER and SMTP_PASS environment variables to turn that on).</p>
<table class="tbl"><tr><th>Date &amp; time</th><th>To</th><th>Subject</th><th>Delivered</th><th>Message</th></tr>
<% for (com.balboy.util.Mailer.Mail m : mails) { %>
<tr><td class="nowrap"><%= Util.date(m.at) %></td><td><%= Util.h(m.to) %></td><td><%= Util.h(m.subject) %></td><td><%= m.sent ? "Yes" : "Saved only" %></td>
<td><details><summary>Read</summary><pre class="mailbody"><%= Util.h(m.body) %></pre></details></td></tr>
<% } if (mails.isEmpty()) { %><tr><td colspan="5" class="muted">No e-mails yet.</td></tr><% } %>
</table>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
