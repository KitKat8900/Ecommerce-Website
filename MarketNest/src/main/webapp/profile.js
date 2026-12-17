(function () {
    var request = window.MarketNestAccount.request;
    var status = window.MarketNestAccount.status;
    var form = document.getElementById("profile-form");
    var logout = document.getElementById("logout");
    var section = document.getElementById("password-section");
    if (!form || !logout || !section) { return; }
    var save = form.querySelector("button[type=submit]");
    var originalEmail = "";

    function emailChanged() {
        var changed = form.elements.email.value.trim().toLowerCase() !== originalEmail.toLowerCase();
        section.hidden = !changed;
        form.elements.currentPassword.required = changed;
        if (!changed) { form.elements.currentPassword.value = ""; }
        return changed;
    }
    function fill(customer) {
        var keys = ["firstName", "lastName", "email", "phone"];
        var i, key;
        for (i = 0; i < keys.length; i++) {
            key = keys[i];
            form.elements[key].value = customer[key] == null ? "" : customer[key];
        }
        originalEmail = customer.email;
        document.getElementById("profile-heading").textContent = "Hello, " + customer.firstName + "!";
        form.elements.currentPassword.value = "";
        emailChanged();
        form.hidden = false;
        logout.hidden = false;
    }
    function failure(error) {
        if (error.status === 401) {
            location.replace("login.html");
        } else {
            status(error.message, true);
        }
    }
    function finishSave() {
        form.elements.currentPassword.value = "";
        save.disabled = false;
        logout.disabled = false;
    }
    form.elements.email.addEventListener("input", emailChanged);
    form.addEventListener("submit", function (event) {
        event.preventDefault();
        var fields = form.elements;
        var body = {
            firstName: fields.firstName.value.trim(),
            lastName: fields.lastName.value.trim(),
            email: fields.email.value.trim(),
            phone: fields.phone.value.trim()
        };
        if (emailChanged()) { body.currentPassword = fields.currentPassword.value; }
        save.disabled = true;
        logout.disabled = true;
        request("profile", "PUT", body).then(function (customer) {
            fill(customer);
            status("Profile updated successfully.");
            finishSave();
        }).catch(function (error) {
            failure(error);
            finishSave();
        });
    });
    logout.addEventListener("click", function () {
        logout.disabled = true;
        save.disabled = true;
        request("auth/logout", "POST", {}).then(function () {
            location.replace("index.html");
        }).catch(function (error) {
            failure(error);
            logout.disabled = false;
            save.disabled = false;
        });
    });
    status("Loading your profile...");
    request("profile").then(function (customer) {
        fill(customer);
        status("");
    }).catch(failure);
}());
