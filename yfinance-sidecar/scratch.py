import yfinance as yf
ticker = yf.Ticker("RELIANCE.NS")
info = ticker.info
print({k: v for k, v in info.items() if k in ["shortName", "marketCap", "trailingPE", "trailingEps", "bookValue", "dividendYield"]})
