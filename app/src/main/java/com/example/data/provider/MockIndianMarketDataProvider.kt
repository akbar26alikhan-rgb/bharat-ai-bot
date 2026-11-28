package com.example.data.provider

import com.example.domain.market.DataSourceType
import com.example.domain.market.DepthLevel
import com.example.domain.market.Instrument
import com.example.domain.market.MarketDataErrorCode
import com.example.domain.market.MarketDataProvider
import com.example.domain.market.MarketDataResult
import com.example.domain.market.MarketDepth
import com.example.domain.market.MarketQuote
import com.example.domain.market.MarketSegment
import com.example.domain.market.OhlcvCandle
import com.example.domain.market.ProviderCapability
import com.example.domain.market.ProviderHealthStatus
import com.example.domain.market.Timeframe
import com.example.domain.market.TokenBucketRateLimiter
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Deterministic, clearly labeled simulated Indian market data provider.
 * Every returned quote, depth snapshot, and OHLCV candle carries
 * [DataSourceType.SIMULATED] so mock data is never misrepresented as live.
 */
class MockIndianMarketDataProvider(
  private val rateLimiter: TokenBucketRateLimiter = TokenBucketRateLimiter(maxRequestsPerWindow = 240),
  private val clock: () -> Long = { System.currentTimeMillis() },
) : MarketDataProvider {

  override val providerId: String = IndianMarketCatalog.MOCK_PROVIDER_ID
  override val displayName: String = "BharatTrade Market Simulator"
  override val sourceType: DataSourceType = DataSourceType.SIMULATED
  override val supportedCapabilities: Set<ProviderCapability> =
    setOf(
      ProviderCapability.LIVE_QUOTES,
      ProviderCapability.HISTORICAL_OHLCV,
      ProviderCapability.MARKET_DEPTH,
      ProviderCapability.INSTRUMENT_MASTER,
    )
  override val supportedSegments: Set<MarketSegment> = MarketSegment.entries.toSet()

  private val lastSimulatedPrices = ConcurrentHashMap<String, Double>()
  private val tickCounters = ConcurrentHashMap<String, Int>()

  override suspend fun fetchInstrumentMaster(): MarketDataResult<List<Instrument>> {
    if (!rateLimiter.tryAcquire()) {
      return rateLimitedError()
    }
    return MarketDataResult.Success(
      data = IndianMarketCatalog.seeds.map { it.instrument },
      sourceType = DataSourceType.SIMULATED,
      fetchedAtMs = clock(),
      providerId = providerId,
    )
  }

  override suspend fun fetchQuote(instrument: Instrument): MarketDataResult<MarketQuote> {
    if (!rateLimiter.tryAcquire()) {
      return rateLimitedError()
    }
    val seed = IndianMarketCatalog.seedById[instrument.id]
      ?: return MarketDataResult.Error(
        code = MarketDataErrorCode.INSTRUMENT_NOT_FOUND,
        message = "Instrument ${instrument.id} is not present in the simulator catalog.",
        retryable = false,
      )
    val now = clock()
    return MarketDataResult.Success(
      data = buildSimulatedQuote(seed, now),
      sourceType = DataSourceType.SIMULATED,
      fetchedAtMs = now,
      providerId = providerId,
    )
  }

  override suspend fun fetchQuotes(instruments: List<Instrument>): MarketDataResult<List<MarketQuote>> {
    if (!rateLimiter.tryAcquire()) {
      return rateLimitedError()
    }
    val now = clock()
    val quotes =
      instruments.mapNotNull { inst ->
        IndianMarketCatalog.seedById[inst.id]?.let { seed -> buildSimulatedQuote(seed, now) }
      }
    return MarketDataResult.Success(
      data = quotes,
      sourceType = DataSourceType.SIMULATED,
      fetchedAtMs = now,
      providerId = providerId,
    )
  }

  override suspend fun fetchHistoricalCandles(
    instrument: Instrument,
    timeframe: Timeframe,
    limit: Int,
  ): MarketDataResult<List<OhlcvCandle>> {
    if (!rateLimiter.tryAcquire()) {
      return rateLimitedError()
    }
    val safeLimit = limit.coerceIn(10, 240)
    val seed = IndianMarketCatalog.seedById[instrument.id]
      ?: return MarketDataResult.Error(
        code = MarketDataErrorCode.INSTRUMENT_NOT_FOUND,
        message = "Instrument ${instrument.id} is not present in the simulator catalog.",
        retryable = false,
      )

    val now = clock()
    val alignedEnd = (now / timeframe.intervalMillis) * timeframe.intervalMillis
    val rng = Random(seed.instrument.id.hashCode().toLong() * 31L + timeframe.ordinal * 997L)

    val stepVol =
      when (timeframe) {
        Timeframe.M5 -> seed.dailyVolatilityPct * 0.14
        Timeframe.M15 -> seed.dailyVolatilityPct * 0.24
        Timeframe.H1 -> seed.dailyVolatilityPct * 0.45
        Timeframe.D1 -> seed.dailyVolatilityPct
        Timeframe.W1 -> seed.dailyVolatilityPct * 2.10
      } / 100.0

    val volumeScale =
      when (timeframe) {
        Timeframe.M5 -> 0.015
        Timeframe.M15 -> 0.045
        Timeframe.H1 -> 0.16
        Timeframe.D1 -> 1.0
        Timeframe.W1 -> 4.8
      }

    // Generate deterministic series ending near the instrument's reference anchor.
    val rawCloses = DoubleArray(safeLimit + 1)
    var price = seed.basePrice * (0.94 + rng.nextDouble() * 0.10)
    rawCloses[0] = price
    for (i in 1..safeLimit) {
      val drift = (seed.basePrice - price) / seed.basePrice * 0.08
      val shock = (rng.nextDouble() - 0.49) * 2.0 * stepVol
      price = (price * (1.0 + drift + shock)).coerceAtLeast(seed.instrument.tickSize * 10.0)
      rawCloses[i] = price
    }

    val candles = ArrayList<OhlcvCandle>(safeLimit)
    for (i in 0 until safeLimit) {
      val open = alignToTick(rawCloses[i], seed.instrument.tickSize)
      val close = alignToTick(rawCloses[i + 1], seed.instrument.tickSize)
      val bodyHigh = max(open, close)
      val bodyLow = min(open, close)
      val upperWick = bodyHigh * abs(rng.nextDouble()) * stepVol * 0.55
      val lowerWick = bodyLow * abs(rng.nextDouble()) * stepVol * 0.55
      val high = alignToTick(max(bodyHigh, bodyHigh + upperWick), seed.instrument.tickSize)
      val low =
        alignToTick(
          max(seed.instrument.tickSize, min(bodyLow, bodyLow - lowerWick)),
          seed.instrument.tickSize,
        )
      val candleTs = alignedEnd - (safeLimit - 1 - i).toLong() * timeframe.intervalMillis
      val volMultiplier = 0.65 + rng.nextDouble() * 0.85
      val volume =
        if (seed.avgDailyVolume == 0L) 0L else (seed.avgDailyVolume * volumeScale * volMultiplier).roundToLong()
      val oi =
        seed.baseOpenInterest?.let { baseOi ->
          (baseOi * (0.92 + rng.nextDouble() * 0.16)).roundToLong()
        }

      candles.add(
        OhlcvCandle(
          instrumentId = seed.instrument.id,
          timeframe = timeframe,
          timestampMs = candleTs,
          open = open,
          high = max(high, max(open, close)),
          low = min(low, min(open, close)),
          close = close,
          volume = volume,
          openInterest = oi,
          providerId = providerId,
          sourceType = DataSourceType.SIMULATED,
        )
      )
    }

    return MarketDataResult.Success(
      data = candles,
      sourceType = DataSourceType.SIMULATED,
      fetchedAtMs = now,
      providerId = providerId,
    )
  }

  override suspend fun fetchMarketDepth(instrument: Instrument): MarketDataResult<MarketDepth> {
    if (!rateLimiter.tryAcquire()) {
      return rateLimitedError()
    }
    if (!instrument.isTradable) {
      return MarketDataResult.Error(
        code = MarketDataErrorCode.UNSUPPORTED_SEGMENT,
        message = "Indices are non-tradable benchmarks and do not have an exchange order book.",
        retryable = false,
      )
    }
    val seed = IndianMarketCatalog.seedById[instrument.id]
      ?: return MarketDataResult.Error(
        code = MarketDataErrorCode.INSTRUMENT_NOT_FOUND,
        message = "Instrument ${instrument.id} not found.",
        retryable = false,
      )

    val now = clock()
    val midPrice = lastSimulatedPrices[instrument.id] ?: seed.basePrice
    val tick = seed.instrument.tickSize
    val rng = Random(instrument.id.hashCode().toLong() xor (now / 5_000L))
    val baseLot = max(1, seed.instrument.lotSize)

    val bids =
      (1..5).map { level ->
        val price = alignToTick(max(tick, midPrice - tick * level), tick)
        val qty = ((rng.nextInt(4, 38) * level) * baseLot).toLong()
        DepthLevel(price = price, quantity = qty, orders = rng.nextInt(2, 18))
      }
    val asks =
      (1..5).map { level ->
        val price = alignToTick(midPrice + tick * level, tick)
        val qty = ((rng.nextInt(4, 36) * level) * baseLot).toLong()
        DepthLevel(price = price, quantity = qty, orders = rng.nextInt(2, 18))
      }

    return MarketDataResult.Success(
      data =
        MarketDepth(
          instrumentId = instrument.id,
          bids = bids,
          asks = asks,
          totalBuyQuantity = bids.sumOf { it.quantity },
          totalSellQuantity = asks.sumOf { it.quantity },
          timestampMs = now,
          providerId = providerId,
          sourceType = DataSourceType.SIMULATED,
        ),
      sourceType = DataSourceType.SIMULATED,
      fetchedAtMs = now,
      providerId = providerId,
    )
  }

  override suspend fun checkHealth(): ProviderHealthStatus {
    val now = clock()
    return ProviderHealthStatus(
      providerId = providerId,
      isHealthy = true,
      latencyMs = 4L,
      message = "Local Indian market simulator ready (${IndianMarketCatalog.seeds.size} instruments).",
      checkedAtMs = now,
    )
  }

  private fun buildSimulatedQuote(seed: SimulatedInstrumentSeed, nowMs: Long): MarketQuote {
    val tickIndex = tickCounters.compute(seed.instrument.id) { _, count -> (count ?: 0) + 1 } ?: 1
    val rng = Random(seed.instrument.id.hashCode().toLong() * 17L + tickIndex * 131L)
    val previousClose = seed.basePrice
    val currentAnchor = lastSimulatedPrices[seed.instrument.id] ?: run {
      // Initial realistic session move between -2.2% and +2.6%
      val initialPct = (rng.nextDouble() - 0.45) * seed.dailyVolatilityPct * 1.9
      previousClose * (1.0 + initialPct / 100.0)
    }

    // Subtle per-refresh intraday step bounded to +/- 4.5% of previous close
    val stepPct = (rng.nextDouble() - 0.495) * (seed.dailyVolatilityPct * 0.28)
    val bounded =
      (currentAnchor * (1.0 + stepPct / 100.0)).coerceIn(
        previousClose * 0.94,
        previousClose * 1.06,
      )
    val ltp = alignToTick(bounded, seed.instrument.tickSize)
    lastSimulatedPrices[seed.instrument.id] = ltp

    val openOffset = (rng.nextDouble() - 0.5) * seed.dailyVolatilityPct * 0.35 / 100.0
    val open = alignToTick(previousClose * (1.0 + openOffset), seed.instrument.tickSize)
    val spreadFactor = (0.25 + rng.nextDouble() * 0.45) * seed.dailyVolatilityPct / 100.0
    val high = alignToTick(max(max(open, ltp), ltp * (1.0 + spreadFactor)), seed.instrument.tickSize)
    val low =
      alignToTick(
        max(seed.instrument.tickSize, min(min(open, ltp), ltp * (1.0 - spreadFactor))),
        seed.instrument.tickSize,
      )
    val atp = alignToTick((open + high + low + ltp) / 4.0, seed.instrument.tickSize)
    val change = ltp - previousClose
    val changePercent = if (previousClose > 0.0) (change / previousClose) * 100.0 else 0.0
    val volume =
      if (seed.avgDailyVolume == 0L) 0L
      else (seed.avgDailyVolume * (0.55 + rng.nextDouble() * 0.65)).roundToLong()
    val bid = alignToTick(max(seed.instrument.tickSize, ltp - seed.instrument.tickSize), seed.instrument.tickSize)
    val ask = alignToTick(ltp + seed.instrument.tickSize, seed.instrument.tickSize)
    val oi =
      seed.baseOpenInterest?.let { baseOi ->
        (baseOi * (0.95 + rng.nextDouble() * 0.12)).roundToLong()
      }

    return MarketQuote(
      instrumentId = seed.instrument.id,
      lastPrice = ltp,
      open = open,
      high = high,
      low = low,
      previousClose = previousClose,
      change = change,
      changePercent = changePercent,
      volume = volume,
      averageTradedPrice = atp,
      bidPrice = bid,
      askPrice = ask,
      openInterest = oi,
      timestampMs = nowMs,
      providerId = providerId,
      sourceType = DataSourceType.SIMULATED,
    )
  }

  private fun alignToTick(price: Double, tickSize: Double): Double {
    if (tickSize <= 0.0) return price
    val ticks = (price / tickSize).roundToLong()
    return ticks * tickSize
  }

  private fun rateLimitedError(): MarketDataResult.Error =
    MarketDataResult.Error(
      code = MarketDataErrorCode.RATE_LIMITED,
      message = "Provider rate limit reached. Please retry shortly.",
      retryable = true,
    )
}
