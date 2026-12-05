<%
    String pageTitle = "Your Cart";
    List<CartDAO.Line> lines = CartService.lines(session, me);
    double sum = 0;
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container-wide">
    <div class="product-header"><h1>Your Cart</h1></div>
<% if (lines.isEmpty()) { %>
    <p class="muted">Your cart is empty.</p><p><a class="btn" href="<%= ctx %>/index.jsp">Continue shopping</a></p>
<% } else { %>
    <div class="table-wrap"><table class="tbl">
        <tr><th></th><th>Product</th><th>Price</th><th>Qty</th><th>Total</th><th></th></tr>
        <% for (CartDAO.Line l : lines) { sum += l.total(); %>
        <tr>
            <td><a href="<%= ctx %>/product.jsp?id=<%= l.productId %>"><img class="cart-img" src="<%= Util.imgUrl(ctx, l.imageId) %>" alt=""></a></td>
            <td><a href="<%= ctx %>/product.jsp?id=<%= l.productId %>"><strong><%= Util.h(l.name) %></strong></a><br>
                <span class="muted"><%= Util.isEmpty(l.size) ? "" : "Size " + Util.h(Util.sizeLabel(l.size)) %><%= !Util.isEmpty(l.size) && !Util.isEmpty(l.color) ? " &middot; " : "" %><%= Util.isEmpty(l.color) ? "" : Util.h(Util.title(l.color)) %></span></td>
            <td><%= Util.money(l.price) %></td>
            <td><input type="number" class="qty-in" min="1" max="20" value="<%= l.qty %>" onchange="cartAct('update',<%= l.itemId %>,this.value)"></td>
            <td><%= Util.money(l.total()) %></td>
            <td><button type="button" class="link-btn" onclick="cartAct('remove',<%= l.itemId %>,0)">Remove</button></td>
        </tr>
        <% } %>
    </table></div>
    <div class="cart-total">
        <div>Total (incl. VAT): <strong><%= Util.money(sum) %></strong></div>
        <% if (me == null) { %>
            <a class="btn" href="<%= ctx %>/login.jsp?msg=SignInToPay&next=checkout.jsp">Sign in to pay</a>
            <a class="btn btn-orange" href="<%= ctx %>/register.jsp?next=checkout.jsp">Create account</a>
        <% } else { %>
            <a class="btn btn-orange" href="<%= ctx %>/checkout.jsp">Proceed to payment</a>
        <% } %>
    </div>
    <% if (me == null) { %><p class="muted right">You can keep shopping without an account. We only ask you to sign in or create an account when you pay &ndash; your cart will be kept.</p><% } %>
<script>
function cartAct(a,id,q){fetch('<%= ctx %>/cart',{method:'POST',credentials:'same-origin',body:new URLSearchParams({action:a,itemId:id,qty:q})}).then(function(){location.reload();});}
</script>
<% } %>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
