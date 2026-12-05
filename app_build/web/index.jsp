<% String pageTitle = "Wear Your Move"; %>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<%
    ProductDAO pdao = new ProductDAO();
    boolean filtered = !Util.isEmpty(fq) || fDept != null || fCat != null || fSize != null || fColor != null || fMin != null || fMax != null || fNew;
    final int PER_PAGE = 12;
    int pg = Math.max(1, Util.intOr(request.getParameter("p"), 1));
    String base = ctx + "/index.jsp?" + Util.qsExcept(request.getParameterMap(), "p");
%>
<% if (!filtered) { %>
<section class="hero">
    <div class="hero-text">
        <h1>Wear Your Move.</h1>
        <p>Smart. African. Ambitious. Streetwear made for the city.</p>
        <a class="btn btn-orange" href="#products">Shop Now</a>
    </div>
</section>
<% } %>
<div class="container-wide" id="products">
    <div class="quick-links">
        <span>Departments:</span>
        <% for (String d : Util.DEPARTMENTS) { %><a href="<%= ctx %>/index.jsp?dept=<%= d %>"><%= d %></a><% } %>
    </div>
    <div class="quick-links">
        <span>Categories:</span>
        <% for (String d : Util.CATEGORIES) { %><a href="<%= ctx %>/index.jsp?cat=<%= Util.enc(d) %>"><%= d %></a><% } %>
    </div>
<%
    if (filtered) {
        List<Product> list = pdao.search(fq, fDept, fCat, fSize, fColor, fMin, fMax, fNew ? Boolean.TRUE : null, 0);
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        pg = Math.min(pg, pages);
        List<Product> slice = list.subList((pg - 1) * PER_PAGE, Math.min(list.size(), pg * PER_PAGE));
%>
    <div class="product-header">
        <h1><%= fNew ? "New Arrivals" : "Results" %> (<%= list.size() %>)</h1>
        <a href="<%= ctx %>/index.jsp" class="btn btn-light">Clear filters</a>
    </div>
    <% if (list.isEmpty()) { %><p class="muted">No products match your search. Try fewer filters.</p><% } %>
    <div class="product-grid"><% for (Product p : slice) out.print(Util.card(p, ctx)); %></div>
    <%= Util.pager(base, pg, pages) %>
<%
    } else {
        List<Product> all = pdao.all();
        List<Product> news = new ArrayList<>(), rest = new ArrayList<>();
        for (Product p : all) { if (p.isNew) news.add(p); else rest.add(p); }
        if (all.isEmpty()) {
%>
    <div class="product-header"><h1>New Arrivals</h1></div>
    <p class="muted">No products yet. Check back soon!</p>
<%      } %>
<%      if (!news.isEmpty()) { %>
    <div class="product-header"><h1>New Arrivals</h1><a href="<%= ctx %>/index.jsp?new=1" class="btn btn-light">View all new</a></div>
    <div class="product-grid"><% for (int i = 0; i < Math.min(8, news.size()); i++) out.print(Util.card(news.get(i), ctx)); %></div>
<%      } %>
<%      if (!rest.isEmpty()) {
            int pages = Math.max(1, (rest.size() + PER_PAGE - 1) / PER_PAGE);
            pg = Math.min(pg, pages);
            List<Product> slice = rest.subList((pg - 1) * PER_PAGE, Math.min(rest.size(), pg * PER_PAGE)); %>
    <div class="product-header section-gap"><h1><%= news.isEmpty() ? "All Products" : "More Products" %></h1></div>
    <div class="product-grid"><% for (Product p : slice) out.print(Util.card(p, ctx)); %></div>
    <%= Util.pager(base, pg, pages) %>
<%      } %>
<%  } %>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
