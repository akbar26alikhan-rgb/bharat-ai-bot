package com.example.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsInputComponent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.DataSourceBadge
import com.example.ui.screens.InstrumentDetailScreen
import com.example.ui.screens.MarketOverviewScreen
import com.example.ui.screens.ProvidersScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.WatchlistsScreen
import com.example.ui.viewmodel.MarketDataViewModel

object BharatTradeRoutes {
  const val ROUTE_MARKETS = "markets"
  const val ROUTE_WATCHLISTS = "watchlists"
  const val ROUTE_SEARCH = "search"
  const val ROUTE_PROVIDERS = "providers"
  const val ROUTE_INSTRUMENT_DETAIL = "instrument_detail/{instrumentId}"

  fun instrumentDetail(instrumentId: String): String =
    "instrument_detail/${Uri.encode(instrumentId)}"
}

private enum class TopDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  MARKETS(
    route = BharatTradeRoutes.ROUTE_MARKETS,
    label = "Markets",
    selectedIcon = Icons.Filled.CandlestickChart,
    unselectedIcon = Icons.Outlined.CandlestickChart,
  ),
  WATCHLISTS(
    route = BharatTradeRoutes.ROUTE_WATCHLISTS,
    label = "Watchlists",
    selectedIcon = Icons.Filled.Bookmarks,
    unselectedIcon = Icons.Outlined.Bookmarks,
  ),
  SEARCH(
    route = BharatTradeRoutes.ROUTE_SEARCH,
    label = "Search",
    selectedIcon = Icons.Filled.Search,
    unselectedIcon = Icons.Outlined.Search,
  ),
  PROVIDERS(
    route = BharatTradeRoutes.ROUTE_PROVIDERS,
    label = "Providers",
    selectedIcon = Icons.Filled.SettingsInputComponent,
    unselectedIcon = Icons.Outlined.SettingsInputComponent,
  ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BharatTradeApp(
  viewModel: MarketDataViewModel,
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: BharatTradeRoutes.ROUTE_MARKETS
  val isDetailRoute = currentRoute.startsWith("instrument_detail")

  val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
  val autoTickEnabled by viewModel.autoTickEnabled.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
  val overviewState by viewModel.marketOverviewState.collectAsStateWithLifecycle()
  val watchlists by viewModel.watchlists.collectAsStateWithLifecycle()
  val selectedWatchlistId by viewModel.selectedWatchlistId.collectAsStateWithLifecycle()
  val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
  val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
  val trackedIds by viewModel.allTrackedInstrumentIds.collectAsStateWithLifecycle()
  val detailState by viewModel.instrumentDetailState.collectAsStateWithLifecycle()
  val providers by viewModel.providers.collectAsStateWithLifecycle()
  val healthMap by viewModel.providerHealthMap.collectAsStateWithLifecycle()
  val cacheStats by viewModel.cacheStats.collectAsStateWithLifecycle()
  val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearSnackbar()
  }

  fun navigateTopLevel(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  fun openInstrument(instrumentId: String) {
    viewModel.openInstrumentDetail(instrumentId)
    navController.navigate(BharatTradeRoutes.instrumentDetail(instrumentId))
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 640.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        if (!isDetailRoute) {
          TopAppBar(
            title = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Column {
                  Text(
                    text = "BharatTrade AI",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Indian Market Intelligence · Phase 2",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            },
            actions = {
              DataSourceBadge(
                sourceType = overviewState.activeSourceType,
                modifier = Modifier.padding(end = 4.dp),
              )
              IconButton(
                onClick = viewModel::toggleDarkTheme,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("theme_toggle_button"),
              ) {
                Icon(
                  imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                  contentDescription =
                    if (isDarkTheme) "Switch to light theme" else "Switch to dark theme",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            },
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
              ),
          )
        }
      },
      bottomBar = {
        if (!useNavigationRail && !isDetailRoute) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("bottom_navigation_bar"),
          ) {
            TopDestination.entries.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                    modifier = Modifier.size(22.dp),
                  )
                },
                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("nav_item_${dest.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail && !isDetailRoute) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxHeight().testTag("side_navigation_rail"),
          ) {
            TopDestination.entries.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("rail_item_${dest.route}"),
              )
            }
          }
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = BharatTradeRoutes.ROUTE_MARKETS,
            modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp).fillMaxHeight(),
          ) {
            composable(BharatTradeRoutes.ROUTE_MARKETS) {
              MarketOverviewScreen(
                state = overviewState,
                trackedIds = trackedIds,
                autoTickEnabled = autoTickEnabled,
                onRefresh = viewModel::refreshQuotesManual,
                onToggleAutoTick = viewModel::toggleAutoTick,
                onInstrumentClick = ::openInstrument,
                onQuickToggleWatchlist = viewModel::quickToggleFirstWatchlist,
                onOpenSearch = { navigateTopLevel(BharatTradeRoutes.ROUTE_SEARCH) },
                onOpenProviders = { navigateTopLevel(BharatTradeRoutes.ROUTE_PROVIDERS) },
              )
            }

            composable(BharatTradeRoutes.ROUTE_WATCHLISTS) {
              WatchlistsScreen(
                watchlists = watchlists,
                selectedWatchlistId = selectedWatchlistId,
                onSelectWatchlist = viewModel::selectWatchlist,
                onCreateWatchlist = viewModel::createWatchlist,
                onDeleteWatchlist = viewModel::deleteWatchlist,
                onRemoveInstrument = { wlId, instId ->
                  viewModel.toggleWatchlistMembership(wlId, instId, currentlyPresent = true)
                },
                onInstrumentClick = ::openInstrument,
                onNavigateToSearch = { navigateTopLevel(BharatTradeRoutes.ROUTE_SEARCH) },
              )
            }

            composable(BharatTradeRoutes.ROUTE_SEARCH) {
              SearchScreen(
                filterState = searchFilter,
                results = searchResults,
                trackedIds = trackedIds,
                onQueryChange = viewModel::updateSearchQuery,
                onExchangeSelected = viewModel::updateExchangeFilter,
                onSegmentSelected = viewModel::updateSegmentFilter,
                onClearFilters = viewModel::clearSearchFilters,
                onInstrumentClick = ::openInstrument,
                onToggleWatchlist = viewModel::quickToggleFirstWatchlist,
              )
            }

            composable(BharatTradeRoutes.ROUTE_PROVIDERS) {
              ProvidersScreen(
                providers = providers,
                healthMap = healthMap,
                cacheStats = cacheStats,
                auditLogs = auditLogs,
                autoTickEnabled = autoTickEnabled,
                onToggleAutoTick = viewModel::toggleAutoTick,
                onSetPrimaryProvider = viewModel::setPrimaryProvider,
                onSaveCredentials = viewModel::saveProviderCredentials,
                onClearCredentials = viewModel::clearProviderCredentials,
                onRunHealthCheck = viewModel::runProviderHealthCheck,
                onPruneCandles = viewModel::pruneStaleCandles,
              )
            }

            composable(
              route = BharatTradeRoutes.ROUTE_INSTRUMENT_DETAIL,
              arguments = listOf(navArgument("instrumentId") { type = NavType.StringType }),
            ) { entry ->
              val encodedId = entry.arguments?.getString("instrumentId").orEmpty()
              val decodedId = Uri.decode(encodedId)
              LaunchedEffect(decodedId) {
                if (decodedId.isNotBlank() && detailState.instrumentId != decodedId) {
                  viewModel.openInstrumentDetail(decodedId)
                }
              }
              InstrumentDetailScreen(
                state = detailState,
                allWatchlists = watchlists,
                onBack = { navController.popBackStack() },
                onSelectTimeframe = viewModel::selectTimeframe,
                onSyncCandles = viewModel::syncActiveInstrumentCandles,
                onToggleWatchlistMembership = viewModel::toggleWatchlistMembership,
              )
            }
          }
        }
      }
    }
  }
}
