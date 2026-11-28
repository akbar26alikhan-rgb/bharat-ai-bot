package com.example

import com.example.data.provider.IndianMarketCatalog
import com.example.data.provider.MockIndianMarketDataProvider
import com.example.domain.market.DataSourceType
import com.example.domain.market.Exchange
import com.example.domain.market.FreshnessEvaluator
import com.example.domain.market.FreshnessStatus
import com.example.domain.market.IndianMarketFormatter
import com.example.domain.market.MarketDataErrorCode
import com.example.domain.market.MarketDataResult
import com.example.domain.market.MarketSegment
import com.example.domain.market.RetryPolicy
import com.example.domain.market.Timeframe
import com.example.domain.market.TokenBucketRateLimiter
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketDataEngineTest {

  @Test
  fun catalogCoversAllMajorIndianSegmentsAndUniqueIds() {
    val instruments = IndianMarketCatalog.seeds.map { it.instrument }
    val uniqueIds = instruments.map { it.id }.toSet()
    assertEquals("Instrument IDs must be unique", instruments.size, uniqueIds.size)

    val exchanges = instruments.map { it.exchange }.toSet()
    assertTrue(Exchange.NSE in exchanges)
    assertTrue(Exchange.BSE in exchanges)
    assertTrue(Exchange.INDICES in exchanges)
    assertTrue(Exchange.NFO in exchanges)
    assertTrue(Exchange.MCX in exchanges)
    assertTrue(Exchange.CDS in exchanges)

    val segments = instruments.map { it.segment }.toSet()
    assertEquals(MarketSegment.entries.toSet(), segments)
  }

  @Test
  fun mockProviderAlwaysTagsSimulatedAndProducesValidOhlcvCandles() = runTest {
    val fixedNow = 1_760_000_000_000L
    val provider = MockIndianMarketDataProvider(clock = { fixedNow })
    val reliance = IndianMarketCatalog.seedById.getValue("NSE:RELIANCE").instrument

    val quoteResult = provider.fetchQuote(reliance)
    assertTrue(quoteResult is MarketDataResult.Success)
    val quote = (quoteResult as MarketDataResult.Success).data
    assertEquals(DataSourceType.SIMULATED, quote.sourceType)
    assertEquals(DataSourceType.SIMULATED, quoteResult.sourceType)
    assertTrue(quote.high >= maxOf(quote.open, quote.lastPrice))
    assertTrue(quote.low <= minOf(quote.open, quote.lastPrice))
    assertNull("Cash equity should not fabricate open interest", quote.openInterest)

    for (timeframe in Timeframe.entries) {
      val candlesResult = provider.fetchHistoricalCandles(reliance, timeframe, limit = 40)
      assertTrue(candlesResult is MarketDataResult.Success)
      val candles = (candlesResult as MarketDataResult.Success).data
      assertEquals(40, candles.size)
      candles.forEach { candle ->
        assertTrue("Invalid OHLCV bar for $timeframe: $candle", candle.isValid())
        assertEquals(DataSourceType.SIMULATED, candle.sourceType)
      }
      val timestamps = candles.map { it.timestampMs }
      assertEquals(timestamps.sorted(), timestamps)
    }
  }

  @Test
  fun mockProviderMarketDepthRespectsTradabilityAndDerivativesOi() = runTest {
    val provider = MockIndianMarketDataProvider()
    val niftyIndex = IndianMarketCatalog.seedById.getValue("IDX:NIFTY50").instrument
    val niftyFut = IndianMarketCatalog.seedById.getValue("NFO:NIFTY_FUT").instrument

    val indexDepth = provider.fetchMarketDepth(niftyIndex)
    assertTrue(indexDepth is MarketDataResult.Error)
    assertEquals(
      MarketDataErrorCode.UNSUPPORTED_SEGMENT,
      (indexDepth as MarketDataResult.Error).code,
    )

    val futDepth = provider.fetchMarketDepth(niftyFut)
    assertTrue(futDepth is MarketDataResult.Success)
    val depth = (futDepth as MarketDataResult.Success).data
    assertEquals(5, depth.bids.size)
    assertEquals(5, depth.asks.size)
    assertTrue(depth.bids.first().price < depth.asks.first().price)
    assertEquals(DataSourceType.SIMULATED, depth.sourceType)

    val futQuote = (provider.fetchQuote(niftyFut) as MarketDataResult.Success).data
    assertNotNull("Futures contract should include simulated OI", futQuote.openInterest)
  }

  @Test
  fun rateLimiterEnforcesQuotaAndRecoversAfterWindow() = runTest {
    var currentTime = 1_000_000L
    val limiter =
      TokenBucketRateLimiter(
        maxRequestsPerWindow = 2,
        windowMillis = 60_000L,
        clock = { currentTime },
      )

    assertTrue(limiter.tryAcquire())
    assertTrue(limiter.tryAcquire())
    assertFalse(limiter.tryAcquire())
    assertEquals(0, limiter.remainingTokens())

    currentTime += 61_000L
    assertEquals(2, limiter.remainingTokens())
    assertTrue(limiter.tryAcquire())
  }

  @Test
  fun retryPolicyRetriesTransientErrorsAndStopsOnFatalErrors() = runTest {
    val policy = RetryPolicy(maxAttempts = 3, initialDelayMs = 1L)

    var transientAttempts = 0
    val recovered =
      policy.execute {
        transientAttempts++
        if (transientAttempts < 3) {
          MarketDataResult.Error(MarketDataErrorCode.TIMEOUT, "timeout", retryable = true)
        } else {
          MarketDataResult.Success("ok", DataSourceType.SIMULATED, 1L, "test")
        }
      }
    assertTrue(recovered is MarketDataResult.Success)
    assertEquals(3, transientAttempts)

    var fatalAttempts = 0
    val fatal =
      policy.execute<String> {
        fatalAttempts++
        MarketDataResult.Error(MarketDataErrorCode.CREDENTIALS_REQUIRED, "missing", retryable = false)
      }
    assertTrue(fatal is MarketDataResult.Error)
    assertEquals(1, fatalAttempts)
  }

  @Test
  fun freshnessEvaluatorClassifiesLiveDelayedStaleExpiredAndSimulated() {
    val now = 10_000_000L
    assertEquals(
      FreshnessStatus.SIMULATED,
      FreshnessEvaluator.evaluate(now - 5_000L, DataSourceType.SIMULATED, now, ttlSeconds = 30),
    )
    assertEquals(
      FreshnessStatus.LIVE_FRESH,
      FreshnessEvaluator.evaluate(now - 10_000L, DataSourceType.LIVE, now, ttlSeconds = 30),
    )
    assertEquals(
      FreshnessStatus.STALE,
      FreshnessEvaluator.evaluate(now - 60_000L, DataSourceType.LIVE, now, ttlSeconds = 30),
    )
    assertEquals(
      FreshnessStatus.EXPIRED,
      FreshnessEvaluator.evaluate(now - 300_000L, DataSourceType.LIVE, now, ttlSeconds = 30),
    )
    assertEquals("Just now", FreshnessEvaluator.formatRelativeAge(now - 2_000L, now))
    assertEquals("45s ago", FreshnessEvaluator.formatRelativeAge(now - 45_000L, now))
    assertEquals("3m ago", FreshnessEvaluator.formatRelativeAge(now - 180_000L, now))

    // Weekday 11:00 IST -> inside NSE cash session
    val ist = TimeZone.getTimeZone("Asia/Kolkata")
    val wednesdayMarketOpen =
      Calendar.getInstance(ist).apply {
        set(2026, Calendar.NOVEMBER, 25, 11, 0, 0)
      }
    assertTrue(FreshnessEvaluator.isIndianCashMarketSession(wednesdayMarketOpen.timeInMillis))

    // Sunday 11:00 IST -> outside NSE cash session
    val sunday =
      Calendar.getInstance(ist).apply {
        set(2026, Calendar.NOVEMBER, 29, 11, 0, 0)
      }
    assertFalse(FreshnessEvaluator.isIndianCashMarketSession(sunday.timeInMillis))
  }

  @Test
  fun indianMarketFormatterFormatsLakhsCroresAndInrProperly() {
    assertEquals("₹1,23,456.78", IndianMarketFormatter.formatPrice(123456.78))
    assertEquals("₹2,948.40", IndianMarketFormatter.formatPrice(2948.4))
    assertEquals("1.52 Cr", IndianMarketFormatter.formatCompactVolume(15_200_000L))
    assertEquals("4.85 L", IndianMarketFormatter.formatCompactVolume(485_000L))
    assertEquals("+2.35%", IndianMarketFormatter.formatSignedPercent(2.35))
    assertEquals("-0.84%", IndianMarketFormatter.formatSignedPercent(-0.84))
  }
}
