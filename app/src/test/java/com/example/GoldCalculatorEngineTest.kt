package com.example

import com.example.domain.GoldCalculatorEngine
import com.example.domain.GoldPurity
import com.example.domain.MakingChargeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoldCalculatorEngineTest {

    @Test
    fun percentageMakingChargeCalculationMatchesFormula() {
        val result = GoldCalculatorEngine.calculate(
            weightGrams = 10.0,
            ratePerGram = 7000.0,
            makingChargeType = MakingChargeType.PERCENTAGE,
            makingChargeInput = 12.0,
            wastagePercentage = 2.0,
            stoneCharges = 1500.0,
            gstPercentage = 3.0
        )

        // Gold Value = 10 * 7000 = 70000
        assertEquals(70000.0, result.metalValue, 0.01)
        // Making = 70000 * 12 / 100 = 8400
        assertEquals(8400.0, result.makingCharges, 0.01)
        // Wastage = 70000 * 2 / 100 = 1400
        assertEquals(1400.0, result.wastageValue, 0.01)
        // Subtotal = 70000 + 8400 + 1400 + 1500 = 81300
        assertEquals(81300.0, result.subtotal, 0.01)
        // GST = 81300 * 3 / 100 = 2439
        assertEquals(2439.0, result.gstAmount, 0.01)
        // Final = 81300 + 2439 = 83739
        assertEquals(83739.0, result.finalPrice, 0.01)
    }

    @Test
    fun fixedMakingChargeCalculationMatchesFormula() {
        val result = GoldCalculatorEngine.calculate(
            weightGrams = 8.0,
            ratePerGram = 7500.0,
            makingChargeType = MakingChargeType.FIXED,
            makingChargeInput = 4500.0,
            wastagePercentage = 0.0,
            stoneCharges = 0.0,
            gstPercentage = 3.0
        )

        assertEquals(60000.0, result.metalValue, 0.01)
        assertEquals(4500.0, result.makingCharges, 0.01)
        assertEquals(64500.0, result.subtotal, 0.01)
        assertEquals(1935.0, result.gstAmount, 0.01)
        assertEquals(66435.0, result.finalPrice, 0.01)
    }

    @Test
    fun purityConversionPreservesPureGoldContent() {
        val rows = GoldCalculatorEngine.convertPurity(
            weightGrams = 10.0,
            sourcePurity = GoldPurity.K22,
            rate24kPerGram = 8000.0
        )
        val row24k = rows.first { it.purity == GoldPurity.K24 }
        val row18k = rows.first { it.purity == GoldPurity.K18 }

        // 10g of 22K = 9.167g pure gold
        assertEquals(9.167, row24k.pureGoldGrams, 0.01)
        assertEquals(9.176, row24k.equivalentJewelleryGrams, 0.02)
        // 9.167 / 0.75 = 12.223g of 18K
        assertEquals(12.223, row18k.equivalentJewelleryGrams, 0.01)
    }

    @Test
    fun budgetPlannerComputesAffordableWeight() {
        val grams = GoldCalculatorEngine.maxAffordableWeight(
            budgetInr = 100000.0,
            ratePerGram = 7400.0,
            makingPercentage = 12.0,
            wastagePercentage = 2.0,
            stoneCharges = 0.0,
            gstPercentage = 3.0
        )
        assertTrue(grams > 10.0 && grams < 13.0)
    }
}
