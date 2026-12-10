(function () {
    var account = window.MarketNestAccount;
    var list = document.getElementById("orders-list");
    function node(tag, className, text) {
        var el = document.createElement(tag);
        if (className) { el.className = className; }
        if (text !== undefined) { el.textContent = text; }
        return el;
    }
    function meta(parent, label, value) {
        var group = node("div");
        group.appendChild(node("span", "", label));
        group.appendChild(node("strong", "", value));
        parent.appendChild(group);
    }
    function render(order) {
        var card = node("article", "order-card");
        var info = node("div", "order-meta");
        meta(info, "Order placed (UTC)", order.orderDate);
        meta(info, "Total", "$" + Number(order.total).toFixed(2) + " CAD");
        meta(info, "Items", String(order.itemCount));
        card.appendChild(info);
        var body = node("div", "order-body");
        var details = node("div");
        details.appendChild(node("h2", "", "Order #" + order.orderId));
        details.appendChild(node("p", order.status === "PAID" ? "order-paid" : "", order.status === "PAID" ? "Confirmed" : order.status));
        body.appendChild(details);
        var link = node("a", "btn", "View order details");
        link.href = "order-summary.html?id=" + encodeURIComponent(order.orderId);
        body.appendChild(link);
        card.appendChild(body);
        list.appendChild(card);
    }
    account.status("Loading orders...");
    account.request("orders").then(function (orders) {
        list.setAttribute("aria-busy", "false");
        account.status("");
        if (!Array.isArray(orders)) { throw new Error("Unexpected order history response."); }
        if (!orders.length) {
            list.appendChild(node("p", "order-empty", "You have not placed any orders yet."));
            return;
        }
        orders.forEach(render);
    }).catch(function (error) {
        list.setAttribute("aria-busy", "false");
        if (error.status === 401) { location.replace("login.html?next=orders"); }
        else { account.status(error.message, true); }
    });
}());
