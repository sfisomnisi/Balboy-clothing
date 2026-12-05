<% String pageTitle = "Products"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<% List<Product> plist = new ProductDAO().all(); %>
<div class="product-header"><h1>Products (<%= plist.size() %>)</h1><a class="btn" href="<%= ctx %>/admin/product_form.jsp">+ Add Product</a></div>
<div class="table-wrap"><table class="tbl">
<tr><th></th><th>Name</th><th>Listing</th><th>Department</th><th>Category</th><th>Price</th><th>Sizes</th><th>Colours</th><th>Added</th><th></th></tr>
<% for (Product p : plist) { %>
<tr>
    <td><img class="cart-img" src="<%= Util.imgUrl(ctx, p.mainImage) %>" alt=""></td>
    <td><a href="<%= ctx %>/product.jsp?id=<%= p.id %>" target="_blank"><%= Util.h(p.name) %></a><br><span class="muted"><%= Util.h(p.sku) %></span></td>
    <td><%= p.isNew ? "<span class=\"status s-NEW\">NEW</span>" : "General" %></td>
    <td><%= Util.h(p.department) %></td><td><%= Util.h(p.category) %><%= p.audience == null ? "" : " (" + ("CHILD".equals(p.audience) ? "child" : "adult") + ")" %></td><td><%= Util.money(p.price) %></td>
    <td><% for (String sz : p.sizeList()) { %><%= Util.h(Util.sizeLabel(sz)) %> <% } %></td><td><%= Util.h(p.colors.replace(",", " ")) %></td>
    <td class="nowrap"><%= Util.date(p.createdAt) %></td>
    <td class="nowrap">
        <a class="btn btn-sm" href="<%= ctx %>/admin/product_form.jsp?id=<%= p.id %>">Edit</a>
        <form method="POST" action="<%= ctx %>/admin/do/product-delete" style="display:inline" onsubmit="return confirm('Delete this product?')">
            <input type="hidden" name="id" value="<%= p.id %>"><button class="btn btn-sm btn-danger">Delete</button></form>
    </td>
</tr>
<% } if (plist.isEmpty()) { %><tr><td colspan="10" class="muted">No products yet.</td></tr><% } %>
</table></div>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
