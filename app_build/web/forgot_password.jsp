<% String error = request.getParameter("error"); %><!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Reset password - Balboy</title>
    <link rel="stylesheet" href="<%= ctx %>/css/newcss.css">
</head>
<body class="bgimg <%= Util.bg("/forgot_password.jsp") %> auth-page">
    <div class="auth-box">
        <a href="<%= ctx %>/index.jsp" class="auth-logo"><img src="<%= ctx %>/img/balboy-logo-transparent-dark-text.png" alt="Balboy"></a>
        <h2>Reset password</h2>
        <p class="muted">Enter your e-mail and a new password.</p>
        <% if ("Mismatch".equals(error)) { %><p class="error">Passwords do not match!</p><% } %>
        <% if ("TooShort".equals(error)) { %><p class="error">Password must be at least 6 characters.</p><% } %>
        <% if ("EmailNotFound".equals(error)) { %><p class="error">Email address not found.</p><% } %>
        <form action="<%= ctx %>/ForgotPasswordServlet" method="POST" autocomplete="off">
            <input type="email" name="email" placeholder="Registered email" required autocomplete="off" readonly onfocus="this.removeAttribute('readonly')">
            <input type="password" name="newPassword" placeholder="New password" required autocomplete="new-password" readonly onfocus="this.removeAttribute('readonly')">
            <input type="password" name="confirmPassword" placeholder="Confirm new password" required autocomplete="new-password" readonly onfocus="this.removeAttribute('readonly')">
            <button type="submit" class="btn btn-block">Reset password</button>
        </form>
        <div class="auth-links"><a href="<%= ctx %>/login.jsp">Back to sign in</a><a href="<%= ctx %>/register.jsp">Create an account</a></div>
    </div>
</body>
</html>
