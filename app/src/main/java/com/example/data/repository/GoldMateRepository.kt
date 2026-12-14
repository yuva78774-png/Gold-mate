package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.MarketConfig
import com.example.data.model.PriceAlert
import com.example.data.model.SavedCalculation
import com.example.data.model.ShopQuotation
import com.example.data.model.SupportedCity
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GoldMateRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun checkIsAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        if (user.email == BOOTSTRAP_ADMIN_EMAIL && user.isEmailVerified) return true
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/${user.uid}")
            false
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val ref = db.collection("users").document(user.uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val profile = UserProfile(
                    userId = user.uid,
                    displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "GoldMate User",
                    email = user.email,
                    preferredCity = "Chennai",
                    preferredLanguage = "en",
                    darkThemeEnabled = true,
                    favoritePurity = "22K",
                    calculationCount = 0L
                )
                ref.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowIfPureCancellation(error, OperationType.GET, path, userId)
                }
        )
    }

    suspend fun updateUserPreferences(
        userId: String,
        preferredCity: String? = null,
        preferredLanguage: String? = null,
        darkThemeEnabled: Boolean? = null,
        favoritePurity: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val updates = buildMap<String, Any> {
                if (!preferredCity.isNullOrBlank()) put("preferredCity", preferredCity.take(50))
                if (preferredLanguage in listOf("en", "ta")) put("preferredLanguage", preferredLanguage!!)
                if (darkThemeEnabled != null) put("darkThemeEnabled", darkThemeEnabled)
                if (favoritePurity in listOf("24K", "22K", "18K", "14K")) put("favoritePurity", favoritePurity!!)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeSavedCalculations(userId: String): Flow<List<SavedCalculation>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/calculations"
        emitAll(
            db.collection("users").document(userId).collection("calculations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedCalculation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun saveCalculation(calculation: SavedCalculation): Result<Unit> {
        var path = "users/unknown/calculations"
        return try {
            val uid = requireUserId()
            require(calculation.weightGrams > 0.0) { "Weight must be greater than 0g" }
            val col = db.collection("users").document(uid).collection("calculations")
            if (calculation.id.isBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(calculation.toCreateMap(uid)).await()
                // Increment user's saved calculation counter
                db.collection("users").document(uid).update(
                    mapOf(
                        "calculationCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = col.document(calculation.id)
                path = docRef.path
                docRef.update(calculation.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCalculation(calcId: String): Result<Unit> {
        var path = "users/unknown/calculations/$calcId"
        return try {
            val uid = requireUserId()
            require(calcId.isNotBlank()) { "Calculation ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("calculations").document(calcId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeQuotations(userId: String): Flow<List<ShopQuotation>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/quotations"
        emitAll(
            db.collection("users").document(userId).collection("quotations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopQuotation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.finalPrice }
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun saveQuotation(quotation: ShopQuotation): Result<Unit> {
        var path = "users/unknown/quotations"
        return try {
            val uid = requireUserId()
            require(quotation.shopName.isNotBlank()) { "Shop name is required" }
            require(quotation.weightGrams > 0.0) { "Weight must be greater than 0g" }
            require(quotation.ratePerGram > 0.0) { "Rate must be greater than 0" }
            val docRef = db.collection("users").document(uid).collection("quotations").document()
            path = docRef.path
            docRef.set(quotation.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuotation(quoteId: String): Result<Unit> {
        var path = "users/unknown/quotations/$quoteId"
        return try {
            val uid = requireUserId()
            require(quoteId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("quotations").document(quoteId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAlerts(userId: String): Flow<List<PriceAlert>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/alerts"
        emitAll(
            db.collection("users").document(userId).collection("alerts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PriceAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, OperationType.LIST, path, userId)
                }
        )
    }

    suspend fun saveAlert(alert: PriceAlert): Result<Unit> {
        var path = "users/unknown/alerts"
        return try {
            val uid = requireUserId()
            require(alert.targetRatePerGram > 0.0) { "Target rate must be greater than 0" }
            val docRef = db.collection("users").document(uid).collection("alerts").document()
            path = docRef.path
            docRef.set(alert.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAlert(alertId: String, active: Boolean): Result<Unit> {
        var path = "users/unknown/alerts/$alertId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("alerts").document(alertId)
            path = docRef.path
            docRef.update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAlert(alertId: String): Result<Unit> {
        var path = "users/unknown/alerts/$alertId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("alerts").document(alertId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMarketConfig(): Flow<MarketConfig> = flow {
        val uid = requireUserId()
        val path = "app_config/market"
        emitAll(
            db.collection("app_config").document("market")
                .snapshots()
                .map { snap ->
                    snap.toObject(MarketConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: MarketConfig()
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, OperationType.GET, path, uid)
                }
        )
    }

    suspend fun updateMarketConfig(config: MarketConfig): Result<Unit> {
        val path = "app_config/market"
        return try {
            val uid = requireUserId()
            db.collection("app_config").document("market")
                .set(config.toWriteMap(uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeCities(): Flow<List<SupportedCity>> = flow {
        val uid = requireUserId()
        val path = "cities"
        emitAll(
            db.collection("cities")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(SupportedCity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (list.isEmpty()) SupportedCity.defaultIndianCities else list.sortedBy { it.name }
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun upsertCity(city: SupportedCity): Result<Unit> {
        val cityId = city.id.ifBlank {
            city.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "city" }
        }
        val path = "cities/$cityId"
        return try {
            requireUserId()
            db.collection("cities").document(cityId).set(city.toWriteMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCity(cityId: String): Result<Unit> {
        val path = "cities/$cityId"
        return try {
            requireUserId()
            require(cityId.isNotBlank())
            db.collection("cities").document(cityId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedAdminDefaultsIfEmpty() {
        try {
            val uid = requireUserId()
            val configSnap = db.collection("app_config").document("market").get().await()
            if (!configSnap.exists()) {
                db.collection("app_config").document("market")
                    .set(MarketConfig().toWriteMap(uid))
                    .await()
            }
            val citiesSnap = db.collection("cities").limit(1).get().await()
            if (citiesSnap.isEmpty) {
                SupportedCity.defaultIndianCities.forEach { city ->
                    db.collection("cities").document(city.id).set(city.toWriteMap()).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/market")
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.calculationCount }
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, OperationType.LIST, path, uid)
                }
        )
    }

    private fun rethrowIfPureCancellation(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "yuva78774@gmail.com"
    }
}
