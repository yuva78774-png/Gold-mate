package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.data.model.ShopQuotation
import com.example.domain.CurrencyFormatter
import com.example.domain.GoldPurity
import com.example.domain.MakingChargeType
import com.example.localization.LocalGoldMateStrings
import com.example.ui.ListUiState
import com.example.ui.components.BreakdownLineItem
import com.example.ui.theme.LocalGoldMateExtraColors
import com.example.ui.theme.TabularAmountStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompareScreen(
    quotationsState: ListUiState<List<ShopQuotation>>,
    defaultRate22k: Double,
    defaultGstPercent: Double,
    onAddQuotation: (
        shopName: String,
        itemName: String,
        purity: GoldPurity,
        weightGrams: Double,
        ratePerGram: Double,
        makingType: MakingChargeType,
        makingInput: Double,
        wastagePercent: Double,
        stoneCharges: Double,
        gstPercent: Double
    ) -> Unit,
    onDeleteQuotation: (String) -> Unit
) {
    val strings = LocalGoldMateStrings.current
    val extras = LocalGoldMateExtraColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.priceComparison,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.compareSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("add_quotation_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addQuotation)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mandatory Quality Disclaimer Banner
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.comparisonDisclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (quotationsState) {
                is ListUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is ListUiState.Error -> {
                    Text(
                        text = quotationsState.message,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is ListUiState.Success -> {
                    val quotes = quotationsState.items
                    if (quotes.isEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.noQuotationsYet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        val lowestPrice = quotes.minOf { it.finalPrice }
                        val highestPrice = quotes.maxOf { it.finalPrice }
                        if (quotes.size >= 2 && highestPrice > lowestPrice) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = extras.success.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, extras.success.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                            ) {
                                Text(
                                    text = "Difference between lowest and highest quote: ${CurrencyFormatter.formatInr(highestPrice - lowestPrice)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.success,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        quotes.forEach { quote ->
                            val isLowest = quote.finalPrice == lowestPrice && quotes.size >= 2
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isLowest) 1.5.dp else 1.dp,
                                    color = if (isLowest) extras.success else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = quote.shopName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${quote.itemName} • ${quote.purity} • ${CurrencyFormatter.formatGrams(quote.weightGrams)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteQuotation(quote.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete quotation")
                                        }
                                    }

                                    if (isLowest) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = extras.success.copy(alpha = 0.18f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Verified,
                                                    contentDescription = null,
                                                    tint = extras.success,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = strings.lowestPriceBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = extras.success
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    BreakdownLineItem("Gold Rate / g", CurrencyFormatter.formatInr(quote.ratePerGram))
                                    BreakdownLineItem(
                                        "Making (${if (quote.makingChargeType == "PERCENTAGE") "${quote.makingChargeInput}%" else "Fixed"})",
                                        CurrencyFormatter.formatInr(quote.makingChargeAmount)
                                    )
                                    BreakdownLineItem("Wastage (${quote.wastagePercentage}%)", CurrencyFormatter.formatInr(quote.wastageAmount))
                                    BreakdownLineItem("GST (${quote.gstPercentage}%)", CurrencyFormatter.formatInr(quote.gstAmount))
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.finalPriceLabel,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = CurrencyFormatter.formatInr(quote.finalPrice),
                                            style = TabularAmountStyle.copy(fontWeight = FontWeight.Bold),
                                            color = if (isLowest) extras.success else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAddDialog) {
        var shopName by remember { mutableStateOf("") }
        var itemName by remember { mutableStateOf("") }
        var purity by remember { mutableStateOf(GoldPurity.K22) }
        var weight by remember { mutableStateOf("10.0") }
        var rate by remember { mutableStateOf(if (defaultRate22k > 0.0) defaultRate22k.toString() else "7400") }
        var makingType by remember { mutableStateOf(MakingChargeType.PERCENTAGE) }
        var making by remember { mutableStateOf("12.0") }
        var wastage by remember { mutableStateOf("2.0") }
        var stone by remember { mutableStateOf("0") }
        var gst by remember { mutableStateOf(defaultGstPercent.toString()) }
        var formError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addQuotation) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { shopName = it; formError = null },
                        label = { Text("Shop / Jeweller Name*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("Jewellery Item (e.g. Bangle)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GoldPurity.entries.forEach { p ->
                            FilterChip(
                                selected = purity == p,
                                onClick = { purity = p },
                                label = { Text(p.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { weight = it; formError = null },
                            label = { Text("Weight (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rate,
                            onValueChange = { rate = it; formError = null },
                            label = { Text("Rate ₹/g") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = makingType == MakingChargeType.PERCENTAGE,
                            onClick = { makingType = MakingChargeType.PERCENTAGE },
                            label = { Text("Making %") }
                        )
                        FilterChip(
                            selected = makingType == MakingChargeType.FIXED,
                            onClick = { makingType = MakingChargeType.FIXED },
                            label = { Text("Making ₹") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = making,
                            onValueChange = { making = it },
                            label = { Text("Making") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = wastage,
                            onValueChange = { wastage = it },
                            label = { Text("Wastage %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stone,
                            onValueChange = { stone = it },
                            label = { Text("Stone ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = gst,
                            onValueChange = { gst = it },
                            label = { Text("GST %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (formError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(formError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val w = weight.toDoubleOrNull()
                    val r = rate.toDoubleOrNull()
                    if (shopName.isBlank()) {
                        formError = "Please enter the shop name."
                        return@Button
                    }
                    if (w == null || w <= 0.0 || r == null || r <= 0.0) {
                        formError = "Weight and rate must be greater than 0."
                        return@Button
                    }
                    onAddQuotation(
                        shopName,
                        itemName,
                        purity,
                        w,
                        r,
                        makingType,
                        making.toDoubleOrNull() ?: 0.0,
                        wastage.toDoubleOrNull() ?: 0.0,
                        stone.toDoubleOrNull() ?: 0.0,
                        gst.toDoubleOrNull() ?: 3.0
                    )
                    showAddDialog = false
                }) {
                    Text("Add Quote")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
