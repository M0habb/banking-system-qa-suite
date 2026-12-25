(function () {
    const params = new URLSearchParams(window.location.search);
    const currentAccountNo = params.get("account") || "ACC-1001";

    const clientNameEl = document.getElementById("clientName");
    const accountNumberEl = document.getElementById("accountNumber");
    const accountBalanceEl = document.getElementById("accountBalance");
    const creditScoreEl = document.getElementById("creditScore");
    const statusBadgeEl = document.getElementById("statusBadge");

    const amountInput = document.getElementById("amountInput");
    const targetAccountInput = document.getElementById("targetAccountInput");
    const inlineErrorEl = document.getElementById("inlineError");
    const notificationBox = document.getElementById("notificationBox");

    const depositBtn = document.getElementById("depositBtn");
    const withdrawBtn = document.getElementById("withdrawBtn");
    const transferBtn = document.getElementById("transferBtn");
    const viewStatementBtn = document.getElementById("viewStatementBtn");

    const statementSection = document.getElementById("statementSection");
    const statementBody = document.getElementById("statementBody");

    let latestStatement = [];

    function formatCurrency(value) {
        const num = Number(value) || 0;
        return "$" + num.toLocaleString("en-US", {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
    }

    function showToast(message, isSuccess) {
        notificationBox.textContent = message;
        notificationBox.className = "toast visible " + (isSuccess ? "toast-success" : "toast-error");
    }

    function showInlineError(message) {
        inlineErrorEl.textContent = message;
        inlineErrorEl.classList.add("visible");
    }

    function clearInlineError() {
        inlineErrorEl.textContent = "";
        inlineErrorEl.classList.remove("visible");
    }

    function applyStatusUI(status) {
        statusBadgeEl.textContent = status;
        statusBadgeEl.className = "status-badge";

        if (status === "Verified") {
            statusBadgeEl.classList.add("status-verified");
            depositBtn.disabled = false;
            withdrawBtn.disabled = false;
            transferBtn.disabled = false;
            viewStatementBtn.disabled = false;
        } else if (status === "Suspended") {
            statusBadgeEl.classList.add("status-suspended");
            depositBtn.disabled = false;
            withdrawBtn.disabled = true;
            transferBtn.disabled = true;
            viewStatementBtn.disabled = false;
        } else if (status === "Closed") {
            statusBadgeEl.classList.add("status-closed");
            depositBtn.disabled = true;
            withdrawBtn.disabled = true;
            transferBtn.disabled = true;
            viewStatementBtn.disabled = false;
        } else {
            statusBadgeEl.classList.add("status-unverified");
            depositBtn.disabled = true;
            withdrawBtn.disabled = true;
            transferBtn.disabled = true;
            viewStatementBtn.disabled = true;
        }
    }

    function renderStatement(entries) {
        latestStatement = entries || [];
        statementBody.innerHTML = "";
        if (latestStatement.length === 0) {
            statementBody.innerHTML = '<tr><td colspan="5">No transactions recorded yet.</td></tr>';
            return;
        }
        for (const entry of latestStatement) {
            const tr = document.createElement("tr");
            tr.innerHTML =
                "<td>" + escapeHtml(entry.timestamp) + "</td>" +
                "<td>" + escapeHtml(entry.type) + "</td>" +
                "<td>" + formatCurrency(entry.amount) + "</td>" +
                "<td>" + formatCurrency(entry.balanceAfter) + "</td>" +
                "<td>" + escapeHtml(entry.details) + "</td>";
            statementBody.appendChild(tr);
        }
    }

    function escapeHtml(str) {
        return String(str || "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    async function loadAccount() {
        try {
            const res = await fetch("/api/accounts/" + encodeURIComponent(currentAccountNo));
            if (!res.ok) {
                showToast("Account " + currentAccountNo + " not found.", false);
                return;
            }
            const data = await res.json();
            clientNameEl.textContent = data.clientName;
            accountNumberEl.textContent = data.accountNumber;
            accountBalanceEl.textContent = formatCurrency(data.balance);
            creditScoreEl.textContent = data.creditScore;
            applyStatusUI(data.status);
            renderStatement(data.statement);
        } catch (err) {
            showToast("Unable to reach BankingServer.", false);
        }
    }

    function parseAndValidateAmount() {
        clearInlineError();
        const raw = amountInput.value.trim();
        if (raw === "") {
            showInlineError("Please enter a transaction amount.");
            return null;
        }
        const parsed = Number(raw);
        if (!Number.isFinite(parsed) || isNaN(parsed)) {
            showInlineError("Amount must be a valid numeric value.");
            return null;
        }
        if (parsed <= 0) {
            showInlineError("Amount must be greater than zero.");
            return null;
        }
        return parsed;
    }

    async function executeTransaction(endpoint, payload) {
        try {
            const res = await fetch(endpoint, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });
            const data = await res.json();
            showToast(data.message || (data.success ? "Transaction successful" : "Transaction failed"), !!data.success);
            await loadAccount();
        } catch (err) {
            showToast("Network error while processing transaction.", false);
        }
    }

    depositBtn.addEventListener("click", function () {
        const amount = parseAndValidateAmount();
        if (amount === null) return;
        executeTransaction("/api/transactions/deposit", {
            accountNumber: currentAccountNo,
            amount: amount
        });
    });

    withdrawBtn.addEventListener("click", function () {
        const amount = parseAndValidateAmount();
        if (amount === null) return;
        executeTransaction("/api/transactions/withdraw", {
            accountNumber: currentAccountNo,
            amount: amount
        });
    });

    transferBtn.addEventListener("click", function () {
        const amount = parseAndValidateAmount();
        if (amount === null) return;
        const target = targetAccountInput.value.trim();
        if (!/^ACC-\d{4}$/.test(target)) {
            showInlineError("Target account must match format ACC-XXXX.");
            return;
        }
        executeTransaction("/api/transactions/transfer", {
            sourceAccount: currentAccountNo,
            targetAccount: target,
            amount: amount
        });
    });

    viewStatementBtn.addEventListener("click", function () {
        statementSection.classList.toggle("hidden");
        renderStatement(latestStatement);
    });

    loadAccount();
})();
