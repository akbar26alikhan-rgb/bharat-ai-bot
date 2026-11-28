package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.market.DataSourceType
import com.example.domain.market.WatchlistWithItems
import com.example.ui.components.DataSourceBadge
import com.example.ui.components.InstrumentRowCard
import com.example.ui.theme.BharatTradeThemeExtras

@Composable
fun WatchlistsScreen(
  watchlists: List<WatchlistWithItems>,
  selectedWatchlistId: Long?,
  onSelectWatchlist: (Long) -> Unit,
  onCreateWatchlist: (name: String, description: String) -> Unit,
  onDeleteWatchlist: (Long) -> Unit,
  onRemoveInstrument: (watchlistId: Long, instrumentId: String) -> Unit,
  onInstrumentClick: (String) -> Unit,
  onNavigateToSearch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showCreateDialog by rememberSaveable { mutableStateOf(false) }

  val activeWatchlist =
    watchlists.firstOrNull { it.watchlist.id == selectedWatchlistId } ?: watchlists.firstOrNull()

  Column(modifier = modifier.fillMaxSize().testTag("watchlists_screen")) {
    // Watchlist selector chips row
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      items(watchlists, key = { it.watchlist.id }) { wl ->
        val selected = wl.watchlist.id == activeWatchlist?.watchlist?.id
        FilterChip(
          selected = selected,
          onClick = { onSelectWatchlist(wl.watchlist.id) },
          label = {
            Text(
              text = "${wl.watchlist.name} (${wl.items.size})",
              style = MaterialTheme.typography.labelLarge,
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
          modifier = Modifier.testTag("watchlist_chip_${wl.watchlist.id}"),
        )
      }
      item(key = "create_new_watchlist") {
        OutlinedButton(
          onClick = { showCreateDialog = true },
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("create_watchlist_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Create watchlist",
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = " New",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }

    if (activeWatchlist == null) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          text = "Loading watchlists…",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item(key = "watchlist_meta") {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, BharatTradeThemeExtras.colors.borderSubtle),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = activeWatchlist.watchlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  DataSourceBadge(sourceType = DataSourceType.SIMULATED)
                }
                Text(
                  text = activeWatchlist.watchlist.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (!activeWatchlist.watchlist.isDefault) {
                IconButton(
                  onClick = { onDeleteWatchlist(activeWatchlist.watchlist.id) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("delete_watchlist_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete custom watchlist",
                    tint = BharatTradeThemeExtras.colors.loss,
                  )
                }
              }
            }
          }
        }

        if (activeWatchlist.items.isEmpty()) {
          item(key = "empty_watchlist") {
            Surface(
              modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, BharatTradeThemeExtras.colors.borderSubtle),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.BookmarkAdded,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(36.dp),
                )
                Text(
                  text = "No instruments in ${activeWatchlist.watchlist.name}",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Search NSE, BSE, indices, futures, options, or MCX symbols to track them here.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                  onClick = onNavigateToSearch,
                  modifier = Modifier.testTag("empty_watchlist_search_cta"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Text("  Browse Instruments")
                }
              }
            }
          }
        } else {
          items(activeWatchlist.items, key = { it.instrument.id }) { item ->
            InstrumentRowCard(
              item = item,
              isInWatchlist = true,
              onClick = { onInstrumentClick(item.instrument.id) },
              onToggleWatchlist = {
                onRemoveInstrument(activeWatchlist.watchlist.id, item.instrument.id)
              },
            )
          }
        }

        item(key = "add_more_footer") {
          OutlinedButton(
            onClick = onNavigateToSearch,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("watchlist_add_symbol_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Text("  Add NSE / BSE / F&O Instruments")
          }
          Spacer(modifier = Modifier.height(12.dp))
        }
      }
    }
  }

  if (showCreateDialog) {
    CreateWatchlistDialog(
      onDismiss = { showCreateDialog = false },
      onConfirm = { name, desc ->
        onCreateWatchlist(name, desc)
        showCreateDialog = false
      },
    )
  }
}

@Composable
private fun CreateWatchlistDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, String) -> Unit,
) {
  var name by rememberSaveable { mutableStateOf("") }
  var description by rememberSaveable { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Watchlist", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Watchlist Name") },
          placeholder = { Text("e.g. IT & Pharma Swing") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("watchlist_name_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description (optional)") },
          placeholder = { Text("e.g. High-liquidity NSE leaders") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("watchlist_desc_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(name, description) },
        enabled = name.trim().length >= 2,
        modifier = Modifier.testTag("confirm_create_watchlist_button"),
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
