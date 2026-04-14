from __future__ import annotations

import math
from typing import Any, Dict, List, Optional

from fastapi import FastAPI, Query
from fastapi.responses import JSONResponse
import yfinance as yf

app = FastAPI(title="yfinance-sidecar", version="1.0.0")


def _to_float(value: Any) -> Optional[float]:
    if value is None:
        return None
    try:
        result = float(value)
        if not math.isfinite(result):
            return None
        return result
    except Exception:
        return None


def _to_int(value: Any) -> Optional[int]:
    if value is None:
        return None
    try:
        return int(value)
    except Exception:
        return None


def _coalesce_float(*values: Optional[float]) -> Optional[float]:
    for value in values:
        if value is not None and math.isfinite(value):
            return value
    return None


def _coalesce_int(*values: Optional[int]) -> Optional[int]:
    for value in values:
        if value is not None:
            return value
    return None


def _infer_exchange(symbol: str, info: Dict[str, Any]) -> str:
    if symbol.endswith(".NS"):
        return "NSE"
    if symbol.endswith(".BO"):
        return "BSE"
    exchange = info.get("exchange") or info.get("fullExchangeName")
    if exchange:
        return str(exchange)
    return "US"


def _build_quote(symbol: str) -> Dict[str, Any]:
    ticker = yf.Ticker(symbol)

    fast = getattr(ticker, "fast_info", None)
    try:
        info = ticker.info or {}
    except Exception:
        info = {}

    try:
        history = ticker.history(period="5d", interval="1d", auto_adjust=False)
    except Exception:
        history = None
    last_price = None
    previous_close = None
    day_high = None
    day_low = None
    volume = None

    if history is not None and not history.empty:
        last_row = history.iloc[-1]
        last_price = _to_float(last_row.get("Close"))
        day_high = _to_float(last_row.get("High"))
        day_low = _to_float(last_row.get("Low"))
        volume = _to_int(last_row.get("Volume"))
        if len(history.index) >= 2:
            previous_row = history.iloc[-2]
            previous_close = _to_float(previous_row.get("Close"))

    try:
        if hasattr(fast, "get"):
            last_price = _coalesce_float(last_price, _to_float(fast.get("lastPrice")))
            previous_close = _coalesce_float(previous_close, _to_float(fast.get("previousClose")))
            day_high = _coalesce_float(day_high, _to_float(fast.get("dayHigh")))
            day_low = _coalesce_float(day_low, _to_float(fast.get("dayLow")))
            volume = _coalesce_int(volume, _to_int(fast.get("lastVolume")))
    except Exception:
        pass

    last_price = _coalesce_float(last_price, _to_float(info.get("regularMarketPrice")))
    previous_close = _coalesce_float(previous_close, _to_float(info.get("regularMarketPreviousClose")))
    day_high = _coalesce_float(day_high, _to_float(info.get("regularMarketDayHigh")))
    day_low = _coalesce_float(day_low, _to_float(info.get("regularMarketDayLow")))
    volume = _coalesce_int(volume, _to_int(info.get("regularMarketVolume")))

    if last_price is None:
        return {"status": "error", "message": f"No quote data for {symbol}"}

    return {
        "status": "success",
        "symbol": symbol,
        "last_price": last_price,
        "previous_close": previous_close if previous_close is not None else last_price,
        "volume": volume if volume is not None else 0,
        "day_high": day_high if day_high is not None else last_price,
        "day_low": day_low if day_low is not None else last_price,
        "exchange": _infer_exchange(symbol, info),
    }


def _build_overview(symbol: str) -> Dict[str, Any]:
    ticker = yf.Ticker(symbol)
    try:
        info = ticker.info or {}
    except Exception:
        info = {}

    market_cap = _to_float(info.get("marketCap"))
    trailing_pe = _to_float(info.get("trailingPE"))
    trailing_eps = _to_float(info.get("trailingEps"))
    book_value = _to_float(info.get("bookValue"))

    dividend_yield = _to_float(info.get("dividendYield"))
    # yfinance sometimes returns fractional yields (e.g. 0.012 for 1.2%),
    # but may also return already-percent values like 0.41 for 0.41%.
    if dividend_yield is not None and 0 < dividend_yield < 0.2:
        dividend_yield = dividend_yield * 100

    name = info.get("longName") or info.get("shortName") or symbol

    return {
        "status": "success",
        "Name": name,
        "Symbol": symbol,
        "MarketCapitalization": market_cap,
        "PERatio": trailing_pe,
        "EPS": trailing_eps,
        "BookValue": book_value,
        "DividendYield": dividend_yield,
        "exchange": _infer_exchange(symbol, info),
    }


def _build_stock(symbol: str) -> Dict[str, Any]:
    quote = _build_quote(symbol)
    if quote.get("status") != "success":
        return quote

    overview = _build_overview(symbol)

    data = {
        "company_name": overview.get("Name") or symbol,
        "last_price": quote.get("last_price"),
        "previous_close": quote.get("previous_close"),
        "volume": quote.get("volume"),
        "day_high": quote.get("day_high"),
        "day_low": quote.get("day_low"),
        "market_cap": overview.get("MarketCapitalization"),
        "pe_ratio": overview.get("PERatio"),
        "earnings_per_share": overview.get("EPS"),
        "book_value": overview.get("BookValue"),
        "dividend_yield": overview.get("DividendYield"),
    }

    return {
        "status": "success",
        "exchange": quote.get("exchange") or overview.get("exchange") or "US",
        "data": data,
    }


def _search(query: str) -> Dict[str, Any]:
    try:
        search_obj = yf.Search(query, max_results=10)
        quotes = getattr(search_obj, "quotes", None) or []

        best_matches: List[Dict[str, Any]] = []
        for item in quotes:
            symbol = item.get("symbol")
            if not symbol:
                continue
            best_matches.append({
                "1. symbol": symbol,
                "2. name": item.get("shortname") or item.get("longname") or symbol,
                "4. region": item.get("exchange") or item.get("exchangeDisplay") or "Global",
                "9. matchScore": "1.0000",
            })

        return {"status": "success", "bestMatches": best_matches}
    except Exception:
        # Graceful fallback: treat query as a symbol and return at most one item.
        symbol = query.strip().upper()
        if not symbol:
            return {"status": "error", "message": "Search query is empty"}

        candidate = _build_overview(symbol)
        if candidate.get("status") != "success":
            return {"status": "error", "message": f"Search failed for: {query}"}

        return {
            "status": "success",
            "bestMatches": [
                {
                    "1. symbol": symbol,
                    "2. name": candidate.get("Name") or symbol,
                    "4. region": candidate.get("exchange") or "Global",
                    "9. matchScore": "0.9000",
                }
            ],
        }


@app.get("/health")
def health() -> Dict[str, str]:
    return {"status": "ok"}


@app.get("/quote/{symbol}")
def quote(symbol: str):
    payload = _build_quote(symbol)
    code = 200 if payload.get("status") == "success" else 404
    return JSONResponse(payload, status_code=code)


@app.get("/overview/{symbol}")
def overview(symbol: str):
    payload = _build_overview(symbol)
    code = 200 if payload.get("status") == "success" else 404
    return JSONResponse(payload, status_code=code)


@app.get("/stock/{symbol}")
def stock(symbol: str):
    payload = _build_stock(symbol)
    code = 200 if payload.get("status") == "success" else 404
    return JSONResponse(payload, status_code=code)


@app.get("/search")
def search(q: str = Query(..., min_length=1)):
    payload = _search(q)
    code = 200 if payload.get("status") == "success" else 400
    return JSONResponse(payload, status_code=code)
