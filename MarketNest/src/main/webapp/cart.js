(function () {
    var api = window.MarketNestAccount.request, status = window.MarketNestAccount.status;
    var items = document.getElementById('cart-items'), checkout = document.getElementById('checkout');
    var busy = false, allowed = false;
    function node(tag, text, cls) { var n=document.createElement(tag); if(text!==undefined)n.textContent=text; if(cls)n.className=cls; return n; }
    function money(value) {return value===null?'Unavailable':'$'+Number(value).toFixed(2);}
    function lock(value) {
        busy=value; checkout.disabled=value||!allowed;
        Array.prototype.forEach.call(items.querySelectorAll('button,input'),function(n){n.disabled=value;});
    }
    function mutate(path, method, body) {
        if(busy)return; lock(true); status('Updating cart...');
        api(path,method,body).then(function(cart){render(cart); status('Cart updated.');lock(false);}).catch(function(e){status(e.message,true);lock(false);});
    }
    function render(cart) {
        items.textContent=''; allowed=cart.checkoutAllowed;
        document.querySelector('.cart-count').textContent=cart.itemCount;
        document.getElementById('item-count').textContent=cart.itemCount;
        document.getElementById('cart-total').textContent=money(cart.total);
        if(!cart.items.length) items.appendChild(node('p','Your cart is empty.'));
        cart.items.forEach(function(item){
            var row=node('article',undefined,'cart-row'), img=node('img'), detail=node('div');
            if(item.imageUrl){img.src=item.imageUrl;img.alt=item.name;row.appendChild(img);}else{row.appendChild(node('span','—'));}
            detail.appendChild(node('h3',item.name));
            detail.appendChild(node('p','Unit price: '+money(item.unitPrice)));
            detail.appendChild(node('p','Available: '+item.availableQuantity));
            if(!item.available)detail.appendChild(node('p','Adjust quantity or remove this item before checkout.','cart-warning'));
            var actions=node('div',undefined,'cart-actions'), label=node('label','Quantity'), input=node('input');
            input.type='number';input.min='1';input.step='1';input.max=String(Math.max(1,item.availableQuantity));input.value=item.quantity;input.id='qty-'+item.productId;label.htmlFor=input.id;
            var update=node('button','Update'), remove=node('button','Remove','remove-item');
            update.addEventListener('click',function(){var qty=Number(input.value);if(!input.checkValidity()||qty<1||qty%1!==0){status('Enter a valid quantity within available inventory.',true);return;}mutate('cart/items/'+item.productId,'PUT',{quantity:qty});});
            remove.addEventListener('click',function(){mutate('cart/items/'+item.productId,'DELETE');});
            actions.appendChild(label);actions.appendChild(input);actions.appendChild(update);actions.appendChild(remove);detail.appendChild(actions);
            detail.appendChild(node('strong','Subtotal: '+money(item.subtotal)));row.appendChild(detail);items.appendChild(row);
        });
        checkout.disabled=busy||!allowed;
    }
    function load(){lock(true);api('cart').then(function(cart){render(cart);lock(false);}).catch(function(e){allowed=false;items.textContent='Could not load cart.';status(e.message,true);lock(false);});}
    checkout.addEventListener('click',function(){if(busy||!allowed)return;lock(true);api('auth/me').then(function(){location.href='checkout.html';}).catch(function(e){if(e.status===401){location.href='login.html?next=cart';}else{status(e.message,true);lock(false);}});});
    window.addEventListener('pageshow',load);
}());
