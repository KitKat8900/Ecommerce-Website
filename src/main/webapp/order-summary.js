(function(){
    var api=window.MarketNestAccount.request,status=window.MarketNestAccount.status;
    var target=document.getElementById('order-details'), id=new URLSearchParams(location.search).get('id');
    function line(tag,text){var n=document.createElement(tag);n.textContent=text;target.appendChild(n);}
    function money(x){return '$'+Number(x).toFixed(2);}
    if(!id||!/^\d+$/.test(id)){status('Invalid order number.',true);return;}
    api('orders/'+encodeURIComponent(id)).then(function(order){
        line('h2',order.status==='PAID'?'Order confirmed':'Order '+order.status);
        line('p','Order #'+order.orderId+' — '+order.orderDate+' UTC');
        order.items.forEach(function(item){line('p',item.name+' × '+item.quantity+' — '+money(item.subtotal));});
        line('h2','Total: '+money(order.total)+' CAD');
        line('h3','Shipping address');line('p',order.shipping);
        line('h3','Billing address');line('p',order.billing);
        if (order.paymentReference) { line('p','Demo payment reference: '+order.paymentReference); }
    }).catch(function(e){if(e.status===401){location.replace('login.html');}else{status(e.message,true);}});
}());
