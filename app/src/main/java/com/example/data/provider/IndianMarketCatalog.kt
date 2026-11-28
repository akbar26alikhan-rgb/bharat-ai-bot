package com.example.data.provider

import com.example.domain.market.DataSourceType
import com.example.domain.market.Exchange
import com.example.domain.market.Instrument
import com.example.domain.market.MarketDataProviderConfig
import com.example.domain.market.MarketSegment
import com.example.domain.market.OptionType
import com.example.domain.market.ProviderCapability
import com.example.domain.market.ProviderType

data class SimulatedInstrumentSeed(
  val instrument: Instrument,
  val basePrice: Double,
  val dailyVolatilityPct: Double,
  val avgDailyVolume: Long,
  val baseOpenInterest: Long? = null,
)

/**
 * Curated Indian financial market instrument master across NSE, BSE, Indices,
 * NFO derivatives, MCX commodities, and CDS currency futures.
 * Reference prices are illustrative anchors used strictly by the Built-in Simulator.
 */
object IndianMarketCatalog {
  const val MOCK_PROVIDER_ID = "mock_indian_market"
  private const val EXPIRY_NEXT_MONTH_MS = 1798365600000L // 2026-12-28 15:30 IST approx

  val seeds: List<SimulatedInstrumentSeed> =
    listOf(
      // --- Indian Market Indices ---
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "IDX:NIFTY50",
            symbol = "NIFTY 50",
            tradingSymbol = "NIFTY 50",
            name = "NIFTY 50 Benchmark Index",
            isin = null,
            exchange = Exchange.INDICES,
            segment = MarketSegment.INDEX,
            sector = "Broad Market",
            lotSize = 1,
            tickSize = 0.05,
            isTradable = false,
          ),
        basePrice = 24385.50,
        dailyVolatilityPct = 0.85,
        avgDailyVolume = 0L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "IDX:BANKNIFTY",
            symbol = "BANK NIFTY",
            tradingSymbol = "NIFTY BANK",
            name = "NIFTY Bank Index",
            isin = null,
            exchange = Exchange.INDICES,
            segment = MarketSegment.INDEX,
            sector = "Banking",
            lotSize = 1,
            tickSize = 0.05,
            isTradable = false,
          ),
        basePrice = 52140.25,
        dailyVolatilityPct = 1.10,
        avgDailyVolume = 0L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "IDX:SENSEX",
            symbol = "SENSEX",
            tradingSymbol = "BSE SENSEX",
            name = "S&P BSE SENSEX 30",
            isin = null,
            exchange = Exchange.INDICES,
            segment = MarketSegment.INDEX,
            sector = "Broad Market",
            lotSize = 1,
            tickSize = 0.05,
            isTradable = false,
          ),
        basePrice = 80112.80,
        dailyVolatilityPct = 0.82,
        avgDailyVolume = 0L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "IDX:FINNIFTY",
            symbol = "FINNIFTY",
            tradingSymbol = "NIFTY FIN SERVICE",
            name = "NIFTY Financial Services Index",
            isin = null,
            exchange = Exchange.INDICES,
            segment = MarketSegment.INDEX,
            sector = "Financial Services",
            lotSize = 1,
            tickSize = 0.05,
            isTradable = false,
          ),
        basePrice = 24180.40,
        dailyVolatilityPct = 1.05,
        avgDailyVolume = 0L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "IDX:MIDCPNIFTY",
            symbol = "MIDCPNIFTY",
            tradingSymbol = "NIFTY MID SELECT",
            name = "NIFTY Midcap Select Index",
            isin = null,
            exchange = Exchange.INDICES,
            segment = MarketSegment.INDEX,
            sector = "Midcap",
            lotSize = 1,
            tickSize = 0.05,
            isTradable = false,
          ),
        basePrice = 12745.60,
        dailyVolatilityPct = 1.25,
        avgDailyVolume = 0L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "IDX:INDIAVIX",
            symbol = "INDIA VIX",
            tradingSymbol = "INDIA VIX",
            name = "India Volatility Index",
            isin = null,
            exchange = Exchange.INDICES,
            segment = MarketSegment.INDEX,
            sector = "Volatility",
            lotSize = 1,
            tickSize = 0.01,
            isTradable = false,
          ),
        basePrice = 14.35,
        dailyVolatilityPct = 4.20,
        avgDailyVolume = 0L,
      ),
      // --- NSE Cash Equities ---
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:RELIANCE",
            symbol = "RELIANCE",
            tradingSymbol = "RELIANCE-EQ",
            name = "Reliance Industries Ltd.",
            isin = "INE002A01018",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Energy & Retail",
          ),
        basePrice = 2948.40,
        dailyVolatilityPct = 1.35,
        avgDailyVolume = 8_420_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:TCS",
            symbol = "TCS",
            tradingSymbol = "TCS-EQ",
            name = "Tata Consultancy Services Ltd.",
            isin = "INE467B01029",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "IT Services",
          ),
        basePrice = 4165.80,
        dailyVolatilityPct = 1.15,
        avgDailyVolume = 2_650_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:HDFCBANK",
            symbol = "HDFCBANK",
            tradingSymbol = "HDFCBANK-EQ",
            name = "HDFC Bank Ltd.",
            isin = "INE040A01034",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Banking",
          ),
        basePrice = 1742.50,
        dailyVolatilityPct = 1.25,
        avgDailyVolume = 15_200_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:ICICIBANK",
            symbol = "ICICIBANK",
            tradingSymbol = "ICICIBANK-EQ",
            name = "ICICI Bank Ltd.",
            isin = "INE090A01021",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Banking",
          ),
        basePrice = 1288.90,
        dailyVolatilityPct = 1.30,
        avgDailyVolume = 12_850_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:INFY",
            symbol = "INFY",
            tradingSymbol = "INFY-EQ",
            name = "Infosys Ltd.",
            isin = "INE009A01021",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "IT Services",
          ),
        basePrice = 1874.20,
        dailyVolatilityPct = 1.40,
        avgDailyVolume = 7_150_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:SBIN",
            symbol = "SBIN",
            tradingSymbol = "SBIN-EQ",
            name = "State Bank of India",
            isin = "INE062A01020",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Banking",
          ),
        basePrice = 842.65,
        dailyVolatilityPct = 1.65,
        avgDailyVolume = 18_400_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:BHARTIARTL",
            symbol = "BHARTIARTL",
            tradingSymbol = "BHARTIARTL-EQ",
            name = "Bharti Airtel Ltd.",
            isin = "INE397D01024",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Telecom",
          ),
        basePrice = 1658.10,
        dailyVolatilityPct = 1.35,
        avgDailyVolume = 5_840_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:ITC",
            symbol = "ITC",
            tradingSymbol = "ITC-EQ",
            name = "ITC Ltd.",
            isin = "INE154A01025",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "FMCG",
          ),
        basePrice = 492.30,
        dailyVolatilityPct = 1.05,
        avgDailyVolume = 14_900_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:LT",
            symbol = "LT",
            tradingSymbol = "LT-EQ",
            name = "Larsen & Toubro Ltd.",
            isin = "INE018A01030",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Infrastructure",
          ),
        basePrice = 3685.40,
        dailyVolatilityPct = 1.45,
        avgDailyVolume = 2_480_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:BAJFINANCE",
            symbol = "BAJFINANCE",
            tradingSymbol = "BAJFINANCE-EQ",
            name = "Bajaj Finance Ltd.",
            isin = "INE296A01024",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "NBFC",
          ),
        basePrice = 7124.75,
        dailyVolatilityPct = 1.75,
        avgDailyVolume = 1_320_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:TATAMOTORS",
            symbol = "TATAMOTORS",
            tradingSymbol = "TATAMOTORS-EQ",
            name = "Tata Motors Ltd.",
            isin = "INE155A01022",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Automobiles",
          ),
        basePrice = 934.80,
        dailyVolatilityPct = 2.10,
        avgDailyVolume = 13_600_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:SUNPHARMA",
            symbol = "SUNPHARMA",
            tradingSymbol = "SUNPHARMA-EQ",
            name = "Sun Pharmaceutical Industries Ltd.",
            isin = "INE044A01036",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Pharma",
          ),
        basePrice = 1862.35,
        dailyVolatilityPct = 1.20,
        avgDailyVolume = 2_190_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:MARUTI",
            symbol = "MARUTI",
            tradingSymbol = "MARUTI-EQ",
            name = "Maruti Suzuki India Ltd.",
            isin = "INE585B01010",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Automobiles",
          ),
        basePrice = 12340.00,
        dailyVolatilityPct = 1.35,
        avgDailyVolume = 485_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:TITAN",
            symbol = "TITAN",
            tradingSymbol = "TITAN-EQ",
            name = "Titan Company Ltd.",
            isin = "INE280A01028",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Consumer Discretionary",
          ),
        basePrice = 3428.90,
        dailyVolatilityPct = 1.50,
        avgDailyVolume = 1_450_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:HCLTECH",
            symbol = "HCLTECH",
            tradingSymbol = "HCLTECH-EQ",
            name = "HCL Technologies Ltd.",
            isin = "INE860A01027",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "IT Services",
          ),
        basePrice = 1798.50,
        dailyVolatilityPct = 1.35,
        avgDailyVolume = 3_120_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:HAL",
            symbol = "HAL",
            tradingSymbol = "HAL-EQ",
            name = "Hindustan Aeronautics Ltd.",
            isin = "INE066F01020",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Defence & Aerospace",
          ),
        basePrice = 4482.20,
        dailyVolatilityPct = 2.35,
        avgDailyVolume = 2_760_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NSE:TRENT",
            symbol = "TRENT",
            tradingSymbol = "TRENT-EQ",
            name = "Trent Ltd.",
            isin = "INE849A01020",
            exchange = Exchange.NSE,
            segment = MarketSegment.EQUITY,
            sector = "Retail",
          ),
        basePrice = 6945.00,
        dailyVolatilityPct = 2.45,
        avgDailyVolume = 1_190_000L,
      ),
      // --- BSE Cash Equities ---
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "BSE:500325",
            symbol = "RELIANCE",
            tradingSymbol = "500325",
            name = "Reliance Industries Ltd. (BSE)",
            isin = "INE002A01018",
            exchange = Exchange.BSE,
            segment = MarketSegment.EQUITY,
            sector = "Energy & Retail",
          ),
        basePrice = 2948.15,
        dailyVolatilityPct = 1.35,
        avgDailyVolume = 610_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "BSE:532540",
            symbol = "TCS",
            tradingSymbol = "532540",
            name = "Tata Consultancy Services Ltd. (BSE)",
            isin = "INE467B01029",
            exchange = Exchange.BSE,
            segment = MarketSegment.EQUITY,
            sector = "IT Services",
          ),
        basePrice = 4166.10,
        dailyVolatilityPct = 1.15,
        avgDailyVolume = 215_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "BSE:500180",
            symbol = "HDFCBANK",
            tradingSymbol = "500180",
            name = "HDFC Bank Ltd. (BSE)",
            isin = "INE040A01034",
            exchange = Exchange.BSE,
            segment = MarketSegment.EQUITY,
            sector = "Banking",
          ),
        basePrice = 1742.25,
        dailyVolatilityPct = 1.25,
        avgDailyVolume = 940_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "BSE:500470",
            symbol = "TATASTEEL",
            tradingSymbol = "500470",
            name = "Tata Steel Ltd. (BSE)",
            isin = "INE081A01020",
            exchange = Exchange.BSE,
            segment = MarketSegment.EQUITY,
            sector = "Metals & Mining",
          ),
        basePrice = 154.70,
        dailyVolatilityPct = 1.95,
        avgDailyVolume = 3_480_000L,
      ),
      // --- NFO Derivatives (Futures & Options) ---
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NFO:NIFTY_FUT",
            symbol = "NIFTY FUT",
            tradingSymbol = "NIFTY26DECFUT",
            name = "NIFTY 50 Dec Futures",
            isin = null,
            exchange = Exchange.NFO,
            segment = MarketSegment.FUTURES,
            sector = "Index Derivatives",
            lotSize = 25,
            tickSize = 0.05,
            expiryEpochMs = EXPIRY_NEXT_MONTH_MS,
          ),
        basePrice = 24452.00,
        dailyVolatilityPct = 0.92,
        avgDailyVolume = 6_450_000L,
        baseOpenInterest = 14_820_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NFO:BANKNIFTY_FUT",
            symbol = "BANKNIFTY FUT",
            tradingSymbol = "BANKNIFTY26DECFUT",
            name = "BANK NIFTY Dec Futures",
            isin = null,
            exchange = Exchange.NFO,
            segment = MarketSegment.FUTURES,
            sector = "Index Derivatives",
            lotSize = 15,
            tickSize = 0.05,
            expiryEpochMs = EXPIRY_NEXT_MONTH_MS,
          ),
        basePrice = 52295.00,
        dailyVolatilityPct = 1.18,
        avgDailyVolume = 2_840_000L,
        baseOpenInterest = 3_210_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NFO:NIFTY24400CE",
            symbol = "NIFTY 24400 CE",
            tradingSymbol = "NIFTY26DEC24400CE",
            name = "NIFTY 24400 Call Option",
            isin = null,
            exchange = Exchange.NFO,
            segment = MarketSegment.OPTIONS,
            sector = "Index Options",
            lotSize = 25,
            tickSize = 0.05,
            expiryEpochMs = EXPIRY_NEXT_MONTH_MS,
            strikePrice = 24400.0,
            optionType = OptionType.CE,
          ),
        basePrice = 214.50,
        dailyVolatilityPct = 12.50,
        avgDailyVolume = 19_200_000L,
        baseOpenInterest = 6_420_000L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "NFO:NIFTY24400PE",
            symbol = "NIFTY 24400 PE",
            tradingSymbol = "NIFTY26DEC24400PE",
            name = "NIFTY 24400 Put Option",
            isin = null,
            exchange = Exchange.NFO,
            segment = MarketSegment.OPTIONS,
            sector = "Index Options",
            lotSize = 25,
            tickSize = 0.05,
            expiryEpochMs = EXPIRY_NEXT_MONTH_MS,
            strikePrice = 24400.0,
            optionType = OptionType.PE,
          ),
        basePrice = 186.25,
        dailyVolatilityPct = 13.00,
        avgDailyVolume = 17_850_000L,
        baseOpenInterest = 5_890_000L,
      ),
      // --- MCX Commodities ---
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "MCX:GOLDM_FUT",
            symbol = "GOLDM FUT",
            tradingSymbol = "GOLDM26DECFUT",
            name = "MCX Gold Mini Futures (10g)",
            isin = null,
            exchange = Exchange.MCX,
            segment = MarketSegment.COMMODITY,
            sector = "Precious Metals",
            lotSize = 100,
            tickSize = 1.0,
            expiryEpochMs = EXPIRY_NEXT_MONTH_MS,
          ),
        basePrice = 76840.00,
        dailyVolatilityPct = 0.95,
        avgDailyVolume = 38_500L,
        baseOpenInterest = 24_100L,
      ),
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "MCX:CRUDEOIL_FUT",
            symbol = "CRUDEOIL FUT",
            tradingSymbol = "CRUDEOIL26DECFUT",
            name = "MCX Crude Oil Futures (bbl)",
            isin = null,
            exchange = Exchange.MCX,
            segment = MarketSegment.COMMODITY,
            sector = "Energy Commodities",
            lotSize = 100,
            tickSize = 1.0,
            expiryEpochMs = EXPIRY_NEXT_MONTH_MS,
          ),
        basePrice = 6045.00,
        dailyVolatilityPct = 2.20,
        avgDailyVolume = 92_400L,
        baseOpenInterest = 18_750L,
      ),
      // --- CDS Currency Derivatives ---
      SimulatedInstrumentSeed(
        instrument =
          Instrument(
            id = "CDS:USDINR_FUT",
            symbol = "USDINR FUT",
            tradingSymbol = "USDINR26DECFUT",
            name = "USD/INR Currency Futures",
            isin = null,
            exchange = Exchange.CDS,
            segment = MarketSegment.CURRENCY,
            sector = "FX Derivatives",
            lotSize = 1000,
            tickSize = 0.0025,
            expiryEpochMs = EXPIRY_NEXT_MONTH_MS,
          ),
        basePrice = 84.42,
        dailyVolatilityPct = 0.22,
        avgDailyVolume = 1_650_000L,
        baseOpenInterest = 2_450_000L,
      ),
    )

  val seedById: Map<String, SimulatedInstrumentSeed> = seeds.associateBy { it.instrument.id }

  fun defaultProviderConfigs(): List<MarketDataProviderConfig> =
    listOf(
      MarketDataProviderConfig(
        id = MOCK_PROVIDER_ID,
        displayName = "BharatTrade Market Simulator",
        providerType = ProviderType.MOCK_SIMULATOR,
        isEnabled = true,
        isPrimary = true,
        baseUrl = "local://simulator/indian-markets",
        rateLimitPerMinute = 240,
        cacheTtlSeconds = 30,
        requiresCredentials = false,
        hasCredentialsConfigured = true,
        supportedSegments = MarketSegment.entries.toSet(),
        supportedCapabilities =
          setOf(
            ProviderCapability.LIVE_QUOTES,
            ProviderCapability.HISTORICAL_OHLCV,
            ProviderCapability.MARKET_DEPTH,
            ProviderCapability.INSTRUMENT_MASTER,
          ),
        sourceType = DataSourceType.SIMULATED,
        documentationUrl = "https://github.com/bharattrade-ai/docs/simulator",
        disclaimer =
          "Generates deterministic simulated NSE/BSE/NFO/MCX/CDS quotes and OHLCV candles locally. Never represents live exchange prices.",
      ),
      MarketDataProviderConfig(
        id = "zerodha_kite",
        displayName = "Zerodha Kite Connect",
        providerType = ProviderType.ZERODHA_KITE,
        isEnabled = false,
        isPrimary = false,
        baseUrl = "https://api.kite.trade",
        rateLimitPerMinute = 180,
        cacheTtlSeconds = 15,
        requiresCredentials = true,
        hasCredentialsConfigured = false,
        supportedSegments =
          setOf(
            MarketSegment.EQUITY,
            MarketSegment.INDEX,
            MarketSegment.FUTURES,
            MarketSegment.OPTIONS,
            MarketSegment.COMMODITY,
            MarketSegment.CURRENCY,
          ),
        supportedCapabilities =
          setOf(
            ProviderCapability.LIVE_QUOTES,
            ProviderCapability.HISTORICAL_OHLCV,
            ProviderCapability.MARKET_DEPTH,
            ProviderCapability.INSTRUMENT_MASTER,
          ),
        sourceType = DataSourceType.LIVE,
        documentationUrl = "https://kite.trade/docs/connect/v3/",
        disclaimer =
          "Requires an active Zerodha Kite Connect developer subscription and daily OAuth session token. Credentials are stored encrypted in Android Keystore.",
      ),
      MarketDataProviderConfig(
        id = "upstox_v2",
        displayName = "Upstox Developer API v2",
        providerType = ProviderType.UPSTOX_API,
        isEnabled = false,
        isPrimary = false,
        baseUrl = "https://api.upstox.com/v2",
        rateLimitPerMinute = 150,
        cacheTtlSeconds = 15,
        requiresCredentials = true,
        hasCredentialsConfigured = false,
        supportedSegments =
          setOf(
            MarketSegment.EQUITY,
            MarketSegment.INDEX,
            MarketSegment.FUTURES,
            MarketSegment.OPTIONS,
            MarketSegment.COMMODITY,
            MarketSegment.CURRENCY,
          ),
        supportedCapabilities =
          setOf(
            ProviderCapability.LIVE_QUOTES,
            ProviderCapability.HISTORICAL_OHLCV,
            ProviderCapability.MARKET_DEPTH,
            ProviderCapability.OPTION_CHAIN,
            ProviderCapability.INSTRUMENT_MASTER,
          ),
        sourceType = DataSourceType.LIVE,
        documentationUrl = "https://upstox.com/developer/api-documentation/",
        disclaimer =
          "Official Upstox REST/WebSocket feed supporting NSE/BSE equities and option chains. Requires user OAuth2 credentials.",
      ),
      MarketDataProviderConfig(
        id = "dhanhq_v2",
        displayName = "DhanHQ API v2",
        providerType = ProviderType.DHAN_HQ,
        isEnabled = false,
        isPrimary = false,
        baseUrl = "https://api.dhan.co/v2",
        rateLimitPerMinute = 120,
        cacheTtlSeconds = 15,
        requiresCredentials = true,
        hasCredentialsConfigured = false,
        supportedSegments =
          setOf(
            MarketSegment.EQUITY,
            MarketSegment.INDEX,
            MarketSegment.FUTURES,
            MarketSegment.OPTIONS,
            MarketSegment.COMMODITY,
          ),
        supportedCapabilities =
          setOf(
            ProviderCapability.LIVE_QUOTES,
            ProviderCapability.HISTORICAL_OHLCV,
            ProviderCapability.MARKET_DEPTH,
            ProviderCapability.OPTION_CHAIN,
            ProviderCapability.INSTRUMENT_MASTER,
          ),
        sourceType = DataSourceType.LIVE,
        documentationUrl = "https://dhanhq.co/docs/v2/",
        disclaimer =
          "Authorized DhanHQ market feed with option chain support. Requires Dhan client credentials and active data API plan.",
      ),
      MarketDataProviderConfig(
        id = "exchange_authorized",
        displayName = "NSE / BSE Authorized Data Feed",
        providerType = ProviderType.NSE_BSE_AUTHORIZED,
        isEnabled = false,
        isPrimary = false,
        baseUrl = "https://authorized-vendor.exchange.in/v1",
        rateLimitPerMinute = 60,
        cacheTtlSeconds = 60,
        requiresCredentials = true,
        hasCredentialsConfigured = false,
        supportedSegments = setOf(MarketSegment.EQUITY, MarketSegment.INDEX, MarketSegment.FUTURES, MarketSegment.OPTIONS),
        supportedCapabilities =
          setOf(
            ProviderCapability.LIVE_QUOTES,
            ProviderCapability.HISTORICAL_OHLCV,
            ProviderCapability.CORPORATE_ANNOUNCEMENTS,
            ProviderCapability.FINANCIAL_STATEMENTS,
          ),
        sourceType = DataSourceType.DELAYED,
        documentationUrl = "https://www.nseindia.com/market-data",
        disclaimer =
          "For licensed NSE Data & Analytics / BSE Market Data vendor feeds only. BharatTrade AI never scrapes exchange websites.",
      ),
    )
}
