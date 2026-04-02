// app.js - Frontend Logic

document.addEventListener('DOMContentLoaded', () => {
    
    // Set Current Date
    const dateOptions = { weekday: 'short', year: 'numeric', month: 'short', day: 'numeric' };
    document.getElementById('current-date').textContent = new Date().toLocaleDateString('en-US', dateOptions);

    // --- Navigation Logic ---
    const navItems = document.querySelectorAll('.nav-item');
    const viewSections = document.querySelectorAll('.view-section');

    navItems.forEach(item => {
        item.addEventListener('click', () => {
            // Remove active from all nav items and sections
            navItems.forEach(nav => nav.classList.remove('active'));
            viewSections.forEach(sec => sec.classList.remove('active'));
            
            // Add active to clicked nav and corresponding section
            item.classList.add('active');
            const targetView = item.getAttribute('data-view');
            document.getElementById(targetView).classList.add('active');

            // Load data when view changes
            if(targetView === 'market') fetchMarketData();
        });
    });

    // --- Modal Logic ---
    const modal = document.getElementById('trade-modal');
    const closeBtn = document.getElementById('close-trade-modal');
    const qtyInput = document.getElementById('trade-quantity');
    const submitBtn = document.getElementById('submit-trade-btn');
    
    let currentTradePrice = 0;
    let currentTradeSymbol = '';

    window.openTradeModal = (symbol, price) => {
        currentTradeSymbol = symbol;
        currentTradePrice = parseFloat(price);
        
        document.getElementById('trade-modal-title').textContent = `Trade ${symbol}`;
        document.getElementById('trade-modal-price').textContent = `$${currentTradePrice.toFixed(2)}`;
        
        qtyInput.value = 1;
        updateTradeEstimate();
        
        modal.classList.add('active');
    };

    closeBtn.addEventListener('click', () => {
        modal.classList.remove('active');
    });

    qtyInput.addEventListener('input', updateTradeEstimate);

    function updateTradeEstimate() {
        const qty = parseInt(qtyInput.value) || 0;
        const total = qty * currentTradePrice;
        document.getElementById('trade-estimated-total').textContent = `$${total.toFixed(2)}`;
    }

    submitBtn.addEventListener('click', async () => {
        const action = document.getElementById('trade-action').value;
        const qty = parseInt(qtyInput.value);
        
        if (qty > 0) {
            try {
                const response = await fetch('/api/orders', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        symbol: currentTradeSymbol,
                        action: action,
                        quantity: qty
                    })
                });
                
                if (response.ok) {
                    alert(`Order Placed Successfully: ${action} ${qty} shares of ${currentTradeSymbol}`);
                    modal.classList.remove('active');
                    // Optionally fetch orders database here
                } else {
                    alert('Order failed!');
                }
            } catch (err) {
                console.error(err);
                alert('Connection to server failed.');
            }
        }
    });

    // --- API Fetching (Simulated initially via /api/stocks) ---
    
    async function fetchMarketData() {
        try {
            const response = await fetch('/api/stocks');
            if (!response.ok) throw new Error("API not ready yet, using fallback data.");
            const stocks = await response.json();
            renderMarketTable(stocks);
        } catch (error) {
            console.warn(error.message);
            // Fallback simulated data if API is not yet built
            const fallbackData = [
                { symbol: 'AAPL', companyName: 'Apple Inc.', currentPrice: 175.40, previousClose: 170.10, volume: 52000000 },
                { symbol: 'TSLA', companyName: 'Tesla Inc.', currentPrice: 202.85, previousClose: 210.50, volume: 85000000 },
                { symbol: 'MSFT', companyName: 'Microsoft Corp.', currentPrice: 405.12, previousClose: 400.00, volume: 22000000 },
                { symbol: 'NVDA', companyName: 'NVIDIA Corp.', currentPrice: 850.50, previousClose: 820.20, volume: 45000000 },
            ];
            renderMarketTable(fallbackData);
            renderDashboardMarketMovers(fallbackData.slice(0,3));
        }
    }

    function renderMarketTable(stocks) {
        const tbody = document.getElementById('market-table-body');
        tbody.innerHTML = '';
        
        stocks.forEach(stock => {
            const change = stock.currentPrice - stock.previousClose;
            const changePercent = (change / stock.previousClose) * 100;
            const isPositive = change >= 0;
            const colorClass = isPositive ? 'positive' : 'negative';
            const sign = isPositive ? '+' : '';

            const formatCurrency = (val) => new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(val);

            const row = document.createElement('tr');
            row.innerHTML = `
                <td><strong>${stock.symbol}</strong></td>
                <td><span class="stock-company">${stock.companyName}</span></td>
                <td>${formatCurrency(stock.currentPrice)}</td>
                <td class="${colorClass}">${sign}${formatCurrency(change)} (${sign}${changePercent.toFixed(2)}%)</td>
                <td>${(stock.volume / 1000000).toFixed(1)}M</td>
                <td>
                    <button class="btn-primary btn-small ${isPositive ? 'btn-trade-buy' : ''}" 
                            onclick="openTradeModal('${stock.symbol}', ${stock.currentPrice})">
                        Trade
                    </button>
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
            const changePercent = (change / stock.previousClose) * 100;
            const isPositive = change >= 0;
            const colorClass = isPositive ? 'positive' : 'negative';
            const sign = isPositive ? '+' : '';
            
            const card = document.createElement('div');
            card.className = 'card glass-panel market-item';
            card.onclick = () => {
                document.querySelector('[data-view="market"]').click();
            };
            card.innerHTML = `
                <div>
                    <div class="stock-symbol">${stock.symbol}</div>
                    <div class="stock-company">${stock.companyName}</div>
                </div>
                <div>
                    <div class="stock-price">$${stock.currentPrice.toFixed(2)}</div>
                    <div class="stock-change ${colorClass}">
                        ${sign}${change.toFixed(2)} (${sign}${changePercent.toFixed(2)}%)
                    </div>
                </div>
            `;
            grid.appendChild(card);
        });
    }

    // Initial Load
    fetchMarketData();
});
