package com.example.domain.market

enum class Exchange(val code: String, val displayName: String) {
  NSE("NSE", "National Stock Exchange"),
  BSE("BSE", "Bombay Stock Exchange"),
  NFO("NFO", "NSE Futures & Options"),
  BFO("BFO", "BSE Futures & Options"),
  MCX("MCX", "Multi Commodity Exchange"),
  CDS("CDS", "NSE Currency Derivatives"),
  INDICES("IDX", "Indian Market Indices"),
}

enum class MarketSegment(val label: String) {
  EQUITY("Equity"),
  INDEX("Index"),
  FUTURES("Futures"),
  OPTIONS("Options"),
  COMMODITY("Commodity"),
  CURRENCY("Currency"),
}

enum class OptionType(val code: String) {
  CE("CE"),
  PE("PE"),
}

enum class DataSourceType(val badgeLabel: String, val isSimulated: Boolean) {
  LIVE("LIVE", false),
  DELAYED("DELAYED", false),
  CACHED("CACHED", false),
  SIMULATED("SIMULATED", true),
}

enum class FreshnessStatus(val label: String) {
  LIVE_FRESH("Live"),
  DELAYED("Delayed"),
  CACHED_FRESH("Cached"),
  STALE("Stale"),
  EXPIRED("Expired"),
  SIMULATED("Simulated"),
}

enum class Timeframe(val code: String, val displayLabel: String, val intervalMillis: Long) {
  M5("5m", "5M", 5L * 60_000L),
  M15("15m", "15M", 15L * 60_000L),
  H1("1h", "1H", 60L * 60_000L),
  D1("1d", "1D", 24L * 60L * 60_000L),
  W1("1w", "1W", 7L * 24L * 60L * 60_000L),
}

data class Instrument(
  val id: String,
  val symbol: String,
  val tradingSymbol: String,
  val name: String,
  val isin: String?,
  val exchange: Exchange,
  val segment: MarketSegment,
  val sector: String,
  val lotSize: Int = 1,
  val tickSize: Double = 0.05,
  val currency: String = "INR",
  val expiryEpochMs: Long? = null,
  val strikePrice: Double? = null,
  val optionType: OptionType? = null,
  val isTradable: Boolean = true,
)

data class MarketQuote(
  val instrumentId: String,
  val lastPrice: Double,
  val open: Double,
  val high: Double,
  val low: Double,
  val previousClose: Double,
  val change: Double,
  val changePercent: Double,
  val volume: Long,
  val averageTradedPrice: Double,
  val bidPrice: Double,
  val askPrice: Double,
  val openInterest: Long? = null,
  val timestampMs: Long,
  val providerId: String,
  val sourceType: DataSourceType,
)

data class OhlcvCandle(
  val instrumentId: String,
  val timeframe: Timeframe,
  val timestampMs: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
  val volume: Long,
  val openInterest: Long? = null,
  val providerId: String,
  val sourceType: DataSourceType,
) {
  fun isValid(): Boolean {
    val maxOc = maxOf(open, close)
    val minOc = minOf(open, close)
    return open > 0.0 &&
      close > 0.0 &&
      high >= maxOc &&
      low <= minOc &&
      low > 0.0 &&
      volume >= 0L &&
      timestampMs > 0L
  }
}

data class DepthLevel(
  val price: Double,
  val quantity: Long,
  val orders: Int,
)

data class MarketDepth(
  val instrumentId: String,
  val bids: List<DepthLevel>,
  val asks: List<DepthLevel>,
  val totalBuyQuantity: Long,
  val totalSellQuantity: Long,
  val timestampMs: Long,
  val providerId: String,
  val sourceType: DataSourceType,
)

data class OptionContractSummary(
  val strikePrice: Double,
  val optionType: OptionType,
  val lastPrice: Double?,
  val openInterest: Long?,
  val changeInOpenInterest: Long?,
  val impliedVolatility: Double?,
  val volume: Long?,
)

data class OptionChainSnapshot(
  val underlyingInstrumentId: String,
  val expiryEpochMs: Long,
  val spotPrice: Double,
  val contracts: List<OptionContractSummary>,
  val putCallRatio: Double?,
  val timestampMs: Long,
  val providerId: String,
  val sourceType: DataSourceType,
)

data class InstrumentWithQuote(
  val instrument: Instrument,
  val quote: MarketQuote?,
  val freshnessStatus: FreshnessStatus,
  val freshnessAgeLabel: String,
)

data class Watchlist(
  val id: Long,
  val name: String,
  val description: String,
  val isDefault: Boolean,
  val sortOrder: Int,
  val createdAtMs: Long,
)

data class WatchlistWithItems(
  val watchlist: Watchlist,
  val items: List<InstrumentWithQuote>,
)

data class AuditLogRecord(
  val id: Long,
  val timestampMs: Long,
  val category: String,
  val action: String,
  val actor: String,
  val details: String,
  val severity: String,
)

data class MarketCacheStats(
  val instrumentCount: Int,
  val quoteCount: Int,
  val candleCount: Int,
  val watchlistCount: Int,
)
