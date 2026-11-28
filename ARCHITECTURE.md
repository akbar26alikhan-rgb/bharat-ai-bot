# BharatTrade AI — Architecture & Phase 2 Report

## 1. Existing Project Audit (Phase 1)

Initial inspection of the repository found a clean Android Jetpack Compose starter template (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`, Kotlin + Material 3 + Room + KSP + Robolectric) with no prior BharatTrade domain modules, Room schema, Ktor server, or documentation.

### Foundation Improvements Completed
- Configured project identity (`BharatTrade AI`, unique `applicationId = com.aistudio.bharattrade.kxmpzq`, custom adaptive launcher icon across `mipmap-anydpi-v26` and all 5 density fallbacks).
- Bundled local Google Fonts (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`) into `app/src/main/res/font/` for tabular financial typography.
- Configured `android:allowBackup="false"` in `AndroidManifest.xml` to protect local market/credential data from unintended cloud backup extraction.
- Commented out unused template dependencies in `app/build.gradle.kts` to minimize APK size and build times while keeping Room, KSP, Navigation Compose, Material 3, and Robolectric active.

---

## 2. Target Device Compatibility Analysis
**Target Device:** Samsung Galaxy Note 20 Ultra (Android 13 / API 33, 12 GB RAM, 30 GB+ available storage, 6.9" WQHD+ 120Hz display, One UI).

| Area | Android 13 / Galaxy Note 20 Ultra Consideration | Architectural Safeguard |
| :--- | :--- | :--- |
| **SDK Compatibility** | `minSdk = 24`, `targetSdk = 36`, Android 13 is API 33. | Fully compatible. All runtime APIs (Android Keystore AES-256-GCM, Edge-to-Edge, Room) work natively on API 33+. |
| **Notifications (Android 13)** | `POST_NOTIFICATIONS` became a runtime permission in API 33. | Deferred until Phase 8 background monitoring; will use Compose `RequestPermission()` with graceful denied-state handling. |
| **Samsung One UI Battery Management** | One UI aggressively places background apps into "Deep Sleeping" mode, killing unexempted background services. | Phase 8 will combine WorkManager for deferrable syncs + explicit user-enabled Foreground Service with persistent notification and in-app guidance for Samsung battery settings — never claiming guaranteed 24/7 operation. |
| **12 GB RAM & 30 GB+ Storage** | Strong headroom for Room OHLCV caches and future 1B–3B 4-bit quantized local LLMs (Phase 5). | Room uses indexed tables and a 90-day OHLCV retention policy; local LLM runtimes (LiteRT / MediaPipe) will display RAM/storage compatibility checks before download. |
| **Large Display / Multi-Window / DeX** | Note 20 Ultra supports Split-Screen, Pop-up View, and Samsung DeX desktop mode. | Uses `BoxWithConstraints` adaptive navigation (`NavigationBar` on compact screens, `NavigationRail` at `>= 640.dp`), `widthIn(max = 920.dp)` content constraints, and `DrawScope`-sized Canvas charts with zero hardcoded pixel dimensions. |

---

## 3. Phase 2 Architecture — Market Data Foundation

```text
app/src/main/java/com/example/
├── BharatTradeApplication.kt          # Constructor-injected app dependency graph
├── MainActivity.kt                    # Edge-to-edge Compose host + theme state
├── domain/market/
│   ├── MarketModels.kt                # Instrument, MarketQuote, OhlcvCandle, MarketDepth, OptionChainSnapshot, Watchlist
│   ├── MarketDataProvider.kt          # Provider-independent contract, capabilities, MarketDataResult
│   └── MarketUtilities.kt             # FreshnessEvaluator, TokenBucketRateLimiter, RetryPolicy, IndianMarketFormatter
├── data/
│   ├── local/
│   │   ├── MarketEntities.kt          # 7 Room entities + indices + foreign keys + mappers
│   │   ├── MarketDaos.kt              # Reactive Flow DAOs for instruments, quotes, candles, watchlists, providers, audit logs
│   │   └── BharatTradeDatabase.kt     # Room SQLite DB (v1) + in-memory builder for Robolectric tests
│   ├── provider/
│   │   ├── IndianMarketCatalog.kt     # NSE, BSE, Indices, NFO, MCX, CDS master + lawful provider profiles
│   │   └── MockIndianMarketDataProvider.kt # Deterministic simulator strictly tagged DataSourceType.SIMULATED
│   ├── security/
│   │   └── SecureCredentialStore.kt   # Android Keystore AES-256-GCM encrypted store (never in Room SQLite)
│   └── repository/
│       └── MarketDataRepository.kt    # Coordinates Room cache, simulator, freshness, credentials & audit trail
└── ui/
    ├── theme/                         # Dark Obsidian & Light Paper M3 themes + JetBrains Mono tabular numerals
    ├── components/MarketComponents.kt # Telemetry banner, badges, ticker cards, Canvas candlestick + volume chart
    ├── screens/                       # MarketOverview, Watchlists, Search, InstrumentDetail, Providers
    ├── viewmodel/MarketDataViewModel.kt
    └── BharatTradeApp.kt              # Adaptive NavigationBar / NavigationRail + NavHost
```

### Security & Data Integrity Guarantees
1. **No Fabricated Live Data:** Every simulated quote, OHLCV bar, and Level-5 depth snapshot is explicitly tagged `DataSourceType.SIMULATED` with a persistent UI telemetry banner.
2. **No Scraping:** Only official exchange-authorized APIs (Zerodha Kite Connect, Upstox API v2, DhanHQ API v2, NSE/BSE Authorized Feed) are modeled as optional adapters.
3. **Encrypted Credentials Outside Room:** API keys and tokens are encrypted via Android Keystore (`AES/GCM/NoPadding`, 256-bit) and stored separately from SQLite. `provider_configs` stores non-sensitive metadata only.
4. **Live Trading Disabled:** No broker order submission exists; live order routing remains disabled by default.

---

## 4. Roadmap (Upcoming Phases)
- **Phase 3 — Technical Analysis Engine:** Deterministic Kotlin indicators (SMA, EMA, RSI, MACD, VWAP, Bollinger Bands, ATR, ADX, Stochastic, Volume MA) with unit tests and chart overlays.
- **Phase 4 — Multi-Agent Research Framework:** 10 specialist agents with structured reports, confidence scores, evidence verification, and Master Analyst coordinator.
- **Phase 5 — Hybrid AI Model Layer:** Local inference runtime abstraction + cloud AI router + model management UI.
- **Phase 6 — Research Intelligence:** News sentiment, fundamentals, market context, and macroeconomic indicators.
- **Phase 7 — Paper Trading Engine:** Virtual portfolio, realistic Indian brokerage/STT/GST/SEBI charge simulation, stop-loss/target monitoring, and deterministic Risk Agent.
- **Phase 8 — Background Monitoring & Local Loopback API:** Foreground service, WorkManager, and loopback-only Ktor REST server.
- **Phase 9 — Broker Integration Interfaces (Safety-Gated):** Read-only/order-preview broker contracts with mandatory human confirmation and SEBI/exchange compliance checklist.
