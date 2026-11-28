package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BharatTradeApp
import com.example.ui.theme.BharatTradeTheme
import com.example.ui.viewmodel.MarketDataViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val app = application as BharatTradeApplication

    setContent {
      val viewModel: MarketDataViewModel =
        viewModel(factory = MarketDataViewModel.factory(app.marketDataRepository))
      val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()

      BharatTradeTheme(darkTheme = isDarkTheme) {
        BharatTradeApp(viewModel = viewModel)
      }
    }
  }
}
