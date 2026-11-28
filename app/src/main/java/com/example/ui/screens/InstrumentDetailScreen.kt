package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.market.DataSourceType
import com.example.domain.market.FreshnessEvaluator
import com.example.domain.market.IndianMarketFormatter
import com.example.domain.market.MarketDepth
import com.example.domain.market.MarketSegment
import com.example.domain.market.Timeframe
import com.example.domain.market.WatchlistWithItems
import com.example.ui.components.CandlestickOhlcvChart
import com.example.ui.components.DataSourceBadge
import com.example.ui.components.ExchangeSegmentBadge
import com.example.ui.components.FreshnessPill
import com.example.ui.theme.BharatTradeThemeExtras
import com.example.ui.theme.TerminalTextStyles
import com.example.ui.viewmodel.InstrumentDetailUiState
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstrumentDetailScreen(
  state: InstrumentDetailUiState,
  allWatchlists: List<WatchlistWithItems>,
  onBack: () -> Unit,
  onSelectTimeframe: (Timeframe) -> Unit,
  onSyncCandles: () -> Unit,
  onToggleWatchlistMembership: (watchlistId: Long, instrumentId: String, currentlyIn: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = BharatTradeThemeExtras.colors
  var selectedCandleIdx by remember(state.selectedTimeframe, state.candles.size) {
    mutableStateOf<Int?>(null)
  }
  var showWatchlistSheet by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(state.candles) {
    selectedCandleIdx = state.candles.takeLast(48).lastIndex.takeIf { it >= 0 }
  }

  val item = state.item
  val instrument = item?.instrument
  val quote = item?.quote

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("instrument_detail_screen"),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = instrument?.symbol ?: "Instrument Details",
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (instrument != null) {
              Text(
                text = "${instrument.exchange.code} · ${instrument.tradingSymbol}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Navigate back",
            )
          }
        },
        actions = {
          IconButton(
            onClick = onSyncCandles,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_sync_candles"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Refresh OHLCV candles and depth",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          if (instrument != null) {
            IconButton(
              onClick = { showWatchlistSheet = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_watchlist_sheet"),
            ) {
              Icon(
                imageVector =
                  if (state.watchlistIds.isNotEmpty()) Icons.Filled.Bookmark
                  else Icons.Outlined.BookmarkBorder,
                contentDescription = "Manage watchlists for ${instrument.symbol}",
                tint =
                  if (state.watchlistIds.isNotEmpty()) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
          ),
      )
    },
  ) { innerPadding ->
    if (instrument == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      }
      return@Scaffold
    }

    val isGain = (quote?.change ?: 0.0) >= 0.0
    val deltaColor = if (isGain) extra.gain else extra.loss
    val deltaBg = if (isGain) extra.gainContainer else extra.lossContainer

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Quote Summary Card
      item(key = "hero_quote") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, extra.borderSubtle),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ExchangeSegmentBadge(exchange = instrument.exchange, segment = instrument.segment)
              DataSourceBadge(sourceType = quote?.sourceType ?: DataSourceType.SIMULATED)
            }

            Text(
              text = instrument.name,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Bottom,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text =
                  if (quote != null) {
                    if (instrument.segment == MarketSegment.INDEX) {
                      IndianMarketFormatter.formatPlainNumber(quote.lastPrice)
                    } else {
                      IndianMarketFormatter.formatPrice(quote.lastPrice, instrument.currency)
                    }
                  } else {
                    "--"
                  },
                style = TerminalTextStyles.priceHero,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (quote != null) {
                Surface(shape = RoundedCornerShape(8.dp), color = deltaBg) {
                  Text(
                    text =
                      "${IndianMarketFormatter.formatSignedChange(quote.change)} (${IndianMarketFormatter.formatSignedPercent(quote.changePercent)})",
                    style = TerminalTextStyles.deltaBadge,
                    color = deltaColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FreshnessPill(status = item.freshnessStatus, ageLabel = item.freshnessAgeLabel)
              if (quote != null) {
                Text(
                  text = FreshnessEvaluator.formatIstTime(quote.timestampMs),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Candlestick OHLCV Chart Card
      item(key = "ohlcv_chart") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, extra.borderSubtle),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Historical OHLCV (Room Cache)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${state.candles.size} bars",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Timeframe.entries.forEach { tf ->
                FilterChip(
                  selected = state.selectedTimeframe == tf,
                  onClick = { onSelectTimeframe(tf) },
                  label = { Text(tf.displayLabel, style = MaterialTheme.typography.labelMedium) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                      selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                  modifier = Modifier.testTag("timeframe_chip_${tf.code}"),
                )
              }
            }

            if (state.isLoadingCandles && state.candles.isEmpty()) {
              Box(
                modifier = Modifier.fillMaxWidth().height(220.dp),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator(
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(28.dp),
                )
              }
            } else {
              CandlestickOhlcvChart(
                candles = state.candles,
                timeframe = state.selectedTimeframe,
                selectedIndex = selectedCandleIdx,
                onSelectIndex = { idx -> selectedCandleIdx = idx },
              )
            }
          }
        }
      }

      // Session Statistics & Contract Specs
      item(key = "session_stats") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, extra.borderSubtle),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Session & Contract Metadata",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            val rows = buildList {
              if (quote != null) {
                add("Open" to IndianMarketFormatter.formatPlainNumber(quote.open))
                add("Prev Close" to IndianMarketFormatter.formatPlainNumber(quote.previousClose))
                add("Day High" to IndianMarketFormatter.formatPlainNumber(quote.high))
                add("Day Low" to IndianMarketFormatter.formatPlainNumber(quote.low))
                add("ATP / VWAP" to IndianMarketFormatter.formatPlainNumber(quote.averageTradedPrice))
                add(
                  "Volume" to
                    if (quote.volume > 0L) IndianMarketFormatter.formatCompactVolume(quote.volume)
                    else "N/A (Index)"
                )
                if (quote.openInterest != null) {
                  add("Open Interest" to IndianMarketFormatter.formatCompactVolume(quote.openInterest))
                }
              }
              add("Sector" to instrument.sector)
              add("Lot Size" to "${instrument.lotSize}")
              add("Tick Size" to "${instrument.tickSize}")
              add("ISIN" to (instrument.isin ?: "Derivative / Index"))
              if (instrument.strikePrice != null && instrument.optionType != null) {
                add(
                  "Option Contract" to
                    "${IndianMarketFormatter.formatPlainNumber(instrument.strikePrice)} ${instrument.optionType.code}"
                )
              }
            }

            rows.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                pair.forEach { (k, v) ->
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = k,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = v,
                      style = TerminalTextStyles.priceCompact,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      // Level-5 Market Depth Card
      item(key = "market_depth") {
        MarketDepthCard(
          depth = state.marketDepth,
          message = state.depthMessage,
        )
      }

      item(key = "detail_bottom_pad") { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showWatchlistSheet && instrument != null) {
    ModalBottomSheet(
      onDismissRequest = { showWatchlistSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Assign ${instrument.symbol} to Watchlists",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        allWatchlists.forEach { wl ->
          val checked = wl.watchlist.id in state.watchlistIds
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  onToggleWatchlistMembership(wl.watchlist.id, instrument.id, checked)
                }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = wl.watchlist.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${wl.items.size} instruments",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Checkbox(
              checked = checked,
              onCheckedChange = {
                onToggleWatchlistMembership(wl.watchlist.id, instrument.id, checked)
              },
            )
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }
}

@Composable
private fun MarketDepthCard(
  depth: MarketDepth?,
  message: String?,
) {
  val extra = BharatTradeThemeExtras.colors
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("market_depth_card"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, extra.borderSubtle),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Market Depth (Level 5)",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (depth != null) {
          DataSourceBadge(sourceType = depth.sourceType)
        }
      }

      if (depth == null) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = message ?: "Loading simulated order book depth…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        return@Column
      }

      val maxQty =
        max(
          depth.bids.maxOfOrNull { it.quantity } ?: 1L,
          depth.asks.maxOfOrNull { it.quantity } ?: 1L,
        )

      Row(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "BID QTY",
          style = MaterialTheme.typography.labelSmall,
          color = extra.gain,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "BID",
          style = MaterialTheme.typography.labelSmall,
          color = extra.gain,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "ASK",
          style = MaterialTheme.typography.labelSmall,
          color = extra.loss,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "ASK QTY",
          style = MaterialTheme.typography.labelSmall,
          color = extra.loss,
          modifier = Modifier.weight(1f),
        )
      }

      HorizontalDivider(color = extra.borderSubtle)

      for (i in 0 until minOf(depth.bids.size, depth.asks.size)) {
        val bid = depth.bids[i]
        val ask = depth.asks[i]
        val bidFraction = (bid.quantity.toFloat() / maxQty.toFloat()).coerceIn(0.08f, 1f)
        val askFraction = (ask.quantity.toFloat() / maxQty.toFloat()).coerceIn(0.08f, 1f)

        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(extra.gain.copy(alpha = 0.14f * bidFraction))
                .padding(horizontal = 4.dp, vertical = 3.dp)
          ) {
            Text(
              text = "${bid.quantity}",
              style = TerminalTextStyles.priceCompact,
              color = extra.gain,
            )
          }
          Text(
            text = IndianMarketFormatter.formatPlainNumber(bid.price),
            style = TerminalTextStyles.priceCompact,
            fontWeight = FontWeight.SemiBold,
            color = extra.gain,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = IndianMarketFormatter.formatPlainNumber(ask.price),
            style = TerminalTextStyles.priceCompact,
            fontWeight = FontWeight.SemiBold,
            color = extra.loss,
            modifier = Modifier.weight(1f),
          )
          Box(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(extra.loss.copy(alpha = 0.14f * askFraction))
                .padding(horizontal = 4.dp, vertical = 3.dp)
          ) {
            Text(
              text = "${ask.quantity}",
              style = TerminalTextStyles.priceCompact,
              color = extra.loss,
            )
          }
        }
      }

      val totalAll = (depth.totalBuyQuantity + depth.totalSellQuantity).coerceAtLeast(1L)
      val buyRatio = (depth.totalBuyQuantity.toFloat() / totalAll.toFloat()).coerceIn(0.05f, 0.95f)
      Row(
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
      ) {
        Box(modifier = Modifier.weight(buyRatio).height(6.dp).background(extra.gain))
        Box(modifier = Modifier.weight(1f - buyRatio).height(6.dp).background(extra.loss))
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Total Buy: ${IndianMarketFormatter.formatCompactVolume(depth.totalBuyQuantity)}",
          style = MaterialTheme.typography.labelSmall,
          color = extra.gain,
        )
        Text(
          text = "Total Sell: ${IndianMarketFormatter.formatCompactVolume(depth.totalSellQuantity)}",
          style = MaterialTheme.typography.labelSmall,
          color = extra.loss,
        )
      }
    }
  }
}
