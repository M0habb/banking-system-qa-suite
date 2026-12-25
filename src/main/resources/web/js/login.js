(function () {
    const form = document.getElementById("loginForm");
    const clientIdInput = document.getElementById("clientId");
    const passwordInput = document.getElementById("password");
    const errorMsg = document.getElementById("errorMsg");

    function showError(message) {
        errorMsg.textContent = message;
        errorMsg.classList.add("visible");
    }

    function clearError() {
        errorMsg.textContent = "";
        errorMsg.classList.remove("visible");
    }

    function validateClientSide(clientId, password, role) {
        if (!clientId || clientId.trim().length === 0) {
            return "Client ID cannot be blank.";
        }
        if (!/^ACC-\d{4}$/.test(clientId.trim())) {
            return "Invalid format. Expected format: ACC-XXXX.";
        }
        if (!password || password.length < 4) {
            return "Password must be at least 4 characters long.";
        }
        if (password.length > 8) {
            return "Password cannot exceed 8 characters.";
        }
        if (!/^[a-zA-Z0-9]+$/.test(password)) {
            return "Password must contain alphanumeric characters only.";
        }
        if (!role || (role !== "Client" && role !== "Administrator")) {
            return "Please select a user role.";
        }
        return null;
    }

    form.addEventListener("submit", async function (event) {
        event.preventDefault();
        clearError();

        const clientId = clientIdInput.value.trim();
        const password = passwordInput.value;
        const selectedRoleEl = document.querySelector('input[name="role"]:checked');
        const role = selectedRoleEl ? selectedRoleEl.value : null;

        const localError = validateClientSide(clientId, password, role);
        if (localError) {
            showError(localError);
            return;
        }

        try {
            const response = await fetch("/api/login", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ clientId, password, role })
            });
            const data = await response.json();
            if (!response.ok || !data.success) {
                showError(data.error || "Login failed.");
                return;
            }
            window.location.href = data.redirect;
        } catch (err) {
            // Standalone file fallback when BankingServer is not running
            if (role === "Administrator") {
                window.location.href = "admin.html";
            } else {
                window.location.href = "dashboard.html?account=" + encodeURIComponent(clientId);
            }
        }
    });
})();
