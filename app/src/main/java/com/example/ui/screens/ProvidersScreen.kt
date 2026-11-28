package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.market.AuditLogRecord
import com.example.domain.market.FreshnessEvaluator
import com.example.domain.market.MarketCacheStats
import com.example.domain.market.MarketDataProviderConfig
import com.example.domain.market.ProviderHealthStatus
import com.example.ui.components.DataSourceBadge
import com.example.ui.theme.BharatTradeThemeExtras

@Composable
fun ProvidersScreen(
  providers: List<MarketDataProviderConfig>,
  healthMap: Map<String, ProviderHealthStatus>,
  cacheStats: MarketCacheStats,
  auditLogs: List<AuditLogRecord>,
  autoTickEnabled: Boolean,
  onToggleAutoTick: () -> Unit,
  onSetPrimaryProvider: (String) -> Unit,
  onSaveCredentials: (providerId: String, apiKey: String, accessToken: String) -> Unit,
  onClearCredentials: (providerId: String) -> Unit,
  onRunHealthCheck: (providerId: String) -> Unit,
  onPruneCandles: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = BharatTradeThemeExtras.colors
  var credentialDialogProvider by rememberSaveable { mutableStateOf<String?>(null) }
  val activeDialogConfig = providers.firstOrNull { it.id == credentialDialogProvider }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("providers_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Security & Compliance Header
    item(key = "security_banner") {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.gain.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Outlined.VerifiedUser,
            contentDescription = null,
            tint = extra.gain,
            modifier = Modifier.size(22.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Lawful Feeds & Hardware-Backed Keystore",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                "BharatTrade AI supports only official exchange-authorized APIs and a local simulator. API credentials are encrypted via Android Keystore (AES-256-GCM) and never stored in Room SQLite.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item(key = "providers_section_title") {
      Text(
        text = "MARKET DATA PROVIDERS",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    items(providers, key = { it.id }) { config ->
      ProviderConfigCard(
        config = config,
        healthStatus = healthMap[config.id],
        onConfigureCredentials = { credentialDialogProvider = config.id },
        onSetPrimary = { onSetPrimaryProvider(config.id) },
        onHealthCheck = { onRunHealthCheck(config.id) },
      )
    }

    // Storage & Retention Controls
    item(key = "storage_controls") {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.borderSubtle),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Room SQLite Cache & Simulation Controls",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Simulated Auto-Tick Feed (8s)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Periodically refreshes simulated quotes while foregrounded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = autoTickEnabled,
              onCheckedChange = { onToggleAutoTick() },
              modifier = Modifier.testTag("providers_autotick_switch"),
            )
          }

          HorizontalDivider(color = extra.borderSubtle)

          Text(
            text =
              "Cached: ${cacheStats.instrumentCount} instruments · ${cacheStats.quoteCount} quotes · ${cacheStats.candleCount} OHLCV bars · ${cacheStats.watchlistCount} watchlists",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          OutlinedButton(
            onClick = onPruneCandles,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("prune_candles_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.CleaningServices,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Text("  Apply 90-Day OHLCV Retention Policy")
          }
        }
      }
    }

    // Recent Audit Trail
    item(key = "audit_header") {
      Text(
        text = "LOCAL AUDIT TRAIL (RECENT EVENTS)",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    item(key = "audit_card") {
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("audit_log_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.borderSubtle),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (auditLogs.isEmpty()) {
            Text(
              text = "No audit events recorded yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            auditLogs.take(12).forEachIndexed { idx, log ->
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${log.category} · ${log.action}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = FreshnessEvaluator.formatIstDateTime(log.timestampMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = log.details,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              if (idx < minOf(auditLogs.size, 12) - 1) {
                HorizontalDivider(color = extra.borderSubtle.copy(alpha = 0.6f))
              }
            }
          }
        }
      }
    }

    item(key = "providers_bottom_pad") { Spacer(modifier = Modifier.height(14.dp)) }
  }

  if (activeDialogConfig != null) {
    CredentialConfigDialog(
      config = activeDialogConfig,
      onDismiss = { credentialDialogProvider = null },
      onSave = { key, token ->
        onSaveCredentials(activeDialogConfig.id, key, token)
        credentialDialogProvider = null
      },
      onClear = {
        onClearCredentials(activeDialogConfig.id)
        credentialDialogProvider = null
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderConfigCard(
  config: MarketDataProviderConfig,
  healthStatus: ProviderHealthStatus?,
  onConfigureCredentials: () -> Unit,
  onSetPrimary: () -> Unit,
  onHealthCheck: () -> Unit,
) {
  val extra = BharatTradeThemeExtras.colors
  val borderColor =
    if (config.isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    else extra.borderSubtle

  Surface(
    modifier = Modifier.fillMaxWidth().testTag("provider_card_${config.id}"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(if (config.isPrimary) 1.5.dp else 1.dp, borderColor),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = config.displayName,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (config.isPrimary) {
              Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = "Primary provider",
                tint = extra.gain,
                modifier = Modifier.size(16.dp),
              )
            }
          }
          Text(
            text = config.baseUrl,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        DataSourceBadge(sourceType = config.sourceType)
      }

      Text(
        text = config.disclaimer,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Capability tags
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        config.supportedCapabilities.forEach { cap ->
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = cap.label,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Rate limit: ${config.rateLimitPerMinute}/min · Cache TTL: ${config.cacheTtlSeconds}s",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (config.requiresCredentials) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = if (config.hasCredentialsConfigured) extra.gain else extra.warning,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text =
              if (config.hasCredentialsConfigured) "Encrypted credentials stored in Android Keystore"
              else "Credentials not configured (Optional)",
            style = MaterialTheme.typography.labelSmall,
            color = if (config.hasCredentialsConfigured) extra.gain else extra.warning,
          )
        }
      }

      if (healthStatus != null) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.background.copy(alpha = 0.6f),
        ) {
          Text(
            text = "Health: ${healthStatus.message}",
            style = MaterialTheme.typography.labelSmall,
            color = if (healthStatus.isHealthy) extra.gain else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (config.requiresCredentials) {
          OutlinedButton(
            onClick = onConfigureCredentials,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).testTag("configure_creds_${config.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Key,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Text(if (config.hasCredentialsConfigured) " Keys" else " Set Keys")
          }
        }
        OutlinedButton(
          onClick = onHealthCheck,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).testTag("health_check_${config.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.HealthAndSafety,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Text(" Health")
        }
        if (!config.isPrimary) {
          Button(
            onClick = onSetPrimary,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).testTag("activate_provider_${config.id}"),
          ) {
            Text("Activate")
          }
        }
      }
    }
  }
}

@Composable
private fun CredentialConfigDialog(
  config: MarketDataProviderConfig,
  onDismiss: () -> Unit,
  onSave: (apiKey: String, accessToken: String) -> Unit,
  onClear: () -> Unit,
) {
  var apiKey by rememberSaveable(config.id) { mutableStateOf("") }
  var accessToken by rememberSaveable(config.id) { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Configure ${config.displayName}", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text =
            "Credentials are encrypted locally using Android Keystore AES-256-GCM. They are never saved to Room SQLite or written to logs.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = apiKey,
          onValueChange = { apiKey = it },
          label = { Text("API Key / Client ID") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("cred_api_key_input"),
        )
        OutlinedTextField(
          value = accessToken,
          onValueChange = { accessToken = it },
          label = { Text("Access Token / Secret (optional)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("cred_access_token_input"),
        )
        if (config.hasCredentialsConfigured) {
          TextButton(
            onClick = onClear,
            modifier = Modifier.testTag("cred_clear_button"),
          ) {
            Text(
              text = "Remove saved credentials",
              color = BharatTradeThemeExtras.colors.loss,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(apiKey, accessToken) },
        enabled = apiKey.trim().length >= 6,
        modifier = Modifier.testTag("cred_save_button"),
      ) {
        Text("Encrypt & Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
