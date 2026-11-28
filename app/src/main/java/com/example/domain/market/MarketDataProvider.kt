package com.example.domain.market

enum class ProviderCapability(val label: String) {
  LIVE_QUOTES("Live Quotes"),
  HISTORICAL_OHLCV("Historical OHLCV"),
  MARKET_DEPTH("Market Depth"),
  OPTION_CHAIN("Option Chain"),
  INSTRUMENT_MASTER("Instrument Master"),
  CORPORATE_ANNOUNCEMENTS("Corporate Actions"),
  FINANCIAL_STATEMENTS("Financials"),
  NEWS("Market News"),
  ECONOMIC_INDICATORS("Macro Indicators"),
}

enum class ProviderType(val label: String) {
  MOCK_SIMULATOR("Built-in Simulator"),
  ZERODHA_KITE("Zerodha Kite Connect"),
  UPSTOX_API("Upstox API v2"),
  DHAN_HQ("DhanHQ API v2"),
  NSE_BSE_AUTHORIZED("Exchange Authorized Feed"),
}

/**
 * Provider configuration metadata persisted in Room.
 * Sensitive API keys/secrets are NEVER stored in this model or in Room tables;
 * they are persisted separately in Android Keystore-backed encrypted storage.
 */
data class MarketDataProviderConfig(
  val id: String,
  val displayName: String,
  val providerType: ProviderType,
  val isEnabled: Boolean,
  val isPrimary: Boolean,
  val baseUrl: String,
  val rateLimitPerMinute: Int,
  val cacheTtlSeconds: Int,
  val requiresCredentials: Boolean,
  val hasCredentialsConfigured: Boolean,
  val supportedSegments: Set<MarketSegment>,
  val supportedCapabilities: Set<ProviderCapability>,
  val sourceType: DataSourceType,
  val documentationUrl: String,
  val disclaimer: String,
)

data class ProviderHealthStatus(
  val providerId: String,
  val isHealthy: Boolean,
  val latencyMs: Long,
  val message: String,
  val checkedAtMs: Long,
)

enum class MarketDataErrorCode {
  UNSUPPORTED_CAPABILITY,
  UNSUPPORTED_SEGMENT,
  CREDENTIALS_REQUIRED,
  RATE_LIMITED,
  INSTRUMENT_NOT_FOUND,
  NETWORK_UNAVAILABLE,
  TIMEOUT,
  INVALID_DATA,
  UNKNOWN,
}

sealed class MarketDataResult<out T> {
  data class Success<T>(
    val data: T,
    val sourceType: DataSourceType,
    val fetchedAtMs: Long,
    val providerId: String,
    val isFromCache: Boolean = false,
  ) : MarketDataResult<T>()

  data class Error(
    val code: MarketDataErrorCode,
    val message: String,
    val retryable: Boolean = false,
  ) : MarketDataResult<Nothing>()
}

/**
 * Provider-independent market data contract.
 * Implementations must explicitly declare supported capabilities and segments
 * and never fabricate missing exchange data without marking [DataSourceType.SIMULATED].
 */
interface MarketDataProvider {
  val providerId: String
  val displayName: String
  val sourceType: DataSourceType
  val supportedCapabilities: Set<ProviderCapability>
  val supportedSegments: Set<MarketSegment>

  suspend fun fetchInstrumentMaster(): MarketDataResult<List<Instrument>>

  suspend fun fetchQuote(instrument: Instrument): MarketDataResult<MarketQuote>

  suspend fun fetchQuotes(instruments: List<Instrument>): MarketDataResult<List<MarketQuote>>

  suspend fun fetchHistoricalCandles(
    instrument: Instrument,
    timeframe: Timeframe,
    limit: Int = 60,
  ): MarketDataResult<List<OhlcvCandle>>

  suspend fun fetchMarketDepth(instrument: Instrument): MarketDataResult<MarketDepth>

  suspend fun fetchOptionChain(
    underlying: Instrument,
    expiryEpochMs: Long,
  ): MarketDataResult<OptionChainSnapshot> =
    MarketDataResult.Error(
      code = MarketDataErrorCode.UNSUPPORTED_CAPABILITY,
      message = "$displayName does not support option chain retrieval.",
      retryable = false,
    )

  suspend fun checkHealth(): ProviderHealthStatus
}
