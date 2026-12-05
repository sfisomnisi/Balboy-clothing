<%
    String error = request.getParameter("error"), next = request.getParameter("next");
    String nq = Util.isEmpty(next) ? "" : "?next=" + Util.enc(next);
%><!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Create account - Balboy</title>
    <link rel="stylesheet" href="<%= ctx %>/css/newcss.css">
</head>
<body class="bgimg <%= Util.bg("/register.jsp") %> auth-page">
    <div class="auth-box">
        <a href="<%= ctx %>/index.jsp" class="auth-logo"><img src="<%= ctx %>/img/balboy-logo-transparent-dark-text.png" alt="Balboy"></a>
        <h2>Create your account</h2>
        <p class="muted">Join the Balboy fam</p>
        <% if ("PasswordsDoNotMatch".equals(error)) { %><p class="error">Passwords do not match!</p><% } %>
        <% if ("TooShort".equals(error)) { %><p class="error">Password must be at least 6 characters.</p><% } %>
        <% if ("Failed".equals(error)) { %><p class="error">That e-mail already has an account, or registration failed.</p><% } %>
        <form action="<%= ctx %>/RegisterServlet" method="POST" autocomplete="off">
            <input type="hidden" name="next" value="<%= Util.h(next) %>">
            <div class="two"><input type="text" name="firstName" placeholder="First name" required autocomplete="off" readonly onfocus="this.removeAttribute('readonly')"><input type="text" name="surname" placeholder="Surname" required autocomplete="off" readonly onfocus="this.removeAttribute('readonly')"></div>
            <input type="email" name="email" placeholder="Email address" required autocomplete="off" readonly onfocus="this.removeAttribute('readonly')">
            <input type="tel" name="mobile" placeholder="Mobile (optional)">
            <input type="password" name="password" placeholder="Password (6+ characters)" required autocomplete="new-password" readonly onfocus="this.removeAttribute('readonly')">
            <input type="password" name="confirmPassword" placeholder="Confirm password" required autocomplete="new-password" readonly onfocus="this.removeAttribute('readonly')">
            <button type="submit" class="btn btn-block">Sign up</button>
        </form>
        <div class="auth-links">
            <a href="<%= ctx %>/login.jsp<%= nq %>">Already have an account? Sign in</a>
        </div>
        <a class="auth-back" href="<%= ctx %>/index.jsp">&larr; Back to shop</a>
    </div>
</body>
</html>
