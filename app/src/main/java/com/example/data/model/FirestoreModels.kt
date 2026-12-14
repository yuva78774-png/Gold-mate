package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "GoldMate User",
    val email: String? = null,
    val preferredCity: String = "Chennai",
    val preferredLanguage: String = "en",
    val darkThemeEnabled: Boolean = true,
    val favoritePurity: String = "22K",
    val calculationCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("displayName", displayName.take(80).ifBlank { "GoldMate User" })
        if (!email.isNullOrBlank()) put("email", email.take(120))
        put("preferredCity", preferredCity.take(50).ifBlank { "Chennai" })
        put("preferredLanguage", if (preferredLanguage in listOf("en", "ta")) preferredLanguage else "en")
        put("darkThemeEnabled", darkThemeEnabled)
        put("favoritePurity", if (favoritePurity in listOf("24K", "22K", "18K", "14K")) favoritePurity else "22K")
        put("calculationCount", calculationCount.coerceAtLeast(0L))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class SavedCalculation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val metalType: String = "GOLD",
    val purity: String = "22K",
    val weightGrams: Double = 0.0,
    val ratePerGram: Double = 0.0,
    val makingChargeType: String = "PERCENTAGE",
    val makingChargeInput: Double = 0.0,
    val makingChargeAmount: Double = 0.0,
    val wastagePercentage: Double = 0.0,
    val wastageAmount: Double = 0.0,
    val stoneCharges: Double = 0.0,
    val gstPercentage: Double = 3.0,
    val gstAmount: Double = 0.0,
    val metalValue: Double = 0.0,
    val subtotal: Double = 0.0,
    val finalPrice: Double = 0.0,
    val shopName: String? = null,
    val notes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("title", title.take(100).ifBlank { "$purity Jewellery Quote" })
        put("metalType", if (metalType in listOf("GOLD", "SILVER")) metalType else "GOLD")
        put("purity", purity)
        put("weightGrams", weightGrams.coerceIn(0.001, 100000.0))
        put("ratePerGram", ratePerGram.coerceIn(0.0, 1000000.0))
        put("makingChargeType", if (makingChargeType in listOf("PERCENTAGE", "FIXED")) makingChargeType else "PERCENTAGE")
        put("makingChargeInput", makingChargeInput.coerceIn(0.0, 10000000.0))
        put("makingChargeAmount", makingChargeAmount.coerceAtLeast(0.0))
        put("wastagePercentage", wastagePercentage.coerceIn(0.0, 100.0))
        put("wastageAmount", wastageAmount.coerceAtLeast(0.0))
        put("stoneCharges", stoneCharges.coerceIn(0.0, 10000000.0))
        put("gstPercentage", gstPercentage.coerceIn(0.0, 50.0))
        put("gstAmount", gstAmount.coerceAtLeast(0.0))
        put("metalValue", metalValue.coerceAtLeast(0.0))
        put("subtotal", subtotal.coerceAtLeast(0.0))
        put("finalPrice", finalPrice.coerceAtLeast(0.0))
        if (!shopName.isNullOrBlank()) put("shopName", shopName.take(80))
        if (!notes.isNullOrBlank()) put("notes", notes.take(300))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("title", title.take(100).ifBlank { "$purity Jewellery Quote" })
        put("metalType", if (metalType in listOf("GOLD", "SILVER")) metalType else "GOLD")
        put("purity", purity)
        put("weightGrams", weightGrams.coerceIn(0.001, 100000.0))
        put("ratePerGram", ratePerGram.coerceIn(0.0, 1000000.0))
        put("makingChargeType", if (makingChargeType in listOf("PERCENTAGE", "FIXED")) makingChargeType else "PERCENTAGE")
        put("makingChargeInput", makingChargeInput.coerceIn(0.0, 10000000.0))
        put("makingChargeAmount", makingChargeAmount.coerceAtLeast(0.0))
        put("wastagePercentage", wastagePercentage.coerceIn(0.0, 100.0))
        put("wastageAmount", wastageAmount.coerceAtLeast(0.0))
        put("stoneCharges", stoneCharges.coerceAtLeast(0.0))
        put("gstPercentage", gstPercentage.coerceIn(0.0, 50.0))
        put("gstAmount", gstAmount.coerceAtLeast(0.0))
        put("metalValue", metalValue.coerceAtLeast(0.0))
        put("subtotal", subtotal.coerceAtLeast(0.0))
        put("finalPrice", finalPrice.coerceAtLeast(0.0))
        if (!shopName.isNullOrBlank()) put("shopName", shopName.take(80))
        if (!notes.isNullOrBlank()) put("notes", notes.take(300))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class ShopQuotation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "",
    val itemName: String = "",
    val purity: String = "22K",
    val weightGrams: Double = 0.0,
    val ratePerGram: Double = 0.0,
    val makingChargeType: String = "PERCENTAGE",
    val makingChargeInput: Double = 0.0,
    val makingChargeAmount: Double = 0.0,
    val wastagePercentage: Double = 0.0,
    val wastageAmount: Double = 0.0,
    val stoneCharges: Double = 0.0,
    val gstPercentage: Double = 3.0,
    val gstAmount: Double = 0.0,
    val finalPrice: Double = 0.0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "shopName" to shopName.take(80).ifBlank { "Jewellery Shop" },
        "itemName" to itemName.take(80).ifBlank { "$purity Ornament" },
        "purity" to if (purity in listOf("24K", "22K", "18K", "14K")) purity else "22K",
        "weightGrams" to weightGrams.coerceIn(0.001, 100000.0),
        "ratePerGram" to ratePerGram.coerceIn(1.0, 1000000.0),
        "makingChargeType" to if (makingChargeType in listOf("PERCENTAGE", "FIXED")) makingChargeType else "PERCENTAGE",
        "makingChargeInput" to makingChargeInput.coerceAtLeast(0.0),
        "makingChargeAmount" to makingChargeAmount.coerceAtLeast(0.0),
        "wastagePercentage" to wastagePercentage.coerceIn(0.0, 100.0),
        "wastageAmount" to wastageAmount.coerceAtLeast(0.0),
        "stoneCharges" to stoneCharges.coerceAtLeast(0.0),
        "gstPercentage" to gstPercentage.coerceIn(0.0, 50.0),
        "gstAmount" to gstAmount.coerceAtLeast(0.0),
        "finalPrice" to finalPrice.coerceAtLeast(0.0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PriceAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val metalType: String = "GOLD",
    val purity: String = "22K",
    val city: String = "Chennai",
    val targetRatePerGram: Double = 0.0,
    val direction: String = "BELOW",
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "metalType" to if (metalType in listOf("GOLD", "SILVER")) metalType else "GOLD",
        "purity" to if (purity in listOf("24K", "22K", "18K", "999")) purity else "22K",
        "city" to city.take(50).ifBlank { "Chennai" },
        "targetRatePerGram" to targetRatePerGram.coerceIn(1.0, 1000000.0),
        "direction" to if (direction in listOf("BELOW", "ABOVE")) direction else "BELOW",
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class MarketConfig(
    @DocumentId val id: String = "",
    val defaultGstPercent: Double = 3.0,
    val defaultMakingPercent: Double = 12.0,
    val defaultWastagePercent: Double = 2.0,
    val spotApiEnabled: Boolean = true,
    val spotApiProvider: String = "Gold-API + Frankfurter FX",
    val importDutyFactor: Double = 1.06,
    val adminOverrideActive: Boolean = false,
    val overrideGold24kPerGram: Double = 0.0,
    val overrideGold22kPerGram: Double = 0.0,
    val overrideGold18kPerGram: Double = 0.0,
    val overrideSilverPerGram: Double = 0.0,
    val rateSourceNote: String = "Live Bullion Spot + Indian Duty Adjustment",
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null
) {
    fun toWriteMap(adminUid: String): Map<String, Any> = mapOf(
        "defaultGstPercent" to defaultGstPercent.coerceIn(0.0, 50.0),
        "defaultMakingPercent" to defaultMakingPercent.coerceIn(0.0, 100.0),
        "defaultWastagePercent" to defaultWastagePercent.coerceIn(0.0, 100.0),
        "spotApiEnabled" to spotApiEnabled,
        "spotApiProvider" to spotApiProvider.take(80).ifBlank { "Gold-API + Frankfurter FX" },
        "importDutyFactor" to importDutyFactor.coerceIn(0.5, 2.0),
        "adminOverrideActive" to adminOverrideActive,
        "overrideGold24kPerGram" to overrideGold24kPerGram.coerceIn(0.0, 1000000.0),
        "overrideGold22kPerGram" to overrideGold22kPerGram.coerceIn(0.0, 1000000.0),
        "overrideGold18kPerGram" to overrideGold18kPerGram.coerceIn(0.0, 1000000.0),
        "overrideSilverPerGram" to overrideSilverPerGram.coerceIn(0.0, 100000.0),
        "rateSourceNote" to rateSourceNote.take(120),
        "updatedBy" to adminUid,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SupportedCity(
    @DocumentId val id: String = "",
    val name: String = "",
    val state: String = "",
    val premiumPerGram24k: Double = 0.0,
    val silverPremiumPerGram: Double = 0.0,
    val active: Boolean = true,
    val updatedAt: Timestamp? = null
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "name" to name.take(50).ifBlank { "Chennai" },
        "state" to state.take(50).ifBlank { "Tamil Nadu" },
        "premiumPerGram24k" to premiumPerGram24k.coerceIn(-1000.0, 5000.0),
        "silverPremiumPerGram" to silverPremiumPerGram.coerceIn(-500.0, 500.0),
        "active" to active,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        val defaultIndianCities: List<SupportedCity> = listOf(
            SupportedCity(id = "chennai", name = "Chennai", state = "Tamil Nadu", premiumPerGram24k = 0.0, silverPremiumPerGram = 0.0, active = true),
            SupportedCity(id = "mumbai", name = "Mumbai", state = "Maharashtra", premiumPerGram24k = 0.0, silverPremiumPerGram = 0.0, active = true),
            SupportedCity(id = "delhi", name = "Delhi", state = "Delhi NCR", premiumPerGram24k = 0.0, silverPremiumPerGram = 0.0, active = true),
            SupportedCity(id = "bengaluru", name = "Bengaluru", state = "Karnataka", premiumPerGram24k = 0.0, silverPremiumPerGram = 0.0, active = true),
            SupportedCity(id = "hyderabad", name = "Hyderabad", state = "Telangana", premiumPerGram24k = 0.0, silverPremiumPerGram = 0.0, active = true),
            SupportedCity(id = "kolkata", name = "Kolkata", state = "West Bengal", premiumPerGram24k = 0.0, silverPremiumPerGram = 0.0, active = true),
            SupportedCity(id = "coimbatore", name = "Coimbatore", state = "Tamil Nadu", premiumPerGram24k = 0.0, silverPremiumPerGram = 0.0, active = true),
            SupportedCity(id = "madurai", name = "Madurai", state = "Tamil Nadu", premiumPerGram24k = 0.0, silverPremiumPerGram = 0.0, active = true)
        )
    }
}
