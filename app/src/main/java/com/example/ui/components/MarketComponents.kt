package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.market.DataSourceType
import com.example.domain.market.Exchange
import com.example.domain.market.FreshnessEvaluator
import com.example.domain.market.FreshnessStatus
import com.example.domain.market.IndianMarketFormatter
import com.example.domain.market.InstrumentWithQuote
import com.example.domain.market.MarketSegment
import com.example.domain.market.OhlcvCandle
import com.example.domain.market.Timeframe
import com.example.ui.theme.BharatTradeThemeExtras
import com.example.ui.theme.TerminalTextStyles
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun DataSourceBadge(
  sourceType: DataSourceType,
  modifier: Modifier = Modifier,
) {
  val extra = BharatTradeThemeExtras.colors
  val (fg, bg) =
    when (sourceType) {
      DataSourceType.SIMULATED -> extra.simulated to extra.simulatedContainer
      DataSourceType.LIVE -> extra.gain to extra.gainContainer
      DataSourceType.DELAYED -> extra.warning to extra.warningContainer
      DataSourceType.CACHED -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(6.dp),
    color = bg,
    border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(fg))
      Text(
        text = sourceType.badgeLabel,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun FreshnessPill(
  status: FreshnessStatus,
  ageLabel: String,
  modifier: Modifier = Modifier,
) {
  val extra = BharatTradeThemeExtras.colors
  val tint =
    when (status) {
      FreshnessStatus.LIVE_FRESH -> extra.gain
      FreshnessStatus.SIMULATED -> extra.simulated
      FreshnessStatus.DELAYED,
      FreshnessStatus.STALE -> extra.warning
      FreshnessStatus.EXPIRED -> extra.loss
      FreshnessStatus.CACHED_FRESH -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(tint))
    Text(
      text = "${status.label} · $ageLabel",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

@Composable
fun ExchangeSegmentBadge(
  exchange: Exchange,
  segment: MarketSegment,
  modifier: Modifier = Modifier,
) {
  val accent =
    when (exchange) {
      Exchange.NSE -> MaterialTheme.colorScheme.primary
      Exchange.BSE -> BharatTradeThemeExtras.colors.simulated
      Exchange.NFO,
      Exchange.BFO -> BharatTradeThemeExtras.colors.warning
      Exchange.MCX -> Color(0xFFEAB308)
      Exchange.CDS -> BharatTradeThemeExtras.colors.gain
      Exchange.INDICES -> MaterialTheme.colorScheme.secondary
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(4.dp),
    color = accent.copy(alpha = 0.14f),
    border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
  ) {
    Text(
      text = "${exchange.code} · ${segment.label.uppercase()}",
      style = MaterialTheme.typography.labelSmall,
      color = accent,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
      maxLines = 1,
    )
  }
}

@Composable
fun SimulatedDataTelemetryBanner(
  providerName: String,
  sourceType: DataSourceType,
  lastUpdatedLabel: String,
  isCashMarketHours: Boolean,
  autoTickEnabled: Boolean,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onToggleAutoTick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = BharatTradeThemeExtras.colors
  val gradient =
    Brush.horizontalGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.surface,
          extra.simulatedContainer.copy(alpha = 0.55f),
        )
    )

  Surface(
    modifier = modifier.fillMaxWidth().testTag("telemetry_banner"),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, extra.simulated.copy(alpha = 0.38f)),
    color = Color.Transparent,
  ) {
    Column(
      modifier = Modifier.background(gradient).padding(horizontal = 14.dp, vertical = 11.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          DataSourceBadge(sourceType = sourceType)
          Text(
            text = providerName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onToggleAutoTick,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_autotick_button"),
          ) {
            Icon(
              imageVector = if (autoTickEnabled) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription =
                if (autoTickEnabled) "Pause simulated feed" else "Resume simulated feed",
              tint = extra.simulated,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_quotes_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Refresh quotes",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = extra.warning,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "Not live exchange prices · Live trading disabled",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "NSE Cash: ${if (isCashMarketHours) "Session Hours" else "After Hours"}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Updated $lastUpdatedLabel",
          style = MaterialTheme.typography.labelSmall,
          color = extra.simulated,
        )
      }
    }
  }
}

@Composable
fun InstrumentRowCard(
  item: InstrumentWithQuote,
  isInWatchlist: Boolean,
  onClick: () -> Unit,
  onToggleWatchlist: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val extra = BharatTradeThemeExtras.colors
  val quote = item.quote
  val isGain = (quote?.change ?: 0.0) >= 0.0
  val deltaColor = if (isGain) extra.gain else extra.loss
  val deltaBg = if (isGain) extra.gainContainer else extra.lossContainer

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("instrument_row_${item.instrument.id}"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, extra.borderSubtle),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = item.instrument.symbol,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          ExchangeSegmentBadge(
            exchange = item.instrument.exchange,
            segment = item.instrument.segment,
          )
        }
        Text(
          text = item.instrument.name,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FreshnessPill(status = item.freshnessStatus, ageLabel = item.freshnessAgeLabel)
          if (quote != null && quote.volume > 0L) {
            Text(
              text = "Vol ${IndianMarketFormatter.formatCompactVolume(quote.volume)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text =
            if (quote != null) {
              if (item.instrument.segment == MarketSegment.INDEX) {
                IndianMarketFormatter.formatPlainNumber(quote.lastPrice)
              } else {
                IndianMarketFormatter.formatPrice(quote.lastPrice, item.instrument.currency)
              }
            } else {
              "--"
            },
          style = TerminalTextStyles.pricePrimary,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (quote != null) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = deltaBg,
          ) {
            Text(
              text =
                "${IndianMarketFormatter.formatSignedChange(quote.change)} (${IndianMarketFormatter.formatSignedPercent(quote.changePercent)})",
              style = TerminalTextStyles.deltaBadge,
              color = deltaColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }

      if (onToggleWatchlist != null) {
        IconButton(
          onClick = onToggleWatchlist,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("watchlist_toggle_${item.instrument.id}"),
        ) {
          Icon(
            imageVector =
              if (isInWatchlist) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription =
              if (isInWatchlist) "Remove ${item.instrument.symbol} from watchlist"
              else "Add ${item.instrument.symbol} to watchlist",
            tint =
              if (isInWatchlist) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun CandlestickOhlcvChart(
  candles: List<OhlcvCandle>,
  timeframe: Timeframe,
  selectedIndex: Int?,
  onSelectIndex: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = BharatTradeThemeExtras.colors
  val gridColor = extra.borderSubtle.copy(alpha = 0.65f)
  val crosshairColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
  val gainColor = extra.gain
  val lossColor = extra.loss

  if (candles.isEmpty()) {
    Box(
      modifier = modifier.fillMaxWidth().height(220.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "No OHLCV candles cached for ${timeframe.displayLabel}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    return
  }

  val displayed = candles.takeLast(48)
  val minPrice = displayed.minOf { it.low }
  val maxPrice = displayed.maxOf { it.high }
  val priceSpan = max(maxPrice - minPrice, 0.01)
  val maxVolume = max(displayed.maxOf { it.volume }, 1L)
  val activeIdx = (selectedIndex ?: (displayed.lastIndex)).coerceIn(0, displayed.lastIndex)
  val activeCandle = displayed[activeIdx]

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    // Active Candle OHLCV readout
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = FreshnessEvaluator.formatCandleLabel(activeCandle.timestampMs, timeframe),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OhlcTinyMetric("O", activeCandle.open)
        OhlcTinyMetric("H", activeCandle.high, gainColor)
        OhlcTinyMetric("L", activeCandle.low, lossColor)
        OhlcTinyMetric("C", activeCandle.close)
      }
    }

    // Dynamic responsive Canvas using DrawScope.size properties
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(220.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
          .testTag("candlestick_chart_canvas")
    ) {
      Canvas(
        modifier =
          Modifier.fillMaxWidth().height(220.dp).pointerInput(displayed.size) {
            detectTapGestures { offset ->
              val step = size.width.toFloat() / displayed.size.coerceAtLeast(1)
              val tapped = (offset.x / step).toInt().coerceIn(0, displayed.lastIndex)
              onSelectIndex(tapped)
            }
          }
      ) {
        val chartWidth = size.width
        val chartHeight = size.height
        val paddingTop = 14f
        val priceHeight = chartHeight * 0.72f
        val volumeTop = priceHeight + 14f
        val volumeHeight = (chartHeight - volumeTop - 8f).coerceAtLeast(12f)

        // Horizontal reference grid lines
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        for (i in 0..3) {
          val y = paddingTop + (priceHeight - paddingTop) * (i / 3f)
          drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(chartWidth, y),
            strokeWidth = 1f,
            pathEffect = dash,
          )
        }

        val slotWidth = chartWidth / displayed.size
        val candleWidth = (slotWidth * 0.62f).coerceIn(3f, 16f)

        displayed.forEachIndexed { idx, candle ->
          val centerX = idx * slotWidth + slotWidth / 2f
          val isBull = candle.close >= candle.open
          val color = if (isBull) gainColor else lossColor

          fun priceToY(price: Double): Float {
            val normalized = ((price - minPrice) / priceSpan).toFloat()
            return paddingTop + (priceHeight - paddingTop) * (1f - normalized)
          }

          val highY = priceToY(candle.high)
          val lowY = priceToY(candle.low)
          val openY = priceToY(candle.open)
          val closeY = priceToY(candle.close)

          // Wick
          drawLine(
            color = color,
            start = Offset(centerX, highY),
            end = Offset(centerX, lowY),
            strokeWidth = 1.6f,
          )

          // Body
          val bodyTop = min(openY, closeY)
          val bodyHeight = max(abs(closeY - openY), 2.5f)
          drawRect(
            color = color,
            topLeft = Offset(centerX - candleWidth / 2f, bodyTop),
            size = Size(candleWidth, bodyHeight),
          )

          // Volume bar
          if (candle.volume > 0L) {
            val volNorm = (candle.volume.toFloat() / maxVolume.toFloat()).coerceIn(0.04f, 1f)
            val barH = volumeHeight * volNorm
            drawRect(
              color = color.copy(alpha = 0.35f),
              topLeft = Offset(centerX - candleWidth / 2f, volumeTop + volumeHeight - barH),
              size = Size(candleWidth, barH),
            )
          }

          // Crosshair on selected candle
          if (idx == activeIdx) {
            drawLine(
              color = crosshairColor,
              start = Offset(centerX, 0f),
              end = Offset(centerX, chartHeight),
              strokeWidth = 1.5f,
              pathEffect = dash,
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Low ${IndianMarketFormatter.formatPlainNumber(minPrice)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "Tap chart to inspect · ${displayed.size} bars (${activeCandle.sourceType.badgeLabel})",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "High ${IndianMarketFormatter.formatPlainNumber(maxPrice)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun OhlcTinyMetric(label: String, value: Double, tint: Color? = null) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
      text = "$label ",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = IndianMarketFormatter.formatPlainNumber(value),
      style = TerminalTextStyles.priceCompact,
      color = tint ?: MaterialTheme.colorScheme.onSurface,
    )
  }
}
