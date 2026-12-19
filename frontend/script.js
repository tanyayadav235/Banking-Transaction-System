
let accounts = [];

let transactions = [];


async function loadAccounts() {
    try {
        const response = await fetch("http://localhost:8080/api/accounts");

        if (!response.ok) {
            throw new Error("Failed to fetch accounts");
        }

        const data = await response.json();

        accounts = data
            .filter(account =>
                !account.accountNumber.startsWith("TEST-") &&
                !account.accountNumber.startsWith("PERF-")
            )
            .map(account => ({
                id: account.accountId,
                number: account.accountNumber,
                customer: "Customer " + account.customerId,
                balance: Number(account.balance),
                status: account.status
            }));

        renderAccounts();
        await loadTransactions();

    } catch (error) {
        console.error("Account loading error:", error);
        alert("Unable to load accounts. Make sure the Java API is running.");
    }
}


function formatMoney(amount) {
    return "₹" + Number(amount).toLocaleString("en-IN", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

function showSection(section) {
    document.querySelectorAll(".page-section").forEach(page => {
        page.classList.add("d-none");
    });

    document.getElementById(section).classList.remove("d-none");

    document.querySelectorAll(".nav-link").forEach(link => {
        link.classList.toggle("active", link.dataset.section === section);
    });

    const titles = {
        dashboard: "Dashboard",
        transactions: "Transactions",
        accounts: "Accounts",
        history: "Transaction History"
    };

    document.getElementById("page-title").textContent = titles[section];
}

document.querySelectorAll(".nav-link").forEach(link => {
    link.addEventListener("click", event => {
        event.preventDefault();
        showSection(link.dataset.section);
    });
});

function renderAccounts() {
    const rows = accounts.map(account => `
        <tr>
            <td>${account.number}</td>
            <td>${account.customer}</td>
            <td>${formatMoney(account.balance)}</td>
            <td><span class="status status-success">${account.status}</span></td>
        </tr>
    `).join("");

    document.getElementById("accounts-table").innerHTML = rows;

    document.getElementById("total-accounts").textContent = accounts.length;

    const options = accounts.map(account =>
        `<option value="${account.id}">${account.number} - ${account.customer}</option>`
    ).join("");

    document.getElementById("source-account").innerHTML = options;
    document.getElementById("destination-account").innerHTML = options;
}

function renderTransactions() {
    const rows = transactions.map(tx => `
        <tr>
            <td>${tx.id}</td>
            <td>${tx.type}</td>
            <td>${tx.account}</td>
            <td>${formatMoney(tx.amount)}</td>
            <td><span class="status status-${tx.status.toLowerCase()}">${tx.status}</span></td>
        </tr>
    `).join("");

    document.getElementById("history-table").innerHTML =
        rows || `<tr><td colspan="5" class="text-center">No transactions yet</td></tr>`;

    document.getElementById("recent-transactions").innerHTML =
        rows ? rows.split("</tr>").slice(0, 5).join("</tr>") :
            `<tr><td colspan="5" class="text-center">No transactions yet</td></tr>`;

    document.getElementById("total-transactions").textContent = transactions.length;

    document.getElementById("successful-count").textContent =
        transactions.filter(tx => tx.status === "SUCCESS").length;

    document.getElementById("total-balance").textContent =
        formatMoney(accounts.reduce((sum, account) => sum + account.balance, 0));
}


async function processTransaction() {

    const type = document.getElementById("transaction-type").value;
    const sourceId = Number(document.getElementById("source-account").value);
    const destinationId = Number(document.getElementById("destination-account").value);
    const amount = Number(document.getElementById("amount").value);

    const message = document.getElementById("transaction-message");

    if (!amount || amount <= 0) {
        message.innerHTML = '<span class="text-danger">Enter a valid amount.</span>';
        return;
    }

    if (!sourceId) {
        message.innerHTML = '<span class="text-danger">Select an account.</span>';
        return;
    }

    const params = new URLSearchParams({
        type: type,
        accountId: sourceId,
        amount: amount
    });

    if (type === "TRANSFER") {
        if (!destinationId || destinationId === sourceId) {
            message.innerHTML = '<span class="text-danger">Select a different destination account.</span>';
            return;
        }

        params.append("destinationAccountId", destinationId);
    }

    try {
        const response = await fetch("http://localhost:8080/api/transactions", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded"
            },
            body: params.toString()
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.error || "Transaction failed");
        }

        message.innerHTML =
            `<span class="text-success">Transaction successful! ID: ${result.transactionId}</span>`;

        document.getElementById("amount").value = "";

        await loadAccounts();

    } catch (error) {
        message.innerHTML =
            `<span class="text-danger">${error.message}</span>`;
    }
}
function toggleDestinationAccount() {
    const type = document.getElementById("transaction-type").value;

    document.getElementById("destination-group").classList.toggle(
        "d-none",
        type !== "TRANSFER"
    );
}

document.getElementById("transaction-type").addEventListener(
    "change",
    toggleDestinationAccount
);

// Set the correct visibility when the page first loads
toggleDestinationAccount();

loadAccounts();


async function loadTransactions() {
    try {
        const response = await fetch(
            "http://localhost:8080/api/transactions/history"
        );

        if (!response.ok) {
            throw new Error("Failed to fetch transactions");
        }

        const data = await response.json();

        transactions = data
            .filter(tx =>
                tx.sourceAccountId !== 5 &&
                tx.destinationAccountId !== 5 &&
                !tx.id.startsWith("PERF-") &&
                !tx.id.startsWith("JUNIT-")
            )
            .map(tx => {
                const source = accounts.find(
                    account => account.id === tx.sourceAccountId
                );

                const destination = accounts.find(
                    account => account.id === tx.destinationAccountId
                );

                return {
                    id: tx.id,
                    type: tx.type,
                    account: tx.type === "TRANSFER"
                        ? `${source?.number || "Unknown"} → ${destination?.number || "Unknown"}`
                        : source
                            ? source.number
                            : destination
                                ? destination.number
                                : "Unknown",
                    amount: Number(tx.amount),
                    status: tx.status
                };
            });

        renderTransactions();

    } catch (error) {
        console.error("Transaction history error:", error);
    }
}

