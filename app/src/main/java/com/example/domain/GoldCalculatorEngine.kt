package com.example.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class MetalType {
    GOLD,
    SILVER;

    companion object {
        fun fromRaw(raw: String?): MetalType =
            entries.firstOrNull { it.name == raw } ?: GOLD
    }
}

enum class GoldPurity(val label: String, val purityFraction: Double, val percentageLabel: String) {
    K24("24K", 0.999, "99.9%"),
    K22("22K", 0.9167, "91.67%"),
    K18("18K", 0.750, "75.0%"),
    K14("14K", 0.5833, "58.33%");

    companion object {
        fun fromLabel(label: String?): GoldPurity =
            entries.firstOrNull { it.label == label } ?: K22
    }
}

enum class SilverPurity(val label: String, val purityFraction: Double, val percentageLabel: String) {
    S999("999", 0.999, "99.9% Fine"),
    S925("925", 0.925, "92.5% Sterling");

    companion object {
        fun fromLabel(label: String?): SilverPurity =
            entries.firstOrNull { it.label == label } ?: S999
    }
}

enum class MakingChargeType {
    PERCENTAGE,
    FIXED;

    companion object {
        fun fromRaw(raw: String?): MakingChargeType =
            entries.firstOrNull { it.name == raw } ?: PERCENTAGE
    }
}

data class CalculationBreakdown(
    val weightGrams: Double = 0.0,
    val ratePerGram: Double = 0.0,
    val metalValue: Double = 0.0,
    val makingCharges: Double = 0.0,
    val wastageValue: Double = 0.0,
    val stoneCharges: Double = 0.0,
    val subtotal: Double = 0.0,
    val gstAmount: Double = 0.0,
    val finalPrice: Double = 0.0
)

data class PurityConversionRow(
    val purity: GoldPurity,
    val equivalentJewelleryGrams: Double,
    val pureGoldGrams: Double,
    val estimatedRatePerGram: Double,
    val estimatedTotalValue: Double
)

object GoldCalculatorEngine {
    private val HUNDRED = BigDecimal("100")
    private val MC = MathContext(16, RoundingMode.HALF_UP)

    fun calculate(
        weightGrams: Double,
        ratePerGram: Double,
        makingChargeType: MakingChargeType,
        makingChargeInput: Double,
        wastagePercentage: Double,
        stoneCharges: Double,
        gstPercentage: Double
    ): CalculationBreakdown {
        if (weightGrams <= 0.0 || ratePerGram < 0.0) {
            return CalculationBreakdown()
        }
        val w = BigDecimal.valueOf(weightGrams)
        val r = BigDecimal.valueOf(ratePerGram)
        val makingIn = BigDecimal.valueOf(makingChargeInput.coerceAtLeast(0.0))
        val wastagePct = BigDecimal.valueOf(wastagePercentage.coerceAtLeast(0.0))
        val stone = BigDecimal.valueOf(stoneCharges.coerceAtLeast(0.0))
        val gstPct = BigDecimal.valueOf(gstPercentage.coerceAtLeast(0.0))

        val metalValue = w.multiply(r, MC).setScale(2, RoundingMode.HALF_UP)

        val makingCharges = when (makingChargeType) {
            MakingChargeType.PERCENTAGE ->
                metalValue.multiply(makingIn, MC).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            MakingChargeType.FIXED ->
                makingIn.setScale(2, RoundingMode.HALF_UP)
        }

        val wastageValue = metalValue.multiply(wastagePct, MC).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val subtotal = metalValue
            .add(makingCharges)
            .add(wastageValue)
            .add(stone.setScale(2, RoundingMode.HALF_UP))
            .setScale(2, RoundingMode.HALF_UP)

        val gstAmount = subtotal.multiply(gstPct, MC).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val finalPrice = subtotal.add(gstAmount).setScale(2, RoundingMode.HALF_UP)

        return CalculationBreakdown(
            weightGrams = weightGrams,
            ratePerGram = ratePerGram,
            metalValue = metalValue.toDouble(),
            makingCharges = makingCharges.toDouble(),
            wastageValue = wastageValue.toDouble(),
            stoneCharges = stone.setScale(2, RoundingMode.HALF_UP).toDouble(),
            subtotal = subtotal.toDouble(),
            gstAmount = gstAmount.toDouble(),
            finalPrice = finalPrice.toDouble()
        )
    }

    /**
     * Converts a given jewellery weight in [sourcePurity] into equivalent jewellery weights
     * containing the exact same pure 24K gold mass across all gold purities.
     */
    fun convertPurity(
        weightGrams: Double,
        sourcePurity: GoldPurity,
        rate24kPerGram: Double
    ): List<PurityConversionRow> {
        val safeWeight = weightGrams.coerceAtLeast(0.0)
        val pureGoldMass = safeWeight * sourcePurity.purityFraction
        return GoldPurity.entries.map { target ->
            val equivWeight = if (target.purityFraction > 0.0) {
                pureGoldMass / target.purityFraction
            } else 0.0
            val purityRate = rate24kPerGram * (target.purityFraction / GoldPurity.K24.purityFraction)
            PurityConversionRow(
                purity = target,
                equivalentJewelleryGrams = roundTo(equivWeight, 3),
                pureGoldGrams = roundTo(pureGoldMass, 3),
                estimatedRatePerGram = roundTo(purityRate, 2),
                estimatedTotalValue = roundTo(equivWeight * purityRate, 2)
            )
        }
    }

    /**
     * Calculates maximum affordable gold weight (grams) for a given total budget in INR.
     */
    fun maxAffordableWeight(
        budgetInr: Double,
        ratePerGram: Double,
        makingPercentage: Double,
        wastagePercentage: Double,
        stoneCharges: Double,
        gstPercentage: Double
    ): Double {
        if (budgetInr <= 0.0 || ratePerGram <= 0.0) return 0.0
        val preGstBudget = budgetInr / (1.0 + gstPercentage.coerceAtLeast(0.0) / 100.0)
        val availableForGoldAndMaking = (preGstBudget - stoneCharges.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val effectiveMultiplier = ratePerGram * (1.0 + (makingPercentage.coerceAtLeast(0.0) + wastagePercentage.coerceAtLeast(0.0)) / 100.0)
        if (effectiveMultiplier <= 0.0) return 0.0
        return roundTo(availableForGoldAndMaking / effectiveMultiplier, 3)
    }

    private fun roundTo(value: Double, decimals: Int): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        return BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).toDouble()
    }
}
