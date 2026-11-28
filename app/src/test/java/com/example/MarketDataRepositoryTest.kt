package com.example

import com.example.data.local.AuditLogDao
import com.example.data.local.AuditLogEntity
import com.example.data.local.HistoricalCandleDao
import com.example.data.local.HistoricalCandleEntity
import com.example.data.local.InstrumentDao
import com.example.data.local.InstrumentEntity
import com.example.data.local.ProviderConfigDao
import com.example.data.local.ProviderConfigEntity
import com.example.data.local.QuoteDao
import com.example.data.local.QuoteEntity
import com.example.data.local.WatchlistDao
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistItemCrossRef
import com.example.data.provider.IndianMarketCatalog
import com.example.data.provider.MockIndianMarketDataProvider
import com.example.data.repository.MarketDataRepository
import com.example.data.security.InMemoryCredentialStore
import com.example.domain.market.DataSourceType
import com.example.domain.market.Exchange
import com.example.domain.market.MarketDataResult
import com.example.domain.market.MarketSegment
import com.example.domain.market.Timeframe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Deterministic, offline JVM integration tests for [MarketDataRepository]
 * using faithful in-memory implementations of all Room DAOs and [InMemoryCredentialStore].
 */
class MarketDataRepositoryTest {
  private lateinit var credentialStore: InMemoryCredentialStore
  private lateinit var repository: MarketDataRepository
  private var fakeClockMs = 1_764_300_000_000L

  @Before
  fun setUp() {
    credentialStore = InMemoryCredentialStore()
    repository =
      MarketDataRepository(
        instrumentDao = FakeInstrumentDao(),
        quoteDao = FakeQuoteDao(),
        historicalCandleDao = FakeHistoricalCandleDao(),
        watchlistDao = FakeWatchlistDao(),
        providerConfigDao = FakeProviderConfigDao(),
        auditLogDao = FakeAuditLogDao(),
        simulatorProvider = MockIndianMarketDataProvider(clock = { fakeClockMs }),
        credentialStore = credentialStore,
        clock = { fakeClockMs },
      )
  }

  @Test
  fun initializeSeedsInstrumentsWatchlistsProvidersQuotesAndCandles() = runTest {
    repository.initializeIfNeeded()

    val stats = repository.observeCacheStats().first()
    assertEquals(IndianMarketCatalog.seeds.size, stats.instrumentCount)
    assertEquals(IndianMarketCatalog.seeds.size, stats.quoteCount)
    assertTrue("Expected default watchlists to be seeded", stats.watchlistCount >= 3)
    assertTrue("Expected flagship OHLCV candles to be seeded", stats.candleCount >= 60)

    val providers = repository.observeProviders().first()
    val primary = providers.firstOrNull { it.isPrimary }
    assertEquals(IndianMarketCatalog.MOCK_PROVIDER_ID, primary?.id)
    assertEquals(DataSourceType.SIMULATED, primary?.sourceType)

    val auditLogs = repository.observeAuditLogs().first()
    assertTrue("Bootstrap should record audit trail entries", auditLogs.isNotEmpty())
  }

  @Test
  fun searchFiltersAcrossNseBseIsinAndSegments() = runTest {
    repository.initializeIfNeeded()

    val byIsin = repository.searchInstrumentsWithQuotes("INE002A01018", null, null).first()
    assertEquals(2, byIsin.size)
    assertEquals(setOf(Exchange.NSE, Exchange.BSE), byIsin.map { it.instrument.exchange }.toSet())

    val bseOnly =
      repository.searchInstrumentsWithQuotes("RELIANCE", Exchange.BSE, MarketSegment.EQUITY).first()
    assertEquals(1, bseOnly.size)
    assertEquals("BSE:500325", bseOnly.first().instrument.id)

    val commodities = repository.searchInstrumentsWithQuotes("", null, MarketSegment.COMMODITY).first()
    assertTrue(commodities.isNotEmpty())
    assertTrue(commodities.all { it.instrument.exchange == Exchange.MCX })
  }

  @Test
  fun customWatchlistsCanBeCreatedPopulatedAndDeletedWhileDefaultIsProtected() = runTest {
    repository.initializeIfNeeded()

    val initialLists = repository.observeWatchlistsWithItems().first()
    val defaultId = initialLists.first { it.watchlist.isDefault }.watchlist.id
    assertTrue(repository.deleteWatchlist(defaultId).isFailure)

    val createdId = repository.createWatchlist("IT Leaders", "NSE IT pack").getOrThrow()
    repository.toggleInstrumentInWatchlist(createdId, "NSE:TCS", isCurrentlyInWatchlist = false)
    repository.toggleInstrumentInWatchlist(createdId, "NSE:INFY", isCurrentlyInWatchlist = false)

    val updated = repository.observeWatchlistsWithItems().first().first { it.watchlist.id == createdId }
    assertEquals(2, updated.items.size)
    assertEquals(setOf("NSE:TCS", "NSE:INFY"), updated.items.map { it.instrument.id }.toSet())

    assertTrue(repository.deleteWatchlist(createdId).isSuccess)
    val afterDelete = repository.observeWatchlistsWithItems().first()
    assertFalse(afterDelete.any { it.watchlist.id == createdId })
  }

  @Test
  fun historicalCandlesPersistAndRespectRetentionPolicy() = runTest {
    repository.initializeIfNeeded()

    val res = repository.ensureCandlesLoaded("NSE:INFY", Timeframe.H1, forceRefresh = true)
    assertTrue(res is MarketDataResult.Success)

    val persisted = repository.observeCandles("NSE:INFY", Timeframe.H1).first()
    assertEquals(60, persisted.size)
    assertTrue(persisted.all { it.isValid() && it.sourceType == DataSourceType.SIMULATED })

    fakeClockMs += 200L * 86_400_000L
    val pruned = repository.pruneStaleCandles(retentionDays = 90)
    assertTrue("Expected aged candles to be pruned", pruned >= 60)
  }

  @Test
  fun credentialedProviderRequiresKeystoreCredentialsBeforeActivation() = runTest {
    repository.initializeIfNeeded()

    val failedActivation = repository.setPrimaryProvider("zerodha_kite")
    assertTrue(failedActivation.isFailure)

    assertTrue(repository.saveProviderCredentials("zerodha_kite", "kite_demo_key_123", "tok_456").isSuccess)
    assertTrue(credentialStore.hasCredentials("zerodha_kite"))
    assertTrue(repository.setPrimaryProvider("zerodha_kite").isSuccess)

    repository.clearProviderCredentials("zerodha_kite")
    assertFalse(credentialStore.hasCredentials("zerodha_kite"))
    val primaryAfterClear = repository.observeProviders().first().first { it.isPrimary }
    assertEquals(IndianMarketCatalog.MOCK_PROVIDER_ID, primaryAfterClear.id)
  }
}

private class FakeInstrumentDao : InstrumentDao {
  private val state = MutableStateFlow<Map<String, InstrumentEntity>>(emptyMap())

  override fun observeAllInstruments(): Flow<List<InstrumentEntity>> =
    state.map { map -> map.values.sortedWith(compareBy({ it.segment }, { it.symbol })) }

  override suspend fun getAllInstruments(): List<InstrumentEntity> =
    state.value.values.sortedWith(compareBy({ it.segment }, { it.symbol }))

  override fun observeInstrumentById(id: String): Flow<InstrumentEntity?> = state.map { it[id] }

  override suspend fun getInstrumentById(id: String): InstrumentEntity? = state.value[id]

  override fun searchInstruments(
    query: String,
    exchange: String?,
    segment: String?,
    limit: Int,
  ): Flow<List<InstrumentEntity>> =
    state.map { map ->
      map.values
        .filter { entity ->
          (exchange == null || entity.exchange == exchange) &&
            (segment == null || entity.segment == segment) &&
            (query.isEmpty() ||
              entity.symbol.contains(query, ignoreCase = true) ||
              entity.tradingSymbol.contains(query, ignoreCase = true) ||
              entity.name.contains(query, ignoreCase = true) ||
              entity.sector.contains(query, ignoreCase = true) ||
              (entity.isin?.contains(query, ignoreCase = true) == true))
        }
        .sortedBy { it.symbol }
        .take(limit)
    }

  override suspend fun upsertAll(instruments: List<InstrumentEntity>) {
    val next = state.value.toMutableMap()
    instruments.forEach { next[it.id] = it }
    state.value = next
  }

  override fun observeInstrumentCount(): Flow<Int> = state.map { it.size }

  override suspend fun getInstrumentCount(): Int = state.value.size
}

private class FakeQuoteDao : QuoteDao {
  private val state = MutableStateFlow<Map<String, QuoteEntity>>(emptyMap())

  override fun observeAllQuotes(): Flow<List<QuoteEntity>> = state.map { it.values.toList() }

  override fun observeQuote(instrumentId: String): Flow<QuoteEntity?> = state.map { it[instrumentId] }

  override suspend fun getQuote(instrumentId: String): QuoteEntity? = state.value[instrumentId]

  override suspend fun upsertAll(quotes: List<QuoteEntity>) {
    val next = state.value.toMutableMap()
    quotes.forEach { next[it.instrumentId] = it }
    state.value = next
  }

  override suspend fun upsert(quote: QuoteEntity) {
    state.value = state.value + (quote.instrumentId to quote)
  }

  override suspend fun deleteQuotesOlderThan(olderThanMs: Long): Int {
    val kept = state.value.filterValues { it.timestampMs >= olderThanMs }
    val removed = state.value.size - kept.size
    state.value = kept
    return removed
  }

  override fun observeQuoteCount(): Flow<Int> = state.map { it.size }
}

private class FakeHistoricalCandleDao : HistoricalCandleDao {
  private val state = MutableStateFlow<List<HistoricalCandleEntity>>(emptyList())

  override fun observeCandles(instrumentId: String, timeframe: String): Flow<List<HistoricalCandleEntity>> =
    state.map { list ->
      list.filter { it.instrumentId == instrumentId && it.timeframe == timeframe }.sortedBy { it.timestampMs }
    }

  override suspend fun getCandles(instrumentId: String, timeframe: String): List<HistoricalCandleEntity> =
    state.value.filter { it.instrumentId == instrumentId && it.timeframe == timeframe }.sortedBy { it.timestampMs }

  override suspend fun upsertAll(candles: List<HistoricalCandleEntity>) {
    val byKey = state.value.associateBy { Triple(it.instrumentId, it.timeframe, it.timestampMs) }.toMutableMap()
    candles.forEach { byKey[Triple(it.instrumentId, it.timeframe, it.timestampMs)] = it }
    state.value = byKey.values.toList()
  }

  override suspend fun pruneCandlesOlderThan(cutoffMs: Long): Int {
    val kept = state.value.filter { it.timestampMs >= cutoffMs }
    val removed = state.value.size - kept.size
    state.value = kept
    return removed
  }

  override suspend fun clearCandlesForSeries(instrumentId: String, timeframe: String): Int {
    val kept = state.value.filterNot { it.instrumentId == instrumentId && it.timeframe == timeframe }
    val removed = state.value.size - kept.size
    state.value = kept
    return removed
  }

  override fun observeCandleCount(): Flow<Int> = state.map { it.size }
}

private class FakeWatchlistDao : WatchlistDao {
  private var nextId = 1L
  private val watchlists = MutableStateFlow<List<WatchlistEntity>>(emptyList())
  private val items = MutableStateFlow<List<WatchlistItemCrossRef>>(emptyList())

  override fun observeAllWatchlists(): Flow<List<WatchlistEntity>> =
    watchlists.map { list -> list.sortedWith(compareBy({ it.sortOrder }, { it.createdAtMs })) }

  override suspend fun getAllWatchlists(): List<WatchlistEntity> = watchlists.value

  override fun observeAllWatchlistItems(): Flow<List<WatchlistItemCrossRef>> = items

  override fun observeWatchlistIdsForInstrument(instrumentId: String): Flow<List<Long>> =
    items.map { list -> list.filter { it.instrumentId == instrumentId }.map { it.watchlistId } }

  override suspend fun insertWatchlist(watchlist: WatchlistEntity): Long {
    val assignedId = if (watchlist.id == 0L) nextId++ else watchlist.id
    val saved = watchlist.copy(id = assignedId)
    watchlists.value = watchlists.value.filterNot { it.id == assignedId } + saved
    return assignedId
  }

  override suspend fun deleteCustomWatchlist(watchlistId: Long): Int {
    val target = watchlists.value.firstOrNull { it.id == watchlistId && !it.isDefault } ?: return 0
    watchlists.value = watchlists.value.filterNot { it.id == target.id }
    items.value = items.value.filterNot { it.watchlistId == target.id }
    return 1
  }

  override suspend fun addInstrumentToWatchlist(crossRef: WatchlistItemCrossRef) {
    items.value =
      items.value.filterNot {
        it.watchlistId == crossRef.watchlistId && it.instrumentId == crossRef.instrumentId
      } + crossRef
  }

  override suspend fun addInstrumentsToWatchlist(crossRefs: List<WatchlistItemCrossRef>) {
    crossRefs.forEach { addInstrumentToWatchlist(it) }
  }

  override suspend fun removeInstrumentFromWatchlist(watchlistId: Long, instrumentId: String): Int {
    val kept = items.value.filterNot { it.watchlistId == watchlistId && it.instrumentId == instrumentId }
    val removed = items.value.size - kept.size
    items.value = kept
    return removed
  }

  override fun observeWatchlistCount(): Flow<Int> = watchlists.map { it.size }
}

private class FakeProviderConfigDao : ProviderConfigDao {
  private val state = MutableStateFlow<Map<String, ProviderConfigEntity>>(emptyMap())

  override fun observeAllProviders(): Flow<List<ProviderConfigEntity>> =
    state.map { map ->
      map.values.sortedWith(compareByDescending<ProviderConfigEntity> { it.isPrimary }.thenBy { it.displayName })
    }

  override suspend fun getPrimaryProvider(): ProviderConfigEntity? =
    state.value.values.firstOrNull { it.isPrimary }

  override suspend fun getProviderById(providerId: String): ProviderConfigEntity? = state.value[providerId]

  override suspend fun upsertAll(providers: List<ProviderConfigEntity>) {
    val next = state.value.toMutableMap()
    providers.forEach { next[it.id] = it }
    state.value = next
  }

  override suspend fun markPrimaryProvider(providerId: String) {
    state.value = state.value.mapValues { (id, entity) -> entity.copy(isPrimary = id == providerId) }
  }

  override suspend fun enableProvider(providerId: String) {
    val existing = state.value[providerId] ?: return
    state.value = state.value + (providerId to existing.copy(isEnabled = true))
  }

  override suspend fun updateLimits(providerId: String, rateLimitPerMinute: Int, cacheTtlSeconds: Int) {
    val existing = state.value[providerId] ?: return
    state.value =
      state.value +
        (providerId to existing.copy(rateLimitPerMinute = rateLimitPerMinute, cacheTtlSeconds = cacheTtlSeconds))
  }

  override suspend fun getProviderCount(): Int = state.value.size
}

private class FakeAuditLogDao : AuditLogDao {
  private var nextId = 1L
  private val state = MutableStateFlow<List<AuditLogEntity>>(emptyList())

  override fun observeRecentLogs(limit: Int): Flow<List<AuditLogEntity>> =
    state.map { list -> list.sortedByDescending { it.timestampMs }.take(limit) }

  override suspend fun insertLog(log: AuditLogEntity): Long {
    val id = nextId++
    state.value = state.value + log.copy(id = id)
    return id
  }

  override suspend fun pruneLogsOlderThan(cutoffMs: Long): Int {
    val kept = state.value.filter { it.timestampMs >= cutoffMs }
    val removed = state.value.size - kept.size
    state.value = kept
    return removed
  }
}
