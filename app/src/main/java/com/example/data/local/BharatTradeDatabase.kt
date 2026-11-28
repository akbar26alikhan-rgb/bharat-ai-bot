package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    InstrumentEntity::class,
    QuoteEntity::class,
    HistoricalCandleEntity::class,
    WatchlistEntity::class,
    WatchlistItemCrossRef::class,
    ProviderConfigEntity::class,
    AuditLogEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class BharatTradeDatabase : RoomDatabase() {
  abstract fun instrumentDao(): InstrumentDao
  abstract fun quoteDao(): QuoteDao
  abstract fun historicalCandleDao(): HistoricalCandleDao
  abstract fun watchlistDao(): WatchlistDao
  abstract fun providerConfigDao(): ProviderConfigDao
  abstract fun auditLogDao(): AuditLogDao

  companion object {
    private const val DATABASE_NAME = "bharattrade_market_v1.db"

    @Volatile private var instance: BharatTradeDatabase? = null

    fun getInstance(context: Context): BharatTradeDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                BharatTradeDatabase::class.java,
                DATABASE_NAME,
              )
              .build()
              .also { instance = it }
        }
    }

    fun createInMemory(context: Context): BharatTradeDatabase {
      return Room.inMemoryDatabaseBuilder(
          context.applicationContext,
          BharatTradeDatabase::class.java,
        )
        .allowMainThreadQueries()
        .build()
    }
  }
}
