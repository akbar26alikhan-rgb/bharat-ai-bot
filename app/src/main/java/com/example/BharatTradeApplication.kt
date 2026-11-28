package com.example

import android.app.Application
import com.example.data.local.BharatTradeDatabase
import com.example.data.provider.MockIndianMarketDataProvider
import com.example.data.repository.MarketDataRepository
import com.example.data.security.AndroidKeystoreCredentialStore

class BharatTradeApplication : Application() {
  val database: BharatTradeDatabase by lazy { BharatTradeDatabase.getInstance(this) }

  val credentialStore: AndroidKeystoreCredentialStore by lazy {
    AndroidKeystoreCredentialStore(this)
  }

  val simulatorProvider: MockIndianMarketDataProvider by lazy { MockIndianMarketDataProvider() }

  val marketDataRepository: MarketDataRepository by lazy {
    MarketDataRepository(
      instrumentDao = database.instrumentDao(),
      quoteDao = database.quoteDao(),
      historicalCandleDao = database.historicalCandleDao(),
      watchlistDao = database.watchlistDao(),
      providerConfigDao = database.providerConfigDao(),
      auditLogDao = database.auditLogDao(),
      simulatorProvider = simulatorProvider,
      credentialStore = credentialStore,
    )
  }
}
