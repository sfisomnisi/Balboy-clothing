<%
    int eid = Util.intOr(request.getParameter("id"), 0);
    Product ep = eid > 0 ? new ProductDAO().get(eid) : null;
    boolean editing = ep != null;
    if (ep == null) ep = new Product();
    String pageTitle = editing ? "Edit Product" : "Add Product";
    String curCat = ep.category == null ? "Clothes" : ep.category;
%>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<h1><%= pageTitle %></h1>
<form class="panel form-wide" action="<%= ctx %>/admin/do/product-save" method="POST" enctype="multipart/form-data">
    <input type="hidden" name="id" value="<%= editing ? ep.id : "" %>">

    <label>Is this a NEW arrival or a GENERAL product? *</label>
    <div class="checks">
        <label class="opt"><input type="radio" name="listing" value="NEW" required <%= editing && ep.isNew ? "checked" : "" %>> New &ndash; show under &ldquo;New Arrivals&rdquo; at the top of the shop</label>
        <label class="opt"><input type="radio" name="listing" value="GENERAL" <%= editing && !ep.isNew ? "checked" : "" %>> General &ndash; show with all the other products</label>
    </div>

    <label>Product name</label><input name="name" required maxlength="150" value="<%= Util.h(ep.name) %>">
    <div class="two">
        <div><label>Department</label><select name="department"><% for (String d : Util.DEPARTMENTS) { %><option <%= d.equals(ep.department) ? "selected" : "" %>><%= d %></option><% } %></select></div>
        <div><label>Category</label><select name="category" id="category"><% for (String d : Util.CATEGORIES) { %><option <%= d.equals(curCat) ? "selected" : "" %>><%= d %></option><% } %></select></div>
    </div>
    <div class="two">
        <div><label>Price (R, incl. VAT)</label><input type="number" step="0.01" min="0" name="price" required value="<%= editing ? String.format(java.util.Locale.US, "%.2f", ep.price) : "" %>"></div>
        <div><label>SKU (optional - auto if empty)</label><input name="sku" maxlength="30" value="<%= Util.h(ep.sku) %>"></div>
    </div>

    <div id="audienceBox" style="display:none">
        <label>Jeans / shorts / trousers are for</label>
        <div class="checks">
            <label class="opt"><input type="radio" name="audience" value="ADULT" <%= !"CHILD".equals(ep.audience) ? "checked" : "" %>> Adult (waist 26 to 40)</label>
            <label class="opt"><input type="radio" name="audience" value="CHILD" <%= "CHILD".equals(ep.audience) ? "checked" : "" %>> Child (3-4 years to 13-14 years)</label>
        </div>
    </div>

    <label>Sizes available (tick only what is in stock - unticked sizes are hidden from customers)</label>
    <div class="size-group" id="sz-LETTER"><% for (int i = 0; i < Util.SIZES.length; i++) { %>
        <label class="opt"><input type="checkbox" name="sizes" value="<%= Util.SIZES[i] %>" <%= ep.sizeList().contains(Util.SIZES[i]) ? "checked" : "" %>> <%= Util.SIZE_NAMES[i] %> (<%= Util.SIZES[i] %>)</label><% } %></div>
    <div class="size-group" id="sz-NUMBER"><% for (String sz : Util.NUMBER_SIZES) { %>
        <label class="opt"><input type="checkbox" name="sizes" value="<%= sz %>" <%= ep.sizeList().contains(sz) ? "checked" : "" %>> <%= sz %></label><% } %></div>
    <div class="size-group" id="sz-ADULT"><% for (String sz : Util.ADULT_WAIST) { %>
        <label class="opt"><input type="checkbox" name="sizes" value="<%= sz %>" <%= ep.sizeList().contains(sz) ? "checked" : "" %>> <%= sz %></label><% } %></div>
    <div class="size-group" id="sz-CHILD"><% for (String sz : Util.CHILD_SIZES) { %>
        <label class="opt"><input type="checkbox" name="sizes" value="<%= sz %>" <%= ep.sizeList().contains(sz) ? "checked" : "" %>> <%= Util.sizeLabel(sz) %></label><% } %></div>

    <label>Colours available (separate with commas, e.g. black, white, red, orange)</label>
    <input name="colors" maxlength="200" value="<%= Util.h(String.join(", ", ep.colorList())) %>" placeholder="black, white, red, orange">
    <label>Material composition</label><input name="material" maxlength="200" value="<%= Util.h(ep.material) %>" placeholder="100% Cotton">
    <label>Description</label><textarea name="description" rows="5" maxlength="2000"><%= Util.h(ep.description) %></textarea>

    <h3>Pictures</h3>
    <p class="muted">Main image + up to 3 alternative images (max 8 MB each). <%= editing ? "Choose a file only to replace an image." : "" %></p>
    <%
        for (int slot = 0; slot <= 3; slot++) {
            int existing = 0;
            for (int k = 0; k < ep.slots.size(); k++) if (ep.slots.get(k) == slot) existing = ep.images.get(k);
    %>
    <div class="img-slot">
        <% if (existing > 0) { %><img class="cart-img" src="<%= Util.imgUrl(ctx, existing) %>" alt=""><% } %>
        <div>
            <strong><%= slot == 0 ? "Main image" + (editing ? "" : " *") : "Alternative image " + slot %></strong><br>
            <input type="file" name="image<%= slot %>" accept="image/*" <%= slot == 0 && !editing ? "required" : "" %>>
            <% if (slot > 0 && existing > 0) { %><label class="opt"><input type="checkbox" name="remove<%= slot %>" value="1"> Remove this image</label><% } %>
        </div>
    </div>
    <% } %>
    <p><button class="btn" type="submit"><%= editing ? "Save changes" : "Upload product" %></button> <a class="btn btn-light" href="<%= ctx %>/admin/products.jsp">Cancel</a></p>
</form>
<script>
var SCHEME={<% for (int i = 0; i < Util.CATEGORIES.length; i++) { %><%= i > 0 ? "," : "" %>"<%= Util.CATEGORIES[i] %>":"<%= Util.scheme(Util.CATEGORIES[i]) %>"<% } %>};
function syncSizes(){
  var scheme=SCHEME[document.getElementById('category').value]||'LETTER';
  var aud=(document.querySelector('input[name=audience]:checked')||{}).value||'ADULT';
  var show=scheme==='BOTTOM'?(aud==='CHILD'?'CHILD':'ADULT'):scheme;
  document.getElementById('audienceBox').style.display=scheme==='BOTTOM'?'block':'none';
  ['LETTER','NUMBER','ADULT','CHILD'].forEach(function(g){
    var box=document.getElementById('sz-'+g);box.style.display=(g===show)?'block':'none';
    box.querySelectorAll('input').forEach(function(i){i.disabled=(g!==show);});
  });
}
document.getElementById('category').addEventListener('change',syncSizes);
document.querySelectorAll('input[name=audience]').forEach(function(r){r.addEventListener('change',syncSizes);});
syncSizes();
</script>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
