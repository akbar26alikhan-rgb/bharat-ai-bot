package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MarketDataRepository
import com.example.domain.market.AuditLogRecord
import com.example.domain.market.DataSourceType
import com.example.domain.market.Exchange
import com.example.domain.market.FreshnessEvaluator
import com.example.domain.market.InstrumentWithQuote
import com.example.domain.market.MarketCacheStats
import com.example.domain.market.MarketDataProviderConfig
import com.example.domain.market.MarketDataResult
import com.example.domain.market.MarketDepth
import com.example.domain.market.MarketSegment
import com.example.domain.market.OhlcvCandle
import com.example.domain.market.ProviderHealthStatus
import com.example.domain.market.Timeframe
import com.example.domain.market.WatchlistWithItems
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MarketOverviewUiState(
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val indices: List<InstrumentWithQuote> = emptyList(),
  val topGainers: List<InstrumentWithQuote> = emptyList(),
  val topLosers: List<InstrumentWithQuote> = emptyList(),
  val derivativesHighlights: List<InstrumentWithQuote> = emptyList(),
  val advancingCount: Int = 0,
  val decliningCount: Int = 0,
  val activeProviderName: String = "BharatTrade Market Simulator",
  val activeSourceType: DataSourceType = DataSourceType.SIMULATED,
  val lastUpdatedLabel: String = "Initializing…",
  val cacheStats: MarketCacheStats = MarketCacheStats(0, 0, 0, 0),
  val isCashMarketHours: Boolean = false,
)

data class SearchFilterState(
  val query: String = "",
  val selectedExchange: Exchange? = null,
  val selectedSegment: MarketSegment? = null,
)

data class InstrumentDetailUiState(
  val instrumentId: String? = null,
  val item: InstrumentWithQuote? = null,
  val selectedTimeframe: Timeframe = Timeframe.D1,
  val candles: List<OhlcvCandle> = emptyList(),
  val isLoadingCandles: Boolean = false,
  val marketDepth: MarketDepth? = null,
  val depthMessage: String? = null,
  val watchlistIds: Set<Long> = emptySet(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class MarketDataViewModel(
  private val repository: MarketDataRepository,
) : ViewModel() {

  private val _isDarkTheme = MutableStateFlow(true)
  val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

  private val _autoTickEnabled = MutableStateFlow(true)
  val autoTickEnabled: StateFlow<Boolean> = _autoTickEnabled.asStateFlow()

  private val _isRefreshing = MutableStateFlow(false)
  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _searchFilter = MutableStateFlow(SearchFilterState())
  val searchFilter: StateFlow<SearchFilterState> = _searchFilter.asStateFlow()

  private val _selectedWatchlistId = MutableStateFlow<Long?>(null)
  val selectedWatchlistId: StateFlow<Long?> = _selectedWatchlistId.asStateFlow()

  private val _selectedInstrumentId = MutableStateFlow<String?>(null)
  private val _selectedTimeframe = MutableStateFlow(Timeframe.D1)
  private val _isLoadingCandles = MutableStateFlow(false)
  private val _marketDepth = MutableStateFlow<MarketDepth?>(null)
  private val _depthMessage = MutableStateFlow<String?>(null)

  private val _providerHealthMap = MutableStateFlow<Map<String, ProviderHealthStatus>>(emptyMap())
  val providerHealthMap: StateFlow<Map<String, ProviderHealthStatus>> = _providerHealthMap.asStateFlow()

  val allInstruments: StateFlow<List<InstrumentWithQuote>> =
    repository
      .observeAllInstrumentsWithQuotes()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val providers: StateFlow<List<MarketDataProviderConfig>> =
    repository
      .observeProviders()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val cacheStats: StateFlow<MarketCacheStats> =
    repository
      .observeCacheStats()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MarketCacheStats(0, 0, 0, 0))

  val auditLogs: StateFlow<List<AuditLogRecord>> =
    repository
      .observeAuditLogs(limit = 35)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val watchlists: StateFlow<List<WatchlistWithItems>> =
    repository
      .observeWatchlistsWithItems()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val marketOverviewState: StateFlow<MarketOverviewUiState> =
    combine(
        allInstruments,
        providers,
        cacheStats,
        _isRefreshing,
      ) { items, providerList, stats, refreshing ->
        val primary = providerList.firstOrNull { it.isPrimary }
        val indices = items.filter { it.instrument.segment == MarketSegment.INDEX }
        val equities = items.filter { it.instrument.segment == MarketSegment.EQUITY && it.instrument.exchange == Exchange.NSE }
        val sortedByChange = equities.filter { it.quote != null }.sortedByDescending { it.quote!!.changePercent }
        val gainers = sortedByChange.take(6)
        val losers = sortedByChange.reversed().take(6)
        val derivatives =
          items.filter {
            it.instrument.segment == MarketSegment.FUTURES ||
              it.instrument.segment == MarketSegment.OPTIONS ||
              it.instrument.segment == MarketSegment.COMMODITY ||
              it.instrument.segment == MarketSegment.CURRENCY
          }
        val adv = equities.count { (it.quote?.change ?: 0.0) >= 0.0 }
        val dec = equities.count { (it.quote?.change ?: 0.0) < 0.0 }
        val latestTs = items.mapNotNull { it.quote?.timestampMs }.maxOrNull()

        MarketOverviewUiState(
          isLoading = items.isEmpty(),
          isRefreshing = refreshing,
          indices = indices,
          topGainers = gainers,
          topLosers = losers,
          derivativesHighlights = derivatives,
          advancingCount = adv,
          decliningCount = dec,
          activeProviderName = primary?.displayName ?: "BharatTrade Market Simulator",
          activeSourceType = primary?.sourceType ?: DataSourceType.SIMULATED,
          lastUpdatedLabel =
            if (latestTs != null) FreshnessEvaluator.formatIstTime(latestTs) else "Pending sync",
          cacheStats = stats,
          isCashMarketHours = FreshnessEvaluator.isIndianCashMarketSession(),
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MarketOverviewUiState())

  val searchResults: StateFlow<List<InstrumentWithQuote>> =
    _searchFilter
      .flatMapLatest { filter ->
        repository.searchInstrumentsWithQuotes(
          query = filter.query,
          exchange = filter.selectedExchange,
          segment = filter.selectedSegment,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val allTrackedInstrumentIds: StateFlow<Set<String>> =
    watchlists
      .combine(_selectedWatchlistId) { lists, _ ->
        lists.flatMap { wl -> wl.items.map { it.instrument.id } }.toSet()
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

  private val activeInstrumentFlow =
    _selectedInstrumentId.flatMapLatest { id ->
      if (id == null) flowOf(null) else repository.observeInstrumentWithQuote(id)
    }

  private val activeCandlesFlow =
    combine(_selectedInstrumentId, _selectedTimeframe) { id, tf -> id to tf }
      .flatMapLatest { (id, tf) ->
        if (id == null) flowOf(emptyList()) else repository.observeCandles(id, tf)
      }

  private val activeInstrumentWatchlistsFlow =
    _selectedInstrumentId.flatMapLatest { id ->
      if (id == null) flowOf(emptySet()) else repository.observeWatchlistIdsForInstrument(id)
    }

  val instrumentDetailState: StateFlow<InstrumentDetailUiState> =
    combine(
        combine(_selectedInstrumentId, activeInstrumentFlow, _selectedTimeframe) { id, item, tf ->
          Triple(id, item, tf)
        },
        combine(activeCandlesFlow, _isLoadingCandles, activeInstrumentWatchlistsFlow) { candles, loading, wlIds ->
          Triple(candles, loading, wlIds)
        },
        combine(_marketDepth, _depthMessage) { depth, msg -> depth to msg },
      ) { (id, item, tf), (candles, loading, wlIds), (depth, depthMsg) ->
        InstrumentDetailUiState(
          instrumentId = id,
          item = item,
          selectedTimeframe = tf,
          candles = candles,
          isLoadingCandles = loading,
          marketDepth = depth,
          depthMessage = depthMsg,
          watchlistIds = wlIds,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InstrumentDetailUiState())

  init {
    viewModelScope.launch {
      repository.initializeIfNeeded()
      val health = repository.checkProviderHealth("mock_indian_market")
      _providerHealthMap.value = mapOf(health.providerId to health)
    }
    startAutoTickLoop()
  }

  private fun startAutoTickLoop() {
    viewModelScope.launch {
      while (isActive) {
        delay(8_000L)
        if (_autoTickEnabled.value) {
          repository.refreshAllQuotes(trigger = "AUTO_TICK")
          _selectedInstrumentId.value?.let { id -> loadMarketDepth(id) }
        }
      }
    }
  }

  fun toggleDarkTheme() {
    _isDarkTheme.value = !_isDarkTheme.value
  }

  fun toggleAutoTick() {
    val next = !_autoTickEnabled.value
    _autoTickEnabled.value = next
    _snackbarMessage.value =
      if (next) "Simulated live tick feed resumed (8s interval)."
      else "Simulated live tick feed paused."
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun refreshQuotesManual() {
    viewModelScope.launch {
      _isRefreshing.value = true
      when (val result = repository.refreshAllQuotes(trigger = "MANUAL_REFRESH")) {
        is MarketDataResult.Success -> {
          _snackbarMessage.value =
            "Synced ${result.data} ${result.sourceType.badgeLabel.lowercase()} quotes."
        }
        is MarketDataResult.Error -> {
          _snackbarMessage.value = result.message
        }
      }
      _selectedInstrumentId.value?.let { id -> loadMarketDepth(id) }
      _isRefreshing.value = false
    }
  }

  fun updateSearchQuery(query: String) {
    _searchFilter.value = _searchFilter.value.copy(query = query)
  }

  fun updateExchangeFilter(exchange: Exchange?) {
    _searchFilter.value = _searchFilter.value.copy(selectedExchange = exchange)
  }

  fun updateSegmentFilter(segment: MarketSegment?) {
    _searchFilter.value = _searchFilter.value.copy(selectedSegment = segment)
  }

  fun clearSearchFilters() {
    _searchFilter.value = SearchFilterState()
  }

  fun selectWatchlist(watchlistId: Long) {
    _selectedWatchlistId.value = watchlistId
  }

  fun createWatchlist(name: String, description: String) {
    viewModelScope.launch {
      val result = repository.createWatchlist(name, description)
      result.onSuccess { newId ->
        _selectedWatchlistId.value = newId
        _snackbarMessage.value = "Created watchlist '${name.trim()}'."
      }
      result.onFailure { err ->
        _snackbarMessage.value = err.message ?: "Unable to create watchlist."
      }
    }
  }

  fun deleteWatchlist(watchlistId: Long) {
    viewModelScope.launch {
      val result = repository.deleteWatchlist(watchlistId)
      result.onSuccess {
        _selectedWatchlistId.value = null
        _snackbarMessage.value = "Deleted custom watchlist."
      }
      result.onFailure { err ->
        _snackbarMessage.value = err.message ?: "Cannot delete watchlist."
      }
    }
  }

  fun toggleWatchlistMembership(
    watchlistId: Long,
    instrumentId: String,
    currentlyPresent: Boolean,
  ) {
    viewModelScope.launch {
      repository.toggleInstrumentInWatchlist(watchlistId, instrumentId, currentlyPresent)
    }
  }

  fun quickToggleFirstWatchlist(instrumentId: String) {
    viewModelScope.launch {
      val lists = watchlists.value
      val target =
        lists.firstOrNull { it.watchlist.id == _selectedWatchlistId.value } ?: lists.firstOrNull()
          ?: return@launch
      val isInList = target.items.any { it.instrument.id == instrumentId }
      repository.toggleInstrumentInWatchlist(target.watchlist.id, instrumentId, isInList)
      _snackbarMessage.value =
        if (isInList) "Removed from ${target.watchlist.name}."
        else "Added to ${target.watchlist.name}."
    }
  }

  fun openInstrumentDetail(instrumentId: String) {
    _selectedInstrumentId.value = instrumentId
    _marketDepth.value = null
    _depthMessage.value = null
    loadCandles(instrumentId, _selectedTimeframe.value, forceRefresh = false)
    loadMarketDepth(instrumentId)
  }

  fun selectTimeframe(timeframe: Timeframe) {
    _selectedTimeframe.value = timeframe
    _selectedInstrumentId.value?.let { id ->
      loadCandles(id, timeframe, forceRefresh = false)
    }
  }

  fun syncActiveInstrumentCandles() {
    val id = _selectedInstrumentId.value ?: return
    loadCandles(id, _selectedTimeframe.value, forceRefresh = true)
    loadMarketDepth(id)
  }

  private fun loadCandles(instrumentId: String, timeframe: Timeframe, forceRefresh: Boolean) {
    viewModelScope.launch {
      _isLoadingCandles.value = true
      val result = repository.ensureCandlesLoaded(instrumentId, timeframe, forceRefresh)
      if (result is MarketDataResult.Error) {
        _snackbarMessage.value = result.message
      } else if (forceRefresh && result is MarketDataResult.Success) {
        _snackbarMessage.value =
          "Cached ${result.data.size} ${timeframe.displayLabel} candles (${result.sourceType.badgeLabel})."
      }
      _isLoadingCandles.value = false
    }
  }

  private fun loadMarketDepth(instrumentId: String) {
    viewModelScope.launch {
      when (val result = repository.fetchMarketDepth(instrumentId)) {
        is MarketDataResult.Success -> {
          _marketDepth.value = result.data
          _depthMessage.value = null
        }
        is MarketDataResult.Error -> {
          _marketDepth.value = null
          _depthMessage.value = result.message
        }
      }
    }
  }

  fun setPrimaryProvider(providerId: String) {
    viewModelScope.launch {
      val result = repository.setPrimaryProvider(providerId)
      result.onSuccess { msg -> _snackbarMessage.value = msg }
      result.onFailure { err -> _snackbarMessage.value = err.message ?: "Provider switch failed." }
    }
  }

  fun saveProviderCredentials(providerId: String, apiKey: String, accessToken: String) {
    viewModelScope.launch {
      val result = repository.saveProviderCredentials(providerId, apiKey, accessToken)
      result.onSuccess {
        _snackbarMessage.value = "Encrypted credentials saved to Android Keystore."
        runProviderHealthCheck(providerId)
      }
      result.onFailure { err ->
        _snackbarMessage.value = err.message ?: "Failed to save credentials."
      }
    }
  }

  fun clearProviderCredentials(providerId: String) {
    viewModelScope.launch {
      repository.clearProviderCredentials(providerId)
      _snackbarMessage.value = "Credentials removed from Android Keystore."
      runProviderHealthCheck(providerId)
    }
  }

  fun updateProviderLimits(providerId: String, rateLimitPerMinute: Int, cacheTtlSeconds: Int) {
    viewModelScope.launch {
      repository.updateProviderLimits(providerId, rateLimitPerMinute, cacheTtlSeconds)
      _snackbarMessage.value = "Updated rate limit & cache TTL."
    }
  }

  fun runProviderHealthCheck(providerId: String) {
    viewModelScope.launch {
      val health = repository.checkProviderHealth(providerId)
      _providerHealthMap.value = _providerHealthMap.value + (providerId to health)
    }
  }

  fun pruneStaleCandles() {
    viewModelScope.launch {
      val count = repository.pruneStaleCandles(retentionDays = 90)
      _snackbarMessage.value = "Retention policy applied: pruned $count expired candles."
    }
  }

  companion object {
    fun factory(repository: MarketDataRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return MarketDataViewModel(repository) as T
        }
      }
  }
}
