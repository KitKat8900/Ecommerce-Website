// MarketNest admin dashboard: ES5-compatible syntax for Eclipse.
// Uses the same REST endpoints and browser APIs as the original.
var __assign = (this && this.__assign) || function () {
    __assign = Object.assign || function(t) {
        for (var s, i = 1, n = arguments.length; i < n; i++) {
            s = arguments[i];
            for (var p in s) if (Object.prototype.hasOwnProperty.call(s, p))
                t[p] = s[p];
        }
        return t;
    };
    return __assign.apply(this, arguments);
};
var __awaiter = (this && this.__awaiter) || function (thisArg, _arguments, P, generator) {
    function adopt(value) { return value instanceof P ? value : new P(function (resolve) { resolve(value); }); }
    return new (P || (P = Promise))(function (resolve, reject) {
        function fulfilled(value) { try { step(generator.next(value)); } catch (e) { reject(e); } }
        function rejected(value) { try { step(generator["throw"](value)); } catch (e) { reject(e); } }
        function step(result) { result.done ? resolve(result.value) : adopt(result.value).then(fulfilled, rejected); }
        step((generator = generator.apply(thisArg, _arguments || [])).next());
    });
};
var __generator = (this && this.__generator) || function (thisArg, body) {
    var _ = { label: 0, sent: function() { if (t[0] & 1) throw t[1]; return t[1]; }, trys: [], ops: [] }, f, y, t, g = Object.create((typeof Iterator === "function" ? Iterator : Object).prototype);
    return g.next = verb(0), g["throw"] = verb(1), g["return"] = verb(2), typeof Symbol === "function" && (g[Symbol.iterator] = function() { return this; }), g;
    function verb(n) { return function (v) { return step([n, v]); }; }
    function step(op) {
        if (f) throw new TypeError("Generator is already executing.");
        while (g && (g = 0, op[0] && (_ = 0)), _) try {
            if (f = 1, y && (t = op[0] & 2 ? y["return"] : op[0] ? y["throw"] || ((t = y["return"]) && t.call(y), 0) : y.next) && !(t = t.call(y, op[1])).done) return t;
            if (y = 0, t) op = [op[0] & 2, t.value];
            switch (op[0]) {
                case 0: case 1: t = op; break;
                case 4: _.label++; return { value: op[1], done: false };
                case 5: _.label++; y = op[1]; op = [0]; continue;
                case 7: op = _.ops.pop(); _.trys.pop(); continue;
                default:
                    if (!(t = _.trys, t = t.length > 0 && t[t.length - 1]) && (op[0] === 6 || op[0] === 2)) { _ = 0; continue; }
                    if (op[0] === 3 && (!t || (op[1] > t[0] && op[1] < t[3]))) { _.label = op[1]; break; }
                    if (op[0] === 6 && _.label < t[1]) { _.label = t[1]; t = op; break; }
                    if (t && _.label < t[2]) { _.label = t[2]; _.ops.push(op); break; }
                    if (t[2]) _.ops.pop();
                    _.trys.pop(); continue;
            }
            op = body.call(thisArg, _);
        } catch (e) { op = [6, e]; y = 0; } finally { f = t = 0; }
        if (op[0] & 5) throw op[1]; return { value: op[0] ? op[1] : void 0, done: true };
    }
};
var __read = (this && this.__read) || function (o, n) {
    var m = typeof Symbol === "function" && o[Symbol.iterator];
    if (!m) return o;
    var i = m.call(o), r, ar = [], e;
    try {
        while ((n === void 0 || n-- > 0) && !(r = i.next()).done) ar.push(r.value);
    }
    catch (error) { e = { error: error }; }
    finally {
        try {
            if (r && !r.done && (m = i["return"])) m.call(i);
        }
        finally { if (e) throw e.error; }
    }
    return ar;
};
var __spreadArray = (this && this.__spreadArray) || function (to, from, pack) {
    if (pack || arguments.length === 2) for (var i = 0, l = from.length, ar; i < l; i++) {
        if (ar || !(i in from)) {
            if (!ar) ar = Array.prototype.slice.call(from, 0, i);
            ar[i] = from[i];
        }
    }
    return to.concat(ar || Array.prototype.slice.call(from));
};
var API = "rest";
var LOW_STOCK = 5;
var $ = function (sel) { return document.querySelector(sel); };
var products = [];
var customers = [];
var lastOrders = [];
var editingCustomer = null;
var editingProduct = null;
// ---- helpers ----
function esc(value) {
    var d = document.createElement("div");
    d.textContent = value == null ? "" : String(value);
    return d.innerHTML;
}
var money = function (n) { return "$" + Number(n || 0).toLocaleString("en-CA", { minimumFractionDigits: 2, maximumFractionDigits: 2 }); };
var fullName = function (u) { return "".concat(u.firstName || "", " ").concat(u.lastName || "").trim(); };
function api(path_1) {
    return __awaiter(this, arguments, void 0, function (path, options) {
        var res, data, text, msg;
        if (options === void 0) { options = {}; }
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0: return [4 /*yield*/, fetch("".concat(API, "/").concat(path), __assign(__assign({ credentials: "same-origin", headers: options.body ? { "Content-Type": "application/json" } : {} }, options), { body: options.body ? JSON.stringify(options.body) : undefined }))];
                case 1:
                    res = _a.sent();
                    data = null;
                    return [4 /*yield*/, res.text()];
                case 2:
                    text = _a.sent();
                    try {
                        data = text ? JSON.parse(text) : null;
                    }
                    catch (_b) {
                        data = text;
                    }
                    if (res.status === 401 && path !== "admin/login" && path !== "admin/session") {
                        showLogin();
                    }
                    if (!res.ok) {
                        msg = (data && data.error) || (typeof data === "string" && data) || "Request failed (".concat(res.status, ")");
                        throw new Error(msg);
                    }
                    return [2 /*return*/, data];
            }
        });
    });
}
function flash(message, isError) {
    if (isError === void 0) { isError = false; }
    var el = $("#flash");
    el.textContent = message;
    el.classList.toggle("error", isError);
    el.hidden = false;
    clearTimeout(flash.timer);
    flash.timer = setTimeout(function () { el.hidden = true; }, 4000);
}
function emptyRow(cols, text) {
    return "<tr><td colspan=\"".concat(cols, "\" class=\"empty\">").concat(esc(text), "</td></tr>");
}
function stockPill(qty) {
    if (qty <= 0)
        return "<span class=\"pill out\">Out of stock</span>";
    if (qty <= LOW_STOCK)
        return "<span class=\"pill low\">Low: ".concat(qty, "</span>");
    return "<span class=\"pill\">".concat(qty, "</span>");
}
// ---- auth ----
function showLogin() {
    $("#app-view").hidden = true;
    $("#admin-user").hidden = true;
    $("#login-view").hidden = false;
}
function showApp(user) {
    $("#login-view").hidden = true;
    $("#app-view").hidden = false;
    $("#admin-user").hidden = false;
    $("#admin-name").textContent = user.email;
    loadAll();
}
$("#login-form").addEventListener("submit", function (e) { return __awaiter(void 0, void 0, void 0, function () {
    var form, user, err_1;
    return __generator(this, function (_a) {
        switch (_a.label) {
            case 0:
                e.preventDefault();
                form = e.target;
                $("#login-error").textContent = "";
                _a.label = 1;
            case 1:
                _a.trys.push([1, 3, , 4]);
                return [4 /*yield*/, api("admin/login", {
                        method: "POST",
                        body: { email: form.email.value, password: form.password.value }
                    })];
            case 2:
                user = _a.sent();
                form.reset();
                showApp(user);
                return [3 /*break*/, 4];
            case 3:
                err_1 = _a.sent();
                $("#login-error").textContent = err_1.message;
                return [3 /*break*/, 4];
            case 4: return [2 /*return*/];
        }
    });
}); });
$("#logout-btn").addEventListener("click", function () { return __awaiter(void 0, void 0, void 0, function () {
    return __generator(this, function (_a) {
        switch (_a.label) {
            case 0: return [4 /*yield*/, api("admin/logout", { method: "POST" }).catch(function () { })];
            case 1:
                _a.sent();
                showLogin();
                return [2 /*return*/];
        }
    });
}); });
// ---- tabs ----
document.querySelectorAll(".tabs button").forEach(function (btn) {
    btn.addEventListener("click", function () {
        document.querySelectorAll(".tabs button").forEach(function (b) { return b.classList.toggle("active", b === btn); });
        document.querySelectorAll(".tab-panel").forEach(function (p) { p.hidden = p.id !== "tab-" + btn.dataset.tab; });
        if (btn.dataset.tab === "overview")
            loadOverview();
        if (btn.dataset.tab === "sales")
            loadOrders();
        if (btn.dataset.tab === "customers")
            loadCustomers();
        if (btn.dataset.tab === "inventory")
            loadInventory();
    });
});
function loadAll() {
    return __awaiter(this, void 0, void 0, function () {
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0: return [4 /*yield*/, Promise.all([loadProducts(), loadCustomerList()]).catch(function (err) { return flash(err.message, true); })];
                case 1:
                    _a.sent();
                    loadOverview();
                    return [2 /*return*/];
            }
        });
    });
}
function loadProducts() {
    return __awaiter(this, void 0, void 0, function () {
        var productSelect, current, cats;
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0: return [4 /*yield*/, api("products")];
                case 1:
                    products = _a.sent();
                    productSelect = $("#sales-filters").productId;
                    current = productSelect.value;
                    productSelect.innerHTML = "<option value=\"\">All products</option>" +
                        __spreadArray([], __read(products), false).sort(function (a, b) { return a.name.localeCompare(b.name); })
                            .map(function (p) { return "<option value=\"".concat(p.productId, "\">").concat(esc(p.name), "</option>"); }).join("");
                    productSelect.value = current;
                    cats = products.map(function (p) { return p.category; }).filter(function (category, index, all) { return Boolean(category) && all.indexOf(category) === index; }).sort();
                    $("#category-list").innerHTML = cats.map(function (c) { return "<option value=\"".concat(esc(c), "\">"); }).join("");
                    return [2 /*return*/];
            }
        });
    });
}
function loadCustomerList() {
    return __awaiter(this, void 0, void 0, function () {
        var select, current;
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0: return [4 /*yield*/, api("admin/customers")];
                case 1:
                    customers = _a.sent();
                    select = $("#sales-filters").customerId;
                    current = select.value;
                    select.innerHTML = "<option value=\"\">All customers</option>" +
                        customers.map(function (c) { return "<option value=\"".concat(c.userId, "\">").concat(esc(fullName(c)), " (").concat(esc(c.email), ")</option>"); }).join("");
                    select.value = current;
                    return [2 /*return*/];
            }
        });
    });
}
// ---- overview ----
function loadOverview() {
    return __awaiter(this, void 0, void 0, function () {
        var s, low, err_2;
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0:
                    _a.trys.push([0, 2, , 3]);
                    return [4 /*yield*/, api("admin/stats")];
                case 1:
                    s = _a.sent();
                    $("#stats").innerHTML = [
                        ["Revenue", money(s.totalRevenue)],
                        ["Orders", s.orderCount],
                        ["Units sold", s.unitsSold],
                        ["Customers", s.customerCount],
                        ["Products", s.productCount],
                        ["Low stock", s.lowStockCount]
                    ].map(function (_a) {
                        var _b = __read(_a, 2), label = _b[0], value = _b[1];
                        return "<div class=\"stat\"><small>".concat(label, "</small><strong>").concat(esc(value), "</strong></div>");
                    }).join("");
                    renderChart(s.revenueByDay || []);
                    $("#top-products").innerHTML = (s.topProducts || []).length
                        ? s.topProducts.map(function (p) { return "<tr><td>".concat(esc(p.productName), "</td><td class=\"num\">").concat(p.units, "</td><td class=\"num\">").concat(money(p.revenue), "</td></tr>"); }).join("")
                        : emptyRow(3, "No sales yet");
                    low = products.filter(function (p) { return p.quantity <= LOW_STOCK; }).sort(function (a, b) { return a.quantity - b.quantity; });
                    $("#low-stock").innerHTML = low.length
                        ? low.map(function (p) { return "<tr><td>".concat(esc(p.name), "</td><td>").concat(esc(p.brand), "</td><td>").concat(stockPill(p.quantity), "</td></tr>"); }).join("")
                        : emptyRow(3, "Everything is well stocked");
                    return [3 /*break*/, 3];
                case 2:
                    err_2 = _a.sent();
                    flash(err_2.message, true);
                    return [3 /*break*/, 3];
                case 3: return [2 /*return*/];
            }
        });
    });
}
function renderChart(days) {
    // fill in the days with no sales so the bars line up with dates
    var byDay = Object.create(null);
    days.forEach(function (d) { byDay[d.day] = d; });
    var series = [];
    var today = new Date();
    for (var i = 29; i >= 0; i--) {
        var d = new Date(today.getFullYear(), today.getMonth(), today.getDate() - i);
        var key = "".concat(d.getFullYear(), "-").concat(("0" + (d.getMonth() + 1)).slice(-2), "-").concat(("0" + d.getDate()).slice(-2));
        series.push({ day: key, revenue: byDay[key] ? byDay[key].revenue : 0, orders: byDay[key] ? byDay[key].orders : 0 });
    }
    var max = Math.max.apply(Math, __spreadArray([1], __read(series.map(function (d) { return d.revenue; })), false));
    $("#revenue-chart").innerHTML = series.map(function (d) {
        return "<div class=\"bar\" style=\"height:".concat((d.revenue / max) * 100, "%\" title=\"").concat(d.day, ": ").concat(money(d.revenue), " (").concat(d.orders, " orders)\"></div>");
    }).join("");
    var axis = $("#revenue-axis");
    if (!axis) {
        axis = document.createElement("div");
        axis.id = "revenue-axis";
        axis.className = "chart-axis";
        $("#revenue-chart").after(axis);
    }
    axis.innerHTML = "<span>".concat(series[0].day, "</span><span>").concat(series[series.length - 1].day, "</span>");
}
// ---- sales history ----
function salesQuery() {
    var f = $("#sales-filters");
    var params = new URLSearchParams();
    ["customerId", "productId", "from", "to"].forEach(function (k) { if (f[k].value)
        params.set(k, f[k].value); });
    return params.toString();
}
function loadOrders() {
    return __awaiter(this, void 0, void 0, function () {
        var q, total, units, err_3;
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0:
                    _a.trys.push([0, 2, , 3]);
                    q = salesQuery();
                    return [4 /*yield*/, api("admin/orders" + (q ? "?" + q : ""))];
                case 1:
                    lastOrders = _a.sent();
                    total = lastOrders.reduce(function (sum, o) { return sum + o.total; }, 0);
                    units = lastOrders.reduce(function (sum, o) { return sum + o.itemCount; }, 0);
                    $("#sales-summary").textContent = "".concat(lastOrders.length, " orders \u00B7 ").concat(units, " items \u00B7 ").concat(money(total));
                    $("#orders").innerHTML = lastOrders.length
                        ? lastOrders.map(function (o) { return "\n        <tr>\n          <td>#".concat(o.orderId, "</td>\n          <td>").concat(esc(o.orderDate), "</td>\n          <td>").concat(esc(o.customerName), "<br><small>").concat(esc(o.customerEmail), "</small></td>\n          <td class=\"num\">").concat(o.itemCount, "</td>\n          <td class=\"num\">").concat(money(o.total), "</td>\n          <td><span class=\"pill\">").concat(esc(o.status), "</span></td>\n          <td class=\"row-actions\"><button class=\"btn-ghost btn-small\" data-order=\"").concat(o.orderId, "\">Details</button></td>\n        </tr>"); }).join("")
                        : emptyRow(7, "No orders match these filters");
                    return [3 /*break*/, 3];
                case 2:
                    err_3 = _a.sent();
                    flash(err_3.message, true);
                    return [3 /*break*/, 3];
                case 3: return [2 /*return*/];
            }
        });
    });
}
$("#sales-filters").addEventListener("submit", function (e) { e.preventDefault(); loadOrders(); });
$("#sales-filters").addEventListener("reset", function () { return setTimeout(loadOrders); });
function showOrder(id) {
    return __awaiter(this, void 0, void 0, function () {
        var o, err_4;
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0:
                    _a.trys.push([0, 2, , 3]);
                    return [4 /*yield*/, api("admin/orders/" + id)];
                case 1:
                    o = _a.sent();
                    $("#order-detail").innerHTML = "\n      <h2>Order #".concat(o.orderId, "</h2>\n      <dl class=\"detail-meta\">\n        <dt>Date</dt><dd>").concat(esc(o.orderDate), "</dd>\n        <dt>Customer</dt><dd>").concat(esc(o.customerName), " (").concat(esc(o.customerEmail), ")</dd>\n        <dt>Status</dt><dd>").concat(esc(o.status), "</dd>\n        <dt>Ship to</dt><dd>").concat(esc(o.shippingAddress || "-"), "</dd>\n        <dt>Bill to</dt><dd>").concat(esc(o.billingAddress || "-"), "</dd>\n      </dl>\n      <table class=\"data\">\n        <thead><tr><th>Product</th><th class=\"num\">Price</th><th class=\"num\">Qty</th><th class=\"num\">Total</th></tr></thead>\n        <tbody>").concat(o.items.map(function (i) { return "\n          <tr><td>".concat(esc(i.productName), "</td><td class=\"num\">").concat(money(i.unitPrice), "</td>\n          <td class=\"num\">").concat(i.quantity, "</td><td class=\"num\">").concat(money(i.lineTotal), "</td></tr>"); }).join(""), "\n          <tr><td colspan=\"3\"><strong>Order total</strong></td><td class=\"num\"><strong>").concat(money(o.total), "</strong></td></tr>\n        </tbody>\n      </table>");
                    $("#order-dialog").showModal();
                    return [3 /*break*/, 3];
                case 2:
                    err_4 = _a.sent();
                    flash(err_4.message, true);
                    return [3 /*break*/, 3];
                case 3: return [2 /*return*/];
            }
        });
    });
}
// csv of whatever the current filters show, one row per line item
$("#export-csv").addEventListener("click", function () {
    if (!lastOrders.length) {
        flash("Nothing to export", true);
        return;
    }
    var cell = function (v) { return "\"".concat(String(v == null ? "" : v).replace(/"/g, '""'), "\""); };
    var rows = [["order_id", "date", "customer", "email", "product", "quantity", "unit_price", "line_total", "order_total"]];
    lastOrders.forEach(function (o) { return o.items.forEach(function (i) { return rows.push([o.orderId, o.orderDate, o.customerName, o.customerEmail, i.productName, i.quantity, i.unitPrice, i.lineTotal, o.total]); }); });
    var blob = new Blob([rows.map(function (r) { return r.map(cell).join(","); }).join("\n")], { type: "text/csv" });
    var a = document.createElement("a");
    a.href = URL.createObjectURL(blob);
    a.download = "sales-".concat(new Date().toISOString().slice(0, 10), ".csv");
    a.click();
    URL.revokeObjectURL(a.href);
});
// ---- customers ----
function loadCustomers() {
    return __awaiter(this, void 0, void 0, function () {
        var search, list, err_5;
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0:
                    _a.trys.push([0, 2, , 3]);
                    search = $("#customer-search").search.value.trim();
                    return [4 /*yield*/, api("admin/customers" + (search ? "?search=" + encodeURIComponent(search) : ""))];
                case 1:
                    list = _a.sent();
                    $("#customers").innerHTML = list.length
                        ? list.map(function (c) { return "\n        <tr class=\"".concat(c.active ? "" : "muted", "\">\n          <td>").concat(esc(fullName(c)), "</td>\n          <td>").concat(esc(c.email), "</td>\n          <td class=\"num\">").concat(c.orderCount, "</td>\n          <td class=\"num\">").concat(money(c.totalSpent), "</td>\n          <td>").concat(c.active ? "<span class=\"pill\">Active</span>" : "<span class=\"pill off\">Disabled</span>", "</td>\n          <td class=\"row-actions\"><button class=\"btn-ghost btn-small\" data-customer=\"").concat(c.userId, "\">View / edit</button></td>\n        </tr>"); }).join("")
                        : emptyRow(6, "No customers found");
                    return [3 /*break*/, 3];
                case 2:
                    err_5 = _a.sent();
                    flash(err_5.message, true);
                    return [3 /*break*/, 3];
                case 3: return [2 /*return*/];
            }
        });
    });
}
$("#customer-search").addEventListener("submit", function (e) { e.preventDefault(); loadCustomers(); });
var ADDRESS_FIELDS = [["street", "Street"], ["city", "City"], ["province", "Province"], ["zip", "Postal code"], ["country", "Country"]];
document.querySelectorAll("[data-address]").forEach(function (box) {
    box.innerHTML = ADDRESS_FIELDS.map(function (_a) {
        var _b = __read(_a, 2), key = _b[0], label = _b[1];
        return "<label".concat(key === "street" ? ' class="span-2"' : "", ">").concat(label, " <input name=\"").concat(box.dataset.address, ".").concat(key, "\" maxlength=\"200\"></label>");
    }).join("");
});
function showCustomer(id) {
    return __awaiter(this, void 0, void 0, function () {
        var _a, customer_1, orders, form_1, err_6;
        return __generator(this, function (_b) {
            switch (_b.label) {
                case 0:
                    _b.trys.push([0, 2, , 3]);
                    return [4 /*yield*/, api("admin/customers/" + id)];
                case 1:
                    _a = _b.sent(), customer_1 = _a.customer, orders = _a.orders;
                    editingCustomer = customer_1;
                    form_1 = $("#customer-form");
                    $("#customer-title").textContent = fullName(customer_1) || customer_1.email;
                    $("#customer-error").textContent = "";
                    ["firstName", "lastName", "email", "phone", "cardHolder", "cardLast4", "cardExpiry"]
                        .forEach(function (k) { form_1[k].value = customer_1[k] || ""; });
                    ["shippingAddress", "billingAddress"].forEach(function (a) { return ADDRESS_FIELDS.forEach(function (_a) {
                        var _b = __read(_a, 1), k = _b[0];
                        form_1["".concat(a, ".").concat(k)].value = (customer_1[a] && customer_1[a][k]) || "";
                    }); });
                    $("#customer-toggle").textContent = customer_1.active ? "Disable account" : "Enable account";
                    $("#customer-toggle").classList.toggle("btn-danger", customer_1.active);
                    $("#customer-orders").innerHTML = orders.length
                        ? orders.map(function (o) { return "<tr><td><a href=\"#\" data-order=\"".concat(o.orderId, "\">#").concat(o.orderId, "</a></td><td>").concat(esc(o.orderDate), "</td>\n          <td class=\"num\">").concat(o.itemCount, "</td><td class=\"num\">").concat(money(o.total), "</td></tr>"); }).join("")
                        : emptyRow(4, "No purchases yet");
                    $("#customer-dialog").showModal();
                    return [3 /*break*/, 3];
                case 2:
                    err_6 = _b.sent();
                    flash(err_6.message, true);
                    return [3 /*break*/, 3];
                case 3: return [2 /*return*/];
            }
        });
    });
}
$("#customer-form").addEventListener("submit", function (e) { return __awaiter(void 0, void 0, void 0, function () {
    var form, body, err_7;
    return __generator(this, function (_a) {
        switch (_a.label) {
            case 0:
                e.preventDefault();
                form = e.target;
                body = {};
                ["firstName", "lastName", "email", "phone", "cardHolder", "cardLast4", "cardExpiry"]
                    .forEach(function (k) { body[k] = form[k].value.trim(); });
                ["shippingAddress", "billingAddress"].forEach(function (a) {
                    body[a] = {};
                    ADDRESS_FIELDS.forEach(function (_a) {
                        var _b = __read(_a, 1), k = _b[0];
                        body[a][k] = form["".concat(a, ".").concat(k)].value.trim();
                    });
                });
                _a.label = 1;
            case 1:
                _a.trys.push([1, 3, , 4]);
                return [4 /*yield*/, api("admin/customers/" + editingCustomer.userId, { method: "PUT", body: body })];
            case 2:
                _a.sent();
                $("#customer-dialog").close();
                flash("Customer updated");
                loadCustomers();
                loadCustomerList();
                return [3 /*break*/, 4];
            case 3:
                err_7 = _a.sent();
                $("#customer-error").textContent = err_7.message;
                return [3 /*break*/, 4];
            case 4: return [2 /*return*/];
        }
    });
}); });
$("#customer-toggle").addEventListener("click", function () { return __awaiter(void 0, void 0, void 0, function () {
    var active, err_8;
    return __generator(this, function (_a) {
        switch (_a.label) {
            case 0:
                active = !editingCustomer.active;
                if (!active && !confirm("Disable ".concat(editingCustomer.email, "? They will not be able to sign in.")))
                    return [2 /*return*/];
                _a.label = 1;
            case 1:
                _a.trys.push([1, 3, , 4]);
                return [4 /*yield*/, api("admin/customers/".concat(editingCustomer.userId, "/status"), { method: "PUT", body: { active: active } })];
            case 2:
                _a.sent();
                $("#customer-dialog").close();
                flash(active ? "Account enabled" : "Account disabled");
                loadCustomers();
                return [3 /*break*/, 4];
            case 3:
                err_8 = _a.sent();
                $("#customer-error").textContent = err_8.message;
                return [3 /*break*/, 4];
            case 4: return [2 /*return*/];
        }
    });
}); });
// ---- inventory ----
function loadInventory() {
    return __awaiter(this, void 0, void 0, function () {
        var history, err_9;
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0:
                    _a.trys.push([0, 3, , 4]);
                    return [4 /*yield*/, loadProducts()];
                case 1:
                    _a.sent();
                    renderInventory();
                    return [4 /*yield*/, api("admin/inventory/history?limit=50")];
                case 2:
                    history = _a.sent();
                    $("#history").innerHTML = history.length
                        ? history.map(function (h) { return "\n        <tr>\n          <td>".concat(esc(h.changedAt), "</td>\n          <td>").concat(esc(h.productName), "</td>\n          <td class=\"num ").concat(h.change > 0 ? "pos" : "neg", "\">").concat(h.change > 0 ? "+" : "").concat(h.change, "</td>\n          <td class=\"num\">").concat(h.quantityAfter, "</td>\n          <td>").concat(esc(h.reason), "</td>\n        </tr>"); }).join("")
                        : emptyRow(5, "No inventory changes recorded yet");
                    return [3 /*break*/, 4];
                case 3:
                    err_9 = _a.sent();
                    flash(err_9.message, true);
                    return [3 /*break*/, 4];
                case 4: return [2 /*return*/];
            }
        });
    });
}
function renderInventory() {
    var text = $("#inventory-filter").value.trim().toLowerCase();
    var list = products
        .filter(function (p) { return !text || [p.name, p.brand, p.category, p.model].join(" ").toLowerCase().includes(text); })
        .sort(function (a, b) { return a.name.localeCompare(b.name); });
    $("#inventory").innerHTML = list.length
        ? list.map(function (p) { return "\n      <tr>\n        <td>".concat(p.imageUrl ? "<img src=\"".concat(esc(p.imageUrl), "\" alt=\"\" onerror=\"this.remove()\">") : "", "</td>\n        <td>").concat(esc(p.name), "<br><small>").concat(esc(p.model || ""), "</small></td>\n        <td>").concat(esc(p.category || ""), "</td>\n        <td>").concat(esc(p.brand || ""), "</td>\n        <td class=\"num\">").concat(money(p.price), "</td>\n        <td>").concat(stockPill(p.quantity), "</td>\n        <td>\n          <form class=\"adjust\" data-adjust=\"").concat(p.productId, "\">\n            <input type=\"number\" name=\"change\" step=\"1\" placeholder=\"+/-\" required aria-label=\"Stock change for ").concat(esc(p.name), "\">\n            <button class=\"btn-ghost btn-small\">Apply</button>\n          </form>\n        </td>\n        <td class=\"row-actions\">\n          <button class=\"btn-ghost btn-small\" data-edit=\"").concat(p.productId, "\">Edit</button>\n          <button class=\"btn-ghost btn-small btn-danger\" data-delete=\"").concat(p.productId, "\">Remove</button>\n        </td>\n      </tr>"); }).join("")
        : emptyRow(8, "No products found");
}
$("#inventory-filter").addEventListener("input", renderInventory);
document.addEventListener("submit", function (e) { return __awaiter(void 0, void 0, void 0, function () {
    var form, change, reason, p, err_10;
    return __generator(this, function (_a) {
        switch (_a.label) {
            case 0:
                form = e.target.closest("[data-adjust]");
                if (!form)
                    return [2 /*return*/];
                e.preventDefault();
                change = parseInt(form.change.value, 10);
                if (!Number.isInteger(change) || change === 0)
                    return [2 /*return*/];
                reason = change > 0 ? "Restock" : "Stock correction";
                _a.label = 1;
            case 1:
                _a.trys.push([1, 3, , 4]);
                return [4 /*yield*/, api("admin/products/".concat(form.dataset.adjust, "/inventory"), { method: "PUT", body: { change: change, reason: reason } })];
            case 2:
                p = _a.sent();
                flash("".concat(p.name, ": stock now ").concat(p.quantity));
                loadInventory();
                return [3 /*break*/, 4];
            case 3:
                err_10 = _a.sent();
                flash(err_10.message, true);
                return [3 /*break*/, 4];
            case 4: return [2 /*return*/];
        }
    });
}); });
function openProduct(product) {
    editingProduct = product;
    var form = $("#product-form");
    form.reset();
    $("#product-error").textContent = "";
    $("#product-title").textContent = product ? "Edit " + product.name : "Add product";
    if (product) {
        ["name", "description", "category", "brand", "model", "price", "quantity", "imageUrl"]
            .forEach(function (k) { form[k].value = product[k] == null ? "" : product[k]; });
    }
    $("#product-dialog").showModal();
}
$("#add-product").addEventListener("click", function () { return openProduct(null); });
$("#product-form").addEventListener("submit", function (e) { return __awaiter(void 0, void 0, void 0, function () {
    var form, body, err_11;
    return __generator(this, function (_a) {
        switch (_a.label) {
            case 0:
                e.preventDefault();
                form = e.target;
                body = {};
                ["name", "description", "category", "brand", "model", "imageUrl"].forEach(function (k) { body[k] = form[k].value.trim(); });
                body.price = parseFloat(form.price.value);
                body.quantity = parseInt(form.quantity.value, 10);
                _a.label = 1;
            case 1:
                _a.trys.push([1, 6, , 7]);
                if (!editingProduct) return [3 /*break*/, 3];
                return [4 /*yield*/, api("admin/products/" + editingProduct.productId, { method: "PUT", body: body })];
            case 2:
                _a.sent();
                flash("Product updated");
                return [3 /*break*/, 5];
            case 3: return [4 /*yield*/, api("admin/products", { method: "POST", body: body })];
            case 4:
                _a.sent();
                flash("Product added");
                _a.label = 5;
            case 5:
                $("#product-dialog").close();
                loadInventory();
                return [3 /*break*/, 7];
            case 6:
                err_11 = _a.sent();
                $("#product-error").textContent = err_11.message;
                return [3 /*break*/, 7];
            case 7: return [2 /*return*/];
        }
    });
}); });
function deleteProduct(id) {
    return __awaiter(this, void 0, void 0, function () {
        var p, err_12;
        return __generator(this, function (_a) {
            switch (_a.label) {
                case 0:
                    p = products.find(function (x) { return x.productId === id; });
                    if (!p || !confirm("Remove ".concat(p.name, " from the store?")))
                        return [2 /*return*/];
                    _a.label = 1;
                case 1:
                    _a.trys.push([1, 3, , 4]);
                    return [4 /*yield*/, api("admin/products/" + id, { method: "DELETE" })];
                case 2:
                    _a.sent();
                    flash("Product removed");
                    loadInventory();
                    return [3 /*break*/, 4];
                case 3:
                    err_12 = _a.sent();
                    flash(err_12.message, true);
                    return [3 /*break*/, 4];
                case 4: return [2 /*return*/];
            }
        });
    });
}
// ---- shared click handling ----
document.addEventListener("click", function (e) {
    var t = e.target;
    var order = t.closest("[data-order]");
    if (order) {
        e.preventDefault();
        showOrder(order.dataset.order);
        return;
    }
    var customer = t.closest("[data-customer]");
    if (customer)
        return showCustomer(customer.dataset.customer);
    var edit = t.closest("[data-edit]");
    if (edit)
        return openProduct(products.find(function (p) { return p.productId === Number(edit.dataset.edit); }));
    var del = t.closest("[data-delete]");
    if (del)
        return deleteProduct(Number(del.dataset.delete));
    if (t.closest("[data-close]"))
        t.closest("dialog").close();
});
// ---- start ----
api("admin/session").then(showApp).catch(showLogin);
