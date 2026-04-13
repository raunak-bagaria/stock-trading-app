// app.js - Frontend Logic for TradePro Stock Trading App

let authToken = localStorage.getItem('authToken');
let currentUser = JSON.parse(localStorage.getItem('currentUser') || 'null');
let activeCurrency = localStorage.getItem('activeCurrency') || 'USD';
let usdToInrRate = 94; // fallback rate, replaced on load by live API

document.addEventListener('DOMContentLoaded', async () => {

    // Fetch live USD→INR exchange rate first so formatINR is accurate
    await fetchExchangeRate();

    // Set Current Date
    const dateOptions = { weekday: 'short', year: 'numeric', month: 'short', day: 'numeric' };
    const dateEl = document.getElementById('current-date');
    if (dateEl) dateEl.textContent = new Date().toLocaleDateString('en-IN', dateOptions);

    // Check auth state
    if (authToken && currentUser) {
        showApp();
    } else {
        showAuthScreen();
    }

    // --- Auth Form Toggles ---
    document.getElementById('show-register').addEventListener('click', (e) => {
        e.preventDefault();
        document.getElementById('login-form').style.display = 'none';
        document.getElementById('register-form').style.display = 'block';
    });

    document.getElementById('show-login').addEventListener('click', (e) => {
        e.preventDefault();
        document.getElementById('register-form').style.display = 'none';
        document.getElementById('login-form').style.display = 'block';
    });

    // --- Login ---
    document.getElementById('login-btn').addEventListener('click', async () => {
        const email = document.getElementById('login-email').value;
        const password = document.getElementById('login-password').value;
        try {
            const res = await fetch('/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ email, password })
            });
            const data = await res.json();
            if (data.error) { showAuthError(data.error); return; }
            authToken = data.token;
            currentUser = data;
            localStorage.setItem('authToken', authToken);
            localStorage.setItem('currentUser', JSON.stringify(currentUser));
            showApp();
        } catch (e) { showAuthError('Connection failed'); }
    });

    // --- Register ---
    document.getElementById('register-btn').addEventListener('click', async () => {
        const name = document.getElementById('reg-name').value;
        const email = document.getElementById('reg-email').value;
        const phone = document.getElementById('reg-phone').value;
        const password = document.getElementById('reg-password').value;
        try {
            const res = await fetch('/api/auth/register', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ name, email, phoneNumber: phone, password, userType: 'INVESTOR' })
            });
            const data = await res.json();
            if (data.error) { showAuthError(data.error); return; }
            authToken = data.token;
            currentUser = data;
            localStorage.setItem('authToken', authToken);
            localStorage.setItem('currentUser', JSON.stringify(currentUser));
            showApp();
        } catch (e) { showAuthError('Connection failed'); }
    });

    // --- Guest Browse ---
    document.getElementById('guest-browse').addEventListener('click', (e) => {
        e.preventDefault();
        authToken = null;
        currentUser = { name: 'Guest', email: '' };
        showApp();
    });

    // --- Logout ---
    document.getElementById('logout-btn').addEventListener('click', () => {
        if (authToken) fetch('/api/auth/logout', { method: 'POST', headers: { 'Authorization': authToken } });
        authToken = null;
        currentUser = null;
        localStorage.removeItem('authToken');
        localStorage.removeItem('currentUser');
        showAuthScreen();
    });

    // --- Navigation Logic ---
    const navItems = document.querySelectorAll('.nav-item');
    const viewSections = document.querySelectorAll('.view-section');

    navItems.forEach(item => {
        item.addEventListener('click', () => {
            navItems.forEach(nav => nav.classList.remove('active'));
            viewSections.forEach(sec => sec.classList.remove('active'));
            item.classList.add('active');
            const targetView = item.getAttribute('data-view');
            document.getElementById(targetView).classList.add('active');

            if (targetView === 'market') fetchMarketData();
            if (targetView === 'portfolio') fetchPortfolio();
            if (targetView === 'orders') fetchOrders();
            if (targetView === 'watchlist') fetchWatchlists();
            if (targetView === 'recommendations') fetchRecommendations();
            if (targetView === 'settings') fetchSettings();
        });
    });

    // --- Trade Modal ---
    const modal = document.getElementById('trade-modal');
    const closeBtn = document.getElementById('close-trade-modal');
    const qtyInput = document.getElementById('trade-quantity');
    const submitBtn = document.getElementById('submit-trade-btn');
    let currentTradePrice = 0;
    let currentTradeSymbol = '';

    window.openTradeModal = (symbol, price) => {
        if (!authToken) { alert('Please sign in to trade'); return; }
        currentTradeSymbol = symbol;
        currentTradePrice = parseFloat(price);
        document.getElementById('trade-modal-title').textContent = `Trade ${symbol}`;
        document.getElementById('trade-modal-price').textContent = `$${currentTradePrice.toFixed(2)}`;
        qtyInput.value = 1;
        updateTradeEstimate();
        modal.classList.add('active');
    };

    closeBtn.addEventListener('click', () => modal.classList.remove('active'));
    qtyInput.addEventListener('input', updateTradeEstimate);

    function updateTradeEstimate() {
        const qty = parseInt(qtyInput.value) || 0;
        document.getElementById('trade-estimated-total').textContent = `$${(qty * currentTradePrice).toFixed(2)}`;
    }

    submitBtn.addEventListener('click', async () => {
        const action = document.getElementById('trade-action').value;
        const qty = parseInt(qtyInput.value);
        if (qty > 0 && authToken) {
            try {
                const res = await fetch('/api/orders', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json', 'Authorization': authToken },
                    body: JSON.stringify({ symbol: currentTradeSymbol, orderType: action, quantity: qty })
                });
                if (res.ok) {
                    alert(`✅ ${action} ${qty} shares of ${currentTradeSymbol}`);
                    modal.classList.remove('active');
                } else {
                    const err = await res.json();
                    alert(err.error || 'Order failed');
                }
            } catch (e) { alert('Connection failed'); }
        }
    });

    // --- Search ---
    document.getElementById('market-search').addEventListener('input', (e) => {
        const query = e.target.value.trim().toLowerCase();
        const rows = document.querySelectorAll('#market-table-body tr');
        rows.forEach(row => {
            const text = row.textContent.toLowerCase();
            row.style.display = text.includes(query) ? '' : 'none';
        });
    });

    // --- Create Watchlist ---
    document.getElementById('create-watchlist-btn').addEventListener('click', async () => {
        if (!authToken) { alert('Please sign in'); return; }
        const name = prompt('Watchlist name:');
        if (!name) return;
        await fetch('/api/watchlists', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', 'Authorization': authToken },
            body: JSON.stringify({ name })
        });
        fetchWatchlists();
    });

    // --- Add to Watchlist ---
    window.addToWatchlist = async (symbol) => {
        if (!authToken) { alert('Please sign in to modify watchlists'); return; }
        try {
            const res = await fetch('/api/watchlists', { headers: { 'Authorization': authToken } });
            const wls = await res.json();
            if (!wls || wls.length === 0) {
                alert('You do not have any watchlists yet! Please create one in the Watchlist tab first.');
                return;
            }

            let promptText = "Enter Watchlist number to add to:\n";
            wls.forEach((w, i) => promptText += `${i + 1}: ${w.name}\n`);

            const input = prompt('Enter number (1-' + wls.length + '):\n\n' + promptText);
            if (!input) return;

            const idx = parseInt(input) - 1;
            if (idx >= 0 && idx < wls.length) {
                const wlId = wls[idx].watchlistId;
                const addRes = await fetch(`/api/watchlists/${wlId}/stocks`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json', 'Authorization': authToken },
                    body: JSON.stringify({ symbol })
                });

                if (addRes.ok) {
                    alert(`${symbol} added to ${wls[idx].name}!`);
                } else {
                    const err = await addRes.json();
                    alert(err.error || 'Failed to add to watchlist');
                }
            } else {
                alert('Invalid selection');
            }
        } catch (e) {
            console.error(e);
            alert('Connection failed while adding to watchlist');
        }
    };

    // --- Save Settings ---
    document.getElementById('save-settings-btn').addEventListener('click', async () => {
        if (!authToken) return;
        const theme = document.getElementById('settings-theme').value;
        const currency = document.getElementById('settings-currency').value;
        const notifications = document.getElementById('settings-notifications').checked;
        await fetch('/api/settings', {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json', 'Authorization': authToken },
            body: JSON.stringify({ theme, currency, notifications })
        });
        // Apply new currency immediately across all panels
        activeCurrency = currency;
        localStorage.setItem('activeCurrency', currency);
        refreshAllPanels();
        alert('Settings saved!');
    });
});

// --- Helper Functions ---

function showAuthScreen() {
    document.getElementById('auth-screen').style.display = 'flex';
    document.getElementById('app-container').style.display = 'none';
}

function showApp() {
    document.getElementById('auth-screen').style.display = 'none';
    document.getElementById('app-container').style.display = 'flex';
    if (currentUser) {
        document.getElementById('user-name').textContent = currentUser.name || 'User';
        document.getElementById('user-avatar').textContent = (currentUser.name || 'U').charAt(0).toUpperCase();
    }
    fetchMarketData();
    if (authToken) fetchDashboard();
}

function showAuthError(msg) {
    const el = document.getElementById('auth-error');
    el.textContent = msg;
    el.style.display = 'block';
    setTimeout(() => el.style.display = 'none', 3000);
}

function formatINR(val) {
    if (activeCurrency === 'INR') {
        const inrVal = val * usdToInrRate;
        return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(inrVal);
    }
    return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(val);
}

async function fetchExchangeRate() {
    try {
        const res = await fetch('https://api.frankfurter.app/latest?from=USD&to=INR');
        const data = await res.json();
        if (data && data.rates && data.rates.INR) {
            usdToInrRate = data.rates.INR;
            console.log(`Exchange rate loaded: 1 USD = ${usdToInrRate} INR`);
        }
    } catch (e) {
        console.warn('Could not fetch exchange rate, using fallback of 84:', e);
    }
}

function refreshAllPanels() {
    fetchMarketData();
    fetchDashboard();
    // Re-render whichever secondary panels are already loaded
    if (authToken) {
        fetchPortfolio();
        fetchOrders();
        fetchWatchlists();
        fetchRecommendations();
    }
}

async function fetchMarketData() {
    try {
        const res = await fetch('/api/stocks');
        const stocks = await res.json();
        renderMarketTable(stocks);
        renderDashboardMarketMovers(stocks.slice(0, 4));
    } catch (e) { console.warn('Market data fetch failed:', e); }
}

function renderMarketTable(stocks) {
    const tbody = document.getElementById('market-table-body');
    tbody.innerHTML = '';
    stocks.forEach(stock => {
        const change = stock.currentPrice - stock.previousClose;
        const pct = stock.previousClose ? (change / stock.previousClose) * 100 : 0;
        const isPos = change >= 0;
        const sign = isPos ? '+' : '';
        const categoryLabel = stock.category ? `<span style="font-size: 0.75rem; color: var(--text-secondary); display:block; margin-top:2px;">${stock.category.name}</span>` : '';
        const row = document.createElement('tr');
        row.innerHTML = `
            <td><strong>${stock.symbol}</strong></td>
            <td><span class="stock-company">${stock.name || ''}</span>${categoryLabel}</td>
            <td>${formatINR(stock.currentPrice)}</td>
            <td class="${isPos ? 'positive' : 'negative'}">${sign}${formatINR(change)} (${sign}${pct.toFixed(2)}%)</td>
            <td>${((stock.volume || 0) / 100000).toFixed(1)}L</td>
            <td>
                <button class="btn-primary btn-small" onclick="openTradeModal('${stock.symbol}', ${stock.currentPrice})">Trade</button>
                <button class="btn-primary btn-small mt-2" style="background:transparent;border:1px solid var(--glass-border);color:var(--warning)" onclick="addToWatchlist('${stock.symbol}')" title="Add to Watchlist">⭐</button>
            </td>
        `;
        tbody.appendChild(row);
    });
}

function renderDashboardMarketMovers(stocks) {
    const grid = document.getElementById('market-movers-grid');
    grid.innerHTML = '';
    stocks.forEach(stock => {
        const change = stock.currentPrice - stock.previousClose;
        const pct = stock.previousClose ? (change / stock.previousClose) * 100 : 0;
        const isPos = change >= 0;
        const sign = isPos ? '+' : '';
        const categoryLabel = stock.category ? `<span style="font-size: 0.75rem; color: var(--text-secondary); margin-left:5px;">&bull; ${stock.category.name}</span>` : '';
        const card = document.createElement('div');
        card.className = 'card glass-panel market-item';
        card.onclick = () => document.querySelector('[data-view="market"]').click();
        card.innerHTML = `
            <div>
                <div class="stock-symbol">${stock.symbol}</div>
                <div class="stock-company">${stock.name || ''}${categoryLabel}</div>
            </div>
            <div>
                <div class="stock-price">${formatINR(stock.currentPrice)}</div>
                <div class="stock-change ${isPos ? 'positive' : 'negative'}">${sign}${change.toFixed(2)} (${sign}${pct.toFixed(2)}%)</div>
            </div>
        `;
        grid.appendChild(card);
    });
}

async function fetchDashboard() {
    if (!authToken) return;
    try {
        const res = await fetch('/api/dashboard', { headers: { 'Authorization': authToken } });
        if (!res.ok) return;
        const data = await res.json();
        if (data.portfolio) {
            document.getElementById('portfolio-total').textContent = formatINR(data.portfolio.totalValue || 0);
            document.getElementById('invested-value').textContent = formatINR(data.portfolio.investedValue || 0);
            const ret = data.portfolio.totalReturns || 0;
            const retPct = data.portfolio.returnPercentage || 0;
            const isPos = ret >= 0;
            document.getElementById('portfolio-returns').textContent = `${isPos ? '+' : ''}${formatINR(ret)} (${isPos ? '+' : ''}${retPct.toFixed(2)}%)`;
            document.getElementById('portfolio-returns').className = `subtitle ${isPos ? 'positive' : 'negative'}`;
        }
    } catch (e) { console.warn('Dashboard fetch failed:', e); }
}

async function fetchPortfolio() {
    if (!authToken) { document.getElementById('portfolio-content').innerHTML = '<p style="text-align:center;padding:2rem;color:var(--text-secondary)">Sign in to view portfolio</p>'; return; }
    try {
        const res = await fetch('/api/portfolio', { headers: { 'Authorization': authToken } });
        if (!res.ok) return;
        const data = await res.json();
        const cont = document.getElementById('portfolio-content');
        if (!data.holdings || data.holdings.length === 0) {
            cont.innerHTML = '<p style="text-align:center;padding:2rem;color:var(--text-secondary)">No holdings yet. Start trading!</p>';
            return;
        }
        let html = '<table class="data-table"><thead><tr><th>Stock</th><th>Qty</th><th>Avg Price</th><th>Current</th><th>P&L</th></tr></thead><tbody>';
        data.holdings.forEach(h => {
            const pnl = (h.stock.currentPrice - h.avgBuyPrice) * h.quantity;
            const isPos = pnl >= 0;
            html += `<tr>
                <td><strong>${h.stock.symbol}</strong></td>
                <td>${h.quantity}</td>
                <td>${formatINR(h.avgBuyPrice)}</td>
                <td>${formatINR(h.stock.currentPrice)}</td>
                <td class="${isPos ? 'positive' : 'negative'}">${isPos ? '+' : ''}${formatINR(pnl)}</td>
            </tr>`;
        });
        html += '</tbody></table>';
        cont.innerHTML = html;
    } catch (e) { console.warn(e); }
}

async function fetchOrders() {
    if (!authToken) return;
    try {
        const res = await fetch('/api/orders', { headers: { 'Authorization': authToken } });
        if (!res.ok) return;
        const orders = await res.json();
        const cont = document.getElementById('orders-content');
        if (orders.length === 0) { cont.innerHTML = '<p style="text-align:center;padding:2rem;color:var(--text-secondary)">No orders yet</p>'; return; }
        let html = '<table class="data-table"><thead><tr><th>Stock</th><th>Type</th><th>Qty</th><th>Price</th><th>Status</th><th>Time</th></tr></thead><tbody>';
        orders.forEach(o => {
            html += `<tr>
                <td><strong>${o.stock ? o.stock.symbol : '-'}</strong></td>
                <td class="${o.orderType === 'BUY' ? 'positive' : 'negative'}">${o.orderType}</td>
                <td>${o.quantity}</td>
                <td>${formatINR(o.price)}</td>
                <td>${o.status}</td>
                <td>${new Date(o.timestamp).toLocaleString('en-IN')}</td>
            </tr>`;
        });
        html += '</tbody></table>';
        cont.innerHTML = html;
    } catch (e) { console.warn(e); }
}

async function fetchWatchlists() {
    if (!authToken) return;
    try {
        const res = await fetch('/api/watchlists', { headers: { 'Authorization': authToken } });
        if (!res.ok) return;
        const wls = await res.json();
        const cont = document.getElementById('watchlist-content');
        if (wls.length === 0) { cont.innerHTML = '<div class="card glass-panel" style="text-align:center;padding:2rem;color:var(--text-secondary)">No watchlists. Create one!</div>'; return; }
        let html = '';
        wls.forEach(wl => {
            html += `<div class="card glass-panel mb-3"><h3>${wl.name}</h3>`;
            if (wl.stocks && wl.stocks.length > 0) {
                html += '<div class="watchlist-stocks">';
                wl.stocks.forEach(s => { html += `<span class="watchlist-chip">${s.symbol} - ${formatINR(s.currentPrice)}</span>`; });
                html += '</div>';
            } else {
                html += '<p style="color:var(--text-secondary)">No stocks added</p>';
            }
            html += '</div>';
        });
        cont.innerHTML = html;
    } catch (e) { console.warn(e); }
}

async function fetchRecommendations() {
    const cont = document.getElementById('recommendations-content');
    cont.innerHTML = '<p class="card glass-panel" style="text-align:center;padding:2rem;color:var(--text-secondary)">Loading AI recommendations...</p>';

    try {
        const headers = authToken ? { 'Authorization': authToken } : {};
        const res = await fetch('/api/stocks/recommendations', { headers });
        if (!res.ok) {
            cont.innerHTML = '<p class="card glass-panel" style="text-align:center;padding:2rem;color:var(--negative)">Failed to load recommendations</p>';
            return;
        }
        const recs = await res.json();

        if (recs.length === 0) {
            cont.innerHTML = '<p class="card glass-panel" style="text-align:center;padding:2rem;color:var(--text-secondary)">No recommendations available</p>';
            return;
        }

        let html = '';
        recs.forEach(rec => {
            const actionClass = rec.action.toLowerCase();
            const confidencePct = rec.confidenceScore.toFixed(0);
            const isPersonalized = rec.isPersonalized ? '✨' : '';

            let rationaleHtml = '<ul>';
            rec.rationale.forEach(r => { rationaleHtml += `<li>${r}</li>`; });
            rationaleHtml += '</ul>';

            html += `
            <div class="card glass-panel recommendation-card ${actionClass}">
                ${isPersonalized ? '<div class="personalization-badge" title="Personalized for you">✨</div>' : ''}
                <div class="rec-header">
                    <div>
                        <h3 style="display:inline-block; margin:0; margin-right: 8px;">${rec.symbol}</h3>
                        ${rec.category ? `<span class="watchlist-chip" style="font-size:0.75rem;">${rec.category}</span>` : ''}
                    </div>
                    <div class="rec-action ${actionClass}">${rec.action}</div>
                </div>
                <div class="rec-score">Confidence Match: <strong>${confidencePct}%</strong>${rec.currentPrice > 0 ? ` &nbsp;|&nbsp; Price: <strong>${formatINR(rec.currentPrice)}</strong>` : ''}</div>
                <div class="rec-rationale">
                    ${rationaleHtml}
                </div>
                <button class="btn-primary mt-2" onclick="openTradeModal('${rec.symbol}', ${rec.currentPrice || 0})">Trade Now</button>
            </div>
            `;
        });

        cont.innerHTML = html;
    } catch (e) {
        console.warn(e);
        cont.innerHTML = '<p class="card glass-panel" style="text-align:center;padding:2rem;color:var(--negative)">Connection error</p>';
    }
}

async function fetchSettings() {
    if (!authToken) return;
    try {
        const res = await fetch('/api/settings', { headers: { 'Authorization': authToken } });
        if (!res.ok) return;
        const s = await res.json();
        const savedCurrency = s.currency || 'USD';
        document.getElementById('settings-theme').value = s.theme || 'dark';
        document.getElementById('settings-currency').value = savedCurrency;
        document.getElementById('settings-notifications').checked = s.notifications !== false;
        // Sync currency formatter with saved preference
        if (savedCurrency !== activeCurrency) {
            activeCurrency = savedCurrency;
            localStorage.setItem('activeCurrency', savedCurrency);
            refreshAllPanels();
        }
    } catch (e) { console.warn(e); }
}
