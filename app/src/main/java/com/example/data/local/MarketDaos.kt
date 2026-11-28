package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface InstrumentDao {
  @Query("SELECT * FROM instruments ORDER BY segment ASC, symbol ASC")
  fun observeAllInstruments(): Flow<List<InstrumentEntity>>

  @Query("SELECT * FROM instruments ORDER BY segment ASC, symbol ASC")
  suspend fun getAllInstruments(): List<InstrumentEntity>

  @Query("SELECT * FROM instruments WHERE id = :id LIMIT 1")
  fun observeInstrumentById(id: String): Flow<InstrumentEntity?>

  @Query("SELECT * FROM instruments WHERE id = :id LIMIT 1")
  suspend fun getInstrumentById(id: String): InstrumentEntity?

  @Query(
    """
    SELECT * FROM instruments
    WHERE (:exchange IS NULL OR exchange = :exchange)
      AND (:segment IS NULL OR segment = :segment)
      AND (
        :query = ''
        OR symbol LIKE '%' || :query || '%' COLLATE NOCASE
        OR tradingSymbol LIKE '%' || :query || '%' COLLATE NOCASE
        OR name LIKE '%' || :query || '%' COLLATE NOCASE
        OR sector LIKE '%' || :query || '%' COLLATE NOCASE
        OR (isin IS NOT NULL AND isin LIKE '%' || :query || '%' COLLATE NOCASE)
      )
    ORDER BY
      CASE WHEN symbol LIKE :query || '%' COLLATE NOCASE THEN 0 ELSE 1 END,
      symbol ASC
    LIMIT :limit
    """
  )
  fun searchInstruments(
    query: String,
    exchange: String?,
    segment: String?,
    limit: Int = 100,
  ): Flow<List<InstrumentEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(instruments: List<InstrumentEntity>)

  @Query("SELECT COUNT(*) FROM instruments")
  fun observeInstrumentCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM instruments")
  suspend fun getInstrumentCount(): Int
}

@Dao
interface QuoteDao {
  @Query("SELECT * FROM quotes")
  fun observeAllQuotes(): Flow<List<QuoteEntity>>

  @Query("SELECT * FROM quotes WHERE instrumentId = :instrumentId LIMIT 1")
  fun observeQuote(instrumentId: String): Flow<QuoteEntity?>

  @Query("SELECT * FROM quotes WHERE instrumentId = :instrumentId LIMIT 1")
  suspend fun getQuote(instrumentId: String): QuoteEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(quotes: List<QuoteEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(quote: QuoteEntity)

  @Query("DELETE FROM quotes WHERE timestampMs < :olderThanMs")
  suspend fun deleteQuotesOlderThan(olderThanMs: Long): Int

  @Query("SELECT COUNT(*) FROM quotes")
  fun observeQuoteCount(): Flow<Int>
}

@Dao
interface HistoricalCandleDao {
  @Query(
    """
    SELECT * FROM historical_candles
    WHERE instrumentId = :instrumentId AND timeframe = :timeframe
    ORDER BY timestampMs ASC
    """
  )
  fun observeCandles(instrumentId: String, timeframe: String): Flow<List<HistoricalCandleEntity>>

  @Query(
    """
    SELECT * FROM historical_candles
    WHERE instrumentId = :instrumentId AND timeframe = :timeframe
    ORDER BY timestampMs ASC
    """
  )
  suspend fun getCandles(instrumentId: String, timeframe: String): List<HistoricalCandleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(candles: List<HistoricalCandleEntity>)

  @Query("DELETE FROM historical_candles WHERE timestampMs < :cutoffMs")
  suspend fun pruneCandlesOlderThan(cutoffMs: Long): Int

  @Query("DELETE FROM historical_candles WHERE instrumentId = :instrumentId AND timeframe = :timeframe")
  suspend fun clearCandlesForSeries(instrumentId: String, timeframe: String): Int

  @Query("SELECT COUNT(*) FROM historical_candles")
  fun observeCandleCount(): Flow<Int>
}

@Dao
interface WatchlistDao {
  @Query("SELECT * FROM watchlists ORDER BY sortOrder ASC, createdAtMs ASC")
  fun observeAllWatchlists(): Flow<List<WatchlistEntity>>

  @Query("SELECT * FROM watchlists ORDER BY sortOrder ASC, createdAtMs ASC")
  suspend fun getAllWatchlists(): List<WatchlistEntity>

  @Query("SELECT * FROM watchlist_items ORDER BY sortOrder ASC, addedAtMs ASC")
  fun observeAllWatchlistItems(): Flow<List<WatchlistItemCrossRef>>

  @Query("SELECT watchlistId FROM watchlist_items WHERE instrumentId = :instrumentId")
  fun observeWatchlistIdsForInstrument(instrumentId: String): Flow<List<Long>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWatchlist(watchlist: WatchlistEntity): Long

  @Query("DELETE FROM watchlists WHERE id = :watchlistId AND isDefault = 0")
  suspend fun deleteCustomWatchlist(watchlistId: Long): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun addInstrumentToWatchlist(crossRef: WatchlistItemCrossRef)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun addInstrumentsToWatchlist(crossRefs: List<WatchlistItemCrossRef>)

  @Query("DELETE FROM watchlist_items WHERE watchlistId = :watchlistId AND instrumentId = :instrumentId")
  suspend fun removeInstrumentFromWatchlist(watchlistId: Long, instrumentId: String): Int

  @Query("SELECT COUNT(*) FROM watchlists")
  fun observeWatchlistCount(): Flow<Int>
}

@Dao
interface ProviderConfigDao {
  @Query("SELECT * FROM provider_configs ORDER BY isPrimary DESC, displayName ASC")
  fun observeAllProviders(): Flow<List<ProviderConfigEntity>>

  @Query("SELECT * FROM provider_configs WHERE isPrimary = 1 LIMIT 1")
  suspend fun getPrimaryProvider(): ProviderConfigEntity?

  @Query("SELECT * FROM provider_configs WHERE id = :providerId LIMIT 1")
  suspend fun getProviderById(providerId: String): ProviderConfigEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(providers: List<ProviderConfigEntity>)

  @Query("UPDATE provider_configs SET isPrimary = CASE WHEN id = :providerId THEN 1 ELSE 0 END")
  suspend fun markPrimaryProvider(providerId: String)

  @Query("UPDATE provider_configs SET isEnabled = 1 WHERE id = :providerId")
  suspend fun enableProvider(providerId: String)

  @Query(
    """
    UPDATE provider_configs
    SET rateLimitPerMinute = :rateLimitPerMinute, cacheTtlSeconds = :cacheTtlSeconds
    WHERE id = :providerId
    """
  )
  suspend fun updateLimits(providerId: String, rateLimitPerMinute: Int, cacheTtlSeconds: Int)

  @Transaction
  suspend fun setPrimaryProvider(providerId: String) {
    enableProvider(providerId)
    markPrimaryProvider(providerId)
  }

  @Query("SELECT COUNT(*) FROM provider_configs")
  suspend fun getProviderCount(): Int
}

@Dao
interface AuditLogDao {
  @Query("SELECT * FROM audit_logs ORDER BY timestampMs DESC LIMIT :limit")
  fun observeRecentLogs(limit: Int = 50): Flow<List<AuditLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: AuditLogEntity): Long

  @Query("DELETE FROM audit_logs WHERE timestampMs < :cutoffMs")
  suspend fun pruneLogsOlderThan(cutoffMs: Long): Int
}
