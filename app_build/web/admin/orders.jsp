<% String pageTitle = "Orders"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<h1>Orders &amp; purchase history (<span id="ordCount"><%= new SiteDAO().count("ORDERS") %></span>) <span class="live"><i></i> live</span></h1>
<p class="muted">Tap an order (or its arrow) to open the full details. New orders appear here by themselves.</p>
<div id="orderList"><jsp:include page="orders_list.jsp" /></div>
<script>
(function(){
  var list=document.getElementById('orderList'),busy=false;
  function refresh(){
    if(busy||document.hidden)return;busy=true;
    fetch('orders_list.jsp',{credentials:'same-origin',cache:'no-store'}).then(function(r){return r.ok?r.text():null;}).then(function(h){
      busy=false;if(!h)return;
      var doc=new DOMParser().parseFromString('<div>'+h+'</div>','text/html');
      var fresh=Array.prototype.slice.call(doc.querySelectorAll('details.order'));
      var no=document.getElementById('noOrders');if(no&&fresh.length)no.remove();
      fresh.forEach(function(n){
        var id=n.getAttribute('data-id'),cur=list.querySelector('details.order[data-id="'+id+'"]');
        if(cur){
          var ns=n.querySelector('summary'),cs=cur.querySelector('summary');
          if(ns.innerHTML!==cs.innerHTML){cs.innerHTML=ns.innerHTML;if(!cur.open)cur.querySelector('.fold-body').innerHTML=n.querySelector('.fold-body').innerHTML;}
        }else{
          n.removeAttribute('open');n.classList.add('flash');
          var before=null;list.querySelectorAll('details.order').forEach(function(x){if(!before&&parseInt(x.getAttribute('data-id'),10)<parseInt(id,10))before=x;});
          list.insertBefore(n,before);
        }
      });
      document.getElementById('ordCount').textContent=fresh.length;
      var f=document.querySelector('.tfilter');if(f)f.dispatchEvent(new Event('input'));
    }).catch(function(){busy=false;});
  }
  window.balboyOnNotify=function(items){for(var i=0;i<items.length;i++){if(/^(ORDER|PAYMENT|UPDATE)$/.test(items[i].kind)){refresh();return;}}};
  setInterval(refresh,20000);
})();
</script>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
