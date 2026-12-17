(function () {
    var api=window.MarketNestAccount.request, status=window.MarketNestAccount.status;
    var form=document.getElementById('billing-form'), fields=form.elements;
    var button=form.querySelector('button[type=submit]'), summary=document.getElementById('checkout-summary');
    var keys=['street','city','province','postalCode','country'], totalCents=null, busy=false;
    var year=new Date().getFullYear(); fields.expiryYear.min=year; fields.expiryYear.max=year+20;
    function address(prefix) { var a={},i; for(i=0;i<keys.length;i++){a[keys[i]]=fields[prefix+'-'+keys[i]].value.trim();} return a; }
    function fillAddress(prefix,a) { var i; for(i=0;i<keys.length;i++){fields[prefix+'-'+keys[i]].value=a?(a[keys[i]]||''):'';} }
    function fill(data) {
        var p=data.payment||{};
        fillAddress('shipping',data.shipping); fillAddress('billing',data.billing);
        fields.cardholderName.value=p.cardholderName||''; fields.testToken.value=p.testToken||'TEST_APPROVE';
        fields.expiryMonth.value=p.expiryMonth||12; fields.expiryYear.value=p.expiryYear||year+2;
        document.getElementById('save-defaults').checked=!(data.shipping&&data.billing&&data.payment);
        form.hidden=false;
    }
    function line(tag,text) { var n=document.createElement(tag); n.textContent=text; summary.appendChild(n); }
    function failure(e) { if(e.status===401){location.replace('login.html?next=cart');}else{status(e.message,true);} }
    function showCart(cart) {
        summary.textContent=''; line('h2','Order summary');
        cart.items.forEach(function(item){line('p',item.name+' × '+item.quantity+' — $'+Number(item.subtotal).toFixed(2));});
        line('p','Total (CAD): $'+Number(cart.total).toFixed(2));
        line('p','Demo checkout: no additional tax or shipping charges.');
        if(!cart.checkoutAllowed){throw new Error('Your cart is empty or contains unavailable items. Return to the cart.');}
        totalCents=Math.round(Number(cart.total)*100);
    }
    document.getElementById('copy-address').addEventListener('click',function(){fillAddress('billing',address('shipping'));});
    form.addEventListener('submit',function(e){
        e.preventDefault(); if(busy||totalCents===null)return;
        var details={shipping:address('shipping'),billing:address('billing'),payment:{cardholderName:fields.cardholderName.value.trim(),testToken:fields.testToken.value,expiryMonth:Number(fields.expiryMonth.value),expiryYear:Number(fields.expiryYear.value)}};
        busy=true;button.disabled=true;status('Processing order...');
        var save=document.getElementById('save-defaults').checked?api('billing','PUT',details):Promise.resolve();
        save.then(function(){return api('checkout','POST',{details:details,expectedTotalCents:totalCents});}).then(function(result){location.replace('order-summary.html?id='+encodeURIComponent(result.orderId));}).catch(function(err){busy=false;button.disabled=false;failure(err);});
    });
    status('Loading checkout...');
    api('auth/me').then(function(){return api('cart');}).then(function(cart){showCart(cart);return api('billing');}).then(function(data){fill(data);status('');}).catch(failure);
}());
