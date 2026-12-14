package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ChartRange
import com.example.data.model.HistoryUiState
import com.example.data.model.LiveRatesState
import com.example.data.model.PriceAlert
import com.example.data.model.SupportedCity
import com.example.domain.CurrencyFormatter
import com.example.domain.MetalType
import com.example.localization.LocalGoldMateStrings
import com.example.ui.ListUiState
import com.example.ui.components.GoldBrandBar
import com.example.ui.components.InteractiveGoldChart
import com.example.ui.components.MetalRateMiniCard
import com.example.ui.theme.LocalGoldMateExtraColors
import com.example.ui.theme.TabularAmountStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoldRatesScreen(
    cities: List<SupportedCity>,
    selectedCity: SupportedCity,
    liveRatesState: LiveRatesState,
    selectedRange: ChartRange,
    historyState: HistoryUiState,
    alertsState: ListUiState<List<PriceAlert>>,
    onSelectCity: (String) -> Unit,
    onRefreshRates: () -> Unit,
    onSelectRange: (ChartRange) -> Unit,
    onAddAlert: (MetalType, String, Double, String) -> Unit,
    onToggleAlert: (String, Boolean) -> Unit,
    onDeleteAlert: (String) -> Unit
) {
    val strings = LocalGoldMateStrings.current
    val extras = LocalGoldMateExtraColors.current
    var show22kChart by remember { mutableStateOf(true) }
    var showAddAlertDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        showAddAlertDialog = true
    }

    val snapshot = when (liveRatesState) {
        is LiveRatesState.Available -> liveRatesState.snapshot
        is LiveRatesState.Unavailable -> liveRatesState.cachedSnapshot
        LiveRatesState.Loading -> null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .padding(bottom = 24.dp)
        ) {
            GoldBrandBar(
                cityName = selectedCity.name,
                onCityClick = {},
                onRefreshClick = onRefreshRates
            )

            // City Selector Chips
            Text(
                text = strings.selectCity,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                cities.filter { it.active }.forEach { city ->
                    FilterChip(
                        selected = city.name.equals(selectedCity.name, ignoreCase = true),
                        onClick = { onSelectCity(city.name) },
                        label = { Text(city.name) },
                        modifier = Modifier.testTag("city_chip_${city.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (liveRatesState is LiveRatesState.Unavailable) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = extras.warning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, extras.warning.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = extras.warning)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${strings.ratesUnavailable} (${liveRatesState.reason})",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRefreshRates) { Text(strings.retry) }
                    }
                }
            }

            // 18K / 22K / 24K + Silver Cards
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetalRateMiniCard(
                        title = "${strings.gold24k} (1g)",
                        ratePerGram = snapshot?.gold24kPerGram,
                        subtitle = snapshot?.let { "10g: ${CurrencyFormatter.formatInr(it.gold24kPerGram * 10, false)}" } ?: "—",
                        isAccent = true,
                        modifier = Modifier.weight(1f)
                    )
                    MetalRateMiniCard(
                        title = "${strings.gold22k} (1g)",
                        ratePerGram = snapshot?.gold22kPerGram,
                        subtitle = snapshot?.let { "8g: ${CurrencyFormatter.formatInr(it.gold22kPerGram * 8, false)}" } ?: "—",
                        isAccent = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetalRateMiniCard(
                        title = "${strings.gold18k} (1g)",
                        ratePerGram = snapshot?.gold18kPerGram,
                        subtitle = snapshot?.let { "10g: ${CurrencyFormatter.formatInr(it.gold18kPerGram * 10, false)}" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    MetalRateMiniCard(
                        title = "${strings.silverRate} (1g)",
                        ratePerGram = snapshot?.silverPerGram,
                        subtitle = snapshot?.let { "1kg: ${CurrencyFormatter.formatInr(it.silverPerGram * 1000, false)}" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${strings.sourceLabel}: ${snapshot?.sourceName ?: "Unavailable"} • ${strings.lastUpdated}: ${CurrencyFormatter.formatTimestamp(snapshot?.updatedAtMillis ?: 0L)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Historical Movements Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.historicalMovements,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = show22kChart,
                                onClick = { show22kChart = true },
                                label = { Text("22K") }
                            )
                            FilterChip(
                                selected = !show22kChart,
                                onClick = { show22kChart = false },
                                label = { Text("24K") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChartRange.entries.forEach { range ->
                            val label = when (range) {
                                ChartRange.DAILY -> strings.daily
                                ChartRange.WEEKLY -> strings.weekly
                                ChartRange.MONTHLY -> strings.monthly
                                ChartRange.YEARLY -> strings.yearly
                            }
                            FilterChip(
                                selected = selectedRange == range,
                                onClick = { onSelectRange(range) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("chart_range_${range.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when (historyState) {
                        is HistoryUiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        is HistoryUiState.Unavailable -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = historyState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { onSelectRange(selectedRange) }) {
                                    Text(strings.retry)
                                }
                            }
                        }
                        is HistoryUiState.Success -> {
                            InteractiveGoldChart(
                                points = historyState.points,
                                show22k = show22kChart
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Chart Source: ${historyState.source}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Price Alerts Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.priceAlerts,
                    style = MaterialTheme.typography.titleMedium
                )
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            showAddAlertDialog = true
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("add_price_alert_btn")
                ) {
                    Icon(Icons.Default.AddAlert, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addAlert)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (alertsState) {
                is ListUiState.Loading -> {}
                is ListUiState.Error -> {
                    Text(
                        text = alertsState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                is ListUiState.Success -> {
                    if (alertsState.items.isEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "Set a target ₹/g alert to track favourable dips in ${selectedCity.name}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        alertsState.items.forEach { alert ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${alert.purity} ${alert.metalType} • ${alert.city}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Trigger when ${alert.direction.lowercase()} ${CurrencyFormatter.formatInr(alert.targetRatePerGram)}/g",
                                            style = TabularAmountStyle,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Switch(
                                        checked = alert.active,
                                        onCheckedChange = { onToggleAlert(alert.id, it) }
                                    )
                                    IconButton(onClick = { onDeleteAlert(alert.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete alert")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAlertDialog) {
        var purity by remember { mutableStateOf("22K") }
        var direction by remember { mutableStateOf("BELOW") }
        var targetInput by remember {
            mutableStateOf(snapshot?.gold22kPerGram?.toInt()?.toString() ?: "")
        }
        AlertDialog(
            onDismissRequest = { showAddAlertDialog = false },
            title = { Text(strings.addAlert) },
            text = {
                Column {
                    Text("City: ${selectedCity.name}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("24K", "22K", "18K", "999").forEach { p ->
                            FilterChip(
                                selected = purity == p,
                                onClick = { purity = p },
                                label = { Text(p) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = direction == "BELOW",
                            onClick = { direction = "BELOW" },
                            label = { Text("Drops Below") }
                        )
                        FilterChip(
                            selected = direction == "ABOVE",
                            onClick = { direction = "ABOVE" },
                            label = { Text("Rises Above") }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it },
                        label = { Text("Target Rate (₹/g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = targetInput.toDoubleOrNull()
                    if (target != null && target > 0.0) {
                        val metal = if (purity == "999") MetalType.SILVER else MetalType.GOLD
                        onAddAlert(metal, purity, target, direction)
                        showAddAlertDialog = false
                    }
                }) {
                    Text("Save Alert")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAlertDialog = false }) { Text("Cancel") }
            }
        )
    }
}
