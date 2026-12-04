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
    if (text === "ATM" || text === "UPI") return text;
    return String(text).replaceAll("_", " ").toLowerCase()
        .replace(/^\w/, (c) => c.toUpperCase())
        .replace(/\bid\b/, "ID")
        .replace(/\bkyc\b/i, "KYC")
        .replace(/\bupi\b/i, "UPI");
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
    if (name === "reports") name = "admin"; // earlier links and bookmarks
    if (!document.getElementById(name) || !document.getElementById(name).classList.contains("tab-panel")) {
        name = "dashboard";
    }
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
    // A UPI payment is a transfer through the UPI channel (ADR-027).
    $("#channel-field").classList.toggle("hidden", type === "UPI");
    $("#upi-note").classList.toggle("hidden", type !== "UPI");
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
const UPI_LIMIT = "100000.00";

/**
 * Compares two non-negative decimal strings (at most two decimal
 * places) without floating point. Returns -1, 0 or 1.
 */
function compareDecimal(a, b) {
    const norm = (text) => {
        const [whole, fraction = ""] = String(text).replace(/^\+/, "").split(".");
        return { whole: whole.replace(/^0+(?=\d)/, ""), fraction: fraction.padEnd(2, "0") };
    };
    const x = norm(a);
    const y = norm(b);
    if (x.whole.length !== y.whole.length) return x.whole.length < y.whole.length ? -1 : 1;
    const left = x.whole + x.fraction;
    const right = y.whole + y.fraction;
    return left === right ? 0 : left < right ? -1 : 1;
}

function amountWithinLimit(text) {
    return compareDecimal(text, MAX_AMOUNT) <= 0;
}

/** Format checks: the same rules as TransactionRequestValidator. */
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
    else if (body.channel === "UPI" && compareDecimal(amount, UPI_LIMIT) > 0) {
        errors.amount = "A UPI payment is limited to ₹1,00,000.00.";
    }
    return errors;
}

/**
 * Account checks against the current data: the account exists, is not
 * inactive, and for a debit is not frozen, has verified KYC and enough
 * balance. This is a snapshot: the server checks the same rules again
 * on the locked row, which is what makes them safe under concurrency.
 * Returns { errors, passed } where passed lists the checks shown to the user.
 */
async function checkAccounts(body) {
    const errors = {};
    const passed = [];
    const sides = [];
    if (body.sourceAccountNumber) sides.push({ field: "sourceAccountNumber", debit: true });
    if (body.destinationAccountNumber) sides.push({ field: "destinationAccountNumber", debit: false });
    for (const side of sides) {
        const number = body[side.field];
        const account = await lookupAccount(number);
        const name = side.debit ? "Source" : "Destination";
        if (!account) { errors[side.field] = "Account not found."; continue; }
        if (account.account_number !== number) {
            errors[side.field] = "Account numbers are case-sensitive: use " + account.account_number + ".";
            continue;
        }
        if (account.status === "INACTIVE") { errors[side.field] = "Account is inactive."; continue; }
        passed.push(name + " account " + number + " exists and is " + account.status.toLowerCase());
        if (side.debit) {
            if (account.status === "FROZEN") { errors[side.field] = "Account is frozen; debits are not allowed."; continue; }
            if (account.kyc_status === "PENDING") { errors[side.field] = "Customer KYC is pending; debits are not allowed."; continue; }
            passed.push("Customer KYC is verified");
            if (compareDecimal(account.balance, body.amount) < 0) {
                errors.amount = "Insufficient balance: " + number + " has " + money(account.balance) + ".";
                continue;
            }
            passed.push("Balance " + money(account.balance) + " covers " + money(body.amount));
        }
    }
    return { errors, passed };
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
    const selected = form.get("transactionType");
    const upi = selected === "UPI";
    const type = upi ? "TRANSFER" : selected;
    const text = (name) => (form.get(name) || "").trim() || null;
    const body = {
        transactionId: text("transactionId"),
        transactionType: type,
        sourceAccountNumber: type === "DEPOSIT" ? null : text("sourceAccountNumber"),
        destinationAccountNumber: type === "WITHDRAWAL" ? null : text("destinationAccountNumber"),
        amount: text("amount"),
        channel: upi ? "UPI" : form.get("channel")
    };
    const focusFirst = (errors) => {
        const first = Object.keys(errors)[0];
        if (first) $("#txn-form [name='" + first + "']").focus();
        return Boolean(first);
    };
    let gate = null;
    if ($("#skip-browser-checks").checked) {
        showFieldErrors({});
    } else {
        // Gate 1: input format. Gate 2: account state.
        const formatErrors = validateTransaction(body);
        showFieldErrors(formatErrors);
        if (focusFirst(formatErrors)) return;
        busy(true, "Checking accounts…");
        try {
            gate = await checkAccounts(body);
        } catch (e) {
            toast(e.message);
            return;
        } finally {
            busy(false);
        }
        showFieldErrors(gate.errors);
        if (focusFirst(gate.errors)) return;
    }
    busy(true, "Processing transaction…");
    try {
        const result = await api("/api/transactions", { body });
        const balances = await accountBalances(
            [body.sourceAccountNumber, body.destinationAccountNumber]);
        showTransactionResult(result, balances, gate);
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

function showTransactionResult(result, balances, gate) {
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
                h("dd", null, money(a.balance), " ", pill(a.status))])),
        h("h3", null, "Validation gates"),
        h("ul", { class: "checks" },
            gate
                ? [h("li", null, pill("PASS"), "Browser: input format"),
                    gate.passed.map((p) => h("li", null, pill("PASS"), "Browser: " + p))]
                : h("li", null, pill("INFO"), "Browser checks were skipped"),
            h("li", null, pill(result.status === "REJECTED" ? "FAIL" : "PASS"),
                "Server: input validation (TransactionRequestValidator)"),
            result.status !== "REJECTED"
                ? h("li", null, pill(result.duplicate ? "INFO" : "PASS"),
                    result.duplicate ? "Server: idempotency (replayed stored outcome)"
                        : "Server: idempotency (transaction ID claimed once)")
                : null,
            result.status !== "REJECTED" && !result.duplicate
                ? h("li", null, pill(result.status === "SUCCESS" ? "PASS" : "FAIL"),
                    "Server: account rules on the locked row (exists, active, frozen, KYC, balance)")
                : null),
        result.transactionId && result.status !== "REJECTED"
            ? h("p", null, h("button", { type: "button", class: "link",
                onclick: () => openTrace(result.transactionId) },
                "Trace this transaction from the UI to the database →"))
            : null);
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

document.querySelectorAll(".quick-sizes [data-requests]").forEach((button) =>
    button.addEventListener("click", () => {
        $("#sim-form [name='requests']").value = button.dataset.requests;
    }));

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
    if (!Number.isInteger(body.requests) || body.requests < 1 || body.requests > 200000) {
        toast("Requests per run must be a whole number from 1 to 2,00,000.");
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
        { key: "kyc_status", title: "KYC", render: pill },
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
    // Clicking a row with a transaction ID opens its trace in Admin.
    $("#txn-table").replaceChildren(table(rows, TXN_COLUMNS,
        (row) => row.transaction_id ? openTrace(row.transaction_id)
            : toast("A rejected request is stored without its ID (ADR-020), so it cannot be traced by ID.", "info")));
};

$("#txn-filter").addEventListener("submit", (event) => {
    event.preventDefault();
    loaders.transactions().catch((e) => toast(e.message));
});

// ---------------------------------------------------------------- admin

// Admin sub-sections: Reports, Transaction trace, Account controls.
function showAdminSub(id) {
    document.querySelectorAll("#admin-subtabs button").forEach((b) =>
        b.classList.toggle("active", b.dataset.sub === id));
    document.querySelectorAll("#admin .admin-sub").forEach((s) =>
        s.classList.toggle("hidden", s.id !== id));
}
document.querySelectorAll("#admin-subtabs button").forEach((b) =>
    b.addEventListener("click", () => showAdminSub(b.dataset.sub)));

// ----- reports

const REPORT_INFO = {
    top_accounts_by_volume: "Most active accounts, ranked by successful transactions.",
    failures_by_reason: "Failed and rejected transactions, grouped by reason.",
    daily_amount_by_type: "Daily totals of successful deposits, withdrawals and transfers.",
    accounts_above_threshold: "Accounts with more than N successful transactions.",
    customer_history: "Every transaction of one customer, including failures.",
    amount_by_customer_account: "Amount by customer, account and type, with subtotals."
};

let reportsLoaded = false;
let lastReport = null; // { name, title, rows } for CSV export

// A parameter's data-for lists the reports that use it; "*" means all.
function paramApplies(param, name) {
    const reports = param.dataset.for.split(" ");
    return reports.includes("*") || reports.includes(name);
}

function selectReport(name) {
    $("#report-name").value = name;
    document.querySelectorAll("#report-cards .report-card").forEach((c) =>
        c.classList.toggle("active", c.dataset.report === name));
    document.querySelectorAll("#report-form .param").forEach((p) =>
        p.classList.toggle("hidden", !paramApplies(p, name)));
}

loaders.admin = async function () {
    if (!reportsLoaded) {
        const list = await api("/api/reports");
        $("#report-name").replaceChildren(...list.map((r, i) =>
            h("option", { value: r.name }, (i + 1) + ". " + r.title)));
        $("#report-cards").replaceChildren(...list.map((r, i) =>
            h("button", {
                type: "button", class: "report-card", "data-report": r.name,
                onclick: () => selectReport(r.name)
            },
                h("span", { class: "report-no" }, "Report " + (i + 1)),
                h("strong", null, r.title),
                h("span", { class: "muted" }, REPORT_INFO[r.name] || ""))));
        reportsLoaded = true;
        selectReport(list[0].name);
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

$("#report-name").addEventListener("change", () => selectReport($("#report-name").value));

const FILTER_NAMES = { transaction_type: "Type", customer_id: "Customer", account_number: "Account" };

/** Reads the visible parameters; returns null if a required one is missing. */
function reportQuery(name) {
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
        return null;
    }
    return query;
}

function reportColumns(keys) {
    const moneyKeys = /amount|balance|volume/;
    return keys.map((k) => ({
        key: k,
        title: label(k),
        num: moneyKeys.test(k) || /_count$|_id$|^percent/.test(k),
        render: moneyKeys.test(k) ? money
            : /status$/.test(k) ? pill
            : k === "row_type" ? (v) => (v === "DETAIL" ? label(v) : h("strong", null, label(v)))
            : /_at$|_seen$/.test(k) ? dateTime : null
    }));
}

$("#report-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const name = $("#report-name").value;
    const query = reportQuery(name);
    if (!query) return;
    const filters = Object.keys(FILTER_NAMES)
        .filter((k) => query.get(k) && !(k === "customer_id" && name === "customer_history"))
        .map((k) => FILTER_NAMES[k] + ": " + query.get(k));
    busy(true, "Running report…");
    try {
        const rows = await api("/api/reports/" + encodeURIComponent(name) + "?" + query);
        const title = $("#report-name").selectedOptions[0].textContent;
        lastReport = { name, title, rows };
        const keys = rows.length ? Object.keys(rows[0]) : [];
        $("#report-result").classList.remove("hidden");
        $("#report-result").replaceChildren(
            h("h2", null, title),
            h("p", { class: "muted" }, count(rows.length) + " row(s)"
                + (filters.length ? " · Filters: " + filters.join(", ") : " · No filters")),
            table(rows, reportColumns(keys)));
    } catch (e) {
        toast(e.message);
    } finally {
        busy(false);
        $("#report-csv").disabled = !lastReport || lastReport.rows.length === 0;
    }
});

$("#report-plan").addEventListener("click", async () => {
    const name = $("#report-name").value;
    const query = reportQuery(name);
    if (!query) return;
    busy(true, "Running EXPLAIN (ANALYZE, BUFFERS)…");
    try {
        const lines = await api("/api/reports/" + encodeURIComponent(name) + "/plan?" + query);
        $("#report-result").classList.remove("hidden");
        $("#report-result").replaceChildren(
            h("h2", null, "Query plan: " + $("#report-name").selectedOptions[0].textContent),
            h("p", { class: "muted" }, "EXPLAIN (ANALYZE, BUFFERS) of the same SQL with the same filters. "
                + "The query is executed to measure it; reports only read data."),
            h("pre", { class: "plan" }, lines.join("\n")));
    } catch (e) {
        toast(e.message);
    } finally {
        busy(false);
        $("#report-csv").disabled = !lastReport || lastReport.rows.length === 0;
    }
});

function csvCell(value) {
    if (value === null || value === undefined) return "";
    const text = String(value);
    // Quote every field; neutralise spreadsheet formulas.
    const safe = /^[=+\-@]/.test(text) && !/^-?\d/.test(text) ? "'" + text : text;
    return '"' + safe.replaceAll('"', '""') + '"';
}

$("#report-csv").addEventListener("click", () => {
    if (!lastReport || lastReport.rows.length === 0) return;
    const keys = Object.keys(lastReport.rows[0]);
    const lines = [keys.map(csvCell).join(",")]
        .concat(lastReport.rows.map((r) => keys.map((k) => csvCell(r[k])).join(",")));
    const blob = new Blob([lines.join("\r\n") + "\r\n"], { type: "text/csv;charset=utf-8" });
    const link = h("a", { href: URL.createObjectURL(blob), download: lastReport.name + ".csv" });
    document.body.append(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(link.href), 1000);
});

// ----- transaction trace

function openTrace(transactionId) {
    showTab("admin");
    showAdminSub("admin-trace");
    $("#trace-id").value = transactionId;
    runTrace(transactionId);
}

async function runTrace(transactionId) {
    if (!transactionId) {
        toast("Enter a transaction ID.");
        return;
    }
    busy(true, "Tracing transaction…");
    try {
        const t = await api("/api/admin/trace?transactionId=" + encodeURIComponent(transactionId));
        $("#trace-result").replaceChildren(...renderTrace(t));
    } catch (e) {
        toast(e.message);
    } finally {
        busy(false);
    }
}

$("#trace-form").addEventListener("submit", (event) => {
    event.preventDefault();
    runTrace($("#trace-id").value.trim());
});

function step(title, detail, state) {
    return h("li", { class: "step " + (state || "") },
        h("span", { class: "step-dot" }),
        h("div", null, h("strong", null, title), h("div", { class: "muted" }, detail)));
}

// "2026-12-05T03:57:48.400+05:30  INFO 632 --- [app] [thread] c.b.t.w.UiOperations   : msg"
// becomes "03:57:48.400 INFO [thread] UiOperations: msg"; other lines are kept.
function shortLogLine(line) {
    const m = /^\S*T(\S+?)[+-]\d\d:\d\d\s+(\w+)\s+\d+\s+---\s+\[[^\]]*\]\s+\[\s*([^\]]*)\]\s+(\S+)\s*:\s(.*)$/.exec(line);
    return m ? m[1] + " " + m[2] + " [" + m[3] + "] " + m[4].split(".").pop() + ": " + m[5] : line;
}

function renderTrace(t) {
    const logs = h("div", { class: "panel" },
        h("h2", null, "Application log lines"),
        h("p", { class: "muted" }, t.logFile
            ? "From " + t.logFile + ", in order. Account numbers are masked in logs."
            : "No log file is configured."),
        t.logLines.length
            ? h("pre", { class: "plan log" }, t.logLines.map(shortLogLine).join("\n"))
            : h("div", { class: "empty" }, "No log lines with this transaction ID."));

    if (!t.found) {
        return [h("div", { class: "notice" },
            "No transaction row has this ID. A REJECTED request does not reserve its ID "
            + "(ADR-020): it is stored without one. Find it under Transactions, status Rejected."),
            logs];
    }
    const x = t.transaction;
    const failure = t.failures[0];
    const audit = t.audit[0];
    const finalState = x.status === "SUCCESS" ? "ok" : x.status === "PROCESSING" ? "" : "bad";
    return [
        h("div", { class: "panel" },
            h("div", { class: "result-head" }, h("h2", null, "Lifecycle of " + x.transaction_id), pill(x.status)),
            h("ol", { class: "timeline" },
                step("1. Request received", "Type " + label(x.transaction_type) + ", channel "
                    + label(x.channel) + ", amount " + money(x.amount ?? x.requested_amount), "ok"),
                step("2. Input validated", "TransactionRequestValidator: type, channel, account number format and amount are valid.", "ok"),
                step("3. Transaction ID claimed (idempotency)",
                    "Row " + x.internal_id + " inserted as PROCESSING at " + dateTime(x.created_at)
                    + ". A repeat of this ID can no longer move money.", "ok"),
                step("4. Accounts locked and checked",
                    "SELECT … FOR UPDATE on the account rows, then status, KYC and balance checks"
                    + (failure ? ": " + label(failure.error_category) : ": passed."),
                    failure ? "bad" : "ok"),
                step(x.status === "SUCCESS" ? "5. Balances updated and committed"
                        : "5. Rolled back; failure recorded",
                    x.status === "SUCCESS"
                        ? "Balance updates, transaction row and audit row committed in one database transaction."
                        : (failure ? failure.failure_reason : "No balance changed."), finalState),
                step("6. Final status " + x.status,
                    "Processed at " + dateTime(x.processed_at)
                    + (x.processing_ms != null ? " (" + x.processing_ms + " ms after the claim)" : "")
                    + (audit ? ". Audit: " + audit.event_type + " on thread " + audit.thread_name : ""),
                    finalState))),
        h("div", { class: "panel" },
            h("h2", null, "Database rows"),
            h("h3", null, "transactions"),
            table([x], Object.keys(x).map((k) => ({ key: k, title: label(k),
                render: /_at$/.test(k) ? dateTime : /status/.test(k) ? pill : null }))),
            h("h3", null, "transaction_audit"),
            table(t.audit, ["event_type", "result", "thread_name", "duration_ms", "message", "created_at"]
                .map((k) => ({ key: k, title: label(k), render: k === "created_at" ? dateTime : k === "result" ? pill : null }))),
            h("h3", null, "failed_transactions"),
            table(t.failures, ["error_category", "failure_reason", "created_at"]
                .map((k) => ({ key: k, title: label(k), render: k === "created_at" ? dateTime : null }))),
            h("h3", null, "Accounts now"),
            table(t.accounts, [
                { key: "account_number", title: "Account" },
                { key: "customer_name", title: "Customer" },
                { key: "status", title: "Status", render: pill },
                { key: "kyc_status", title: "KYC", render: pill },
                { key: "balance", title: "Balance", num: true, render: money }])),
        logs];
}

// ----- account controls

async function lookupAccount(number) {
    const rows = await api("/api/accounts?prefix=" + encodeURIComponent(number));
    return rows.find((a) => a.account_number === number.toUpperCase()) || null;
}

async function showControls(number) {
    const account = await lookupAccount(number);
    if (!account) {
        $("#control-result").replaceChildren(h("div", { class: "notice" }, "Account " + number + " was not found."));
        return;
    }
    const action = (text, cls, handler) => h("button", { type: "button", class: "btn " + cls, onclick: handler }, text);
    const setStatus = (status) => adminChange("/api/admin/accounts/" + encodeURIComponent(account.account_number) + "/status",
        { status }, account.account_number);
    const setKyc = (kycStatus) => adminChange("/api/admin/customers/" + account.customer_id + "/kyc",
        { kycStatus }, account.account_number);
    $("#control-result").replaceChildren(h("div", { class: "panel" },
        h("h2", null, "Account " + account.account_number),
        h("dl", { class: "kv" },
            h("dt", null, "Customer"), h("dd", null, account.customer_name + " (ID " + account.customer_id + ")"),
            h("dt", null, "Balance"), h("dd", null, money(account.balance)),
            h("dt", null, "Account status"), h("dd", null, pill(account.status)),
            h("dt", null, "Customer KYC"), h("dd", null, pill(account.kyc_status))),
        h("h3", null, "Account status"),
        h("div", { class: "actions" },
            account.status !== "FROZEN" ? action("Freeze account", "danger", () => setStatus("FROZEN")) : null,
            account.status !== "ACTIVE" ? action("Activate account", "primary", () => setStatus("ACTIVE")) : null,
            account.status !== "INACTIVE" ? action("Mark inactive", "secondary", () => setStatus("INACTIVE")) : null),
        h("h3", null, "Customer KYC (applies to all accounts of this customer)"),
        h("div", { class: "actions" },
            account.kyc_status !== "PENDING" ? action("Set KYC pending", "danger", () => setKyc("PENDING")) : null,
            account.kyc_status !== "VERIFIED" ? action("Mark KYC verified", "primary", () => setKyc("VERIFIED")) : null),
        h("p", { class: "hint" }, "Then try a withdrawal from this account under New Transaction: it fails with "
            + "Account frozen or KYC pending, and the balance does not change. A deposit still succeeds.")));
}

async function adminChange(path, body, accountNumber) {
    busy(true, "Saving…");
    try {
        await api(path, { body });
        toast("Saved. The change is in the log.", "info");
        await showControls(accountNumber);
    } catch (e) {
        toast(e.message);
    } finally {
        busy(false);
    }
}

$("#control-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const number = $("#control-account").value.trim();
    if (!number) return;
    try {
        await showControls(number);
    } catch (e) {
        toast(e.message);
    }
});

// ---------------------------------------------------------------- start

$("#txn-id").value = newTransactionId();
updateTypeFields();
showTab(location.hash.slice(1) || "dashboard");
api("/api/summary").then((s) => setConnection(true, s.database)).catch(() => setConnection(false));
