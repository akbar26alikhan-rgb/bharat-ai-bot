package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.market.Exchange
import com.example.domain.market.InstrumentWithQuote
import com.example.domain.market.MarketSegment
import com.example.ui.components.InstrumentRowCard
import com.example.ui.theme.BharatTradeThemeExtras
import com.example.ui.viewmodel.SearchFilterState

@Composable
fun SearchScreen(
  filterState: SearchFilterState,
  results: List<InstrumentWithQuote>,
  trackedIds: Set<String>,
  onQueryChange: (String) -> Unit,
  onExchangeSelected: (Exchange?) -> Unit,
  onSegmentSelected: (MarketSegment?) -> Unit,
  onClearFilters: () -> Unit,
  onInstrumentClick: (String) -> Unit,
  onToggleWatchlist: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = BharatTradeThemeExtras.colors
  val hasFilters =
    filterState.query.isNotBlank() ||
      filterState.selectedExchange != null ||
      filterState.selectedSegment != null

  Column(modifier = modifier.fillMaxSize().testTag("search_screen")) {
    // Search input
    OutlinedTextField(
      value = filterState.query,
      onValueChange = onQueryChange,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).testTag("search_query_input"),
      placeholder = {
        Text(
          text = "Search NSE, BSE, F&O, MCX, ISIN, sector…",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      leadingIcon = {
        Icon(
          imageVector = Icons.Filled.Search,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      trailingIcon = {
        if (filterState.query.isNotEmpty()) {
          IconButton(
            onClick = { onQueryChange("") },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_search_query"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Clear search query",
            )
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = extra.borderSubtle,
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
    )

    // Exchange filter strip
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item(key = "ex_all") {
        FilterChip(
          selected = filterState.selectedExchange == null,
          onClick = { onExchangeSelected(null) },
          label = { Text("All Exchanges") },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
          modifier = Modifier.testTag("filter_exchange_ALL"),
        )
      }
      items(
        listOf(Exchange.NSE, Exchange.BSE, Exchange.INDICES, Exchange.NFO, Exchange.MCX, Exchange.CDS),
        key = { it.name },
      ) { ex ->
        FilterChip(
          selected = filterState.selectedExchange == ex,
          onClick = {
            onExchangeSelected(if (filterState.selectedExchange == ex) null else ex)
          },
          label = { Text(ex.code) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
          modifier = Modifier.testTag("filter_exchange_${ex.name}"),
        )
      }
    }

    // Segment filter strip
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item(key = "seg_all") {
        FilterChip(
          selected = filterState.selectedSegment == null,
          onClick = { onSegmentSelected(null) },
          label = { Text("All Segments") },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
          modifier = Modifier.testTag("filter_segment_ALL"),
        )
      }
      items(MarketSegment.entries, key = { it.name }) { segment ->
        FilterChip(
          selected = filterState.selectedSegment == segment,
          onClick = {
            onSegmentSelected(if (filterState.selectedSegment == segment) null else segment)
          },
          label = { Text(segment.label) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
          modifier = Modifier.testTag("filter_segment_${segment.name}"),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "${results.size} instruments matched",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (hasFilters) {
        TextButton(
          onClick = onClearFilters,
          modifier = Modifier.testTag("reset_search_filters"),
        ) {
          Text("Reset filters")
        }
      }
    }

    if (results.isEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.borderSubtle),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.SearchOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(36.dp),
          )
          Text(
            text = "No matching instruments",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Try searching by ticker (e.g. RELIANCE, NIFTY, 500325), ISIN, or clear exchange filters.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("search_results_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(results, key = { it.instrument.id }) { item ->
          InstrumentRowCard(
            item = item,
            isInWatchlist = item.instrument.id in trackedIds,
            onClick = { onInstrumentClick(item.instrument.id) },
            onToggleWatchlist = { onToggleWatchlist(item.instrument.id) },
          )
        }
        item(key = "search_bottom_pad") { Spacer(modifier = Modifier.height(12.dp)) }
      }
    }
  }
}
