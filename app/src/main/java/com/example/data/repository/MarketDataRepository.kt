package com.example.data.repository

import com.example.data.local.AuditLogDao
import com.example.data.local.AuditLogEntity
import com.example.data.local.HistoricalCandleDao
import com.example.data.local.InstrumentDao
import com.example.data.local.ProviderConfigDao
import com.example.data.local.QuoteDao
import com.example.data.local.WatchlistDao
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistItemCrossRef
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.provider.IndianMarketCatalog
import com.example.data.security.ProviderCredentials
import com.example.data.security.SecureCredentialStore
import com.example.domain.market.AuditLogRecord
import com.example.domain.market.Exchange
import com.example.domain.market.FreshnessEvaluator
import com.example.domain.market.Instrument
import com.example.domain.market.InstrumentWithQuote
import com.example.domain.market.MarketCacheStats
import com.example.domain.market.MarketDataErrorCode
import com.example.domain.market.MarketDataProvider
import com.example.domain.market.MarketDataProviderConfig
import com.example.domain.market.MarketDataResult
import com.example.domain.market.MarketDepth
import com.example.domain.market.MarketSegment
import com.example.domain.market.OhlcvCandle
import com.example.domain.market.ProviderHealthStatus
import com.example.domain.market.RetryPolicy
import com.example.domain.market.Timeframe
import com.example.domain.market.WatchlistWithItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MarketDataRepository(
  private val instrumentDao: InstrumentDao,
  private val quoteDao: QuoteDao,
  private val historicalCandleDao: HistoricalCandleDao,
  private val watchlistDao: WatchlistDao,
  private val providerConfigDao: ProviderConfigDao,
  private val auditLogDao: AuditLogDao,
  private val simulatorProvider: MarketDataProvider,
  private val credentialStore: SecureCredentialStore,
  private val retryPolicy: RetryPolicy = RetryPolicy(),
  private val clock: () -> Long = { System.currentTimeMillis() },
) {
  private val initMutex = Mutex()
  @Volatile private var initialized = false

  suspend fun initializeIfNeeded() {
    if (initialized) return
    initMutex.withLock {
      if (initialized) return
      val now = clock()

      if (providerConfigDao.getProviderCount() == 0) {
        providerConfigDao.upsertAll(IndianMarketCatalog.defaultProviderConfigs().map { it.toEntity() })
      }

      if (instrumentDao.getInstrumentCount() == 0) {
        when (val masterResult = retryPolicy.execute { simulatorProvider.fetchInstrumentMaster() }) {
          is MarketDataResult.Success -> {
            instrumentDao.upsertAll(masterResult.data.map { it.toEntity() })
            recordAudit(
              category = "MARKET_DATA",
              action = "SEED_INSTRUMENT_MASTER",
              details = "Loaded ${masterResult.data.size} Indian market instruments from ${masterResult.providerId} (${masterResult.sourceType.badgeLabel}).",
            )
          }
          is MarketDataResult.Error -> {
            recordAudit(
              category = "MARKET_DATA",
              action = "SEED_INSTRUMENT_MASTER_FAILED",
              details = masterResult.message,
              severity = "WARN",
            )
          }
        }
      }

      if (watchlistDao.getAllWatchlists().isEmpty()) {
        seedDefaultWatchlists(now)
      }

      // Seed initial simulated quotes and flagship daily OHLCV candles if not present
      val instruments = instrumentDao.getAllInstruments().map { it.toDomain() }
      if (instruments.isNotEmpty()) {
        refreshQuotesInternal(instruments, trigger = "INITIAL_BOOTSTRAP")
        val flagshipIds = listOf("IDX:NIFTY50", "IDX:BANKNIFTY", "NSE:RELIANCE", "NSE:TCS", "NSE:HDFCBANK")
        instruments
          .filter { it.id in flagshipIds }
          .forEach { inst ->
            if (historicalCandleDao.getCandles(inst.id, Timeframe.D1.name).isEmpty()) {
              fetchAndPersistCandles(inst, Timeframe.D1, limit = 60)
            }
          }
      }

      initialized = true
    }
  }

  private suspend fun seedDefaultWatchlists(nowMs: Long) {
    val coreId =
      watchlistDao.insertWatchlist(
        WatchlistEntity(
          name = "NIFTY Core",
          description = "Large-cap NSE bluechips & leaders",
          isDefault = true,
          sortOrder = 0,
          createdAtMs = nowMs,
        )
      )
    val bankingId =
      watchlistDao.insertWatchlist(
        WatchlistEntity(
          name = "Banking & Fin",
          description = "Banks, NBFCs & financial benchmarks",
          isDefault = true,
          sortOrder = 1,
          createdAtMs = nowMs,
        )
      )
    val derivativesId =
      watchlistDao.insertWatchlist(
        WatchlistEntity(
          name = "Indices & F&O",
          description = "Benchmark indices, NFO futures/options & MCX",
          isDefault = true,
          sortOrder = 2,
          createdAtMs = nowMs,
        )
      )

    val coreSymbols = listOf("NSE:RELIANCE", "NSE:TCS", "NSE:INFY", "NSE:BHARTIARTL", "NSE:ITC", "NSE:LT", "NSE:HAL")
    val bankingSymbols = listOf("IDX:BANKNIFTY", "IDX:FINNIFTY", "NSE:HDFCBANK", "NSE:ICICIBANK", "NSE:SBIN", "NSE:BAJFINANCE")
    val fnoSymbols = listOf("IDX:NIFTY50", "IDX:SENSEX", "NFO:NIFTY_FUT", "NFO:BANKNIFTY_FUT", "NFO:NIFTY24400CE", "MCX:GOLDM_FUT", "CDS:USDINR_FUT")

    val allIds = instrumentDao.getAllInstruments().map { it.id }.toSet()
    val crossRefs = buildList {
      coreSymbols.filter { it in allIds }.forEachIndexed { idx, id ->
        add(WatchlistItemCrossRef(coreId, id, nowMs, idx))
      }
      bankingSymbols.filter { it in allIds }.forEachIndexed { idx, id ->
        add(WatchlistItemCrossRef(bankingId, id, nowMs, idx))
      }
      fnoSymbols.filter { it in allIds }.forEachIndexed { idx, id ->
        add(WatchlistItemCrossRef(derivativesId, id, nowMs, idx))
      }
    }
    watchlistDao.addInstrumentsToWatchlist(crossRefs)
  }

  fun observeAllInstrumentsWithQuotes(): Flow<List<InstrumentWithQuote>> {
    return combine(
      instrumentDao.observeAllInstruments(),
      quoteDao.observeAllQuotes(),
      providerConfigDao.observeAllProviders(),
    ) { instruments, quotes, providers ->
      val ttl = providers.firstOrNull { it.isPrimary }?.cacheTtlSeconds ?: 30
      val quoteMap = quotes.associateBy { it.instrumentId }
      val now = clock()
      instruments.map { entity ->
        val quote = quoteMap[entity.id]?.toDomain()
        InstrumentWithQuote(
          instrument = entity.toDomain(),
          quote = quote,
          freshnessStatus = FreshnessEvaluator.evaluate(quote?.timestampMs, quote?.sourceType, now, ttl),
          freshnessAgeLabel = FreshnessEvaluator.formatRelativeAge(quote?.timestampMs, now),
        )
      }
    }
  }

  fun searchInstrumentsWithQuotes(
    query: String,
    exchange: Exchange?,
    segment: MarketSegment?,
  ): Flow<List<InstrumentWithQuote>> {
    return combine(
      instrumentDao.searchInstruments(
        query = query.trim(),
        exchange = exchange?.name,
        segment = segment?.name,
      ),
      quoteDao.observeAllQuotes(),
      providerConfigDao.observeAllProviders(),
    ) { instruments, quotes, providers ->
      val ttl = providers.firstOrNull { it.isPrimary }?.cacheTtlSeconds ?: 30
      val quoteMap = quotes.associateBy { it.instrumentId }
      val now = clock()
      instruments.map { entity ->
        val quote = quoteMap[entity.id]?.toDomain()
        InstrumentWithQuote(
          instrument = entity.toDomain(),
          quote = quote,
          freshnessStatus = FreshnessEvaluator.evaluate(quote?.timestampMs, quote?.sourceType, now, ttl),
          freshnessAgeLabel = FreshnessEvaluator.formatRelativeAge(quote?.timestampMs, now),
        )
      }
    }
  }

  fun observeWatchlistsWithItems(): Flow<List<WatchlistWithItems>> {
    return combine(
      watchlistDao.observeAllWatchlists(),
      watchlistDao.observeAllWatchlistItems(),
      observeAllInstrumentsWithQuotes(),
    ) { watchlists, crossRefs, instrumentsWithQuotes ->
      val itemById = instrumentsWithQuotes.associateBy { it.instrument.id }
      val refsByWatchlist = crossRefs.groupBy { it.watchlistId }
      watchlists.map { wl ->
        val items =
          refsByWatchlist[wl.id]
            .orEmpty()
            .sortedBy { it.sortOrder }
            .mapNotNull { itemById[it.instrumentId] }
        WatchlistWithItems(watchlist = wl.toDomain(), items = items)
      }
    }
  }

  fun observeInstrumentWithQuote(instrumentId: String): Flow<InstrumentWithQuote?> {
    return combine(
      instrumentDao.observeInstrumentById(instrumentId),
      quoteDao.observeQuote(instrumentId),
      providerConfigDao.observeAllProviders(),
    ) { entity, quoteEntity, providers ->
      if (entity == null) return@combine null
      val ttl = providers.firstOrNull { it.isPrimary }?.cacheTtlSeconds ?: 30
      val quote = quoteEntity?.toDomain()
      val now = clock()
      InstrumentWithQuote(
        instrument = entity.toDomain(),
        quote = quote,
        freshnessStatus = FreshnessEvaluator.evaluate(quote?.timestampMs, quote?.sourceType, now, ttl),
        freshnessAgeLabel = FreshnessEvaluator.formatRelativeAge(quote?.timestampMs, now),
      )
    }
  }

  fun observeCandles(instrumentId: String, timeframe: Timeframe): Flow<List<OhlcvCandle>> {
    return historicalCandleDao.observeCandles(instrumentId, timeframe.name).map { list ->
      list.map { it.toDomain() }
    }
  }

  fun observeWatchlistIdsForInstrument(instrumentId: String): Flow<Set<Long>> {
    return watchlistDao.observeWatchlistIdsForInstrument(instrumentId).map { it.toSet() }
  }

  fun observeProviders(): Flow<List<MarketDataProviderConfig>> {
    return combine(
      providerConfigDao.observeAllProviders(),
      credentialStore.configuredProviders,
    ) { entities, configuredSet ->
      entities.map { entity ->
        entity.toDomain(
          hasCredentialsConfigured = !entity.requiresCredentials || configuredSet.contains(entity.id)
        )
      }
    }
  }

  fun observeCacheStats(): Flow<MarketCacheStats> {
    return combine(
      instrumentDao.observeInstrumentCount(),
      quoteDao.observeQuoteCount(),
      historicalCandleDao.observeCandleCount(),
      watchlistDao.observeWatchlistCount(),
    ) { instruments, quotes, candles, watchlists ->
      MarketCacheStats(
        instrumentCount = instruments,
        quoteCount = quotes,
        candleCount = candles,
        watchlistCount = watchlists,
      )
    }
  }

  fun observeAuditLogs(limit: Int = 40): Flow<List<AuditLogRecord>> {
    return auditLogDao.observeRecentLogs(limit).map { list -> list.map { it.toDomain() } }
  }

  suspend fun refreshAllQuotes(trigger: String = "MANUAL_REFRESH"): MarketDataResult<Int> {
    val instruments = instrumentDao.getAllInstruments().map { it.toDomain() }
    if (instruments.isEmpty()) {
      return MarketDataResult.Error(
        code = MarketDataErrorCode.INSTRUMENT_NOT_FOUND,
        message = "Instrument master is empty.",
      )
    }
    return refreshQuotesInternal(instruments, trigger)
  }

  private suspend fun refreshQuotesInternal(
    instruments: List<Instrument>,
    trigger: String,
  ): MarketDataResult<Int> {
    return when (val result = retryPolicy.execute { simulatorProvider.fetchQuotes(instruments) }) {
      is MarketDataResult.Success -> {
        quoteDao.upsertAll(result.data.map { it.toEntity() })
        if (trigger != "AUTO_TICK") {
          recordAudit(
            category = "QUOTES",
            action = "REFRESH_QUOTES",
            details = "Updated ${result.data.size} quotes via ${result.providerId} (${result.sourceType.badgeLabel}) [$trigger].",
          )
        }
        MarketDataResult.Success(
          data = result.data.size,
          sourceType = result.sourceType,
          fetchedAtMs = result.fetchedAtMs,
          providerId = result.providerId,
        )
      }
      is MarketDataResult.Error -> {
        recordAudit(
          category = "QUOTES",
          action = "REFRESH_QUOTES_ERROR",
          details = "${result.code}: ${result.message}",
          severity = "WARN",
        )
        result
      }
    }
  }

  suspend fun ensureCandlesLoaded(
    instrumentId: String,
    timeframe: Timeframe,
    forceRefresh: Boolean = false,
  ): MarketDataResult<List<OhlcvCandle>> {
    val existing = historicalCandleDao.getCandles(instrumentId, timeframe.name)
    if (existing.isNotEmpty() && !forceRefresh) {
      val domain = existing.map { it.toDomain() }
      return MarketDataResult.Success(
        data = domain,
        sourceType = domain.last().sourceType,
        fetchedAtMs = domain.last().timestampMs,
        providerId = domain.last().providerId,
        isFromCache = true,
      )
    }
    val instrument = instrumentDao.getInstrumentById(instrumentId)?.toDomain()
      ?: return MarketDataResult.Error(
        code = MarketDataErrorCode.INSTRUMENT_NOT_FOUND,
        message = "Instrument $instrumentId not found.",
      )
    return fetchAndPersistCandles(instrument, timeframe, limit = 60)
  }

  private suspend fun fetchAndPersistCandles(
    instrument: Instrument,
    timeframe: Timeframe,
    limit: Int,
  ): MarketDataResult<List<OhlcvCandle>> {
    return when (
      val result =
        retryPolicy.execute { simulatorProvider.fetchHistoricalCandles(instrument, timeframe, limit) }
    ) {
      is MarketDataResult.Success -> {
        val validCandles = result.data.filter { it.isValid() }
        historicalCandleDao.clearCandlesForSeries(instrument.id, timeframe.name)
        historicalCandleDao.upsertAll(validCandles.map { it.toEntity() })
        recordAudit(
          category = "OHLCV",
          action = "SYNC_CANDLES",
          details = "Cached ${validCandles.size} ${timeframe.displayLabel} candles for ${instrument.symbol} (${result.sourceType.badgeLabel}).",
        )
        MarketDataResult.Success(
          data = validCandles,
          sourceType = result.sourceType,
          fetchedAtMs = result.fetchedAtMs,
          providerId = result.providerId,
        )
      }
      is MarketDataResult.Error -> result
    }
  }

  suspend fun fetchMarketDepth(instrumentId: String): MarketDataResult<MarketDepth> {
    val instrument = instrumentDao.getInstrumentById(instrumentId)?.toDomain()
      ?: return MarketDataResult.Error(
        code = MarketDataErrorCode.INSTRUMENT_NOT_FOUND,
        message = "Instrument $instrumentId not found.",
      )
    return retryPolicy.execute { simulatorProvider.fetchMarketDepth(instrument) }
  }

  suspend fun createWatchlist(name: String, description: String): Result<Long> {
    val trimmed = name.trim()
    if (trimmed.length < 2 || trimmed.length > 32) {
      return Result.failure(IllegalArgumentException("Watchlist name must be 2–32 characters."))
    }
    val existing = watchlistDao.getAllWatchlists()
    if (existing.any { it.name.equals(trimmed, ignoreCase = true) }) {
      return Result.failure(IllegalArgumentException("A watchlist named '$trimmed' already exists."))
    }
    val id =
      watchlistDao.insertWatchlist(
        WatchlistEntity(
          name = trimmed,
          description = description.trim().ifBlank { "Custom user watchlist" },
          isDefault = false,
          sortOrder = existing.size,
          createdAtMs = clock(),
        )
      )
    recordAudit(
      category = "WATCHLIST",
      action = "CREATE_WATCHLIST",
      details = "Created custom watchlist '$trimmed' (id=$id).",
    )
    return Result.success(id)
  }

  suspend fun deleteWatchlist(watchlistId: Long): Result<Unit> {
    val deleted = watchlistDao.deleteCustomWatchlist(watchlistId)
    return if (deleted > 0) {
      recordAudit(
        category = "WATCHLIST",
        action = "DELETE_WATCHLIST",
        details = "Deleted custom watchlist id=$watchlistId.",
      )
      Result.success(Unit)
    } else {
      Result.failure(IllegalStateException("Default watchlists cannot be deleted."))
    }
  }

  suspend fun toggleInstrumentInWatchlist(
    watchlistId: Long,
    instrumentId: String,
    isCurrentlyInWatchlist: Boolean,
  ) {
    if (isCurrentlyInWatchlist) {
      watchlistDao.removeInstrumentFromWatchlist(watchlistId, instrumentId)
      recordAudit(
        category = "WATCHLIST",
        action = "REMOVE_INSTRUMENT",
        details = "Removed $instrumentId from watchlist #$watchlistId.",
      )
    } else {
      watchlistDao.addInstrumentToWatchlist(
        WatchlistItemCrossRef(
          watchlistId = watchlistId,
          instrumentId = instrumentId,
          addedAtMs = clock(),
          sortOrder = 999,
        )
      )
      recordAudit(
        category = "WATCHLIST",
        action = "ADD_INSTRUMENT",
        details = "Added $instrumentId to watchlist #$watchlistId.",
      )
    }
  }

  suspend fun setPrimaryProvider(providerId: String): Result<String> {
    val config = providerConfigDao.getProviderById(providerId)
      ?: return Result.failure(IllegalArgumentException("Unknown provider: $providerId"))
    if (config.requiresCredentials && !credentialStore.hasCredentials(providerId)) {
      return Result.failure(
        IllegalStateException(
          "Configure encrypted API credentials for ${config.displayName} before activating."
        )
      )
    }
    providerConfigDao.setPrimaryProvider(providerId)
    val note =
      if (providerId == IndianMarketCatalog.MOCK_PROVIDER_ID) {
        "Switched active feed to ${config.displayName} (Simulated)."
      } else {
        "${config.displayName} selected as primary target. Simulator remains active fallback until authorized live feed session is verified."
      }
    recordAudit(
      category = "PROVIDER",
      action = "SET_PRIMARY_PROVIDER",
      details = note,
    )
    return Result.success(note)
  }

  suspend fun saveProviderCredentials(
    providerId: String,
    apiKey: String,
    accessToken: String,
  ): Result<Unit> {
    if (apiKey.trim().length < 6) {
      return Result.failure(IllegalArgumentException("API key must be at least 6 characters."))
    }
    return runCatching {
        credentialStore.saveCredentials(
          providerId = providerId,
          credentials = ProviderCredentials(apiKey = apiKey.trim(), accessToken = accessToken.trim()),
        )
        recordAudit(
          category = "SECURITY",
          action = "STORE_CREDENTIALS",
          details = "Encrypted API credentials saved in Android Keystore for provider '$providerId'. Secret values redacted.",
        )
      }
  }

  suspend fun clearProviderCredentials(providerId: String) {
    credentialStore.clearCredentials(providerId)
    val primary = providerConfigDao.getPrimaryProvider()
    if (primary?.id == providerId && primary.requiresCredentials) {
      providerConfigDao.setPrimaryProvider(IndianMarketCatalog.MOCK_PROVIDER_ID)
    }
    recordAudit(
      category = "SECURITY",
      action = "CLEAR_CREDENTIALS",
      details = "Cleared encrypted credentials for provider '$providerId'.",
    )
  }

  suspend fun updateProviderLimits(
    providerId: String,
    rateLimitPerMinute: Int,
    cacheTtlSeconds: Int,
  ) {
    val safeRate = rateLimitPerMinute.coerceIn(10, 600)
    val safeTtl = cacheTtlSeconds.coerceIn(5, 3600)
    providerConfigDao.updateLimits(providerId, safeRate, safeTtl)
    recordAudit(
      category = "PROVIDER",
      action = "UPDATE_LIMITS",
      details = "Updated $providerId: rateLimit=$safeRate/min, cacheTtl=${safeTtl}s.",
    )
  }

  suspend fun pruneStaleCandles(retentionDays: Int = 90): Int {
    val cutoff = clock() - retentionDays.coerceAtLeast(1) * 86_400_000L
    val removed = historicalCandleDao.pruneCandlesOlderThan(cutoff)
    recordAudit(
      category = "RETENTION",
      action = "PRUNE_OHLCV_CACHE",
      details = "Pruned $removed historical candles older than $retentionDays days.",
    )
    return removed
  }

  suspend fun checkProviderHealth(providerId: String): ProviderHealthStatus {
    return if (providerId == IndianMarketCatalog.MOCK_PROVIDER_ID) {
      simulatorProvider.checkHealth()
    } else {
      val hasCreds = credentialStore.hasCredentials(providerId)
      ProviderHealthStatus(
        providerId = providerId,
        isHealthy = false,
        latencyMs = 0L,
        message =
          if (hasCreds) {
            "Credentials encrypted in Keystore. Live exchange adapter activation scheduled after broker OAuth verification."
          } else {
            "Not configured — add official API credentials to enable live adapter checks."
          },
        checkedAtMs = clock(),
      )
    }
  }

  private suspend fun recordAudit(
    category: String,
    action: String,
    details: String,
    severity: String = "INFO",
  ) {
    auditLogDao.insertLog(
      AuditLogEntity(
        timestampMs = clock(),
        category = category,
        action = action,
        actor = "SYSTEM",
        details = details,
        severity = severity,
      )
    )
  }
}
