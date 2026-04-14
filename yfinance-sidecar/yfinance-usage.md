# yfinance Sidecar

This sidecar exposes normalized market-data endpoints for the Spring app.

## Start

```bash
cd yfinance-sidecar
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app:app --host 0.0.0.0 --port 8001
```

## Endpoints

- `GET /health`
- `GET /quote/{symbol}`
- `GET /overview/{symbol}`
- `GET /stock/{symbol}`
- `GET /search?q=...`

All successful responses include `"status": "success"`.
