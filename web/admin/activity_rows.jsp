<%
    // Live part of the Activity page. Admin pages are protected by AdminFilter; this check is a second lock.
    if (me == null || !"ADMIN".equals(me.getRole())) { response.sendError(403); return; }
    response.setHeader("Cache-Control", "no-store");
    List<LoginLogDAO.Row> rows = new LoginLogDAO().recent();
    java.text.SimpleDateFormat dayF = new java.text.SimpleDateFormat("yyyy-MM-dd");
    dayF.setTimeZone(java.util.TimeZone.getTimeZone("Africa/Johannesburg"));
    String today = dayF.format(new java.util.Date());
    int online = 0, todayIn = 0, todayFail = 0;
    for (LoginLogDAO.Row r : rows) {
        boolean isToday = r.in != null && today.equals(dayF.format(r.in));
        if (r.failed()) { if (isToday) todayFail++; continue; }
        if (r.out == null) online++;
        if (isToday) todayIn++;
    }
%>
<div class="stats">
    <div class="stat"><span><%= online %></span>Signed in right now</div>
    <div class="stat"><span><%= todayIn %></span>Sign-ins today</div>
    <div class="stat"><span><%= todayFail %></span>Failed attempts today</div>
    <div class="stat"><span><%= rows.size() %></span>Records shown</div>
</div>
<div class="table-wrap">
<table class="tbl">
<tr><th>User</th><th>Role</th><th>Signed in</th><th>Signed out</th><th>Duration</th><th>Status</th><th>IP address</th></tr>
<%
    long nowMs = System.currentTimeMillis();
    for (LoginLogDAO.Row r : rows) {
        String dur = "";
        if (!r.failed() && r.in != null) {
            long ms = (r.out != null ? r.out.getTime() : nowMs) - r.in.getTime();
            if (ms < 0) ms = 0;
            if (ms < 60000) dur = (ms / 1000) + "." + String.format("%03d", ms % 1000) + " s";
            else { long s = ms / 1000; dur = (s / 3600) + "h " + ((s % 3600) / 60) + "m " + (s % 60) + "s"; }
            if (r.out == null) dur += " so far";
        }
        String stCls, stTxt;
        if (r.failed()) { stCls = "s-FAILED"; stTxt = "Failed sign-in"; }
        else if (r.out == null) { stCls = "s-ACTIVE"; stTxt = "Online now"; }
        else if ("TIMEOUT".equals(r.reason)) { stCls = "s-TIMEOUT"; stTxt = "Session expired"; }
        else if ("SERVER_RESTART".equals(r.reason)) { stCls = "s-TIMEOUT"; stTxt = "Server restarted"; }
        else { stCls = "s-LOGOUT"; stTxt = "Signed out"; }
%>
<tr class="<%= r.failed() ? "failrow" : "" %>"><td><strong><%= Util.h(Util.isEmpty(r.name) ? "" : r.name) %></strong><%= Util.isEmpty(r.name) ? "" : "<br>" %><span class="muted"><%= Util.h(r.email) %></span></td>
<td><%= Util.h(r.failed() ? "-" : r.role) %></td>
<td class="nowrap"><%= Util.date(r.in) %></td>
<td class="nowrap"><%= r.out == null ? "-" : Util.date(r.out) %></td>
<td class="nowrap"><%= dur %></td>
<td><span class="status <%= stCls %>"><%= stTxt %></span></td>
<td><%= Util.h(r.ip) %></td></tr>
<% } if (rows.isEmpty()) { %><tr><td colspan="7" class="muted">No activity recorded yet. Sign in and out once and it will appear here within seconds.</td></tr><% } %>
</table>
</div>
