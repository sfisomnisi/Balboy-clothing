<%
    if (me == null) { response.sendRedirect(ctx + "/login.jsp?msg=SignInToPay&next=checkout.jsp"); return; }
    List<CartDAO.Line> lines = new CartDAO().items(me.getUserId());
    if (lines.isEmpty()) { response.sendRedirect(ctx + "/cart.jsp"); return; }
    User saved = new UserDAO().byId(me.getUserId());   // saved delivery details from earlier orders
    if (saved == null) saved = me;
    String pageTitle = "Checkout";
    double sum = 0;
    for (CartDAO.Line l : lines) sum += l.total();
%>
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container-wide">
    <div class="product-header"><h1>Checkout</h1></div>
    <% if (request.getParameter("error") != null) { %><div class="alert bad"><%= Util.h(request.getParameter("error")) %></div><% } %>
    <form action="<%= ctx %>/checkout" method="POST" class="checkout">
        <div class="panel">
            <h3>Delivery details</h3>
            <label>Full name</label><input name="fullName" required value="<%= Util.h(saved.getFullName()) %>">
            <label>Mobile</label><input name="mobile" required value="<%= Util.h(saved.getMobile()) %>">
            <label>Street address</label><input name="address" required maxlength="300" value="<%= Util.h(saved.getAddress()) %>">
            <label>City</label><input name="city" required maxlength="80" value="<%= Util.h(saved.getCity()) %>">
            <label>Postal code</label><input name="postal" required maxlength="12" value="<%= Util.h(saved.getPostalCode()) %>">
            <label class="opt"><input type="checkbox" name="saveDetails" value="1" checked> Save these details for my next order</label>
        </div>
        <div class="panel">
            <h3>Payment method</h3>
            <div class="pay-methods">
                <label class="pay"><input type="radio" name="method" value="VISA" checked> <span>Visa card</span></label>
                <label class="pay"><input type="radio" name="method" value="APPLE"> <span>Apple Pay</span></label>
                <label class="pay"><input type="radio" name="method" value="GOOGLE"> <span>Google Pay</span></label>
            </div>
            <div id="cardBox">
                <label>Card number</label><input name="cardNumber" inputmode="numeric" placeholder="1234 5678 9012 3456" maxlength="23" autocomplete="off">
                <label>Name on card</label><input name="cardName" placeholder="Name as on the card" autocomplete="off">
                <div class="two"><div><label>Expiry (MM/YY)</label><input name="expiry" placeholder="MM/YY" inputmode="numeric" maxlength="5" autocomplete="off"></div>
                <div><label>CVV</label><input name="cvv" placeholder="123" inputmode="numeric" maxlength="3" autocomplete="off"></div></div>
                <p class="muted">Only the last 4 digits of your card are kept.</p>
            </div>
            <p id="walletBox" class="muted" style="display:none">You will confirm the payment with your wallet when you press Pay. <em>(Demo mode: no real charge is made.)</em></p>
            <h3>Order summary</h3>
            <% for (CartDAO.Line l : lines) { %><div class="sum-row"><span class="sum-item"><img class="sum-img" src="<%= Util.imgUrl(ctx, l.imageId) %>" alt="<%= Util.h(l.name) %>"><span class="sum-name"><%= l.qty %> &times; <%= Util.h(l.name) %><small class="muted"><%= Util.isEmpty(l.size) ? "" : "Size " + Util.h(Util.sizeLabel(l.size)) %><%= !Util.isEmpty(l.size) && !Util.isEmpty(l.color) ? " &middot; " : "" %><%= Util.isEmpty(l.color) ? "" : Util.h(Util.title(l.color)) %></small></span></span><span class="nowrap"><%= Util.money(l.total()) %></span></div><% } %>
            <div class="sum-row total"><span>Total (incl. VAT)</span><span><%= Util.money(sum) %></span></div>
            <button type="submit" class="btn-cart" style="width:100%;justify-content:center;margin-top:14px">Pay <%= Util.money(sum) %></button>
        </div>
    </form>
</div>
<script>
document.querySelectorAll('input[name=method]').forEach(function(r){r.addEventListener('change',function(){
  var visa=document.querySelector('input[name=method]:checked').value==='VISA';
  document.getElementById('cardBox').style.display=visa?'block':'none';
  document.getElementById('walletBox').style.display=visa?'none':'block';
  document.querySelectorAll('#cardBox input').forEach(function(i){i.required=visa&&i.name!=='';});
});});
document.querySelectorAll('#cardBox input').forEach(function(i){i.required=true;});
// ---- card field helpers: spaces in the card number, automatic "/" in the expiry, digits only in the CVV
(function(){
  var num=document.querySelector('input[name=cardNumber]'), exp=document.querySelector('input[name=expiry]'), cvv=document.querySelector('input[name=cvv]');
  num.addEventListener('input',function(){var d=this.value.replace(/\D/g,'').slice(0,19);this.value=d.replace(/(.{4})/g,'$1 ').trim();});
  cvv.addEventListener('input',function(){this.value=this.value.replace(/\D/g,'').slice(0,3);});
  exp.addEventListener('input',function(e){
    var del=e.inputType&&e.inputType.indexOf('delete')===0;
    var d=this.value.replace(/\D/g,'').slice(0,4);
    if(!del){
      if(d.length>=1&&d.charAt(0)>'1')d='0'+d;           // typing 2 -> 02
      if(d.length>=2){var mm=parseInt(d.slice(0,2),10);if(mm===0)d='01'+d.slice(2);if(mm>12)d='12'+d.slice(2);}
      d=d.slice(0,4);
    }
    this.value=(d.length>2||(!del&&d.length===2))?d.slice(0,2)+'/'+d.slice(2):d;   // "08" -> "08/" at once
  });
})();

document.querySelector('form.checkout').addEventListener('submit',function(){
  var b=this.querySelector('button[type=submit],button:not([type])');
  if(b){setTimeout(function(){b.disabled=true;b.textContent='Processing payment...';},0);}   // stops double payments
});
</script>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
