# BharatTrade AI

Android-based Indian Stock Market Intelligence, Multi-Segment Market Data Engine, and Paper Trading Platform built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room SQLite**.

> **Important Disclaimer:** Phase 2 ships with a local **Simulated Indian Market Data Provider** (`SIMULATED` badge shown persistently). Simulated prices do **not** represent live NSE/BSE/NFO/MCX/CDS quotes. Live trading is **disabled**.

## Implemented Features (Phase 1 + Phase 2: Market Data Foundation)
- **Multi-Segment Indian Instrument Master:** Covers **NSE** cash equities, **BSE** equities, Indian Benchmark **Indices** (NIFTY 50, BANK NIFTY, SENSEX, FINNIFTY, MIDCPNIFTY, INDIA VIX), **NFO** futures & options, **MCX** commodities, and **CDS** currency futures.
- **NSE/BSE Instrument Search:** Real-time SQLite search by ticker, company name, ISIN, or sector with Exchange and Market Segment filter chips.
- **Room SQLite Historical OHLCV & Quote Cache:** Indexed tables for instruments, quotes, multi-timeframe OHLCV candles (`5M`, `15M`, `1H`, `1D`, `1W`), watchlists, provider metadata, and audit logs, with a 90-day candle retention policy.
- **Interactive Candlestick + Volume Chart & Level-5 Market Depth:** Responsive Jetpack Compose Canvas chart with tap-to-inspect OHLCV bar details and simulated Level-5 bid/ask depth ladder.
- **Watchlists:** Pre-seeded default lists (*NIFTY Core*, *Banking & Fin*, *Indices & F&O*) plus custom watchlist creation, deletion, and multi-watchlist instrument assignment.
- **Provider Configuration & Keystore Security:** Configurable profiles for official Indian market data APIs (Zerodha Kite Connect, Upstox API v2, DhanHQ API v2, NSE/BSE Authorized Feed). API keys are encrypted via **Android Keystore (AES-256-GCM)** and never stored in Room columns.
- **Market Data Freshness & Audit Trail:** Deterministic freshness classification (`SIMULATED`, `LIVE`, `DELAYED`, `CACHED`, `STALE`, `EXPIRED`), IST session-hour awareness, and persistent local audit logging.
- **Adaptive Dark & Light Terminal UI:** Supports handheld portrait (`NavigationBar`) and tablet/foldable/DeX layouts (`NavigationRail`).

## Building & Testing
```bash
# Compile debug APK
gradle :app:assembleDebug

# Run JVM unit tests & Robolectric Room database tests
gradle :app:testDebugUnitTest
```

See [ARCHITECTURE.md](./ARCHITECTURE.md) for the full architecture report, Android 13 / Galaxy Note 20 Ultra compatibility notes, and Phases 3–9 roadmap.
