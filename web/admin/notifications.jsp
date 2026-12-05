<% String pageTitle = "Notifications"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<% List<NotifyDAO.N> ns = ndao.recent(); %>
<div class="product-header"><h1>Notifications <span class="live"><i></i> live</span></h1>
<form method="POST" action="<%= ctx %>/admin/do/notif-readall"><button class="btn btn-sm">Mark all as read</button></form></div>
<p class="muted">Orders, payments, messages, e-mails, staff changes and security events. While this page is open new items appear here by themselves, and there is no pop-up or number on the bell.</p>
<div class="table-wrap">
<table class="tbl" id="notifTbl"><tr><th>Date &amp; time</th><th>Type</th><th>What happened</th><th></th></tr>
<% for (NotifyDAO.N n : ns) { %>
<tr class="<%= n.read ? "" : "unread" %>"><td class="nowrap"><%= Util.date(n.at) %></td><td><span class="status k-<%= Util.h(n.kind) %>"><%= Util.h(n.kind) %></span></td>
<td><strong><%= Util.h(n.title) %></strong><br><span class="muted"><%= Util.h(n.body) %></span></td>
<td><% if (n.link != null) { %><a class="btn btn-sm" href="<%= ctx %>/admin/<%= Util.h(n.link) %>">Open</a><% } %></td></tr>
<% } if (ns.isEmpty()) { %><tr id="notifEmpty"><td colspan="4" class="muted">Nothing yet.</td></tr><% } %>
</table>
</div>
<script>
window.balboyOnNotify=function(items){
  var t=document.getElementById('notifTbl'),e=document.getElementById('notifEmpty');if(e)e.remove();
  items.forEach(function(n){
    var r=t.insertRow(1);r.className='flash';
    var c1=r.insertCell(),c2=r.insertCell(),c3=r.insertCell(),c4=r.insertCell();
    c1.className='nowrap';c1.textContent=n.time;
    var s=document.createElement('span');s.className='status k-'+n.kind;s.textContent=n.kind;c2.appendChild(s);
    var b=document.createElement('strong');b.textContent=n.title;var m=document.createElement('span');m.className='muted';m.textContent=n.body||'';
    c3.appendChild(b);c3.appendChild(document.createElement('br'));c3.appendChild(m);
    if(n.link){var a=document.createElement('a');a.className='btn btn-sm';a.textContent='Open';a.href='<%= ctx %>/admin/'+n.link;c4.appendChild(a);}
  });
};
</script>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
