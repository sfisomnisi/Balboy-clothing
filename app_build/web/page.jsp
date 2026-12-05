<%
    // The Contact us form posts back to this page (works with any web.xml).
    if ("POST".equalsIgnoreCase(request.getMethod())) {
        boolean saved = false;
        try { saved = com.balboy.servlet.ContactServlet.submit(request); } catch (Exception ex) { ex.printStackTrace(); }
        response.sendRedirect(request.getContextPath() + "/page.jsp?slug=contact-us&sent=" + (saved ? "1" : "0"));
        return;
    }
    SiteDAO.Page pg = new SiteDAO().page(request.getParameter("slug") == null ? "" : request.getParameter("slug"));
    String pageTitle = pg == null ? "Page not found" : pg.title;
    String sent = request.getParameter("sent");
    boolean isContact = pg != null && "contact-us".equals(pg.slug) && !pg.content.toLowerCase().contains("<form");
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="page-hero"><h1><%= Util.h(pageTitle) %></h1></div>
<div class="container-wide content-page <%= isContact ? "wide" : "" %>">
<% if ("1".equals(sent)) { %><div class="alert ok"><strong>Thank you!</strong> Your message was sent to our team. We will reply to the e-mail address you gave us, and a confirmation is on its way to your inbox.</div><% } else if ("0".equals(sent)) { %><div class="alert bad">Your message was not sent. Please fill in your name, a valid e-mail address and a message, then try again.</div><% } %>
<% if (pg == null) { %><p>That page does not exist. <a href="<%= ctx %>/index.jsp">Back to shop</a></p>
<% } else { %><div class="rich"><%= pg.content %></div><% } %>
<% if (isContact) { %>
<form class="panel contact-form" method="POST" action="<%= ctx %>/page.jsp?slug=contact-us">
    <div class="two">
        <div><label for="cName">Your name</label><input id="cName" name="name" required maxlength="100" autocomplete="name" value="<%= me == null ? "" : Util.h(me.getFullName()) %>"></div>
        <div><label for="cEmail">Your e-mail (we reply here)</label><input id="cEmail" type="email" name="email" required maxlength="150" autocomplete="email" value="<%= me == null ? "" : Util.h(me.getEmail()) %>"></div>
    </div>
    <label for="cTopic">What is it about?</label>
    <select id="cTopic" name="topic"><option>Order support</option><option>Deliveries &amp; tracking</option><option selected>General enquiry</option></select>
    <label for="cMsg">Your message</label>
    <textarea id="cMsg" name="message" rows="6" required maxlength="1900" placeholder="Tell us how we can help. If it is about an order, please include the order number."></textarea>
    <div class="hp" aria-hidden="true"><label>Leave this empty<input name="website" tabindex="-1" autocomplete="off"></label></div>
    <p><button class="btn" type="submit">Send message</button></p>
</form>
<% } %>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
