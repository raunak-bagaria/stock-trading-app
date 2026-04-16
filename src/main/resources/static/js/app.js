// app.js - Frontend Logic for TradePro Stock Trading App

let authToken = localStorage.getItem('authToken');
let currentUser = JSON.parse(localStorage.getItem('currentUser') || 'null');
let activeCurrency = localStorage.getItem('activeCurrency') || 'USD';
let usdToInrRate = 94; // fallback rate, replaced on load by live API

document.addEventListener('DOMContentLoaded', async () => {

    // Fetch live USD→INR exchange rate first so formatter is accurate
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
        const userType = document.getElementById('reg-user-type').value;
        try {
            const res = await fetch('/api/auth/register', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ name, email, phoneNumber: phone, password, userType: userType })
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
            if (targetView === 'profile') fetchProfile();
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
        document.getElementById('trade-modal-title').textContent = `Place Order: ${symbol}`;
        document.getElementById('trade-modal-price').textContent = formatCurrency(currentTradePrice, currentTradeSymbol);
        qtyInput.value = 1;
        updateTradeEstimate();
        modal.classList.add('active');
    };

    closeBtn.addEventListener('click', () => modal.classList.remove('active'));
    qtyInput.addEventListener('input', updateTradeEstimate);

    function updateTradeEstimate() {
        const qty = parseInt(qtyInput.value) || 0;
        document.getElementById('trade-estimated-total').textContent = formatCurrency(qty * currentTradePrice, currentTradeSymbol);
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
        const rows = document.querySelectorAll('#us-market-table-body tr, #in-market-table-body tr');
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
        
        applyTheme(theme);
        
        // Apply new currency immediately across all panels
        activeCurrency = currency;
        localStorage.setItem('activeCurrency', currency);
        refreshAllPanels();
        alert('Settings saved!');
    });
});

// --- Helper Functions ---

let autoRefreshTimer = null;

function startAutoRefresh() {
    if (autoRefreshTimer) clearInterval(autoRefreshTimer);
    autoRefreshTimer = setInterval(() => {
        const activeView = document.querySelector('.view-section.active');
        if (activeView) {
            const targetView = activeView.id;
            if (targetView === 'dashboard') {
                if (authToken) fetchDashboard();
                fetchIndices();
            } else if (targetView === 'market') {
                fetchMarketData();
            } else if (targetView === 'portfolio' && authToken) {
                fetchPortfolio();
            } else if (targetView === 'orders' && authToken) {
                fetchOrders();
            } else if (targetView === 'watchlist' && authToken) {
                fetchWatchlists();
            }
            // Skipping settings, profile, and AI recommendations to avoid state reset or heavy calls
        }
    }, 5000);
}

function stopAutoRefresh() {
    if (autoRefreshTimer) clearInterval(autoRefreshTimer);
}

function showAuthScreen() {
    stopAutoRefresh();
    document.getElementById('auth-screen').style.display = 'flex';
    document.getElementById('app-container').style.display = 'none';
}

function formatUserType(userType) {
    const normalized = (userType || 'GUEST').toString().toUpperCase();
    if (normalized === 'EXPERT') return 'Expert';
    if (normalized === 'INVESTOR') return 'Investor';
    return 'Guest';
}

function showApp() {
    document.getElementById('auth-screen').style.display = 'none';
    document.getElementById('app-container').style.display = 'flex';
    if (currentUser) {
        document.getElementById('user-name').textContent = currentUser.name || 'User';
        document.getElementById('user-avatar').textContent = (currentUser.name || 'U').charAt(0).toUpperCase();
        const roleEl = document.getElementById('user-role');
        if (roleEl) {
            roleEl.textContent = formatUserType(currentUser.userType);
        }
    }
    fetchMarketData();
    if (authToken) {
        fetchDashboard();
    }
    fetchIndices();
    fetchCategories();
    startAutoRefresh();
}


function applyTheme(theme) {
    if (theme === 'light') {
        document.body.classList.remove('dark-theme');
        document.body.classList.add('light-theme');
    } else {
        document.body.classList.remove('light-theme');
        document.body.classList.add('dark-theme');
    }
}

function showAuthError(msg) {
    const el = document.getElementById('auth-error');
    el.textContent = msg;
    el.style.display = 'block';
    setTimeout(() => el.style.display = 'none', 3000);
}


function formatCurrency(val, symbol = '') {
    if (val == null || isNaN(val)) return '--';
    
    // Determine if the native value is in INR
    const isIndian = symbol && (symbol.endsWith('.NS') || symbol.endsWith('.BO'));
    
    // Normalize to USD first
    let valInUSD = isIndian ? (val / usdToInrRate) : val;
    
    // Defer to formatGenericUSD which translates USD back into activeCurrency
    return formatGenericUSD(valInUSD);
}

function getStockNativeCurrency(symbol = '') {
    return symbol && (symbol.endsWith('.NS') || symbol.endsWith('.BO')) ? 'INR' : 'USD';
}

function convertCurrencyAmount(amount, fromCurrency, toCurrency) {
    if (amount == null || isNaN(amount)) return amount;
    if (fromCurrency === toCurrency) return amount;
    if (fromCurrency === 'USD' && toCurrency === 'INR') return amount * usdToInrRate;
    if (fromCurrency === 'INR' && toCurrency === 'USD') return amount / usdToInrRate;
    return amount;
}

// For generic absolute monetary values stored internally as USD equivalents (like Portfolio Totals)
function formatGenericUSD(val) {
    if (val == null || isNaN(val)) return '--';
    if (activeCurrency === 'INR') {
        return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(val * usdToInrRate);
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
    fetchIndices();
    if (authToken) {
        fetchPortfolio();
        fetchOrders();
        fetchWatchlists();
        fetchRecommendations();
    }
}


async function fetchCategories() {
    try {
        const res = await fetch('/api/stocks/categories');
        if (!res.ok) return;
        const cats = await res.json();
        const select = document.getElementById('market-category-filter');
        cats.forEach(c => {
            const opt = document.createElement('option');
            opt.value = c.id;
            opt.textContent = c.name;
            select.appendChild(opt);
        });
    } catch (e) { console.warn(e); }
}

async function fetchMarketData() {
    try {
        const catFilter = document.getElementById('market-category-filter');
        const catId = catFilter ? catFilter.value : 'all';
        const url = catId === 'all' ? '/api/stocks' : '/api/stocks/category/' + catId;
        const res = await fetch(url);
        const stocks = await res.json();
        const inStocks = stocks.filter(s => s.symbol.endsWith('.NS') || s.symbol.endsWith('.BO'));
        const usStocks = stocks.filter(s => !s.symbol.endsWith('.NS') && !s.symbol.endsWith('.BO'));
        renderMarketTable(usStocks, 'us-market-table-body');
        renderMarketTable(inStocks, 'in-market-table-body');
    } catch (e) { console.warn('Market data fetch failed:', e); }
}

function renderMarketTable(stocks, containerId) {
    const tbody = document.getElementById(containerId);
    if (!tbody) return;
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
            <td>${formatCurrency(stock.currentPrice, stock.symbol)}</td>
            <td class="${isPos ? 'positive' : 'negative'}">${sign}${formatCurrency(change, stock.symbol)} (${sign}${pct.toFixed(2)}%)</td>
            <td>${((stock.volume || 0) / 100000).toFixed(1)}L</td>
            <td>
                <button class="btn-primary btn-small mb-1" onclick="openStockDetails('${stock.symbol}')">Details</button>
                <div style="display:flex; gap:5px;">
                    <button class="btn-primary btn-small" style="flex:1" onclick="openTradeModal('${stock.symbol}', ${stock.currentPrice})">Buy / Sell</button>
                    <button class="btn-primary btn-small" style="background:transparent;border:1px solid var(--glass-border);color:var(--warning)" onclick="addToWatchlist('${stock.symbol}')" title="Add to Watchlist">⭐</button>
                </div>
            </td>
        `;
        tbody.appendChild(row);
    });
}

function switchMarketTab(tabName) {
    document.getElementById('tab-us').style.background = tabName === 'us' ? 'var(--primary)' : 'transparent';
    document.getElementById('tab-us').style.color = tabName === 'us' ? '#fff' : 'var(--text-primary)';

    document.getElementById('tab-in').style.background = tabName === 'in' ? 'var(--primary)' : 'transparent';
    document.getElementById('tab-in').style.color = tabName === 'in' ? '#fff' : 'var(--text-primary)';

    document.getElementById('us-market-container').style.display = tabName === 'us' ? 'block' : 'none';
    document.getElementById('in-market-container').style.display = tabName === 'in' ? 'block' : 'none';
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
                <div class="stock-price">${formatCurrency(stock.currentPrice, stock.symbol)}</div>
                <div class="stock-change ${isPos ? 'positive' : 'negative'}">${sign}${formatCurrency(Math.abs(change), stock.symbol)} (${sign}${pct.toFixed(2)}%)</div>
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
            let calcTotalUsd = 0;
            let calcInvestedUsd = 0;
            if (data.holdings) {
                data.holdings.forEach(h => {
                    let isInd = h.stock.symbol.endsWith('.NS') || h.stock.symbol.endsWith('.BO');
                    let currUsd = isInd ? h.stock.currentPrice / usdToInrRate : h.stock.currentPrice;
                    let avgBuyUsd = isInd ? h.avgBuyPrice / usdToInrRate : h.avgBuyPrice;
                    calcTotalUsd += currUsd * h.quantity;
                    calcInvestedUsd += avgBuyUsd * h.quantity;
                });
            }
            const ret = calcTotalUsd - calcInvestedUsd;
            const retPct = calcInvestedUsd > 0 ? (ret / calcInvestedUsd) * 100 : 0;
            const isPos = ret >= 0;

            document.getElementById('portfolio-total').textContent = formatGenericUSD(calcTotalUsd);
            document.getElementById('invested-value').textContent = formatGenericUSD(calcInvestedUsd);
            document.getElementById('portfolio-returns').className = 'subtitle ' + (isPos ? 'positive' : 'negative');
            document.getElementById('portfolio-returns').textContent = `${isPos ? '+' : ''}${formatGenericUSD(ret)} (${isPos ? '+' : ''}${retPct.toFixed(2)}%)`;
            document.getElementById('portfolio-returns').className = `subtitle ${isPos ? 'positive' : 'negative'}`;
        }
    } catch (e) { console.warn('Dashboard fetch failed:', e); }
}

async function fetchIndices() {
    const grid = document.getElementById('market-indices-grid');
    if (!grid) return;
    try {
        const res = await fetch('/api/indices');
        if (!res.ok) return;
        const indices = await res.json();

        let html = '';
        indices.forEach(idx => {
            const isPos = idx.change >= 0;
            const sign = isPos ? '+' : '';
            html += `
                <div class="card glass-panel market-item">
                    <div>
                        <div class="stock-symbol">${idx.indexName}</div>
                    </div>
                    <div>
                        <div class="stock-price">${idx.currentValue.toFixed(2)}</div>
                        <div class="stock-change ${isPos ? 'positive' : 'negative'}">${sign}${idx.change.toFixed(2)} (${sign}${idx.changePercentage.toFixed(2)}%)</div>
                    </div>
                </div>
            `;
        });
        grid.innerHTML = html || '<p style="color:var(--text-secondary)">No indices available</p>';
    } catch (e) {
        console.warn('Indices fetch failed:', e);
        grid.innerHTML = '<p style="color:var(--negative)">Failed to load indices</p>';
    }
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
        let html = '<table class="data-table"><thead><tr><th>Stock</th><th>Qty</th><th>Avg Price</th><th>Current</th><th>P&L</th><th>Action</th></tr></thead><tbody>';
        data.holdings.forEach(h => {
            const pnl = (h.stock.currentPrice - h.avgBuyPrice) * h.quantity;
            const isPos = pnl >= 0;
            html += `<tr>
                <td><strong>${h.stock.symbol}</strong></td>
                <td>${h.quantity}</td>
                <td>${formatCurrency(h.avgBuyPrice, h.stock.symbol)}</td>
                <td>${formatCurrency(h.stock.currentPrice, h.stock.symbol)}</td>
                <td class="${isPos ? 'positive' : 'negative'}">${isPos ? '+' : ''}${formatCurrency(pnl, h.stock.symbol)}</td>
                <td>
                    <button class="btn-primary btn-small" style="padding: 5px 8px; font-size: 0.75rem; min-width: unset" onclick="openTradeModal('${h.stock.symbol}', ${h.stock.currentPrice})">Buy / Sell</button>
                    <button class="btn-primary btn-small" style="padding: 5px 8px; font-size: 0.75rem; background:transparent; border:1px solid var(--glass-border); color:var(--text-primary); min-width: unset" onclick="openStockDetails('${h.stock.symbol}')">Info</button>
                </td>
            </tr>`;
        });
        html += '</tbody></table>';
        cont.innerHTML = html;
        
        // Render Analysis
        if (data.analysis) {
            document.getElementById('portfolio-analysis-container').style.display = 'block';
            
            const rp = data.portfolio.realizedPnl || 0;
            document.getElementById('port-realized-pnl').textContent = formatGenericUSD(rp);
            document.getElementById('port-realized-pnl').className = `value ${rp >= 0 ? 'positive' : 'negative'}`;
            
            document.getElementById('port-annual-dividend').textContent = formatGenericUSD(data.analysis.annualDividendIncome || 0);
            
            document.getElementById('port-avg-pe').textContent = (data.analysis.avgPeRatio || 0).toFixed(2);
            
            let mcap = data.analysis.avgMarketCap || 0;
            let mcapStr = activeCurrency === 'INR' ? '₹' + (mcap * usdToInrRate / 10000000).toFixed(2) + 'Cr' : '$' + (mcap / 1000000).toFixed(2) + 'M';
            document.getElementById('port-avg-mcap').textContent = mcapStr;
            
            document.getElementById('port-risk-check').textContent = data.analysis.riskAlignment || '--';
            
            // Sector Allocation
            const secAlloc = data.analysis.sectorAllocation || {};
            let secHtml = '';
            for (const [sector, pct] of Object.entries(secAlloc)) {
                secHtml += `
                <div style="display:flex; justify-content:space-between; align-items:center; font-size:0.9rem;">
                    <span style="width:30%">${sector}</span>
                    <div style="flex:1; background:rgba(128,128,128,0.2); height:8px; border-radius:4px; margin:0 10px; overflow:hidden;">
                        <div style="background:linear-gradient(90deg, var(--accent), var(--positive)); height:100%; width:${pct}%; border-radius:4px;"></div>
                    </div>
                    <span style="width:15%; text-align:right;">${pct.toFixed(1)}%</span>
                </div>`;
            }
            document.getElementById('port-sector-allocation').innerHTML = secHtml || '<p style="color:var(--text-secondary)">No category data found.</p>';
        } else {
            document.getElementById('portfolio-analysis-container').style.display = 'none';
        }
        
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
                <td>${formatCurrency(o.price, o.stock.symbol)}</td>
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
            html += `<div class="card glass-panel mb-3">
                <div style="display:flex; justify-content:space-between; align-items:center;">
                    <h3 style="margin:0">${wl.name}</h3>
                    <button class="btn-primary btn-small" style="background:transparent; border:1px solid var(--negative); color:var(--negative);" onclick="deleteWatchlist('${wl.watchlistId}')">Delete</button>
                </div>`;
            if (wl.stocks && wl.stocks.length > 0) {
                html += '<div class="watchlist-stocks">';
                wl.stocks.forEach(s => { html += `<span class="watchlist-chip">${s.symbol} - ${formatCurrency(s.currentPrice, s.symbol)}</span>`; });
                html += '</div>';
            } else {
                html += '<p style="color:var(--text-secondary)">No stocks added</p>';
            }
            html += '</div>';
        });
        cont.innerHTML = html;
    } catch (e) { console.warn(e); }
}

window.deleteWatchlist = async (id) => {
    if (!authToken) return;
    if (!confirm('Are you sure you want to delete this watchlist?')) return;
    try {
        const res = await fetch(`/api/watchlists/${id}`, {
            method: 'DELETE',
            headers: { 'Authorization': authToken }
        });
        if (res.ok) {
            fetchWatchlists();
        } else {
            alert('Failed to delete watchlist');
        }
    } catch (e) {
        console.warn('Delete failed:', e);
        alert('Connection error');
    }
};

let currentRecommendations = [];

window.filterRecommendations = () => {
    const cont = document.getElementById('recommendations-content');
    const filter = document.getElementById('recommendation-filter') ? document.getElementById('recommendation-filter').value : 'all';
    
    let filteredRecs = currentRecommendations;
    if (filter !== 'all') {
         filteredRecs = currentRecommendations.filter(r => {
             const act = (r.action || '').toLowerCase();
             if (filter === 'hold' && act.includes('hold')) return true;
             if (filter === 'hold' && act.includes('neutral')) return true;
             return act === filter;
         });
    }

    if (filteredRecs.length === 0) {
        cont.innerHTML = '<p class="card glass-panel" style="text-align:center;padding:2rem;color:var(--text-secondary)">No recommendations match your filter</p>';
        return;
    }

    let html = '';
    filteredRecs.forEach(rec => {
        const actionClass = (rec.action || 'neutral').toLowerCase().replace(' ', '-');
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
            <div class="rec-score">Confidence Match: <strong>${confidencePct}%</strong>${rec.currentPrice > 0 ? ` &nbsp;|&nbsp; Price: <strong>${formatCurrency(rec.currentPrice, rec.symbol)}</strong>` : ''}</div>
            <div class="rec-rationale">
                ${rationaleHtml}
            </div>
            <button class="btn-primary mt-2" onclick="openTradeModal('${rec.symbol}', ${rec.currentPrice || 0})">Buy / Sell</button>
        </div>
        `;
    });
    cont.innerHTML = html;
};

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
        currentRecommendations = await res.json();
        window.filterRecommendations();
    } catch (e) {
        console.warn(e);
        cont.innerHTML = '<p class="card glass-panel" style="text-align:center;padding:2rem;color:var(--negative)">Connection error</p>';
    }
}


async function fetchProfile() {
    if (!authToken) return;
    try {
        const res = await fetch('/api/profile', { headers: { 'Authorization': authToken } });
        if (!res.ok) return;
        const p = await res.json();
        document.getElementById('profile-fullname').value = p.fullName || '';
        document.getElementById('profile-address').value = p.address || '';
        if (p.dateOfBirth) {
            document.getElementById('profile-dob').value = p.dateOfBirth.split('T')[0];
        }
        document.getElementById('profile-goals').value = p.investmentGoals || 'Long Term Growth';
        document.getElementById('profile-risk').value = p.riskProfile || 'Moderate';
    } catch (e) { console.warn(e); }
}

const saveProfileBtn = document.getElementById('save-profile-btn');
if (saveProfileBtn) {
    saveProfileBtn.addEventListener('click', async () => {
        if (!authToken) return;
        const payload = {
            fullName: document.getElementById('profile-fullname').value,
            address: document.getElementById('profile-address').value,
            dateOfBirth: document.getElementById('profile-dob').value,
            investmentGoals: document.getElementById('profile-goals').value,
            riskProfile: document.getElementById('profile-risk').value
        };
        try {
            const res = await fetch('/api/profile', {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json', 'Authorization': authToken },
                body: JSON.stringify(payload)
            });
            const msg = document.getElementById('profile-msg');
            msg.textContent = res.ok ? 'Profile saved successfully!' : 'Failed to save profile';
            msg.style.color = res.ok ? 'var(--positive)' : 'var(--negative)';
            setTimeout(() => msg.textContent = '', 3000);
        } catch (e) { console.warn(e); }
    });
}

async function fetchSettings() {
    if (!authToken) return;
    try {
        const res = await fetch('/api/settings', { headers: { 'Authorization': authToken } });
        if (!res.ok) return;
        const s = await res.json();
        const savedCurrency = s.currency || 'USD';
        document.getElementById('settings-theme').value = s.theme || 'dark';
        applyTheme(s.theme || 'dark');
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

// --- Stock Details Modal Logic ---
const sdModal = document.getElementById('stock-details-modal');
const sdCloseBtn = document.getElementById('close-sd-modal');
const sdTabs = document.querySelectorAll('.sd-tab');
const sdTabContents = document.querySelectorAll('.sd-tab-content');

let currentSdSymbol = '';
let currentSdPrice = 0;

if (sdCloseBtn) {
    sdCloseBtn.addEventListener('click', () => sdModal.style.display = 'none');
}

sdTabs.forEach(tab => {
    tab.addEventListener('click', () => {
        sdTabs.forEach(t => {
            t.classList.remove('active');
            t.style.background = 'transparent';
        });
        sdTabContents.forEach(c => c.style.display = 'none');

        tab.classList.add('active');
        tab.style.background = 'var(--primary)';
        document.getElementById(tab.getAttribute('data-tab')).style.display = 'block';
    });
});

window.openStockDetails = async (symbol) => {
    currentSdSymbol = symbol;
    document.getElementById('sd-symbol').textContent = symbol;
    document.getElementById('sd-company').textContent = 'Loading...';
    const nativeCurrency = getStockNativeCurrency(symbol);
    const ratingCurrencyEl = document.getElementById('sd-new-rating-currency');
    if (ratingCurrencyEl) {
        ratingCurrencyEl.value = nativeCurrency;
    }

    // Reset UI elements before fetching
    document.getElementById('sd-price').textContent = '--';
    document.getElementById('sd-high').textContent = '--';
    document.getElementById('sd-low').textContent = '--';
    document.getElementById('sd-vol').textContent = '--';
    document.getElementById('sd-pe').textContent = '--';
    document.getElementById('sd-eps').textContent = '--';
    document.getElementById('sd-div').textContent = '--';
    document.getElementById('sd-mcap').textContent = '--';
    document.getElementById('sd-bv').textContent = '--';
    const chartCanvas = document.getElementById('sd-trend-chart');
    if (chartCanvas && window.Chart && window.sdChartInstance) { 
        window.sdChartInstance.destroy(); 
    }

    // Reset tabs
    sdTabs[0].click();
    sdModal.style.display = 'flex';

    try {
        const res = await fetch(`/api/stocks/${symbol}/details`);
        if (!res.ok) {
            document.getElementById('sd-company').textContent = 'Failed to load details.';
            return;
        }

        const data = await res.json();
        const stock = data.stock;
        currentSdPrice = stock.currentPrice || 0;

        // Overview
        document.getElementById('sd-company').textContent = stock.name || '--';
        document.getElementById('sd-price').textContent = formatCurrency(currentSdPrice, currentSdSymbol);

        const chartCanvas = document.getElementById('sd-trend-chart');
        if (chartCanvas && window.Chart) {
            const ctx = chartCanvas.getContext('2d');
            if (window.sdChartInstance) { window.sdChartInstance.destroy(); }

            // Mock synthetic trend between low and high for visual demonstration mapping to Use-Case requirements
            const high = data.stock.exchangeData && data.stock.exchangeData.bidPrice ? data.stock.exchangeData.bidPrice : (data.stock.currentPrice * 1.05);
            const low = data.stock.exchangeData && data.stock.exchangeData.askPrice ? data.stock.exchangeData.askPrice : (data.stock.currentPrice * 0.95);
            const cp = data.stock.previousClose || data.stock.currentPrice;

            window.sdChartInstance = new Chart(ctx, {
                type: 'line',
                data: {
                    labels: ['T-5', 'T-4', 'T-3', 'T-2', 'T-1', 'Now'],
                    datasets: [{
                        label: 'Price Trend',
                        data: [cp, low, cp + (high - cp) * 0.5, high, low + (high - low) * 0.2, data.stock.currentPrice],
                        borderColor: 'rgba(0, 168, 255, 1)',
                        backgroundColor: 'rgba(0, 168, 255, 0.2)',
                        borderWidth: 2,
                        fill: true,
                        tension: 0.4
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: { legend: { display: false } },
                    scales: {
                        x: { display: false },
                        y: { display: false }
                    }
                }
            });
        }


        // Exchange Data
        if (stock.exchangeData) {
            const sdHigh = document.getElementById('sd-high');
            if (sdHigh) sdHigh.textContent = stock.exchangeData.bidPrice ? formatCurrency(stock.exchangeData.bidPrice, currentSdSymbol) : '--';

            const sdLow = document.getElementById('sd-low');
            if (sdLow) sdLow.textContent = stock.exchangeData.askPrice ? formatCurrency(stock.exchangeData.askPrice, currentSdSymbol) : '--';

            const sdVol = document.getElementById('sd-vol');
            if (sdVol) sdVol.textContent = stock.exchangeData.tradingVolume || '--';
        }

        // Fundamentals
        const sdPe = document.getElementById('sd-pe');
        if (sdPe) sdPe.textContent = stock.peRatio ? stock.peRatio.toFixed(2) : '--';

        const sdEps = document.getElementById('sd-eps');
        if (sdEps) sdEps.textContent = stock.eps ? stock.eps.toFixed(2) : '--';

        const sdBv = document.getElementById('sd-bv');
        if (sdBv) sdBv.textContent = stock.bookValue ? stock.bookValue.toFixed(2) : '--';

        const sdDiv = document.getElementById('sd-div');
        if (sdDiv) sdDiv.textContent = stock.dividendYield ? stock.dividendYield.toFixed(2) + '%' : '--';

        const sdMcap = document.getElementById('sd-mcap');
        if (sdMcap) sdMcap.textContent = stock.marketCap ? (activeCurrency === 'INR' ? '₹' + (stock.marketCap * usdToInrRate / 10000000).toFixed(2) + 'Cr' : '$' + (stock.marketCap / 1000000).toFixed(2) + 'M') : '--';

        // Price Chart Fake Sparkline
        const chartCont = document.getElementById('sd-chart-container');
        if (chartCont) {
            chartCont.innerHTML = ''; // clear
            for (let i = 0; i < 6; i++) {
                const h = 20 + Math.random() * 80;
                const bar = document.createElement('div');
                bar.style.width = '15%';
                bar.style.height = h + '%';
                bar.style.background = 'var(--primary)';
                bar.style.opacity = 0.5 + (i * 0.1);
                chartCont.appendChild(bar);
            }
        }

        // Trade bind
        document.getElementById('sd-trade-btn').onclick = () => {
            sdModal.style.display = 'none';
            openTradeModal(currentSdSymbol, currentSdPrice);
        };

        // Expert Ratings
        const ratingList = document.getElementById('sd-ratings-list');
        if (data.expertRatings && data.expertRatings.length > 0) {
            let rHtml = '';
            data.expertRatings.forEach(r => {
                const actionClass = r.rating.toLowerCase().replace(' ', '-');
                rHtml += `
                <div class="card glass-panel mb-2" style="padding: 10px;">
                    <div style="display:flex; justify-content:space-between;">
                        <strong>Expert Analyst &bull; ${new Date(r.timestamp).toLocaleDateString()}</strong>
                        <span class="rec-action ${actionClass}" style="padding:2px 8px; font-size:0.8rem; border-radius:12px;">${r.rating}</span>
                    </div>
                    <p style="margin-top:5px; margin-bottom:0;">Target Price: <strong style="color:var(--primary)">${formatCurrency(r.targetPrice, currentSdSymbol)}</strong></p>
                </div>
                `;
            });
            ratingList.innerHTML = rHtml;
        } else {
            ratingList.innerHTML = '<p style="color: var(--text-secondary);">No ratings available yet.</p>';
        }

        // Check if user is Expert
        if (currentUser && currentUser.userType === 'EXPERT') {
            document.getElementById('sd-expert-action-box').style.display = 'block';
        } else {
            document.getElementById('sd-expert-action-box').style.display = 'none';
        }

    } catch (e) { console.error('Details pull failed:', e); }
};

const submitBtn = document.getElementById('sd-submit-rating-btn');
if (submitBtn) {
    submitBtn.addEventListener('click', async () => {
        if (!authToken || currentUser.userType !== 'EXPERT') return;

        const action = document.getElementById('sd-new-rating-action').value;
        const price = parseFloat(document.getElementById('sd-new-rating-price').value);
        const inputCurrency = document.getElementById('sd-new-rating-currency').value;
        const nativeCurrency = getStockNativeCurrency(currentSdSymbol);

        if (!price || price <= 0) { alert('Valid target price required'); return; }

        const normalizedTargetPrice = Number(convertCurrencyAmount(price, inputCurrency, nativeCurrency).toFixed(2));

        try {
            const res = await fetch('/api/expert-ratings', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Authorization': authToken },
                body: JSON.stringify({
                    stock: { symbol: currentSdSymbol },
                    rating: action,
                    targetPrice: normalizedTargetPrice
                })
            });

            if (res.ok) {
                alert('Rating submitted successfully!');
                openStockDetails(currentSdSymbol); // refresh details
            } else {
                const err = await res.json();
                alert(err.error || 'Failed to submit rating');
            }
        } catch (e) { alert('Connection error'); }
    });
}
