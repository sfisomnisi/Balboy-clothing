<% String pageTitle = "Login activity"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<h1>Who logged in and out <span class="live"><i></i> live</span></h1>
<p class="muted">Every sign-in, sign-out and failed sign-in of customers, employees and support (last 500) with date, time and milliseconds, even for a visit of a few seconds. This list updates by itself every 3 seconds. &ldquo;Online now&rdquo; means the session is open; a session that is left alone ends as &ldquo;Session expired&rdquo;.</p>
<input type="search" id="actFilter" class="tfilter" placeholder="Search by name, number, e-mail, date or time...">
<div id="actLive"><jsp:include page="activity_rows.jsp" /></div>
<script>
(function(){
  var live=document.getElementById('actLive'),f=document.getElementById('actFilter');
  var q=new URLSearchParams(location.search).get('q');if(q)f.value=q;
  function apply(){var v=f.value.trim().toLowerCase();live.querySelectorAll('table.tbl tr').forEach(function(r,i){if(i===0)return;r.style.display=(!v||r.textContent.toLowerCase().indexOf(v)>-1)?'':'none';});}
  function refresh(){
    if(document.hidden)return;
    fetch('activity_rows.jsp',{credentials:'same-origin',cache:'no-store'}).then(function(r){return r.ok?r.text():null;}).then(function(h){if(h){live.innerHTML=h;apply();}}).catch(function(){});
  }
  f.addEventListener('input',apply);apply();setInterval(refresh,3000);
  document.addEventListener('visibilitychange',refresh);
})();
</script>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
