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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.SavedCalculation
import com.example.domain.CurrencyFormatter
import com.example.domain.GoldPurity
import com.example.domain.MakingChargeType
import com.example.domain.MetalType
import com.example.domain.SilverPurity
import com.example.export.QuotationExporter
import com.example.localization.LocalGoldMateStrings
import com.example.ui.BudgetPlannerUiState
import com.example.ui.CalculatorUiState
import com.example.ui.PurityConverterUiState
import com.example.ui.components.BreakdownLineItem
import com.example.ui.theme.TabularHeroStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    calculatorState: CalculatorUiState,
    purityState: PurityConverterUiState,
    budgetState: BudgetPlannerUiState,
    onUpdateMetalType: (MetalType) -> Unit,
    onUpdatePurity: (String) -> Unit,
    onUseLiveRate: () -> Unit,
    onUpdateInputs: (
        title: String?,
        shopName: String?,
        weightInput: String?,
        rateInput: String?,
        makingType: MakingChargeType?,
        makingInput: String?,
        wastageInput: String?,
        stoneInput: String?,
        gstInput: String?
    ) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onExportPdf: (SavedCalculation) -> Unit,
    onUpdatePurityConverter: (String?, GoldPurity?) -> Unit,
    onUpdateBudgetPlanner: (String?, GoldPurity?, String?, String?, String?, String?) -> Unit,
    onApplyBudgetToCalculator: (Double, GoldPurity) -> Unit
) {
    val strings = LocalGoldMateStrings.current
    val context = LocalContext.current
    var selectedSubTab by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = strings.tabCalculator,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(strings.smartCalculator, strings.purityConverter, strings.budgetPlanner)
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedSubTab == index,
                        onClick = { selectedSubTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("calc_subtab_$index")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedSubTab) {
                0 -> {
                    // Metal Type Toggle (Gold / Silver)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = calculatorState.metalType == MetalType.GOLD,
                            onClick = { onUpdateMetalType(MetalType.GOLD) },
                            label = { Text(strings.metalGold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("chip_metal_gold")
                        )
                        FilterChip(
                            selected = calculatorState.metalType == MetalType.SILVER,
                            onClick = { onUpdateMetalType(MetalType.SILVER) },
                            label = { Text(strings.metalSilver) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("chip_metal_silver")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.selectPurity,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val purities = if (calculatorState.metalType == MetalType.GOLD) {
                        GoldPurity.entries.map { it.label to it.percentageLabel }
                    } else {
                        SilverPurity.entries.map { it.label to it.percentageLabel }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        purities.forEach { (label, pct) ->
                            FilterChip(
                                selected = calculatorState.purity == label,
                                onClick = { onUpdatePurity(label) },
                                label = { Text("$label ($pct)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("purity_chip_$label")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Weight & Rate Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = calculatorState.weightInput,
                            onValueChange = { onUpdateInputs(null, null, it, null, null, null, null, null, null) },
                            label = { Text(strings.weightGrams) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_weight_input")
                        )
                        OutlinedTextField(
                            value = calculatorState.rateInput,
                            onValueChange = { onUpdateInputs(null, null, null, it, null, null, null, null, null) },
                            label = { Text(strings.ratePerGram) },
                            trailingIcon = {
                                TextButton(onClick = onUseLiveRate) {
                                    Text(strings.useLiveRate, style = MaterialTheme.typography.labelSmall)
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("calc_rate_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Making Charges Type + Input
                    Text(
                        text = strings.makingCharges,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = calculatorState.makingChargeType == MakingChargeType.PERCENTAGE,
                            onClick = { onUpdateInputs(null, null, null, null, MakingChargeType.PERCENTAGE, null, null, null, null) },
                            label = { Text(strings.percentageMode) }
                        )
                        FilterChip(
                            selected = calculatorState.makingChargeType == MakingChargeType.FIXED,
                            onClick = { onUpdateInputs(null, null, null, null, MakingChargeType.FIXED, null, null, null, null) },
                            label = { Text(strings.fixedMode) }
                        )
                        OutlinedTextField(
                            value = calculatorState.makingInput,
                            onValueChange = { onUpdateInputs(null, null, null, null, null, it, null, null, null) },
                            label = { Text(if (calculatorState.makingChargeType == MakingChargeType.PERCENTAGE) "%" else "₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_making_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Wastage, Stone, GST
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = calculatorState.wastageInput,
                            onValueChange = { onUpdateInputs(null, null, null, null, null, null, it, null, null) },
                            label = { Text(strings.wastagePercent) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_wastage_input")
                        )
                        OutlinedTextField(
                            value = calculatorState.stoneInput,
                            onValueChange = { onUpdateInputs(null, null, null, null, null, null, null, it, null) },
                            label = { Text(strings.stoneCharges) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_stone_input")
                        )
                        OutlinedTextField(
                            value = calculatorState.gstInput,
                            onValueChange = { onUpdateInputs(null, null, null, null, null, null, null, null, it) },
                            label = { Text(strings.gstPercent) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("calc_gst_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Title & Shop Name
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = calculatorState.title,
                            onValueChange = { onUpdateInputs(it, null, null, null, null, null, null, null, null) },
                            label = { Text(strings.itemTitleOptional) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = calculatorState.shopName,
                            onValueChange = { onUpdateInputs(null, it, null, null, null, null, null, null, null) },
                            label = { Text(strings.shopNameOptional) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (calculatorState.validationError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = calculatorState.validationError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Reset, Calculate, Save Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReset,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("calc_reset_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.reset)
                        }
                        Button(
                            onClick = onCalculate,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(48.dp)
                                .testTag("calc_calculate_button")
                        ) {
                            Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.calculate)
                        }
                        Button(
                            onClick = onSave,
                            enabled = !calculatorState.isSaving,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("calc_save_button")
                        ) {
                            if (calculatorState.isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.save)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Transparent Price Breakdown Card
                    val b = calculatorState.breakdown
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = strings.priceBreakdown,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            BreakdownLineItem(strings.metalValueLabel, CurrencyFormatter.formatInr(b.metalValue))
                            BreakdownLineItem(strings.makingValueLabel, CurrencyFormatter.formatInr(b.makingCharges))
                            BreakdownLineItem(strings.wastageValueLabel, CurrencyFormatter.formatInr(b.wastageValue))
                            BreakdownLineItem(strings.stoneValueLabel, CurrencyFormatter.formatInr(b.stoneCharges))
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            BreakdownLineItem(strings.subtotalLabel, CurrencyFormatter.formatInr(b.subtotal), isHighlighted = true)
                            BreakdownLineItem(
                                "${strings.gstValueLabel} (${calculatorState.gstInput.ifBlank { "3" }}%)",
                                CurrencyFormatter.formatInr(b.gstAmount)
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                            Text(
                                text = strings.finalPriceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatInr(b.finalPrice),
                                style = TabularHeroStyle,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val currentModel = SavedCalculation(
                                    title = calculatorState.title.ifBlank { "${calculatorState.purity} ${calculatorState.metalType.name}" },
                                    metalType = calculatorState.metalType.name,
                                    purity = calculatorState.purity,
                                    weightGrams = b.weightGrams,
                                    ratePerGram = b.ratePerGram,
                                    makingChargeType = calculatorState.makingChargeType.name,
                                    makingChargeInput = calculatorState.makingInput.toDoubleOrNull() ?: 0.0,
                                    makingChargeAmount = b.makingCharges,
                                    wastagePercentage = calculatorState.wastageInput.toDoubleOrNull() ?: 0.0,
                                    wastageAmount = b.wastageValue,
                                    stoneCharges = b.stoneCharges,
                                    gstPercentage = calculatorState.gstInput.toDoubleOrNull() ?: 3.0,
                                    gstAmount = b.gstAmount,
                                    metalValue = b.metalValue,
                                    subtotal = b.subtotal,
                                    finalPrice = b.finalPrice,
                                    shopName = calculatorState.shopName.ifBlank { null }
                                )
                                OutlinedButton(
                                    onClick = { onExportPdf(currentModel) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("calc_export_pdf")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.exportPdf)
                                }
                                OutlinedButton(
                                    onClick = { QuotationExporter.shareViaWhatsApp(context, currentModel) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("calc_share_whatsapp")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.shareWhatsapp)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // GOLD PURITY CONVERTER
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Gold Purity Reference & Converter",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "24K = 99.9% • 22K = 91.67% • 18K = 75.0% • 14K = 58.33%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = purityState.weightInput,
                                onValueChange = { onUpdatePurityConverter(it, null) },
                                label = { Text(strings.weightGrams) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GoldPurity.entries.forEach { p ->
                                    FilterChip(
                                        selected = purityState.sourcePurity == p,
                                        onClick = { onUpdatePurityConverter(null, p) },
                                        label = { Text("${p.label} (${p.percentageLabel})") }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            purityState.rows.forEach { row ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "${row.purity.label} (${row.purity.percentageLabel})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Pure Gold: ${String.format("%.3f", row.pureGoldGrams)} g",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${String.format("%.3f", row.equivalentJewelleryGrams)} g",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (row.estimatedTotalValue > 0.0) {
                                                Text(
                                                    text = CurrencyFormatter.formatInr(row.estimatedTotalValue),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // JEWELLERY BUDGET PLANNER
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Jewellery Budget Planner",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Enter your total budget (₹) to calculate the maximum gold weight you can buy after making, wastage & GST.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = budgetState.budgetInput,
                                onValueChange = { onUpdateBudgetPlanner(it, null, null, null, null, null) },
                                label = { Text("Total Budget (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GoldPurity.entries.forEach { p ->
                                    FilterChip(
                                        selected = budgetState.purity == p,
                                        onClick = { onUpdateBudgetPlanner(null, p, null, null, null, null) },
                                        label = { Text(p.label) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = budgetState.makingPercentInput,
                                    onValueChange = { onUpdateBudgetPlanner(null, null, it, null, null, null) },
                                    label = { Text("Making %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = budgetState.wastagePercentInput,
                                    onValueChange = { onUpdateBudgetPlanner(null, null, null, it, null, null) },
                                    label = { Text("Wastage %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = budgetState.gstPercentInput,
                                    onValueChange = { onUpdateBudgetPlanner(null, null, null, null, null, it) },
                                    label = { Text("GST %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Estimated Affordable ${budgetState.purity.label} Weight",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${String.format("%.2f", budgetState.maxAffordableGrams)} grams",
                                        style = TabularHeroStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (budgetState.maxAffordableGrams > 0.0) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = {
                                                onApplyBudgetToCalculator(budgetState.maxAffordableGrams, budgetState.purity)
                                                selectedSubTab = 0
                                            },
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text("Load into Calculator")
                                        }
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
}
