// Keep the catalogue and cart code in app.js unchanged.
(function () {
    var account = document.getElementById("account-link");
    var greeting = document.getElementById("account-greeting");
    var heading = document.getElementById("account-panel-heading");
    var primary = document.getElementById("account-panel-primary");
    var secondary = document.getElementById("account-panel-secondary");
    if (!account || !greeting || !heading || !primary || !secondary) {
        return;
    }
    function showGuest() {
        account.href = "login.html";
        greeting.textContent = "Hello, sign in";
        heading.textContent = "Sign in for the best experience";
        primary.href = "login.html";
        primary.textContent = "Sign in";
        secondary.href = "register.html";
        secondary.textContent = "Create an account";
    }
    function showCustomer(customer) {
        account.href = "profile.html";
        greeting.textContent = "Hello, " + customer.firstName;
        heading.textContent = "Welcome, " + customer.firstName + "!";
        primary.href = "profile.html";
        primary.textContent = "Your account";
        secondary.href = "profile.html";
        secondary.textContent = "Manage profile or sign out";
    }
    function refresh() {
        window.MarketNestAccount.request("auth/me").then(showCustomer).catch(function (error) {
            showGuest();
            if (error.status !== 401) {
                console.warn("Account status unavailable", error);
            }
        });
    }
    window.addEventListener("pageshow", refresh);
}());
