package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.market.AuditLogRecord
import com.example.domain.market.DataSourceType
import com.example.domain.market.Exchange
import com.example.domain.market.Instrument
import com.example.domain.market.MarketDataProviderConfig
import com.example.domain.market.MarketQuote
import com.example.domain.market.MarketSegment
import com.example.domain.market.OhlcvCandle
import com.example.domain.market.OptionType
import com.example.domain.market.ProviderCapability
import com.example.domain.market.ProviderType
import com.example.domain.market.Timeframe
import com.example.domain.market.Watchlist

@Entity(
  tableName = "instruments",
  indices = [
    Index(value = ["symbol"]),
    Index(value = ["exchange", "segment"]),
    Index(value = ["sector"]),
    Index(value = ["name"]),
    Index(value = ["isin"]),
  ],
)
data class InstrumentEntity(
  @PrimaryKey val id: String,
  val symbol: String,
  val tradingSymbol: String,
  val name: String,
  val isin: String?,
  val exchange: String,
  val segment: String,
  val sector: String,
  val lotSize: Int,
  val tickSize: Double,
  val currency: String,
  val expiryEpochMs: Long?,
  val strikePrice: Double?,
  val optionType: String?,
  val isTradable: Boolean,
)

@Entity(
  tableName = "quotes",
  foreignKeys = [
    ForeignKey(
      entity = InstrumentEntity::class,
      parentColumns = ["id"],
      childColumns = ["instrumentId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [
    Index(value = ["timestampMs"]),
    Index(value = ["providerId"]),
  ],
)
data class QuoteEntity(
  @PrimaryKey val instrumentId: String,
  val lastPrice: Double,
  val open: Double,
  val high: Double,
  val low: Double,
  val previousClose: Double,
  val change: Double,
  val changePercent: Double,
  val volume: Long,
  val averageTradedPrice: Double,
  val bidPrice: Double,
  val askPrice: Double,
  val openInterest: Long?,
  val timestampMs: Long,
  val providerId: String,
  val sourceType: String,
)

@Entity(
  tableName = "historical_candles",
  primaryKeys = ["instrumentId", "timeframe", "timestampMs"],
  foreignKeys = [
    ForeignKey(
      entity = InstrumentEntity::class,
      parentColumns = ["id"],
      childColumns = ["instrumentId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [
    Index(value = ["instrumentId", "timeframe", "timestampMs"]),
    Index(value = ["timestampMs"]),
  ],
)
data class HistoricalCandleEntity(
  val instrumentId: String,
  val timeframe: String,
  val timestampMs: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
  val volume: Long,
  val openInterest: Long?,
  val providerId: String,
  val sourceType: String,
)

@Entity(
  tableName = "watchlists",
  indices = [Index(value = ["sortOrder"])],
)
data class WatchlistEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val description: String,
  val isDefault: Boolean,
  val sortOrder: Int,
  val createdAtMs: Long,
)

@Entity(
  tableName = "watchlist_items",
  primaryKeys = ["watchlistId", "instrumentId"],
  foreignKeys = [
    ForeignKey(
      entity = WatchlistEntity::class,
      parentColumns = ["id"],
      childColumns = ["watchlistId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = InstrumentEntity::class,
      parentColumns = ["id"],
      childColumns = ["instrumentId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["instrumentId"]),
    Index(value = ["watchlistId", "sortOrder"]),
  ],
)
data class WatchlistItemCrossRef(
  val watchlistId: Long,
  val instrumentId: String,
  val addedAtMs: Long,
  val sortOrder: Int,
)

/**
 * Stores non-sensitive provider configuration metadata only.
 * API keys and access tokens are strictly excluded from Room columns.
 */
@Entity(tableName = "provider_configs")
data class ProviderConfigEntity(
  @PrimaryKey val id: String,
  val displayName: String,
  val providerType: String,
  val isEnabled: Boolean,
  val isPrimary: Boolean,
  val baseUrl: String,
  val rateLimitPerMinute: Int,
  val cacheTtlSeconds: Int,
  val requiresCredentials: Boolean,
  val supportedSegmentsCsv: String,
  val supportedCapabilitiesCsv: String,
  val sourceType: String,
  val documentationUrl: String,
  val disclaimer: String,
)

@Entity(
  tableName = "audit_logs",
  indices = [
    Index(value = ["timestampMs"]),
    Index(value = ["category"]),
  ],
)
data class AuditLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val timestampMs: Long,
  val category: String,
  val action: String,
  val actor: String,
  val details: String,
  val severity: String,
)

fun InstrumentEntity.toDomain(): Instrument =
  Instrument(
    id = id,
    symbol = symbol,
    tradingSymbol = tradingSymbol,
    name = name,
    isin = isin,
    exchange = runCatching { Exchange.valueOf(exchange) }.getOrDefault(Exchange.NSE),
    segment = runCatching { MarketSegment.valueOf(segment) }.getOrDefault(MarketSegment.EQUITY),
    sector = sector,
    lotSize = lotSize,
    tickSize = tickSize,
    currency = currency,
    expiryEpochMs = expiryEpochMs,
    strikePrice = strikePrice,
    optionType = optionType?.let { runCatching { OptionType.valueOf(it) }.getOrNull() },
    isTradable = isTradable,
  )

fun Instrument.toEntity(): InstrumentEntity =
  InstrumentEntity(
    id = id,
    symbol = symbol,
    tradingSymbol = tradingSymbol,
    name = name,
    isin = isin,
    exchange = exchange.name,
    segment = segment.name,
    sector = sector,
    lotSize = lotSize,
    tickSize = tickSize,
    currency = currency,
    expiryEpochMs = expiryEpochMs,
    strikePrice = strikePrice,
    optionType = optionType?.name,
    isTradable = isTradable,
  )

fun QuoteEntity.toDomain(): MarketQuote =
  MarketQuote(
    instrumentId = instrumentId,
    lastPrice = lastPrice,
    open = open,
    high = high,
    low = low,
    previousClose = previousClose,
    change = change,
    changePercent = changePercent,
    volume = volume,
    averageTradedPrice = averageTradedPrice,
    bidPrice = bidPrice,
    askPrice = askPrice,
    openInterest = openInterest,
    timestampMs = timestampMs,
    providerId = providerId,
    sourceType = runCatching { DataSourceType.valueOf(sourceType) }.getOrDefault(DataSourceType.SIMULATED),
  )

fun MarketQuote.toEntity(): QuoteEntity =
  QuoteEntity(
    instrumentId = instrumentId,
    lastPrice = lastPrice,
    open = open,
    high = high,
    low = low,
    previousClose = previousClose,
    change = change,
    changePercent = changePercent,
    volume = volume,
    averageTradedPrice = averageTradedPrice,
    bidPrice = bidPrice,
    askPrice = askPrice,
    openInterest = openInterest,
    timestampMs = timestampMs,
    providerId = providerId,
    sourceType = sourceType.name,
  )

fun HistoricalCandleEntity.toDomain(): OhlcvCandle =
  OhlcvCandle(
    instrumentId = instrumentId,
    timeframe = runCatching { Timeframe.valueOf(timeframe) }.getOrDefault(Timeframe.D1),
    timestampMs = timestampMs,
    open = open,
    high = high,
    low = low,
    close = close,
    volume = volume,
    openInterest = openInterest,
    providerId = providerId,
    sourceType = runCatching { DataSourceType.valueOf(sourceType) }.getOrDefault(DataSourceType.SIMULATED),
  )

fun OhlcvCandle.toEntity(): HistoricalCandleEntity =
  HistoricalCandleEntity(
    instrumentId = instrumentId,
    timeframe = timeframe.name,
    timestampMs = timestampMs,
    open = open,
    high = high,
    low = low,
    close = close,
    volume = volume,
    openInterest = openInterest,
    providerId = providerId,
    sourceType = sourceType.name,
  )

fun WatchlistEntity.toDomain(): Watchlist =
  Watchlist(
    id = id,
    name = name,
    description = description,
    isDefault = isDefault,
    sortOrder = sortOrder,
    createdAtMs = createdAtMs,
  )

fun ProviderConfigEntity.toDomain(hasCredentialsConfigured: Boolean): MarketDataProviderConfig =
  MarketDataProviderConfig(
    id = id,
    displayName = displayName,
    providerType = runCatching { ProviderType.valueOf(providerType) }.getOrDefault(ProviderType.MOCK_SIMULATOR),
    isEnabled = isEnabled,
    isPrimary = isPrimary,
    baseUrl = baseUrl,
    rateLimitPerMinute = rateLimitPerMinute,
    cacheTtlSeconds = cacheTtlSeconds,
    requiresCredentials = requiresCredentials,
    hasCredentialsConfigured = hasCredentialsConfigured,
    supportedSegments =
      supportedSegmentsCsv
        .split(",")
        .filter { it.isNotBlank() }
        .mapNotNull { runCatching { MarketSegment.valueOf(it.trim()) }.getOrNull() }
        .toSet(),
    supportedCapabilities =
      supportedCapabilitiesCsv
        .split(",")
        .filter { it.isNotBlank() }
        .mapNotNull { runCatching { ProviderCapability.valueOf(it.trim()) }.getOrNull() }
        .toSet(),
    sourceType = runCatching { DataSourceType.valueOf(sourceType) }.getOrDefault(DataSourceType.SIMULATED),
    documentationUrl = documentationUrl,
    disclaimer = disclaimer,
  )

fun MarketDataProviderConfig.toEntity(): ProviderConfigEntity =
  ProviderConfigEntity(
    id = id,
    displayName = displayName,
    providerType = providerType.name,
    isEnabled = isEnabled,
    isPrimary = isPrimary,
    baseUrl = baseUrl,
    rateLimitPerMinute = rateLimitPerMinute,
    cacheTtlSeconds = cacheTtlSeconds,
    requiresCredentials = requiresCredentials,
    supportedSegmentsCsv = supportedSegments.joinToString(",") { it.name },
    supportedCapabilitiesCsv = supportedCapabilities.joinToString(",") { it.name },
    sourceType = sourceType.name,
    documentationUrl = documentationUrl,
    disclaimer = disclaimer,
  )

fun AuditLogEntity.toDomain(): AuditLogRecord =
  AuditLogRecord(
    id = id,
    timestampMs = timestampMs,
    category = category,
    action = action,
    actor = actor,
    details = details,
    severity = severity,
  )
