(function () {
    var api = window.MarketNestAccount.request;
    var products = [], browse = { field: null, value: null }, adding = false;
    var added = {};   // ADDED: productIds currently in the cart, used to colour the buttons
    var box = document.getElementById('products');
    var title = document.getElementById('products-title');
    var count = document.querySelector('.cart-count');
    var links = document.getElementById('browse-links');
    var mode = document.getElementById('browse-by');
    var category = document.getElementById('search-category');
    var search = document.getElementById('search-input');
    var sort = document.getElementById('sort-select');
    var status = document.getElementById('cart-status');
    function node(tag, text, cls) {
        var el = document.createElement(tag);
        if (text !== undefined) el.textContent = text;
        if (cls) el.className = cls;
        return el;
    }
    function render(list, heading) {
        title.textContent = heading; box.textContent = '';
        if (!list.length) { box.appendChild(node('p', 'No products found.', 'empty')); return; }
        list.forEach(function (p) {
            var article = node('article', undefined, 'product');
            var thumb = node('a', undefined, 'thumb'); thumb.href = '#';
            if (p.imageUrl) {
                var img = node('img'); img.src = p.imageUrl; img.alt = p.name;
                img.onerror = function () { thumb.textContent = '🛍️'; };
                thumb.appendChild(img);
            } else { thumb.textContent = '🛍️'; }
            article.appendChild(thumb);
            var h = node('h3'); var link = node('a', p.name); link.href = '#'; h.appendChild(link); article.appendChild(h);
            var price = node('div', undefined, 'price'); price.appendChild(node('strong', '$' + Number(p.price).toFixed(2))); article.appendChild(price);
            article.appendChild(node('small', p.quantity <= 0 ? 'Out of stock' : (p.quantity <= 5 ? 'Almost gone: ' : 'In stock: ') + p.quantity, 'stock'));
            var isAdded = !!added[p.productId];
            var button = node('button', isAdded ? 'Added ✓' : 'Add to cart', isAdded ? 'add added' : 'add');
            button.type = 'button'; button.setAttribute('data-id', p.productId); button.disabled = p.quantity <= 0;
            article.appendChild(button); box.appendChild(article);
        });
    }
    function filter() {
        var cat = category.value, q = search.value.trim().toLowerCase(), order = sort.value;
        var list = products.filter(function (p) {
            return (cat === 'All' || p.category === cat) && (!browse.field || p[browse.field] === browse.value) &&
                (!q || [p.name,p.brand,p.category,p.model,p.description].join(' ').toLowerCase().indexOf(q) !== -1);
        });
        if (order === 'price_asc') list.sort(function (a,b) { return a.price-b.price; });
        if (order === 'price_desc') list.sort(function (a,b) { return b.price-a.price; });
        if (order === 'name_asc') list.sort(function (a,b) { return String(a.name).localeCompare(b.name); });
        if (order === 'name_desc') list.sort(function (a,b) { return String(b.name).localeCompare(a.name); });
        render(list, browse.field ? browse.value : cat !== 'All' ? cat : q ? 'Results for "' + q + '"' : 'Deals for you');
    }
    function addLink(label, field, value) {
        var a = node('a', label); a.href = '#';
        if (field === 'category') a.setAttribute('data-category', value);
        else { a.setAttribute('data-browse', field); a.setAttribute('data-value', value); }
        links.appendChild(a);
    }
    function buildBar() {
        links.textContent = '';
        var field = mode.value;
        if (field === 'brand' || field === 'model') {
            addLink('All', field, ''); var values = [];
            products.forEach(function (p) { if (p[field] && values.indexOf(p[field]) === -1) values.push(p[field]); });
            values.sort(function (a,b) { return a.localeCompare(b); });
            values.forEach(function (v) { addLink(v, field, v); });
        } else {
            ['All','Electronics','Fashion','Sports','Books'].forEach(function (v) { addLink(v, 'category', v); });
        }
    }

    function syncAdded(cart) {
        if (!cart || !Array.isArray(cart.items)) return;
        var next = {};
        cart.items.forEach(function (i) { if (i && i.productId !== undefined) next[i.productId] = true; });
        var changed = Object.keys(next).sort().join() !== Object.keys(added).sort().join();
        added = next;
        if (changed && products.length) filter();
    }
    function setCount(cart) { count.textContent = cart.itemCount; syncAdded(cart); }   // ADDED: syncAdded
    function refreshCart() { api('cart').then(setCount).catch(function (e) { status.textContent = e.message; }); }
    mode.addEventListener('change', function () { browse = {field:null,value:null}; category.value='All'; buildBar(); filter(); });
    document.getElementById('search-form').addEventListener('submit', function (e) { e.preventDefault(); filter(); });
    sort.addEventListener('change', filter);
    document.addEventListener('click', function (e) {
        var link = e.target.closest('[data-category], [data-browse]');
        if (link) {
            e.preventDefault();
            var field = link.getAttribute('data-browse'), value = link.getAttribute('data-value');
            browse = field && value ? {field:field,value:value} : {field:null,value:null};
            category.value = field ? 'All' : link.getAttribute('data-category'); filter();
        }
        var add = e.target.closest('.add');
        if (!add || adding || add.disabled) return;
        adding = true; add.disabled = true;
        api('cart/items','POST',{productId:Number(add.getAttribute('data-id')),quantity:1}).then(function (cart) {
            // ADDED: turn this button green
            added[add.getAttribute('data-id')] = true;
            add.classList.add('added'); add.textContent = 'Added';
            setCount(cart); status.textContent = 'Added to cart.'; adding=false; add.disabled=false;
        }).catch(function (err) { status.textContent=err.message; window.alert(err.message); adding=false; add.disabled=false; });
    });
    buildBar();
    api('products').then(function (data) { products=data; buildBar(); filter(); }).catch(function () { box.textContent='Could not load products.'; });
    window.addEventListener('pageshow', refreshCart);
}());