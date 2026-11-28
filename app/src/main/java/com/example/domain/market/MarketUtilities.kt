package com.example.domain.market

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object FreshnessEvaluator {
  private val istTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

  fun evaluate(
    timestampMs: Long?,
    sourceType: DataSourceType?,
    nowMs: Long = System.currentTimeMillis(),
    ttlSeconds: Int = 60,
  ): FreshnessStatus {
    if (timestampMs == null || timestampMs <= 0L || sourceType == null) {
      return FreshnessStatus.EXPIRED
    }
    if (sourceType == DataSourceType.SIMULATED) {
      return FreshnessStatus.SIMULATED
    }
    val ageMs = (nowMs - timestampMs).coerceAtLeast(0L)
    val ttlMs = ttlSeconds.coerceAtLeast(5) * 1_000L
    return when {
      ageMs <= ttlMs ->
        when (sourceType) {
          DataSourceType.LIVE -> FreshnessStatus.LIVE_FRESH
          DataSourceType.DELAYED -> FreshnessStatus.DELAYED
          DataSourceType.CACHED -> FreshnessStatus.CACHED_FRESH
          DataSourceType.SIMULATED -> FreshnessStatus.SIMULATED
        }
      ageMs <= ttlMs * 5L -> FreshnessStatus.STALE
      else -> FreshnessStatus.EXPIRED
    }
  }

  fun formatRelativeAge(timestampMs: Long?, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs == null || timestampMs <= 0L) return "No data"
    val diffSec = ((nowMs - timestampMs).coerceAtLeast(0L)) / 1_000L
    return when {
      diffSec < 5L -> "Just now"
      diffSec < 60L -> "${diffSec}s ago"
      diffSec < 3600L -> "${diffSec / 60L}m ago"
      diffSec < 86_400L -> "${diffSec / 3600L}h ago"
      else -> "${diffSec / 86_400L}d ago"
    }
  }

  fun formatIstTime(timestampMs: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss 'IST'", Locale.US).apply { timeZone = istTimeZone }
    return sdf.format(Date(timestampMs))
  }

  fun formatIstDateTime(timestampMs: Long): String {
    val sdf = SimpleDateFormat("dd MMM, HH:mm 'IST'", Locale.US).apply { timeZone = istTimeZone }
    return sdf.format(Date(timestampMs))
  }

  fun formatCandleLabel(timestampMs: Long, timeframe: Timeframe): String {
    val pattern =
      when (timeframe) {
        Timeframe.M5,
        Timeframe.M15,
        Timeframe.H1 -> "dd MMM HH:mm"
        Timeframe.D1,
        Timeframe.W1 -> "dd MMM yy"
      }
    val sdf = SimpleDateFormat(pattern, Locale.US).apply { timeZone = istTimeZone }
    return sdf.format(Date(timestampMs))
  }

  /**
   * Standard NSE/BSE cash market hours: Monday–Friday, 09:15 to 15:30 IST.
   * Public exchange holidays are not assumed; callers should treat this as schedule-based.
   */
  fun isIndianCashMarketSession(nowMs: Long = System.currentTimeMillis()): Boolean {
    val cal = Calendar.getInstance(istTimeZone).apply { timeInMillis = nowMs }
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) return false
    val minutesSinceMidnight = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return minutesSinceMidnight in (9 * 60 + 15)..(15 * 60 + 30)
  }
}

/**
 * Deterministic token-bucket rate limiter to enforce exchange/broker API request quotas.
 */
class TokenBucketRateLimiter(
  private val maxRequestsPerWindow: Int,
  private val windowMillis: Long = 60_000L,
  private val clock: () -> Long = { System.currentTimeMillis() },
) {
  private val mutex = Mutex()
  private val timestamps = ArrayDeque<Long>()

  suspend fun tryAcquire(): Boolean =
    mutex.withLock {
      val now = clock()
      pruneExpired(now)
      if (timestamps.size < maxRequestsPerWindow) {
        timestamps.addLast(now)
        true
      } else {
        false
      }
    }

  suspend fun remainingTokens(): Int =
    mutex.withLock {
      pruneExpired(clock())
      (maxRequestsPerWindow - timestamps.size).coerceAtLeast(0)
    }

  private fun pruneExpired(now: Long) {
    val cutoff = now - windowMillis
    while (timestamps.isNotEmpty() && timestamps.first() <= cutoff) {
      timestamps.removeFirst()
    }
  }
}

class RetryPolicy(
  private val maxAttempts: Int = 3,
  private val initialDelayMs: Long = 200L,
  private val backoffMultiplier: Double = 2.0,
) {
  suspend fun <T> execute(block: suspend (attempt: Int) -> MarketDataResult<T>): MarketDataResult<T> {
    var currentDelay = initialDelayMs
    var lastError: MarketDataResult.Error? = null
    for (attempt in 1..maxAttempts.coerceAtLeast(1)) {
      when (val result = block(attempt)) {
        is MarketDataResult.Success -> return result
        is MarketDataResult.Error -> {
          lastError = result
          if (!result.retryable || attempt == maxAttempts) {
            return result
          }
          delay(currentDelay)
          currentDelay = (currentDelay * backoffMultiplier).toLong()
        }
      }
    }
    return lastError
      ?: MarketDataResult.Error(
        code = MarketDataErrorCode.UNKNOWN,
        message = "Retry policy terminated without result.",
        retryable = false,
      )
  }
}

object IndianMarketFormatter {
  private val twoDecimals = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
  private val intFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))

  fun formatPrice(value: Double, currency: String = "INR"): String {
    val prefix = if (currency == "INR") "₹" else "$currency "
    return "$prefix${formatIndianNumber(value)}"
  }

  fun formatPlainNumber(value: Double): String = formatIndianNumber(value)

  fun formatSignedChange(change: Double): String {
    val sign = if (change >= 0) "+" else "-"
    return "$sign${formatIndianNumber(abs(change))}"
  }

  fun formatSignedPercent(percent: Double): String {
    val sign = if (percent >= 0) "+" else "-"
    return "$sign${twoDecimals.format(abs(percent))}%"
  }

  fun formatCompactVolume(volume: Long): String {
    return when {
      volume >= 10_000_000L -> String.format(Locale.US, "%.2f Cr", volume / 10_000_000.0)
      volume >= 100_000L -> String.format(Locale.US, "%.2f L", volume / 100_000.0)
      volume >= 1_000L -> String.format(Locale.US, "%.1f K", volume / 1_000.0)
      else -> intFormat.format(volume)
    }
  }

  /**
   * Formats numbers using the Indian numbering system (e.g., 1,23,456.78).
   */
  fun formatIndianNumber(value: Double): String {
    val isNegative = value < 0.0
    val formatted = String.format(Locale.US, "%.2f", abs(value))
    val parts = formatted.split(".")
    val intPart = parts[0]
    val decPart = parts[1]

    val grouped =
      if (intPart.length <= 3) {
        intPart
      } else {
        val lastThree = intPart.takeLast(3)
        val remaining = intPart.dropLast(3)
        val prefix = remaining.reversed().chunked(2).joinToString(",").reversed()
        "$prefix,$lastThree"
      }
    return if (isNegative) "-$grouped.$decPart" else "$grouped.$decPart"
  }
}
