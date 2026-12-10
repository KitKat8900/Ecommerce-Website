// Shared same-origin API helper. The browser manages JSESSIONID.
window.MarketNestAccount = (function () {
    function request(path, method, body) {
        var options = {
            method: method || "GET",
            credentials: "same-origin",
            cache: "no-store",
            headers: { Accept: "application/json" }
        };
        if (body !== undefined) {
            options.headers["Content-Type"] = "application/json";
            options.body = JSON.stringify(body);
        }
        return fetch("rest/" + path, options).then(function (response) {
            return response.json().catch(function () {
                return null;
            }).then(function (data) {
                if (!response.ok) {
                    var error = new Error((data && data.message) ||
                        "Request failed (" + response.status + ").");
                    error.status = response.status;
                    throw error;
                }
                if (!data) {
                    throw new Error("Unexpected server response.");
                }
                return data;
            });
        });
    }

    function status(message, error) {
        var el = document.getElementById("account-status");
        if (el) {
            el.textContent = message;
            el.setAttribute("data-error", String(!!error));
        }
    }
    return { request: request, status: status };
}());
