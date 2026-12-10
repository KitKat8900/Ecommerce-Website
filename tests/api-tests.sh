#!/usr/bin/env bash
# curl tests for the product and admin apis
# usage: BASE_URL=http://localhost:8080 ADMIN_EMAIL=... ADMIN_PASSWORD=... ./tests/api-tests.sh

BASE_URL="${BASE_URL:-http://localhost:8080}"
API="$BASE_URL/rest"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@marketnest.com}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-admin123}"

JAR="$(mktemp)"
BODY="$(mktemp)"
trap 'rm -f "$JAR" "$BODY"' EXIT

pass=0
fail=0

# check <name> <expected status> <curl args...>
check() {
  local name="$1" expected="$2"
  shift 2
  local status
  status=$(curl -s -o "$BODY" -w "%{http_code}" -b "$JAR" -c "$JAR" "$@")
  if [ "$status" = "$expected" ]; then
    pass=$((pass + 1))
    echo "PASS  $name ($status)"
  else
    fail=$((fail + 1))
    echo "FAIL  $name: expected $expected, got $status"
    head -c 300 "$BODY"; echo
  fi
}

field() {
  grep -o "\"$1\":[0-9]*" "$BODY" | head -1 | cut -d: -f2
}

echo "== products (public)"
check "list products" 200 "$API/products"
check "get product 1" 200 "$API/products/1"
check "missing product" 404 "$API/products/999999"
check "search" 200 "$API/products/search?keyword=apple"
check "search without keyword" 400 "$API/products/search"
check "category filter" 200 "$API/products/category/Electronics"
check "sort by price desc" 200 "$API/products/sort?sortBy=price&order=desc"

echo "== admin auth"
check "stats without login" 401 "$API/admin/stats"
check "product delete without login" 401 -X DELETE "$API/products/1"
check "login missing fields" 400 -H "Content-Type: application/json" -d '{}' "$API/admin/login"
check "login wrong password" 401 -H "Content-Type: application/json" \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"wrong-password\"}" "$API/admin/login"
check "login" 200 -H "Content-Type: application/json" \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" "$API/admin/login"
check "session" 200 "$API/admin/session"

echo "== sales"
check "stats" 200 "$API/admin/stats"
check "all orders" 200 "$API/admin/orders"
check "orders by date" 200 "$API/admin/orders?from=2020-01-01&to=2100-01-01"
check "orders bad date" 400 "$API/admin/orders?from=yesterday"
check "orders by product" 200 "$API/admin/orders?productId=1"
check "missing order" 404 "$API/admin/orders/999999"

echo "== customers"
check "list customers" 200 "$API/admin/customers"
check "search customers" 200 "$API/admin/customers?search=doe"
check "missing customer" 404 "$API/admin/customers/999999"
check "update customer invalid email" 400 -X PUT -H "Content-Type: application/json" \
  -d '{"email":"not-an-email","firstName":"A","lastName":"B"}' "$API/admin/customers/2"
check "status needs body" 400 -X PUT -H "Content-Type: application/json" -d '{}' "$API/admin/customers/2/status"

echo "== inventory"
check "add product invalid" 400 -H "Content-Type: application/json" \
  -d '{"name":"","price":-5,"quantity":1}' "$API/admin/products"
check "add product" 201 -H "Content-Type: application/json" \
  -d '{"name":"API Test Item","description":"created by api-tests.sh","category":"Test","brand":"Test","price":9.99,"quantity":10}' \
  "$API/admin/products"
NEW_ID=$(field productId)
echo "      new product id: $NEW_ID"

check "restock +5" 200 -X PUT -H "Content-Type: application/json" \
  -d '{"change":5,"reason":"restock"}' "$API/admin/products/$NEW_ID/inventory"
check "reduce below zero" 400 -X PUT -H "Content-Type: application/json" \
  -d '{"change":-1000}' "$API/admin/products/$NEW_ID/inventory"
check "set level" 200 -X PUT -H "Content-Type: application/json" \
  -d '{"quantity":3}' "$API/admin/products/$NEW_ID/inventory"
check "change and quantity together" 400 -X PUT -H "Content-Type: application/json" \
  -d '{"change":1,"quantity":3}' "$API/admin/products/$NEW_ID/inventory"
check "edit product" 200 -X PUT -H "Content-Type: application/json" \
  -d '{"name":"API Test Item v2","category":"Test","brand":"Test","price":12.5,"quantity":3}' \
  "$API/admin/products/$NEW_ID"
check "history for product" 200 "$API/admin/inventory/history?productId=$NEW_ID"
check "delete product" 200 -X DELETE "$API/admin/products/$NEW_ID"
check "delete again" 404 -X DELETE "$API/admin/products/$NEW_ID"

echo "== logout"
check "logout" 200 -X POST "$API/admin/logout"
check "stats after logout" 401 "$API/admin/stats"

echo
echo "$pass passed, $fail failed"
[ "$fail" -eq 0 ]
