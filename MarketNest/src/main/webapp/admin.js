const API = "rest";
const LOW_STOCK = 5;

const $ = sel => document.querySelector(sel);

let products = [];
let customers = [];
let lastOrders = [];
let editingCustomer = null;
let editingProduct = null;

// ---- helpers ----

function esc(value) {
  const d = document.createElement("div");
  d.textContent = value == null ? "" : String(value);
  return d.innerHTML;
}

const money = n => "$" + Number(n || 0).toLocaleString("en-CA", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const fullName = u => `${u.firstName || ""} ${u.lastName || ""}`.trim();

async function api(path, options = {}) {
  const res = await fetch(`${API}/${path}`, {
    credentials: "same-origin",
    headers: options.body ? { "Content-Type": "application/json" } : {},
    ...options,
    body: options.body ? JSON.stringify(options.body) : undefined
  });
  let data = null;
  const text = await res.text();
  try { data = text ? JSON.parse(text) : null; } catch { data = text; }

  if (res.status === 401 && path !== "admin/login" && path !== "admin/session") {
    showLogin();
  }
  if (!res.ok) {
    const msg = (data && data.error) || (typeof data === "string" && data) || `Request failed (${res.status})`;
    throw new Error(msg);
  }
  return data;
}

function flash(message, isError = false) {
  const el = $("#flash");
  el.textContent = message;
  el.classList.toggle("error", isError);
  el.hidden = false;
  clearTimeout(flash.timer);
  flash.timer = setTimeout(() => { el.hidden = true; }, 4000);
}

function emptyRow(cols, text) {
  return `<tr><td colspan="${cols}" class="empty">${esc(text)}</td></tr>`;
}

function stockPill(qty) {
  if (qty <= 0) return `<span class="pill out">Out of stock</span>`;
  if (qty <= LOW_STOCK) return `<span class="pill low">Low: ${qty}</span>`;
  return `<span class="pill">${qty}</span>`;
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

$("#login-form").addEventListener("submit", async e => {
  e.preventDefault();
  const form = e.target;
  $("#login-error").textContent = "";
  try {
    const user = await api("admin/login", {
      method: "POST",
      body: { email: form.email.value, password: form.password.value }
    });
    form.reset();
    showApp(user);
  } catch (err) {
    $("#login-error").textContent = err.message;
  }
});

$("#logout-btn").addEventListener("click", async () => {
  await api("admin/logout", { method: "POST" }).catch(() => {});
  showLogin();
});

// ---- tabs ----

document.querySelectorAll(".tabs button").forEach(btn => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".tabs button").forEach(b => b.classList.toggle("active", b === btn));
    document.querySelectorAll(".tab-panel").forEach(p => { p.hidden = p.id !== "tab-" + btn.dataset.tab; });
    if (btn.dataset.tab === "overview") loadOverview();
    if (btn.dataset.tab === "sales") loadOrders();
    if (btn.dataset.tab === "customers") loadCustomers();
    if (btn.dataset.tab === "inventory") loadInventory();
  });
});

async function loadAll() {
  await Promise.all([loadProducts(), loadCustomerList()]).catch(err => flash(err.message, true));
  loadOverview();
}

async function loadProducts() {
  products = await api("products");
  const productSelect = $("#sales-filters").productId;
  const current = productSelect.value;
  productSelect.innerHTML = `<option value="">All products</option>` +
    [...products].sort((a, b) => a.name.localeCompare(b.name))
      .map(p => `<option value="${p.productId}">${esc(p.name)}</option>`).join("");
  productSelect.value = current;

  const cats = [...new Set(products.map(p => p.category).filter(Boolean))].sort();
  $("#category-list").innerHTML = cats.map(c => `<option value="${esc(c)}">`).join("");
}

async function loadCustomerList() {
  customers = await api("admin/customers");
  const select = $("#sales-filters").customerId;
  const current = select.value;
  select.innerHTML = `<option value="">All customers</option>` +
    customers.map(c => `<option value="${c.userId}">${esc(fullName(c))} (${esc(c.email)})</option>`).join("");
  select.value = current;
}

// ---- overview ----

async function loadOverview() {
  try {
    const s = await api("admin/stats");
    $("#stats").innerHTML = [
      ["Revenue", money(s.totalRevenue)],
      ["Orders", s.orderCount],
      ["Units sold", s.unitsSold],
      ["Customers", s.customerCount],
      ["Products", s.productCount],
      ["Low stock", s.lowStockCount]
    ].map(([label, value]) => `<div class="stat"><small>${label}</small><strong>${esc(value)}</strong></div>`).join("");

    renderChart(s.revenueByDay || []);

    $("#top-products").innerHTML = (s.topProducts || []).length
      ? s.topProducts.map(p => `<tr><td>${esc(p.productName)}</td><td class="num">${p.units}</td><td class="num">${money(p.revenue)}</td></tr>`).join("")
      : emptyRow(3, "No sales yet");

    const low = products.filter(p => p.quantity <= LOW_STOCK).sort((a, b) => a.quantity - b.quantity);
    $("#low-stock").innerHTML = low.length
      ? low.map(p => `<tr><td>${esc(p.name)}</td><td>${esc(p.brand)}</td><td>${stockPill(p.quantity)}</td></tr>`).join("")
      : emptyRow(3, "Everything is well stocked");
  } catch (err) {
    flash(err.message, true);
  }
}

function renderChart(days) {
  // fill in the days with no sales so the bars line up with dates
  const byDay = Object.fromEntries(days.map(d => [d.day, d]));
  const series = [];
  const today = new Date();
  for (let i = 29; i >= 0; i--) {
    const d = new Date(today.getFullYear(), today.getMonth(), today.getDate() - i);
    const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
    series.push({ day: key, revenue: byDay[key] ? byDay[key].revenue : 0, orders: byDay[key] ? byDay[key].orders : 0 });
  }
  const max = Math.max(1, ...series.map(d => d.revenue));
  $("#revenue-chart").innerHTML = series.map(d =>
    `<div class="bar" style="height:${(d.revenue / max) * 100}%" title="${d.day}: ${money(d.revenue)} (${d.orders} orders)"></div>`
  ).join("");
  let axis = $("#revenue-axis");
  if (!axis) {
    axis = document.createElement("div");
    axis.id = "revenue-axis";
    axis.className = "chart-axis";
    $("#revenue-chart").after(axis);
  }
  axis.innerHTML = `<span>${series[0].day}</span><span>${series[series.length - 1].day}</span>`;
}

// ---- sales history ----

function salesQuery() {
  const f = $("#sales-filters");
  const params = new URLSearchParams();
  ["customerId", "productId", "from", "to"].forEach(k => { if (f[k].value) params.set(k, f[k].value); });
  return params.toString();
}

async function loadOrders() {
  try {
    const q = salesQuery();
    lastOrders = await api("admin/orders" + (q ? "?" + q : ""));
    const total = lastOrders.reduce((sum, o) => sum + o.total, 0);
    const units = lastOrders.reduce((sum, o) => sum + o.itemCount, 0);
    $("#sales-summary").textContent = `${lastOrders.length} orders · ${units} items · ${money(total)}`;
    $("#orders").innerHTML = lastOrders.length
      ? lastOrders.map(o => `
        <tr>
          <td>#${o.orderId}</td>
          <td>${esc(o.orderDate)}</td>
          <td>${esc(o.customerName)}<br><small>${esc(o.customerEmail)}</small></td>
          <td class="num">${o.itemCount}</td>
          <td class="num">${money(o.total)}</td>
          <td><span class="pill">${esc(o.status)}</span></td>
          <td class="row-actions"><button class="btn-ghost btn-small" data-order="${o.orderId}">Details</button></td>
        </tr>`).join("")
      : emptyRow(7, "No orders match these filters");
  } catch (err) {
    flash(err.message, true);
  }
}

$("#sales-filters").addEventListener("submit", e => { e.preventDefault(); loadOrders(); });
$("#sales-filters").addEventListener("reset", () => setTimeout(loadOrders));

async function showOrder(id) {
  try {
    const o = await api("admin/orders/" + id);
    $("#order-detail").innerHTML = `
      <h2>Order #${o.orderId}</h2>
      <dl class="detail-meta">
        <dt>Date</dt><dd>${esc(o.orderDate)}</dd>
        <dt>Customer</dt><dd>${esc(o.customerName)} (${esc(o.customerEmail)})</dd>
        <dt>Status</dt><dd>${esc(o.status)}</dd>
        <dt>Ship to</dt><dd>${esc(o.shippingAddress || "-")}</dd>
        <dt>Bill to</dt><dd>${esc(o.billingAddress || "-")}</dd>
      </dl>
      <table class="data">
        <thead><tr><th>Product</th><th class="num">Price</th><th class="num">Qty</th><th class="num">Total</th></tr></thead>
        <tbody>${o.items.map(i => `
          <tr><td>${esc(i.productName)}</td><td class="num">${money(i.unitPrice)}</td>
          <td class="num">${i.quantity}</td><td class="num">${money(i.lineTotal)}</td></tr>`).join("")}
          <tr><td colspan="3"><strong>Order total</strong></td><td class="num"><strong>${money(o.total)}</strong></td></tr>
        </tbody>
      </table>`;
    $("#order-dialog").showModal();
  } catch (err) {
    flash(err.message, true);
  }
}

// csv of whatever the current filters show, one row per line item
$("#export-csv").addEventListener("click", () => {
  if (!lastOrders.length) {
    flash("Nothing to export", true);
    return;
  }
  const cell = v => `"${String(v == null ? "" : v).replace(/"/g, '""')}"`;
  const rows = [["order_id", "date", "customer", "email", "product", "quantity", "unit_price", "line_total", "order_total"]];
  lastOrders.forEach(o => o.items.forEach(i => rows.push(
    [o.orderId, o.orderDate, o.customerName, o.customerEmail, i.productName, i.quantity, i.unitPrice, i.lineTotal, o.total])));
  const blob = new Blob([rows.map(r => r.map(cell).join(",")).join("\n")], { type: "text/csv" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = `sales-${new Date().toISOString().slice(0, 10)}.csv`;
  a.click();
  URL.revokeObjectURL(a.href);
});

// ---- customers ----

async function loadCustomers() {
  try {
    const search = $("#customer-search").search.value.trim();
    const list = await api("admin/customers" + (search ? "?search=" + encodeURIComponent(search) : ""));
    $("#customers").innerHTML = list.length
      ? list.map(c => `
        <tr class="${c.active ? "" : "muted"}">
          <td>${esc(fullName(c))}</td>
          <td>${esc(c.email)}</td>
          <td class="num">${c.orderCount}</td>
          <td class="num">${money(c.totalSpent)}</td>
          <td>${c.active ? `<span class="pill">Active</span>` : `<span class="pill off">Disabled</span>`}</td>
          <td class="row-actions"><button class="btn-ghost btn-small" data-customer="${c.userId}">View / edit</button></td>
        </tr>`).join("")
      : emptyRow(6, "No customers found");
  } catch (err) {
    flash(err.message, true);
  }
}

$("#customer-search").addEventListener("submit", e => { e.preventDefault(); loadCustomers(); });

const ADDRESS_FIELDS = [["street", "Street"], ["city", "City"], ["province", "Province"], ["zip", "Postal code"], ["country", "Country"]];

document.querySelectorAll("[data-address]").forEach(box => {
  box.innerHTML = ADDRESS_FIELDS.map(([key, label]) =>
    `<label${key === "street" ? ' class="span-2"' : ""}>${label} <input name="${box.dataset.address}.${key}" maxlength="200"></label>`).join("");
});

async function showCustomer(id) {
  try {
    const { customer, orders } = await api("admin/customers/" + id);
    editingCustomer = customer;
    const form = $("#customer-form");
    $("#customer-title").textContent = fullName(customer) || customer.email;
    $("#customer-error").textContent = "";
    ["firstName", "lastName", "email", "phone", "cardHolder", "cardLast4", "cardExpiry"]
      .forEach(k => { form[k].value = customer[k] || ""; });
    ["shippingAddress", "billingAddress"].forEach(a => ADDRESS_FIELDS.forEach(([k]) => {
      form[`${a}.${k}`].value = (customer[a] && customer[a][k]) || "";
    }));
    $("#customer-toggle").textContent = customer.active ? "Disable account" : "Enable account";
    $("#customer-toggle").classList.toggle("btn-danger", customer.active);

    $("#customer-orders").innerHTML = orders.length
      ? orders.map(o => `<tr><td><a href="#" data-order="${o.orderId}">#${o.orderId}</a></td><td>${esc(o.orderDate)}</td>
          <td class="num">${o.itemCount}</td><td class="num">${money(o.total)}</td></tr>`).join("")
      : emptyRow(4, "No purchases yet");
    $("#customer-dialog").showModal();
  } catch (err) {
    flash(err.message, true);
  }
}

$("#customer-form").addEventListener("submit", async e => {
  e.preventDefault();
  const form = e.target;
  const body = {};
  ["firstName", "lastName", "email", "phone", "cardHolder", "cardLast4", "cardExpiry"]
    .forEach(k => { body[k] = form[k].value.trim(); });
  ["shippingAddress", "billingAddress"].forEach(a => {
    body[a] = {};
    ADDRESS_FIELDS.forEach(([k]) => { body[a][k] = form[`${a}.${k}`].value.trim(); });
  });
  try {
    await api("admin/customers/" + editingCustomer.userId, { method: "PUT", body });
    $("#customer-dialog").close();
    flash("Customer updated");
    loadCustomers();
    loadCustomerList();
  } catch (err) {
    $("#customer-error").textContent = err.message;
  }
});

$("#customer-toggle").addEventListener("click", async () => {
  const active = !editingCustomer.active;
  if (!active && !confirm(`Disable ${editingCustomer.email}? They will not be able to sign in.`)) return;
  try {
    await api(`admin/customers/${editingCustomer.userId}/status`, { method: "PUT", body: { active } });
    $("#customer-dialog").close();
    flash(active ? "Account enabled" : "Account disabled");
    loadCustomers();
  } catch (err) {
    $("#customer-error").textContent = err.message;
  }
});

// ---- inventory ----

async function loadInventory() {
  try {
    await loadProducts();
    renderInventory();
    const history = await api("admin/inventory/history?limit=50");
    $("#history").innerHTML = history.length
      ? history.map(h => `
        <tr>
          <td>${esc(h.changedAt)}</td>
          <td>${esc(h.productName)}</td>
          <td class="num ${h.change > 0 ? "pos" : "neg"}">${h.change > 0 ? "+" : ""}${h.change}</td>
          <td class="num">${h.quantityAfter}</td>
          <td>${esc(h.reason)}</td>
        </tr>`).join("")
      : emptyRow(5, "No inventory changes recorded yet");
  } catch (err) {
    flash(err.message, true);
  }
}

function renderInventory() {
  const text = $("#inventory-filter").value.trim().toLowerCase();
  const list = products
    .filter(p => !text || [p.name, p.brand, p.category, p.model].join(" ").toLowerCase().includes(text))
    .sort((a, b) => a.name.localeCompare(b.name));

  $("#inventory").innerHTML = list.length
    ? list.map(p => `
      <tr>
        <td>${p.imageUrl ? `<img src="${esc(p.imageUrl)}" alt="" onerror="this.remove()">` : ""}</td>
        <td>${esc(p.name)}<br><small>${esc(p.model || "")}</small></td>
        <td>${esc(p.category || "")}</td>
        <td>${esc(p.brand || "")}</td>
        <td class="num">${money(p.price)}</td>
        <td>${stockPill(p.quantity)}</td>
        <td>
          <form class="adjust" data-adjust="${p.productId}">
            <input type="number" name="change" step="1" placeholder="+/-" required aria-label="Stock change for ${esc(p.name)}">
            <button class="btn-ghost btn-small">Apply</button>
          </form>
        </td>
        <td class="row-actions">
          <button class="btn-ghost btn-small" data-edit="${p.productId}">Edit</button>
          <button class="btn-ghost btn-small btn-danger" data-delete="${p.productId}">Remove</button>
        </td>
      </tr>`).join("")
    : emptyRow(8, "No products found");
}

$("#inventory-filter").addEventListener("input", renderInventory);

document.addEventListener("submit", async e => {
  const form = e.target.closest("[data-adjust]");
  if (!form) return;
  e.preventDefault();
  const change = parseInt(form.change.value, 10);
  if (!Number.isInteger(change) || change === 0) return;
  const reason = change > 0 ? "Restock" : "Stock correction";
  try {
    const p = await api(`admin/products/${form.dataset.adjust}/inventory`, { method: "PUT", body: { change, reason } });
    flash(`${p.name}: stock now ${p.quantity}`);
    loadInventory();
  } catch (err) {
    flash(err.message, true);
  }
});

function openProduct(product) {
  editingProduct = product;
  const form = $("#product-form");
  form.reset();
  $("#product-error").textContent = "";
  $("#product-title").textContent = product ? "Edit " + product.name : "Add product";
  if (product) {
    ["name", "description", "category", "brand", "model", "price", "quantity", "imageUrl"]
      .forEach(k => { form[k].value = product[k] == null ? "" : product[k]; });
  }
  $("#product-dialog").showModal();
}

$("#add-product").addEventListener("click", () => openProduct(null));

$("#product-form").addEventListener("submit", async e => {
  e.preventDefault();
  const form = e.target;
  const body = {};
  ["name", "description", "category", "brand", "model", "imageUrl"].forEach(k => { body[k] = form[k].value.trim(); });
  body.price = parseFloat(form.price.value);
  body.quantity = parseInt(form.quantity.value, 10);
  try {
    if (editingProduct) {
      await api("admin/products/" + editingProduct.productId, { method: "PUT", body });
      flash("Product updated");
    } else {
      await api("admin/products", { method: "POST", body });
      flash("Product added");
    }
    $("#product-dialog").close();
    loadInventory();
  } catch (err) {
    $("#product-error").textContent = err.message;
  }
});

async function deleteProduct(id) {
  const p = products.find(x => x.productId === id);
  if (!p || !confirm(`Remove ${p.name} from the store?`)) return;
  try {
    await api("admin/products/" + id, { method: "DELETE" });
    flash("Product removed");
    loadInventory();
  } catch (err) {
    flash(err.message, true);
  }
}

// ---- shared click handling ----

document.addEventListener("click", e => {
  const t = e.target;
  const order = t.closest("[data-order]");
  if (order) {
    e.preventDefault();
    showOrder(order.dataset.order);
    return;
  }
  const customer = t.closest("[data-customer]");
  if (customer) return showCustomer(customer.dataset.customer);

  const edit = t.closest("[data-edit]");
  if (edit) return openProduct(products.find(p => p.productId === Number(edit.dataset.edit)));

  const del = t.closest("[data-delete]");
  if (del) return deleteProduct(Number(del.dataset.delete));

  if (t.closest("[data-close]")) t.closest("dialog").close();
});

// ---- start ----

api("admin/session").then(showApp).catch(showLogin);
