"use strict";

/*
 * Presentation UI for the Banking Transaction Processing System.
 * Plain JavaScript, no external libraries. Data from the server is
 * always inserted with textContent, never as HTML.
 */

// ---------------------------------------------------------------- helpers

const $ = (selector) => document.querySelector(selector);

/** Creates an element. children may be strings, nodes, null or arrays. */
function h(tag, props, ...children) {
    const element = document.createElement(tag);
    for (const [key, value] of Object.entries(props || {})) {
        if (value === null || value === undefined || value === false) continue;
        if (key === "class") element.className = value;
        else if (key.startsWith("on")) element.addEventListener(key.slice(2), value);
        else element.setAttribute(key, value);
    }
    for (const child of children.flat(Infinity)) {
        if (child === null || child === undefined || child === false) continue;
        element.append(child instanceof Node ? child : String(child));
    }
    return element;
}

async function api(path, options = {}) {
    const init = { headers: {}, ...options };
    if (init.body !== undefined) {
        init.method = init.method || "POST";
        init.headers["Content-Type"] = "application/json";
        init.body = JSON.stringify(init.body);
    }
    let response;
    try {
        response = await fetch(path, init);
    } catch (error) {
        setConnection(false);
        throw new Error("The server is not reachable. Is the application running?");
    }
    const text = await response.text();
    const data = text ? JSON.parse(text) : null;
    if (!response.ok) {
        throw new Error((data && data.error) || ("HTTP " + response.status));
    }
    return data;
}

/** Formats an exact decimal string as Indian rupees without floating point. */
function money(value) {
    if (value === null || value === undefined || value === "") return "-";
    const text = String(value);
    const match = /^(-?)(\d+)(?:\.(\d+))?$/.exec(text);
    if (!match) return text; // e.g. an invalid amount in a REJECTED request
    const [, sign, whole, fraction = ""] = match;
    const last3 = whole.slice(-3);
    const rest = whole.slice(0, -3).replace(/\B(?=(\d{2})+(?!\d))/g, ",");
    const grouped = rest ? rest + "," + last3 : last3;
    return sign + "₹" + grouped + "." + (fraction + "00").slice(0, 2);
}

function count(value) {
    return Number(value || 0).toLocaleString("en-IN");
}

function dateTime(value) {
    if (!value) return "-";
    const date = new Date(value);
    return isNaN(date) ? String(value) : date.toLocaleString("en-IN");
}

function pill(text) {
    return text ? h("span", { class: "pill " + text }, text) : "-";
}

function label(text) {
    if (!text) return "-";
    if (text === "ATM") return "ATM";
    return String(text).replaceAll("_", " ").toLowerCase()
        .replace(/^\w/, (c) => c.toUpperCase())
        .replace(/\bid\b/, "ID");
}

let toastTimer;
function toast(message, kind) {
    const element = $("#toast");
    element.textContent = message;
    element.className = "toast" + (kind === "info" ? " info" : "");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => element.classList.add("hidden"), 5000);
}

function busy(on, text) {
    $("#overlay-text").textContent = text || "Working…";
    $("#overlay").classList.toggle("hidden", !on);
    document.querySelectorAll("button").forEach((b) => (b.disabled = on));
}

function setConnection(ok, database) {
    const badge = $("#db-badge");
    badge.className = "db-badge " + (ok ? "ok" : "down");
    badge.textContent = ok ? "Connected: " + database : "Not connected";
}

/**
 * Builds a table. columns: [{ key, title, num, render }].
 * onRow(row) makes rows clickable.
 */
function table(rows, columns, onRow) {
    if (!rows || rows.length === 0) {
        return h("div", { class: "empty" }, "No rows.");
    }
    return h("table", null,
        h("thead", null, h("tr", null,
            columns.map((c) => h("th", { class: c.num ? "num" : null }, c.title)))),
        h("tbody", null, rows.map((row) => h("tr", {
                class: onRow ? "clickable" : null,
                onclick: onRow ? () => onRow(row) : null
            },
            columns.map((c) => h("td", { class: c.num ? "num" : null },
                c.render ? c.render(row[c.key], row) : (row[c.key] ?? "-")))))));
}

const TXN_COLUMNS = [
    // A rejected request does not reserve its ID (ADR-020).
    { key: "transaction_id", title: "Transaction ID",
        render: (v) => v || h("span", { class: "muted" }, "(not reserved)") },
    { key: "transaction_type", title: "Type", render: label },
    { key: "source_account", title: "From" },
    { key: "destination_account", title: "To" },
    { key: "amount", title: "Amount", num: true, render: money },
    { key: "channel", title: "Channel", render: label },
    { key: "status", title: "Status", render: pill },
    { key: "error_category", title: "Reason", render: (v) => (v ? label(v) : "") },
    { key: "created_at", title: "Created", render: dateTime }
];

// ---------------------------------------------------------------- tabs

const loaders = {};

function showTab(name) {
    if (!document.getElementById(name)) name = "dashboard";
    if (location.hash !== "#" + name) history.replaceState(null, "", "#" + name);
    document.querySelectorAll("#tabs button").forEach((b) =>
        b.classList.toggle("active", b.dataset.tab === name));
    document.querySelectorAll(".tab-panel").forEach((p) =>
        p.classList.toggle("active", p.id === name));
    if (loaders[name]) loaders[name]().catch((e) => toast(e.message));
}

document.querySelectorAll("#tabs button").forEach((b) =>
    b.addEventListener("click", () => showTab(b.dataset.tab)));
// Links, bookmarks and the Back button change only the hash.
window.addEventListener("hashchange", () => showTab(location.hash.slice(1)));
document.querySelectorAll("[data-goto]").forEach((b) =>
    b.addEventListener("click", () => showTab(b.dataset.goto)));

// ---------------------------------------------------------------- dashboard

function card(title, value, note, color) {
    return h("div", { class: "card " + (color || "") },
        h("div", { class: "card-label" }, title),
        h("div", { class: "card-value" }, value),
        note ? h("div", { class: "card-note" }, note) : null);
}

loaders.dashboard = async function () {
    const [summary, recent] = await Promise.all([
        api("/api/summary"), api("/api/transactions")]);
    setConnection(true, summary.database);

    const s = summary.transactions_by_status;
    const healthy = Number(summary.negative_balances) === 0 && Number(s.PROCESSING) === 0;
    $("#empty-hint").classList.toggle("hidden", Number(summary.accounts) > 0);
    $("#summary-cards").replaceChildren(
        card("Accounts", count(summary.accounts),
            count(summary.active_accounts) + " active, "
            + count(summary.accounts - summary.active_accounts) + " inactive"),
        card("Total balance", money(summary.total_balance),
            count(summary.customers) + " customers"),
        card("Transactions", count(summary.transactions), "All statuses"),
        card("Successful", count(s.SUCCESS), "Committed", "green"),
        card("Failed", count(s.FAILED), "Valid but could not complete", "red"),
        card("Rejected", count(s.REJECTED), "Invalid input or duplicate", "amber"),
        card("Integrity", healthy ? "Healthy" : "Check",
            count(summary.negative_balances) + " negative balances, "
            + count(s.PROCESSING) + " stuck", healthy ? "green" : "red"));

    $("#recent-transactions").replaceChildren(table(recent.slice(0, 10), TXN_COLUMNS));
};

$("#refresh-dashboard").addEventListener("click",
    () => loaders.dashboard().then(() => toast("Dashboard refreshed", "info"))
        .catch((e) => toast(e.message)));

// ---------------------------------------------------------------- new transaction

function newTransactionId() {
    const random = Math.random().toString(36).slice(2, 7).toUpperCase();
    return "UI-" + Date.now() + "-" + random;
}

function updateTypeFields() {
    const type = $("#txn-type").value;
    $("#source-field").classList.toggle("hidden", type === "DEPOSIT");
    $("#destination-field").classList.toggle("hidden", type === "WITHDRAWAL");
}

loaders["new-transaction"] = async function () {
    const accounts = await api("/api/accounts");
    $("#account-options").replaceChildren(...accounts
        .filter((a) => a.status === "ACTIVE")
        .map((a) => h("option", { value: a.account_number },
            money(a.balance))));
};

$("#txn-type").addEventListener("change", () => {
    updateTypeFields();
    showFieldErrors({});
});
$("#new-id").addEventListener("click", () => ($("#txn-id").value = newTransactionId()));

// Browser-side checks. They mirror TransactionRequestValidator so that a
// user sees mistakes at once; the server validates every request again
// and remains the authority (a check here never replaces one there).
const MAX_AMOUNT = "99999999999999999.99";

function amountWithinLimit(text) {
    // Compares decimal strings without floating point.
    const [whole, fraction = ""] = text.replace(/^\+/, "").split(".");
    const digits = whole.replace(/^0+(?=\d)/, "");
    const [maxWhole] = MAX_AMOUNT.split(".");
    if (digits.length !== maxWhole.length) return digits.length < maxWhole.length;
    return (digits + fraction.padEnd(2, "0")) <= MAX_AMOUNT.replace(".", "");
}

function validateTransaction(body) {
    const errors = {};
    const id = body.transactionId;
    if (!id) errors.transactionId = "Transaction ID is required.";
    else if (id.length > 100) errors.transactionId = "At most 100 characters.";

    const accountFields = [];
    if (body.transactionType !== "DEPOSIT") accountFields.push("sourceAccountNumber");
    if (body.transactionType !== "WITHDRAWAL") accountFields.push("destinationAccountNumber");
    for (const field of accountFields) {
        const value = body[field];
        if (!value) errors[field] = "Account number is required.";
        else if (value.length > 30) errors[field] = "At most 30 characters.";
    }
    if (body.transactionType === "TRANSFER" && body.sourceAccountNumber
        && body.sourceAccountNumber === body.destinationAccountNumber) {
        errors.destinationAccountNumber = "Must differ from the source account.";
    }

    const amount = body.amount;
    if (!amount) errors.amount = "Amount is required.";
    else if (!/^\+?\d+(\.\d+)?$/.test(amount)) errors.amount = "Enter a positive number, e.g. 2500.00.";
    else if (/\.\d{3,}$/.test(amount)) errors.amount = "At most two decimal places.";
    else if (/^\+?0+(\.0+)?$/.test(amount)) errors.amount = "Amount must be greater than zero.";
    else if (!amountWithinLimit(amount)) errors.amount = "Amount exceeds the supported limit.";
    return errors;
}

function showFieldErrors(errors) {
    document.querySelectorAll("#txn-form .field-error").forEach((span) => {
        const message = errors[span.dataset.errorFor] || "";
        span.textContent = message;
        const input = $("#txn-form [name='" + span.dataset.errorFor + "']");
        input.classList.toggle("invalid", message !== "");
        input.setAttribute("aria-invalid", message !== "" ? "true" : "false");
    });
}

$("#txn-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = new FormData(event.target);
    const type = form.get("transactionType");
    const text = (name) => (form.get(name) || "").trim() || null;
    const body = {
        transactionId: text("transactionId"),
        transactionType: type,
        sourceAccountNumber: type === "DEPOSIT" ? null : text("sourceAccountNumber"),
        destinationAccountNumber: type === "WITHDRAWAL" ? null : text("destinationAccountNumber"),
        amount: text("amount"),
        channel: form.get("channel")
    };
    if ($("#skip-browser-checks").checked) {
        showFieldErrors({});
    } else {
        const errors = validateTransaction(body);
        showFieldErrors(errors);
        const first = Object.keys(errors)[0];
        if (first) {
            $("#txn-form [name='" + first + "']").focus();
            return;
        }
    }
    busy(true, "Processing transaction…");
    try {
        const result = await api("/api/transactions", { body });
        const balances = await accountBalances(
            [body.sourceAccountNumber, body.destinationAccountNumber]);
        showTransactionResult(result, balances);
    } catch (e) {
        toast(e.message);
    } finally {
        busy(false);
    }
});

async function accountBalances(numbers) {
    const result = [];
    for (const number of numbers) {
        if (!number || !number.trim()) continue;
        const wanted = number.trim().toUpperCase();
        const rows = await api("/api/accounts?prefix=" + encodeURIComponent(wanted));
        const account = rows.find((a) => a.account_number === wanted);
        if (account) result.push(account);
    }
    return result;
}

function showTransactionResult(result, balances) {
    const explanation = {
        SUCCESS: "The transaction was committed. Balances, history and audit were updated together.",
        FAILED: "The request was valid but could not complete. It was rolled back, so no balance changed, and the failure was recorded.",
        REJECTED: "The request was invalid or a conflicting duplicate. Nothing was changed, and the rejection was recorded."
    }[result.status] || "";

    $("#txn-result").replaceChildren(
        h("h2", null, "Result"),
        h("div", { class: "result-head" }, pill(result.status),
            result.duplicate ? pill("INFO") : null,
            result.duplicate ? h("span", { class: "muted" },
                "Repeated transaction ID: the stored outcome was returned, nothing was processed again.") : null),
        h("p", null, explanation),
        h("dl", { class: "kv" },
            h("dt", null, "Transaction ID"), h("dd", null, result.transactionId || "-"),
            h("dt", null, "Reason"), h("dd", null, result.errorCategory ? label(result.errorCategory) : "-"),
            h("dt", null, "Message"), h("dd", null, result.message || "-"),
            h("dt", null, "Processing time"), h("dd", null, result.durationMs + " ms"),
            balances.map((a) => [
                h("dt", null, "Balance " + a.account_number),
                h("dd", null, money(a.balance), " ", pill(a.status))])));
}

// ---------------------------------------------------------------- concurrency demo

$("#run-concurrency").addEventListener("click", async () => {
    busy(true, "Running two withdrawals at the same time…");
    try {
        const r = await api("/api/demo/concurrent-withdrawals", { method: "POST" });
        $("#concurrency-result").replaceChildren(
            h("div", { class: "verdict " + (r.exactlyOneSucceeded ? "ok" : "bad") },
                r.exactlyOneSucceeded
                    ? "✔ Exactly one withdrawal succeeded. The balance never went negative."
                    : "✖ Unexpected outcome: check the results below."),
            h("div", { class: "lanes" }, r.results.map((x) =>
                h("div", { class: "panel lane" },
                    h("h2", null, "Withdraw " + money(x.amount), pill(x.status)),
                    h("dl", { class: "kv" },
                        h("dt", null, "Worker thread"), h("dd", null, x.thread || "-"),
                        h("dt", null, "Transaction ID"), h("dd", null, x.transactionId),
                        h("dt", null, "Reason"), h("dd", null, x.errorCategory ? label(x.errorCategory) : "-"),
                        h("dt", null, "Processing time"), h("dd", null, x.durationMs + " ms"))))),
            h("div", { class: "panel" },
                h("dl", { class: "kv" },
                    h("dt", null, "Account"), h("dd", null, r.accountNumber),
                    h("dt", null, "Opening balance"), h("dd", null, money(r.initialBalance)),
                    h("dt", null, "Final balance"), h("dd", null, money(r.finalBalance)))),
            h("p", { class: "muted" },
                "Run it again: which withdrawal wins can change from run to run, "
                + "but exactly one always succeeds."));
    } catch (e) {
        toast(e.message);
    } finally {
        busy(false);
    }
});

// ---------------------------------------------------------------- simulation

let simulationPoll = null;

function check(passed, text) {
    return h("li", null, pill(passed ? "PASS" : "FAIL"), text);
}

function seconds(ms) {
    return (Number(ms) / 1000).toLocaleString("en-IN",
        { minimumFractionDigits: 1, maximumFractionDigits: 1 }) + " s";
}

$("#sim-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = new FormData(event.target);
    const body = {
        requests: Number(form.get("requests")),
        workers: form.getAll("workers").map(Number)
    };
    if (body.workers.length === 0) {
        toast("Select at least one worker count.");
        return;
    }
    if (!confirm("This deletes all data in banking_benchmark_db and runs "
        + body.workers.length + " simulation(s) of " + count(body.requests)
        + " requests. Continue?")) {
        return;
    }
    try {
        renderSimulation(await api("/api/demo/simulation", { body }));
        pollSimulation();
    } catch (e) {
        toast(e.message);
    }
});

function pollSimulation() {
    clearTimeout(simulationPoll);
    simulationPoll = setTimeout(async () => {
        try {
            const job = await api("/api/demo/simulation");
            renderSimulation(job);
            if (job.status === "RUNNING") pollSimulation();
        } catch (e) {
            toast(e.message);
            pollSimulation();
        }
    }, 1000);
}

loaders.simulation = async function () {
    const job = await api("/api/demo/simulation");
    renderSimulation(job);
    if (job.status === "RUNNING") pollSimulation();
};

function renderSimulation(job) {
    if (!job || job.status === "IDLE") return;
    const running = job.status === "RUNNING";
    $("#sim-start").disabled = running;
    $("#sim-start").textContent = running ? "Running…" : "Reset and run";

    // Progress
    $("#sim-progress").classList.remove("hidden");
    $("#sim-phase").textContent = running ? job.phase
        : job.status === "COMPLETED" ? "Completed: " + job.totalRuns + " run(s) of "
            + count(job.requests) + " requests"
        : "Stopped";
    $("#sim-elapsed").textContent = "Elapsed " + seconds(job.elapsedMs);
    $("#sim-bar").style.width = Math.round(100 * job.completedRuns / job.totalRuns) + "%";

    // Verdict
    let verdict = null;
    if (job.status === "FAILED") {
        verdict = h("div", { class: "verdict bad" }, "✖ " + (job.error || "The simulation failed."));
    } else if (job.status === "COMPLETED") {
        verdict = h("div", { class: "verdict " + (job.allCorrect ? "ok" : "bad") },
            job.allCorrect
                ? "✔ All correctness checks passed in every run: money conserved, no negative balances, nothing left in PROCESSING."
                : "✖ A correctness check failed; see the table below.");
    }
    $("#sim-verdict").replaceChildren(...(verdict ? [verdict] : []));

    const runs = job.runs || [];
    $("#sim-chart-panel").classList.toggle("hidden", runs.length === 0);
    $("#sim-table-panel").classList.toggle("hidden", runs.length === 0);
    if (runs.length === 0) return;

    // Speedup relative to the run with the fewest workers
    const base = runs[0];
    const rows = runs.map((r) => ({
        ...r,
        speedup: (Number(r.tps) / Number(base.tps)).toFixed(2) + "×",
        speedupBase: base.workers
    }));

    renderTpsChart(rows, job.workers);

    $("#sim-table").replaceChildren(table(rows, [
        { key: "workers", title: "Worker threads", num: true },
        { key: "requests", title: "Requests", num: true, render: count },
        { key: "elapsedMs", title: "Time", num: true, render: seconds },
        { key: "tps", title: "TPS", num: true, render: count },
        { key: "speedup", title: "Speedup vs " + base.workers, num: true },
        { key: "success", title: "Success", num: true, render: count },
        { key: "failed", title: "Failed", num: true, render: count },
        { key: "rejected", title: "Rejected", num: true, render: count },
        { key: "duplicates", title: "Duplicates", num: true, render: count },
        { key: "correct", title: "Checks", render: (v) => pill(v ? "PASS" : "FAIL") }
    ]));

    $("#sim-checks").replaceChildren(table(rows, [
        { key: "workers", title: "Worker threads", num: true },
        { key: "moneyConserved", title: "Money conserved",
            render: (v, r) => h("span", null, pill(v ? "PASS" : "FAIL"), " ",
                money(r.finalTotal) + " = " + money(r.expectedFinalTotal)) },
        { key: "negativeBalances", title: "Negative balances", num: true, render: count },
        { key: "processingRows", title: "Stuck in PROCESSING", num: true, render: count },
        { key: "errors", title: "Execution errors", num: true, render: count }
    ]));
}

/** Thin horizontal bars from a common baseline; pending runs show as empty rows. */
function renderTpsChart(rows, allWorkers) {
    const max = Math.max(...rows.map((r) => Number(r.tps)));
    const byWorkers = new Map(rows.map((r) => [r.workers, r]));
    $("#sim-chart").replaceChildren(...allWorkers.flatMap((w) => {
        const r = byWorkers.get(w);
        const label = h("div", { class: "bar-label" }, w + (w === 1 ? " thread" : " threads"));
        if (!r) {
            return [label, h("div", { class: "bar-track" },
                h("span", { class: "bar-value muted", style: "left:8px" }, "pending"))];
        }
        const pct = max > 0 ? (Number(r.tps) / max) * 82 : 0; // leave room for the value label
        return [label, h("div", { class: "bar-track" },
            h("div", { class: "bar-hit", tabindex: "0", style: "width:" + Math.max(pct, 4) + "%" }),
            h("div", { class: "bar-tip" },
                h("div", null, h("b", null, w + " worker thread(s)")),
                h("div", null, count(r.tps) + " transactions per second"),
                h("div", null, count(r.requests) + " requests in " + seconds(r.elapsedMs)),
                h("div", null, "Speedup vs " + r.speedupBase + ": " + r.speedup)),
            h("div", { class: "bar", style: "width:" + pct + "%" }),
            h("span", { class: "bar-value", style: "left:calc(" + pct + "% + 8px)" },
                count(r.tps) + " TPS · " + r.speedup))];
    }));
}


// ---------------------------------------------------------------- accounts

async function loadAccounts(prefix) {
    const rows = await api("/api/accounts?prefix=" + encodeURIComponent(prefix || ""));
    $("#account-table").replaceChildren(table(rows, [
        { key: "account_number", title: "Account" },
        { key: "customer_name", title: "Customer" },
        { key: "customer_id", title: "Customer ID", num: true },
        { key: "status", title: "Status", render: pill },
        { key: "balance", title: "Balance", num: true, render: money },
        { key: "updated_at", title: "Last updated", render: dateTime }
    ], (row) => {
        $("#txn-filter").elements.account.value = row.account_number;
        $("#txn-filter").elements.status.value = "";
        showTab("transactions");
    }));
}

loaders.accounts = () => loadAccounts($("#account-search").elements.prefix.value);

$("#account-search").addEventListener("submit", (event) => {
    event.preventDefault();
    loaders.accounts().catch((e) => toast(e.message));
});

// ---------------------------------------------------------------- transactions

loaders.transactions = async function () {
    const form = $("#txn-filter").elements;
    const query = new URLSearchParams({ status: form.status.value, account: form.account.value });
    const rows = await api("/api/transactions?" + query);
    $("#txn-table").replaceChildren(table(rows, TXN_COLUMNS));
};

$("#txn-filter").addEventListener("submit", (event) => {
    event.preventDefault();
    loaders.transactions().catch((e) => toast(e.message));
});

// ---------------------------------------------------------------- reports

let reportsLoaded = false;

// A parameter's data-for lists the reports that use it; "*" means all.
function paramApplies(param, name) {
    const reports = param.dataset.for.split(" ");
    return reports.includes("*") || reports.includes(name);
}

function updateReportParams() {
    const name = $("#report-name").value;
    document.querySelectorAll("#report-form .param").forEach((p) =>
        p.classList.toggle("hidden", !paramApplies(p, name)));
}

loaders.reports = async function () {
    if (!reportsLoaded) {
        const list = await api("/api/reports");
        $("#report-name").replaceChildren(...list.map((r, i) =>
            h("option", { value: r.name }, (i + 1) + ". " + r.title)));
        reportsLoaded = true;
        updateReportParams();
    }
    const accounts = await api("/api/accounts");
    // Default to a simulated customer with active accounts: they have a
    // full history, unlike the customer of the concurrency demo accounts
    // or of the inactive accounts the simulation creates first.
    const sample = accounts.find((a) => a.account_number.startsWith("BMK")
        && a.status === "ACTIVE") || accounts[0];
    if (!$("#customer-id").value && sample) {
        $("#customer-id").value = sample.customer_id;
    }
    if (!$("#account-options").children.length) {
        $("#account-options").replaceChildren(...accounts.map((a) =>
            h("option", { value: a.account_number }, a.customer_name || "")));
    }
};

const FILTER_NAMES = { transaction_type: "Type", customer_id: "Customer", account_number: "Account" };

$("#report-name").addEventListener("change", updateReportParams);

$("#report-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const name = $("#report-name").value;
    const query = new URLSearchParams();
    document.querySelectorAll("#report-form .param").forEach((p) => {
        if (!paramApplies(p, name)) return;
        const input = p.querySelector("input, select");
        const value = input.value.trim();
        if (value) query.set(input.name, value);
    });
    if (name === "customer_history" && !query.get("customer_id")) {
        toast("Enter a customer ID for this report.");
        $("#customer-id").focus();
        return;
    }
    const filters = Object.keys(FILTER_NAMES)
        .filter((k) => query.get(k) && !(k === "customer_id" && name === "customer_history"))
        .map((k) => FILTER_NAMES[k] + ": " + query.get(k));
    busy(true, "Running report…");
    try {
        const rows = await api("/api/reports/" + encodeURIComponent(name) + "?" + query);
        const keys = rows.length ? Object.keys(rows[0]) : [];
        const moneyKeys = /amount|balance|volume/;
        $("#report-result").classList.remove("hidden");
        $("#report-result").replaceChildren(
            h("h2", null, $("#report-name").selectedOptions[0].textContent),
            h("p", { class: "muted" }, count(rows.length) + " row(s)"
                + (filters.length ? " · Filters: " + filters.join(", ") : " · No filters")),
            table(rows, keys.map((k) => ({
                key: k,
                title: label(k),
                num: moneyKeys.test(k) || /_count$|_id$|^percent/.test(k),
                render: moneyKeys.test(k) ? money
                    : /status$/.test(k) ? pill
                    : /_at$|_seen$/.test(k) ? dateTime : null
            }))));
    } catch (e) {
        toast(e.message);
    } finally {
        busy(false);
    }
});

// ---------------------------------------------------------------- start

$("#txn-id").value = newTransactionId();
updateTypeFields();
showTab(location.hash.slice(1) || "dashboard");
api("/api/summary").then((s) => setConnection(true, s.database)).catch(() => setConnection(false));
