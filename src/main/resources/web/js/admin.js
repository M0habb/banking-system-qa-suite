(function () {
    const accountsBody = document.getElementById("accountsBody");
    const auditLogBody = document.getElementById("auditLogBody");
    const notificationEl = document.getElementById("adminNotification");

    const ALLOWED_TRANSITIONS = {
        Unverified: new Set(["AdminVerify", "AdminReject"]),
        Verified: new Set(["Violation", "AdminClose"]),
        Suspended: new Set(["Appeal", "AdminClose"]),
        Closed: new Set([])
    };

    const ACTION_DEFS = [
        { label: "Verify", trigger: "AdminVerify", css: "btn-success" },
        { label: "Reject", trigger: "AdminReject", css: "btn-danger" },
        { label: "Suspend", trigger: "Violation", css: "btn-warning" },
        { label: "Appeal", trigger: "Appeal", css: "btn-primary" },
        { label: "Close", trigger: "AdminClose", css: "btn-secondary" }
    ];

    function showToast(message, isSuccess) {
        notificationEl.textContent = message;
        notificationEl.className = "toast visible " + (isSuccess ? "toast-success" : "toast-error");
    }

    function formatCurrency(value) {
        const num = Number(value) || 0;
        return "$" + num.toLocaleString("en-US", {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
    }

    function badgeClassFor(status) {
        switch (status) {
            case "Verified": return "status-verified";
            case "Suspended": return "status-suspended";
            case "Closed": return "status-closed";
            default: return "status-unverified";
        }
    }

    function escapeHtml(str) {
        return String(str || "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    async function loadAccounts() {
        const res = await fetch("/api/accounts");
        const accounts = await res.json();
        accountsBody.innerHTML = "";

        for (const acc of accounts) {
            const tr = document.createElement("tr");
            tr.setAttribute("data-account-row", acc.accountNumber);

            const allowed = ALLOWED_TRANSITIONS[acc.status] || new Set();

            const tdAcc = document.createElement("td");
            tdAcc.innerHTML = '<a href="/dashboard.html?account=' + encodeURIComponent(acc.accountNumber) + '">' + escapeHtml(acc.accountNumber) + "</a>";

            const tdName = document.createElement("td");
            tdName.textContent = acc.clientName;

            const tdBal = document.createElement("td");
            tdBal.textContent = formatCurrency(acc.balance);

            const tdStatus = document.createElement("td");
            const badge = document.createElement("span");
            badge.className = "status-badge " + badgeClassFor(acc.status);
            badge.setAttribute("data-status-badge", acc.accountNumber);
            badge.textContent = acc.status;
            tdStatus.appendChild(badge);

            const tdActions = document.createElement("td");
            const actionsWrap = document.createElement("div");
            actionsWrap.className = "actions-cell";

            for (const act of ACTION_DEFS) {
                const btn = document.createElement("button");
                btn.type = "button";
                btn.className = "btn btn-sm " + act.css;
                btn.textContent = act.label;
                btn.setAttribute("data-account", acc.accountNumber);
                btn.setAttribute("data-trigger", act.trigger);
                btn.disabled = !allowed.has(act.trigger);
                btn.addEventListener("click", function () {
                    executeTransition(acc.accountNumber, act.trigger);
                });
                actionsWrap.appendChild(btn);
            }
            tdActions.appendChild(actionsWrap);

            tr.appendChild(tdAcc);
            tr.appendChild(tdName);
            tr.appendChild(tdBal);
            tr.appendChild(tdStatus);
            tr.appendChild(tdActions);
            accountsBody.appendChild(tr);
        }
    }

    async function loadAuditLog() {
        const res = await fetch("/api/admin/audit-log");
        const entries = await res.json();
        auditLogBody.innerHTML = "";

        if (!entries || entries.length === 0) {
            auditLogBody.innerHTML = '<tr><td colspan="4">No state transitions recorded yet.</td></tr>';
            return;
        }

        for (const entry of entries) {
            const tr = document.createElement("tr");
            tr.innerHTML =
                "<td>" + escapeHtml(entry.timestamp) + "</td>" +
                "<td>" + escapeHtml(entry.accountNumber) + "</td>" +
                "<td>" + escapeHtml(entry.trigger) + "</td>" +
                "<td>" + escapeHtml(entry.oldStatus) + " &rarr; " + escapeHtml(entry.newStatus) + "</td>";
            auditLogBody.appendChild(tr);
        }
    }

    async function executeTransition(accountNumber, trigger) {
        try {
            const res = await fetch("/api/admin/transition", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ accountNumber, trigger })
            });
            const data = await res.json();
            showToast(data.message || (data.success ? "Transition applied" : "Transition rejected"), !!data.success);
            await Promise.all([loadAccounts(), loadAuditLog()]);
        } catch (err) {
            showToast("Network error applying state transition.", false);
        }
    }

    Promise.all([loadAccounts(), loadAuditLog()]);
})();
