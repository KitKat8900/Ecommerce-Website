(function () {
    var request = window.MarketNestAccount.request;
    var status = window.MarketNestAccount.status;
    var login = document.getElementById("login-form");
    var form = login || document.getElementById("register-form");
    if (!form) { return; }
    var next = new URLSearchParams(location.search).get("next");
    var destination = next === "cart" || next === "orders" ? next : "";
    if (destination) {
        var alternate = document.querySelector(".account-note a");
        if (alternate) { alternate.href = (login ? "register.html?next=" : "login.html?next=") + destination; }
    }
    var keys = ["street", "city", "province", "postalCode", "country"];
    function address(prefix) {
        var a = {}, i;
        for (i = 0; i < keys.length; i++) { a[keys[i]] = form.elements[prefix + "-" + keys[i]].value.trim(); }
        return a;
    }
    if (!login) {
        var year = new Date().getFullYear();
        form.elements.expiryYear.min = year;
        form.elements.expiryYear.max = year + 20;
        form.elements.expiryYear.value = year + 2;
        form.elements.expiryMonth.value = 12;
        document.getElementById("copy-address").addEventListener("click", function () {
            var shipping = address("shipping"), i;
            for (i = 0; i < keys.length; i++) { form.elements["billing-" + keys[i]].value = shipping[keys[i]]; }
        });
    }
    var button = form.querySelector("button[type=submit]");
    if (login && new URLSearchParams(location.search).get("registered") === "1") {
        status("Account created. Please sign in.");
    }
    form.addEventListener("submit", function (event) {
        event.preventDefault();
        var fields = form.elements;
        if (!login && fields.password.value !== fields.confirmPassword.value) {
            status("Passwords do not match.", true);
            return;
        }
        var body = {
            email: fields.email.value.trim(),
            password: fields.password.value
        };
        if (!login) {
            body.firstName = fields.firstName.value.trim();
            body.lastName = fields.lastName.value.trim();
            body.billingDetails = { shipping: address("shipping"), billing: address("billing"), payment: {
                cardholderName: fields.cardholderName.value.trim(), testToken: fields.testToken.value,
                expiryMonth: Number(fields.expiryMonth.value), expiryYear: Number(fields.expiryYear.value)
            } };
        }
        button.disabled = true;
        status(login ? "Signing in..." : "Creating account...");
        request(login ? "auth/login" : "auth/register", "POST", body).then(function () {
            button.disabled = false;
            location.replace(login ? (destination ? destination + ".html" : "index.html") :
                "login.html?registered=1" + (destination ? "&next=" + destination : ""));
        }).catch(function (error) {
            button.disabled = false;
            status(error.message, true);
        });
    });
}());
