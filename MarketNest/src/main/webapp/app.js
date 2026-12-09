const API = "rest/products";
const CATEGORIES = ["Electronics", "Fashion", "Sports"];   // links shown in the top bar by default

let allProducts = [];
let cart = JSON.parse(localStorage.getItem("cart") || "[]");   // temporary, until the server-side cart exists
let browse = { field: null, value: null };                     // brand/model chosen in the top bar

const box = document.getElementById("products");
const title = document.getElementById("products-title");
const cartCount = document.querySelector(".cart-count");
const barLinks = document.getElementById("browse-links");
const browseBy = document.getElementById("browse-by");

const getId    = p => p.productId;
const getName  = p => p.name;
const getPrice = p => Number(p.price);
const getCat   = p => p.category;
const getBrand = p => p.brand;
const getImg   = p => p.imageUrl;
const getQty   = p => Number(p.quantity);

function esc(t) {
  const d = document.createElement("div");
  d.textContent = t;
  return d.innerHTML;
}

function render(items, heading) {
  title.textContent = heading;
  if (items.length === 0) {
    box.innerHTML = '<p class="empty">No products found.</p>';
    return;
  }
  box.innerHTML = items.map(p => {
    const qty = getQty(p);
    const stock = qty <= 0 ? "Out of stock" : qty <= 5 ? "Almost gone: " + qty + " left" : "";
    const img = getImg(p);
    return `
      <article class="product">
        <a href="#" class="thumb">
          ${img ? `<img src="${esc(img)}" alt="${esc(getName(p))}" onerror="this.replaceWith('🛍️')">` : "🛍️"}
        </a>
        <h3><a href="#">${esc(getName(p))}</a></h3>
        <div class="price"><strong>$${getPrice(p).toFixed(2)}</strong></div>
        ${stock ? `<small class="stock">${stock}</small>` : ""}
        <button class="add" data-id="${getId(p)}" ${qty <= 0 ? "disabled" : ""}>Add to cart</button>
      </article>`;
  }).join("");
}

function applyFilters() {
  const cat  = document.getElementById("search-category").value;
  const text = document.getElementById("search-input").value.trim().toLowerCase();
  const sort = document.getElementById("sort-select").value;

  let list = allProducts.filter(p =>
    (cat === "All" || getCat(p) === cat) &&
    (!browse.field || p[browse.field] === browse.value) &&
    (!text || [getName(p), getBrand(p), getCat(p), p.model, p.description]
      .join(" ").toLowerCase().includes(text)));

  if (sort === "price_asc")  list.sort((a, b) => getPrice(a) - getPrice(b));
  if (sort === "price_desc") list.sort((a, b) => getPrice(b) - getPrice(a));
  if (sort === "name_asc")   list.sort((a, b) => String(getName(a)).localeCompare(getName(b)));
  if (sort === "name_desc")  list.sort((a, b) => String(getName(b)).localeCompare(getName(a)));

  let heading;
  if (browse.field)      heading = browse.value;
  else if (cat !== "All") heading = cat;
  else                   heading = text ? `Results for "${text}"` : "Deals for you";

  render(list, heading);
}

// ---- top bar: categories, brands or models ----
function addLink(label, data) {
  const a = document.createElement("a");
  a.href = "#";
  a.textContent = label;
  Object.assign(a.dataset, data);
  barLinks.appendChild(a);
}

function buildBar(mode) {
  barLinks.innerHTML = "";
  if (mode === "brand" || mode === "model") {
    addLink("All", { browse: mode, value: "" });
    const values = [...new Set(allProducts.map(p => p[mode]).filter(Boolean))]
      .sort((a, b) => a.localeCompare(b));
    values.forEach(v => addLink(v, { browse: mode, value: v }));
  } else {
    addLink("All", { category: "All" });
    CATEGORIES.forEach(c => addLink(c, { category: c }));
  }
}

browseBy.addEventListener("change", () => {
  browse = { field: null, value: null };
  document.getElementById("search-category").value = "All";
  buildBar(browseBy.value);
  applyFilters();
});

function updateCartCount() {
  cartCount.textContent = cart.length;
  localStorage.setItem("cart", JSON.stringify(cart));
}

buildBar("category");

fetch(API)
  .then(res => res.json())
  .then(data => {
    allProducts = data;
    buildBar(browseBy.value);     // brands and models are known now
    applyFilters();
    updateCartCount();
  })
  .catch(err => {
    console.error("Could not load products:", err);
    box.innerHTML = '<p class="empty">Could not load products.</p>';
  });

document.addEventListener("click", e => {
  const link = e.target.closest("[data-category], [data-browse]");
  if (link) {
    e.preventDefault();
    if (link.dataset.browse) {
      browse = link.dataset.value
        ? { field: link.dataset.browse, value: link.dataset.value }
        : { field: null, value: null };
      document.getElementById("search-category").value = "All";
    } else {
      browse = { field: null, value: null };
      document.getElementById("search-category").value = link.dataset.category;
    }
    applyFilters();
  }

  const add = e.target.closest(".add");
  if (add) {
    cart.push(add.dataset.id);
    updateCartCount();
  }
});

document.getElementById("search-form").addEventListener("submit", e => {
  e.preventDefault();
  applyFilters();
});
document.getElementById("sort-select").addEventListener("change", applyFilters);