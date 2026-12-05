<%
    String err = request.getParameter("error"), msg = request.getParameter("msg"), next = request.getParameter("next");
    String nq = Util.isEmpty(next) ? "" : "?next=" + Util.enc(next);
%><!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Sign in - Balboy</title>
    <link rel="stylesheet" href="<%= ctx %>/css/newcss.css">
</head>
<body class="bgimg <%= Util.bg("/login.jsp") %> auth-page">
    <div class="auth-box">
        <a href="<%= ctx %>/index.jsp" class="auth-logo"><img src="<%= ctx %>/img/balboy-logo-transparent-dark-text.png" alt="Balboy"></a>
        <h2>Welcome back</h2>
        <p class="muted">Sign in to your Balboy account</p>
        <% if ("InvalidCredentials".equals(err)) { %><p class="error">Invalid e-mail or password.</p><% } %>
        <% if ("AdminOnly".equals(err)) { %><p class="error">Admin access only. Please sign in with an admin account.</p><% } %>
        <% if ("SessionExpired".equals(msg)) { %><p class="notice">Your session ended for your safety. Please sign in again.</p><% } %>
        <% if ("Registered".equals(msg)) { %><p class="success">Account created. Please sign in.</p><% } %>
        <% if ("PasswordResetSuccess".equals(msg)) { %><p class="success">Password updated. Please sign in.</p><% } %>
        <% if ("SignInToPay".equals(msg)) { %><p class="notice">Please sign in or create an account to complete your payment. Your cart is saved.</p><% } %>
        <form action="<%= ctx %>/LoginServlet" method="POST" autocomplete="off">
            <input type="hidden" name="next" value="<%= Util.h(next) %>">
            <div class="email-wrap">
                <input type="email" id="loginEmail" name="email" placeholder="Email address" required autocomplete="off" autocapitalize="none" spellcheck="false">
                <div id="emailSugg" class="email-sugg" role="listbox"></div>
            </div>
            <input type="password" name="password" placeholder="Password" required autocomplete="new-password" readonly onfocus="this.removeAttribute('readonly')">
            <button type="submit" class="btn btn-block">Sign in</button>
        </form>
        <div class="auth-links">
            <a href="<%= ctx %>/forgot_password.jsp">Forgot password?</a>
            <a href="<%= ctx %>/register.jsp<%= nq %>">Create an account</a>
        </div>
        <a class="auth-back" href="<%= ctx %>/index.jsp">&larr; Back to shop</a>
    </div>
<script>
// Shows the e-mail addresses that were used to sign in on this device before (stored only in this browser).
(function(){
  var KEY='balboyEmails', inp=document.getElementById('loginEmail'), box=document.getElementById('emailSugg');
  function load(){try{var l=JSON.parse(localStorage.getItem(KEY)||'[]');return Array.isArray(l)?l:[];}catch(e){return [];}}
  function render(){
    var q=inp.value.trim().toLowerCase(), all=load();
    var list=all.filter(function(e){return !q||e.indexOf(q)>-1;});
    box.textContent='';
    if(!all.length){box.style.display='none';return;}
    var h=document.createElement('div');h.className='es-head';h.textContent='Previously used';box.appendChild(h);
    list.forEach(function(e){
      var d=document.createElement('div');d.className='es-item';d.setAttribute('role','option');d.textContent=e;
      d.addEventListener('mousedown',function(ev){ev.preventDefault();inp.value=e;box.style.display='none';var p=document.querySelector('input[name=password]');if(p)p.focus();});
      d.addEventListener('touchstart',function(){inp.value=e;box.style.display='none';var p=document.querySelector('input[name=password]');if(p)setTimeout(function(){p.focus();},50);},{passive:true});
      box.appendChild(d);
    });
    var c=document.createElement('div');c.className='es-clear';c.textContent='Forget saved e-mails on this device';
    c.addEventListener('mousedown',function(ev){ev.preventDefault();try{localStorage.removeItem(KEY);}catch(e){}box.style.display='none';});
    box.appendChild(c);
    box.style.display=list.length?'block':'none';
  }
  inp.addEventListener('focus',render);inp.addEventListener('click',render);inp.addEventListener('input',render);
  inp.addEventListener('blur',function(){setTimeout(function(){box.style.display='none';},150);});
  inp.addEventListener('keydown',function(e){if(e.key==='Escape')box.style.display='none';});
})();
</script>
</body>
</html>
