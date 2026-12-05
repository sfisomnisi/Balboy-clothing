<%
    int pid = Util.intOr(request.getParameter("id"), 0);
    Product prod = pid > 0 ? new ProductDAO().get(pid) : null;
    String pageTitle = prod == null ? "Product not found" : prod.name;
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container-wide">
<% if (prod == null) { %>
    <p>Sorry, that product does not exist. <a href="<%= ctx %>/index.jsp">Back to shop</a></p>
<% } else {
       List<String> sizes = prod.sizeList(), colors = prod.colorList(); %>
    <p class="crumbs"><a href="<%= ctx %>/index.jsp">Home</a> / <a href="<%= ctx %>/index.jsp?dept=<%= Util.enc(prod.department) %>"><%= Util.h(prod.department) %></a> / <a href="<%= ctx %>/index.jsp?cat=<%= Util.enc(prod.category) %>"><%= Util.h(prod.category) %></a> / <%= Util.h(prod.name) %></p>
    <div class="pd">
        <div class="pd-gallery">
            <div class="pd-main">
                <img id="mainImg" src="<%= Util.imgUrl(ctx, prod.mainImage) %>" alt="<%= Util.h(prod.name) %>">
                <% if (prod.isNew) { %><span class="badge-new big">NEW</span><% } %>
                <% if (prod.images.size() > 1) { %>
                <button type="button" class="arrow left" aria-label="Previous picture" onclick="step(-1)">&lsaquo;</button>
                <button type="button" class="arrow right" aria-label="Next picture" onclick="step(1)">&rsaquo;</button>
                <% } %>
            </div>
            <% if (prod.images.size() > 1) { %>
            <div class="pd-thumbs">
                <% for (int k = 0; k < prod.images.size(); k++) { %>
                <img class="thumb <%= k == 0 ? "active" : "" %>" src="<%= Util.imgUrl(ctx, prod.images.get(k)) %>" alt="" onclick="show(<%= k %>)">
                <% } %>
            </div>
            <% } %>
        </div>
        <div class="pd-info">
            <h1><%= Util.h(prod.name) %></h1>
            <a class="brand-link" href="<%= ctx %>/index.jsp">Balboy</a>
            <div class="pd-price"><%= Util.money(prod.price) %></div>
            <div class="muted">Or 6 payments of <%= Util.money(Math.round(prod.price / 6 * 100) / 100.0) %> at 0% interest.</div>

            <% if (!colors.isEmpty()) { %>
            <div class="pd-label">Colour <strong id="colorLabel"></strong></div>
            <div class="chips" id="colorChips">
                <% for (String col : colors) { %><button type="button" class="chip" data-v="<%= Util.h(col) %>"><%= Util.h(Util.title(col)) %></button><% } %>
            </div>
            <% } %>
            <% if (!sizes.isEmpty()) { %>
            <div class="pd-label">Size<%= "CHILD".equals(prod.audience) ? " (kids)" : "ADULT".equals(prod.audience) ? " (waist)" : "" %></div>
            <div class="chips" id="sizeChips">
                <% for (String sz : sizes) { %><button type="button" class="chip" data-v="<%= Util.h(sz) %>"><%= Util.h(Util.sizeLabel(sz)) %></button><% } %>
            </div>
            <% } %>

            <div class="pd-buy">
                <input type="number" id="qty" value="1" min="1" max="20" aria-label="Quantity">
                <button type="button" class="btn-cart" id="addBtn" onclick="addToCart()">Add to cart
                    <svg width="22" height="22" fill="none" stroke="white" stroke-width="2" viewBox="0 0 24 24"><circle cx="9" cy="21" r="1"/><circle cx="20" cy="21" r="1"/><path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"/></svg>
                </button>
            </div>
            <div id="msg" class="pd-msg"></div>

            <div class="pd-desc"><%= Util.h(prod.description).replace("\n", "<br>") %></div>
            <p class="muted">SKU: <%= Util.h(prod.sku) %></p>
            <div class="pd-box">
                <h3>Product information</h3>
                <p><strong>Brand</strong><br>Balboy</p>
                <p><strong>Department</strong><br><%= Util.h(prod.department) %> &middot; <%= Util.h(prod.category) %></p>
                <% if (!Util.isEmpty(prod.material)) { %><p><strong>Material composition</strong><br><%= Util.h(prod.material) %></p><% } %>
            </div>
        </div>
    </div>
<script>
var pics=[<% for (int k = 0; k < prod.images.size(); k++) { %><%= k > 0 ? "," : "" %>'<%= Util.imgUrl(ctx, prod.images.get(k)) %>'<% } %>], cur=0, pickedSize=null, pickedColor=null;
function show(i){if(!pics.length)return;cur=(i+pics.length)%pics.length;document.getElementById('mainImg').src=pics[cur];document.querySelectorAll('.thumb').forEach(function(x,k){x.classList.toggle('active',k===cur)});}
function step(d){show(cur+d);}
document.addEventListener('keydown',function(e){if(e.target.tagName==='INPUT')return;if(e.key==='ArrowLeft')step(-1);if(e.key==='ArrowRight')step(1);});
(function(){var m=document.getElementById('mainImg'),x0=null;m.addEventListener('touchstart',function(e){x0=e.touches[0].clientX;});m.addEventListener('touchend',function(e){if(x0===null)return;var dx=e.changedTouches[0].clientX-x0;if(Math.abs(dx)>40)step(dx<0?1:-1);x0=null;});})();
function wire(id, cb){var box=document.getElementById(id);if(!box)return;box.addEventListener('click',function(e){var b=e.target.closest('.chip');if(!b)return;box.querySelectorAll('.chip').forEach(function(x){x.classList.remove('selected')});b.classList.add('selected');cb(b.dataset.v);});}
wire('sizeChips',function(v){pickedSize=v;});
wire('colorChips',function(v){pickedColor=v;document.getElementById('colorLabel').textContent=v.charAt(0).toUpperCase()+v.slice(1);});
function showMsg(m,ok){var el=document.getElementById('msg');el.textContent=m;el.className='pd-msg '+(ok?'ok':'bad');}
function addToCart(){
    <% if (!sizes.isEmpty()) { %>if(!pickedSize){showMsg('Please choose a size.',false);return;}<% } %>
    <% if (!colors.isEmpty()) { %>if(!pickedColor){showMsg('Please choose a colour.',false);return;}<% } %>
    var btn=document.getElementById('addBtn');btn.disabled=true;
    var body=new URLSearchParams({action:'add',productId:'<%= prod.id %>',size:pickedSize||'',color:pickedColor||'',qty:document.getElementById('qty').value});
    fetch('<%= ctx %>/cart',{method:'POST',body:body,credentials:'same-origin'}).then(function(r){return r.json();}).then(function(j){
        btn.disabled=false;
        if(!j.ok){showMsg(j.msg||'Could not add to cart.',false);return;}
        var b=document.getElementById('cartCount');b.textContent=j.count;b.style.display='inline-block';b.classList.remove('bump');void b.offsetWidth;b.classList.add('bump');
        btn.classList.add('added');setTimeout(function(){btn.classList.remove('added')},1200);
        showMsg('Added to your cart!',true);
    }).catch(function(){btn.disabled=false;showMsg('Network error. Try again.',false);});
}
</script>
<% } %>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
