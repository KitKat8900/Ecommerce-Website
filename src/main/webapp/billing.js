(function () {
    var request = window.MarketNestAccount.request;
    var status = window.MarketNestAccount.status;
    var form = document.getElementById("billing-form");
    var fields = form.elements;
    var save = form.querySelector("button[type=submit]");
    var keys = ["street", "city", "province", "postalCode", "country"];
    var year = new Date().getFullYear();
    fields.expiryYear.min = year;
    fields.expiryYear.max = year + 20;
    function readAddress(prefix) {
        var a = {}, i;
        for (i = 0; i < keys.length; i++) { a[keys[i]] = fields[prefix + "-" + keys[i]].value.trim(); }
        return a;
    }
    function fillAddress(prefix, a) {
        var i;
        for (i = 0; i < keys.length; i++) { fields[prefix + "-" + keys[i]].value = a ? a[keys[i]] || "" : ""; }
    }
    function fill(data) {
        var p = data.payment || {};
        fillAddress("shipping", data.shipping);
        fillAddress("billing", data.billing);
        fields.cardholderName.value = p.cardholderName || "";
        fields.testToken.value = p.testToken || "TEST_APPROVE";
        fields.expiryMonth.value = p.expiryMonth || 12;
        fields.expiryYear.value = p.expiryYear || year + 2;
        form.hidden = false;
    }
    function failure(error) {
        if (error.status === 401) { location.replace("login.html"); }
        else { status(error.message, true); }
    }
    document.getElementById("copy-address").addEventListener("click", function () { fillAddress("billing", readAddress("shipping")); });
    form.addEventListener("submit", function (event) {
        event.preventDefault();
        var body = { shipping: readAddress("shipping"), billing: readAddress("billing"), payment: {
            cardholderName: fields.cardholderName.value.trim(), testToken: fields.testToken.value,
            expiryMonth: Number(fields.expiryMonth.value), expiryYear: Number(fields.expiryYear.value)
        } };
        save.disabled = true;
        status("Saving details...");
        request("billing", "PUT", body).then(function (data) {
            fill(data); save.disabled = false; status("Shipping and billing details saved.");
        }).catch(function (error) { save.disabled = false; failure(error); });
    });
    status("Loading details...");
    request("billing").then(function (data) { fill(data); status(""); }).catch(failure);
}());
