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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsInputComponent
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.market.IndianMarketFormatter
import com.example.domain.market.InstrumentWithQuote
import com.example.ui.components.InstrumentRowCard
import com.example.ui.components.SimulatedDataTelemetryBanner
import com.example.ui.theme.BharatTradeThemeExtras
import com.example.ui.theme.TerminalTextStyles
import com.example.ui.viewmodel.MarketOverviewUiState

@Composable
fun MarketOverviewScreen(
  state: MarketOverviewUiState,
  trackedIds: Set<String>,
  autoTickEnabled: Boolean,
  onRefresh: () -> Unit,
  onToggleAutoTick: () -> Unit,
  onInstrumentClick: (String) -> Unit,
  onQuickToggleWatchlist: (String) -> Unit,
  onOpenSearch: () -> Unit,
  onOpenProviders: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = BharatTradeThemeExtras.colors
  var selectedMoverTab by rememberSaveable { mutableIntStateOf(0) }

  if (state.isLoading) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Text(
          text = "Seeding Indian market instrument master…",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    return
  }

  val displayedList =
    when (selectedMoverTab) {
      0 -> state.topGainers
      1 -> state.topLosers
      else -> state.derivativesHighlights
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("market_overview_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item(key = "telemetry") {
      SimulatedDataTelemetryBanner(
        providerName = state.activeProviderName,
        sourceType = state.activeSourceType,
        lastUpdatedLabel = state.lastUpdatedLabel,
        isCashMarketHours = state.isCashMarketHours,
        autoTickEnabled = autoTickEnabled,
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        onToggleAutoTick = onToggleAutoTick,
      )
    }

    item(key = "indices_header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "INDIAN BENCHMARK INDICES",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "${state.indices.size} Indices",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    item(key = "indices_strip") {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().testTag("indices_ticker_row"),
      ) {
        items(state.indices, key = { it.instrument.id }) { indexItem ->
          IndexTickerCard(
            item = indexItem,
            onClick = { onInstrumentClick(indexItem.instrument.id) },
          )
        }
      }
    }

    item(key = "market_pulse") {
      MarketBreadthAndStorageCard(
        advancing = state.advancingCount,
        declining = state.decliningCount,
        instrumentCount = state.cacheStats.instrumentCount,
        candleCount = state.cacheStats.candleCount,
        watchlistCount = state.cacheStats.watchlistCount,
        onOpenSearch = onOpenSearch,
        onOpenProviders = onOpenProviders,
      )
    }

    item(key = "movers_header") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "MARKET WATCH · NSE / NFO / MCX / CDS",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val tabs = listOf("Top Gainers", "Top Losers", "F&O / MCX")
          tabs.forEachIndexed { idx, label ->
            FilterChip(
              selected = selectedMoverTab == idx,
              onClick = { selectedMoverTab = idx },
              label = { Text(label, style = MaterialTheme.typography.labelLarge) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier = Modifier.testTag("mover_tab_$idx"),
            )
          }
        }
      }
    }

    items(displayedList, key = { it.instrument.id }) { item ->
      InstrumentRowCard(
        item = item,
        isInWatchlist = item.instrument.id in trackedIds,
        onClick = { onInstrumentClick(item.instrument.id) },
        onToggleWatchlist = { onQuickToggleWatchlist(item.instrument.id) },
      )
    }

    item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun IndexTickerCard(
  item: InstrumentWithQuote,
  onClick: () -> Unit,
) {
  val extra = BharatTradeThemeExtras.colors
  val quote = item.quote
  val isGain = (quote?.change ?: 0.0) >= 0.0
  val deltaColor = if (isGain) extra.gain else extra.loss

  Surface(
    modifier =
      Modifier.width(168.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("index_card_${item.instrument.id}"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, extra.borderSubtle),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = item.instrument.symbol,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier =
            Modifier.size(7.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(deltaColor)
        )
      }
      Text(
        text = quote?.let { IndianMarketFormatter.formatPlainNumber(it.lastPrice) } ?: "--",
        style = TerminalTextStyles.pricePrimary,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (quote != null) {
        Text(
          text =
            "${IndianMarketFormatter.formatSignedChange(quote.change)} (${IndianMarketFormatter.formatSignedPercent(quote.changePercent)})",
          style = TerminalTextStyles.deltaBadge,
          color = deltaColor,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun MarketBreadthAndStorageCard(
  advancing: Int,
  declining: Int,
  instrumentCount: Int,
  candleCount: Int,
  watchlistCount: Int,
  onOpenSearch: () -> Unit,
  onOpenProviders: () -> Unit,
) {
  val extra = BharatTradeThemeExtras.colors
  val total = (advancing + declining).coerceAtLeast(1)
  val advRatio = (advancing.toFloat() / total.toFloat()).coerceIn(0.05f, 0.95f)

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, extra.borderSubtle),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.ShowChart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "NSE Simulated Breadth",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Text(
          text = "$advancing Adv · $declining Dec",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
      ) {
        Box(modifier = Modifier.weight(advRatio).height(8.dp).background(extra.gain))
        Box(modifier = Modifier.weight(1f - advRatio).height(8.dp).background(extra.loss))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StatChipBox(
          label = "Instruments",
          value = "$instrumentCount",
          modifier = Modifier.weight(1f),
        )
        StatChipBox(
          label = "OHLCV Bars",
          value = "$candleCount",
          modifier = Modifier.weight(1f),
        )
        StatChipBox(
          label = "Watchlists",
          value = "$watchlistCount",
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onOpenSearch)
              .testTag("overview_quick_search"),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Search NSE/BSE",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        Surface(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onOpenProviders)
              .testTag("overview_quick_providers"),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.SettingsInputComponent,
              contentDescription = null,
              tint = extra.simulated,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Data Feeds",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StatChipBox(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
    border = BorderStroke(1.dp, BharatTradeThemeExtras.colors.borderSubtle),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Dataset,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(12.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = value,
        style = TerminalTextStyles.pricePrimary,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
