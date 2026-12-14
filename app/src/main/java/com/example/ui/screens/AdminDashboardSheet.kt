package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.data.model.MarketConfig
import com.example.data.model.SupportedCity
import com.example.data.model.UserProfile
import com.example.ui.theme.TabularAmountStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    marketConfig: MarketConfig,
    cities: List<SupportedCity>,
    users: List<UserProfile>,
    onBack: () -> Unit,
    onSaveMarketConfig: (MarketConfig) -> Unit,
    onUpsertCity: (SupportedCity) -> Unit,
    onDeleteCity: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var overrideActive by remember(marketConfig) { mutableStateOf(marketConfig.adminOverrideActive) }
    var gold24k by remember(marketConfig) { mutableStateOf(marketConfig.overrideGold24kPerGram.toString()) }
    var gold22k by remember(marketConfig) { mutableStateOf(marketConfig.overrideGold22kPerGram.toString()) }
    var gold18k by remember(marketConfig) { mutableStateOf(marketConfig.overrideGold18kPerGram.toString()) }
    var silverRate by remember(marketConfig) { mutableStateOf(marketConfig.overrideSilverPerGram.toString()) }

    var spotApiEnabled by remember(marketConfig) { mutableStateOf(marketConfig.spotApiEnabled) }
    var importFactor by remember(marketConfig) { mutableStateOf(marketConfig.importDutyFactor.toString()) }
    var sourceNote by remember(marketConfig) { mutableStateOf(marketConfig.rateSourceNote) }

    var defaultGst by remember(marketConfig) { mutableStateOf(marketConfig.defaultGstPercent.toString()) }
    var defaultMaking by remember(marketConfig) { mutableStateOf(marketConfig.defaultMakingPercent.toString()) }
    var defaultWastage by remember(marketConfig) { mutableStateOf(marketConfig.defaultWastagePercent.toString()) }

    var newCityName by remember { mutableStateOf("") }
    var newCityState by remember { mutableStateOf("") }
    var newCityPremium by remember { mutableStateOf("0") }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("GoldMate Admin Console") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Usage Statistics
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Registered Users", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = users.size.toString(),
                            style = TabularAmountStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Saved Calculations", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = users.sumOf { it.calculationCount }.toString(),
                            style = TabularAmountStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Active Cities", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = cities.count { it.active }.toString(),
                            style = TabularAmountStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Gold & Silver Rate Management + API Config + GST Settings
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Bullion Rates, API & GST Settings", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Spot API Feed", style = MaterialTheme.typography.titleSmall)
                            Text("Gold-API (XAU/XAG) + Frankfurter FX", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = spotApiEnabled, onCheckedChange = { spotApiEnabled = it })
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Publish Admin Rate Override", style = MaterialTheme.typography.titleSmall)
                            Text("Use verified shop/bullion rates below instead of spot feed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = overrideActive, onCheckedChange = { overrideActive = it })
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = gold24k,
                            onValueChange = { gold24k = it },
                            label = { Text("24K ₹/g") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = gold22k,
                            onValueChange = { gold22k = it },
                            label = { Text("22K ₹/g") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = gold18k,
                            onValueChange = { gold18k = it },
                            label = { Text("18K ₹/g") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = silverRate,
                            onValueChange = { silverRate = it },
                            label = { Text("Silver ₹/g") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = defaultGst,
                            onValueChange = { defaultGst = it },
                            label = { Text("Default GST %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = defaultMaking,
                            onValueChange = { defaultMaking = it },
                            label = { Text("Making %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = defaultWastage,
                            onValueChange = { defaultWastage = it },
                            label = { Text("Wastage %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = importFactor,
                            onValueChange = { importFactor = it },
                            label = { Text("Spot Duty Factor") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sourceNote,
                            onValueChange = { sourceNote = it },
                            label = { Text("Source Attribution") },
                            singleLine = true,
                            modifier = Modifier.weight(1.5f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSaveMarketConfig(
                                marketConfig.copy(
                                    spotApiEnabled = spotApiEnabled,
                                    adminOverrideActive = overrideActive,
                                    overrideGold24kPerGram = gold24k.toDoubleOrNull() ?: 0.0,
                                    overrideGold22kPerGram = gold22k.toDoubleOrNull() ?: 0.0,
                                    overrideGold18kPerGram = gold18k.toDoubleOrNull() ?: 0.0,
                                    overrideSilverPerGram = silverRate.toDoubleOrNull() ?: 0.0,
                                    defaultGstPercent = defaultGst.toDoubleOrNull() ?: 3.0,
                                    defaultMakingPercent = defaultMaking.toDoubleOrNull() ?: 12.0,
                                    defaultWastagePercent = defaultWastage.toDoubleOrNull() ?: 2.0,
                                    importDutyFactor = (importFactor.toDoubleOrNull() ?: 1.06).coerceIn(0.5, 2.0),
                                    rateSourceNote = sourceNote
                                )
                            )
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_config_btn")
                    ) {
                        Text("Publish Market Configuration")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Supported Cities Management
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Supported Cities & Spreads", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCityName,
                            onValueChange = { newCityName = it },
                            label = { Text("City") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newCityState,
                            onValueChange = { newCityState = it },
                            label = { Text("State") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newCityPremium,
                            onValueChange = { newCityPremium = it },
                            label = { Text("+₹/g") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (newCityName.isNotBlank() && newCityState.isNotBlank()) {
                                onUpsertCity(
                                    SupportedCity(
                                        name = newCityName.trim(),
                                        state = newCityState.trim(),
                                        premiumPerGram24k = newCityPremium.toDoubleOrNull() ?: 0.0,
                                        silverPremiumPerGram = 0.0,
                                        active = true
                                    )
                                )
                                newCityName = ""
                                newCityState = ""
                                newCityPremium = "0"
                            }
                        },
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add / Update City")
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    cities.forEach { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${city.name}, ${city.state}", style = MaterialTheme.typography.titleSmall)
                                Text("24K Spread: +₹${city.premiumPerGram24k}/g", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = city.active,
                                onCheckedChange = { onUpsertCity(city.copy(active = it)) }
                            )
                            IconButton(onClick = { onDeleteCity(city.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete city")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Registered Users List
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("User Accounts (${users.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    users.forEach { u ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${u.email ?: "No email"} • ${u.preferredCity} (${u.preferredLanguage})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${u.calculationCount} quotes",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
