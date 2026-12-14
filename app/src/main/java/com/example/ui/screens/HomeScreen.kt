package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveRatesState
import com.example.data.model.PriceAlert
import com.example.data.model.SavedCalculation
import com.example.domain.CurrencyFormatter
import com.example.localization.LocalGoldMateStrings
import com.example.ui.ListUiState
import com.example.ui.components.GoldBrandBar
import com.example.ui.components.MetalRateMiniCard
import com.example.ui.theme.LocalGoldMateExtraColors
import com.example.ui.theme.TabularAmountStyle
import com.example.ui.theme.TabularHeroStyle

@Composable
fun HomeScreen(
    cityName: String,
    darkTheme: Boolean,
    liveRatesState: LiveRatesState,
    savedCalculationsState: ListUiState<List<SavedCalculation>>,
    triggeredAlerts: List<PriceAlert>,
    onToggleTheme: (Boolean) -> Unit,
    onCityClick: () -> Unit,
    onRefreshRates: () -> Unit,
    onNavigateToCalculator: () -> Unit,
    onNavigateToRates: () -> Unit,
    onNavigateToCompare: () -> Unit,
    onNavigateToSaved: () -> Unit,
    onOpenSavedCalculation: (SavedCalculation) -> Unit
) {
    val strings = LocalGoldMateStrings.current
    val extras = LocalGoldMateExtraColors.current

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
                cityName = cityName,
                onCityClick = onCityClick,
                onRefreshClick = onRefreshRates,
                trailingContent = {
                    IconButton(
                        onClick = { onToggleTheme(!darkTheme) },
                        modifier = Modifier.testTag("home_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )

            // Triggered Price Alert Banner
            if (triggeredAlerts.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        val first = triggeredAlerts.first()
                        Text(
                            text = "Price Alert Triggered: ${first.purity} ${first.metalType} hit your target ${CurrencyFormatter.formatInr(first.targetRatePerGram)}/g in ${first.city}!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Availability / Outdated Warning
            if (liveRatesState is LiveRatesState.Unavailable || (snapshot != null && snapshot.isOutdated)) {
                val msg = when {
                    liveRatesState is LiveRatesState.Unavailable ->
                        "${strings.ratesUnavailable} (${liveRatesState.reason})"
                    else -> strings.ratesOutdated
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = extras.warning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, extras.warning.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = extras.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRefreshRates) {
                            Text(strings.retry)
                        }
                    }
                }
            }

            // Hero 22K Gold Dashboard Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(extras.cardAccentGradient)
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.todaysRates,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (snapshot?.isAdminOverride == true) "VERIFIED DESK" else "LIVE SPOT INR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (liveRatesState is LiveRatesState.Loading && snapshot == null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Fetching verified bullion rates...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = "${strings.gold22k} (${cityName})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = snapshot?.let { CurrencyFormatter.formatInr(it.gold22kPerGram) } ?: "Unavailable",
                                    style = TabularHeroStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (snapshot != null) {
                                    Text(
                                        text = " ${strings.perGram}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetalRateMiniCard(
                                    title = strings.gold24k,
                                    ratePerGram = snapshot?.gold24kPerGram,
                                    subtitle = "99.9% Pure",
                                    modifier = Modifier.weight(1f)
                                )
                                MetalRateMiniCard(
                                    title = strings.gold18k,
                                    ratePerGram = snapshot?.gold18kPerGram,
                                    subtitle = "75.0% Studded",
                                    modifier = Modifier.weight(1f)
                                )
                                MetalRateMiniCard(
                                    title = strings.silverRate,
                                    ratePerGram = snapshot?.silverPerGram,
                                    subtitle = "999 Fine",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "${strings.lastUpdated}: ${CurrencyFormatter.formatTimestamp(snapshot?.updatedAtMillis ?: 0L)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (snapshot != null) {
                                Text(
                                    text = "${strings.sourceLabel}: ${snapshot.sourceName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions Section
            Text(
                text = strings.quickActions,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Default.Calculate,
                    label = strings.goldCalculator,
                    onClick = onNavigateToCalculator,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_calculator")
                )
                QuickActionTile(
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    label = strings.rateHistory,
                    onClick = onNavigateToRates,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_history")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.AutoMirrored.Filled.CompareArrows,
                    label = strings.priceComparison,
                    onClick = onNavigateToCompare,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_compare")
                )
                QuickActionTile(
                    icon = Icons.Default.Bookmark,
                    label = strings.savedCalculations,
                    onClick = onNavigateToSaved,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_saved")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Recent Saved Calculations
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.savedCalculations,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onNavigateToSaved) {
                    Text("View All")
                }
            }

            when (savedCalculationsState) {
                is ListUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
                is ListUiState.Error -> {
                    Text(
                        text = savedCalculationsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                is ListUiState.Success -> {
                    val recents = savedCalculationsState.items.take(3)
                    if (recents.isEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = strings.noSavedCalculations,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        recents.forEach { calc ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onOpenSavedCalculation(calc) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = calc.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${calc.purity} • ${CurrencyFormatter.formatGrams(calc.weightGrams)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = CurrencyFormatter.formatInr(calc.finalPrice),
                                        style = TabularAmountStyle.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
