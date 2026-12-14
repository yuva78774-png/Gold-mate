package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GoldMatePreferences
import com.example.data.model.ChartRange
import com.example.data.model.HistoryUiState
import com.example.data.model.LiveRatesState
import com.example.data.model.MarketConfig
import com.example.data.model.MarketRatesSnapshot
import com.example.data.model.PriceAlert
import com.example.data.model.SavedCalculation
import com.example.data.model.ShopQuotation
import com.example.data.model.SupportedCity
import com.example.data.model.UserProfile
import com.example.data.remote.GoldMarketApiService
import com.example.data.repository.GoldMateRepository
import com.example.domain.CalculationBreakdown
import com.example.domain.GoldCalculatorEngine
import com.example.domain.GoldPurity
import com.example.domain.MakingChargeType
import com.example.domain.MetalType
import com.example.domain.PurityConversionRow
import com.example.domain.SilverPurity
import com.example.localization.AppLanguage
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ListUiState<out T> {
    data object Loading : ListUiState<Nothing>
    data class Success<T>(val items: T) : ListUiState<T>
    data class Error(val message: String) : ListUiState<Nothing>
}

data class CalculatorUiState(
    val editingId: String = "",
    val title: String = "",
    val shopName: String = "",
    val metalType: MetalType = MetalType.GOLD,
    val purity: String = "22K",
    val weightInput: String = "10.0",
    val rateInput: String = "",
    val makingChargeType: MakingChargeType = MakingChargeType.PERCENTAGE,
    val makingInput: String = "12.0",
    val wastageInput: String = "2.0",
    val stoneInput: String = "0",
    val gstInput: String = "3.0",
    val validationError: String? = null,
    val breakdown: CalculationBreakdown = CalculationBreakdown(),
    val isSaving: Boolean = false
)

data class PurityConverterUiState(
    val weightInput: String = "10.0",
    val sourcePurity: GoldPurity = GoldPurity.K22,
    val rows: List<PurityConversionRow> = emptyList()
)

data class BudgetPlannerUiState(
    val budgetInput: String = "100000",
    val purity: GoldPurity = GoldPurity.K22,
    val makingPercentInput: String = "12.0",
    val wastagePercentInput: String = "2.0",
    val stoneChargesInput: String = "0",
    val gstPercentInput: String = "3.0",
    val maxAffordableGrams: Double = 0.0
)

class GoldMateViewModel(
    private val repository: GoldMateRepository,
    private val apiService: GoldMarketApiService,
    private val preferences: GoldMatePreferences,
    private val currentUserId: String,
    private val currentUser: FirebaseUser?
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val darkTheme: StateFlow<Boolean> = preferences.darkThemeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val language: StateFlow<AppLanguage> = preferences.languageFlow
        .map { AppLanguage.fromCode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.ENGLISH)

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            unwrapFirestoreCancellation(error, "userProfile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val marketConfig: StateFlow<MarketConfig> = repository.observeMarketConfig()
        .catch { error ->
            unwrapFirestoreCancellation(error, "marketConfig")
            emit(MarketConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MarketConfig())

    val cities: StateFlow<List<SupportedCity>> = repository.observeCities()
        .catch { error ->
            unwrapFirestoreCancellation(error, "cities")
            emit(SupportedCity.defaultIndianCities)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SupportedCity.defaultIndianCities)

    private val _selectedCityName = MutableStateFlow("Chennai")
    val selectedCity: StateFlow<SupportedCity> = combine(cities, _selectedCityName) { list, name ->
        val active = list.filter { it.active }.ifEmpty { SupportedCity.defaultIndianCities }
        active.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: active.first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SupportedCity.defaultIndianCities.first())

    val savedCalculations: StateFlow<ListUiState<List<SavedCalculation>>> =
        repository.observeSavedCalculations(currentUserId)
            .map<List<SavedCalculation>, ListUiState<List<SavedCalculation>>> { ListUiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreCancellation(error, "calculations")
                emit(ListUiState.Error(root.message ?: "Failed to load saved calculations"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ListUiState.Loading)

    val quotations: StateFlow<ListUiState<List<ShopQuotation>>> =
        repository.observeQuotations(currentUserId)
            .map<List<ShopQuotation>, ListUiState<List<ShopQuotation>>> { ListUiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreCancellation(error, "quotations")
                emit(ListUiState.Error(root.message ?: "Failed to load quotations"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ListUiState.Loading)

    val priceAlerts: StateFlow<ListUiState<List<PriceAlert>>> =
        repository.observeAlerts(currentUserId)
            .map<List<PriceAlert>, ListUiState<List<PriceAlert>>> { ListUiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreCancellation(error, "alerts")
                emit(ListUiState.Error(root.message ?: "Failed to load alerts"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ListUiState.Loading)

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _liveRatesState = MutableStateFlow<LiveRatesState>(LiveRatesState.Loading)
    val liveRatesState: StateFlow<LiveRatesState> = _liveRatesState.asStateFlow()

    private val _selectedChartRange = MutableStateFlow(ChartRange.MONTHLY)
    val selectedChartRange: StateFlow<ChartRange> = _selectedChartRange.asStateFlow()

    private val _historyState = MutableStateFlow<HistoryUiState>(HistoryUiState.Loading)
    val historyState: StateFlow<HistoryUiState> = _historyState.asStateFlow()

    private val _calculatorState = MutableStateFlow(CalculatorUiState())
    val calculatorState: StateFlow<CalculatorUiState> = _calculatorState.asStateFlow()

    private val _purityConverterState = MutableStateFlow(PurityConverterUiState())
    val purityConverterState: StateFlow<PurityConverterUiState> = _purityConverterState.asStateFlow()

    private val _budgetPlannerState = MutableStateFlow(BudgetPlannerUiState())
    val budgetPlannerState: StateFlow<BudgetPlannerUiState> = _budgetPlannerState.asStateFlow()

    private val _triggeredAlerts = MutableStateFlow<List<PriceAlert>>(emptyList())
    val triggeredAlerts: StateFlow<List<PriceAlert>> = _triggeredAlerts.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        initializeUserAndMarket()
    }

    private fun initializeUserAndMarket() {
        viewModelScope.launch {
            currentUser?.let { repository.ensureUserProfile(it) }
            val admin = repository.checkIsAdmin(currentUser)
            _isAdmin.value = admin
            if (admin) {
                repository.seedAdminDefaultsIfEmpty()
                observeAdminUsers()
            }
            refreshLiveRates()
        }

        // Sync user profile preferences & default rates into calculator
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile != null) {
                    _selectedCityName.value = profile.preferredCity
                    preferences.setDarkTheme(profile.darkThemeEnabled)
                    preferences.setLanguage(profile.preferredLanguage)
                }
            }
        }

        viewModelScope.launch {
            marketConfig.collect { cfg ->
                _calculatorState.update { state ->
                    if (state.editingId.isBlank()) {
                        state.copy(
                            gstInput = cfg.defaultGstPercent.toString(),
                            makingInput = cfg.defaultMakingPercent.toString(),
                            wastageInput = cfg.defaultWastagePercent.toString()
                        )
                    } else state
                }
                recalculate()
                if (cfg.adminOverrideActive) {
                    refreshLiveRates()
                }
            }
        }

        // Re-evaluate triggered alerts whenever live rates or alerts change
        viewModelScope.launch {
            combine(liveRatesState, priceAlerts) { rates, alertsState ->
                val snapshot = when (rates) {
                    is LiveRatesState.Available -> rates.snapshot
                    is LiveRatesState.Unavailable -> rates.cachedSnapshot
                    LiveRatesState.Loading -> null
                } ?: return@combine emptyList()
                val alerts = (alertsState as? ListUiState.Success)?.items ?: return@combine emptyList()
                alerts.filter { alert ->
                    if (!alert.active) return@filter false
                    val currentRate = snapshot.rateForPurity(alert.purity)
                    when (alert.direction) {
                        "BELOW" -> currentRate in 1.0..alert.targetRatePerGram
                        "ABOVE" -> currentRate >= alert.targetRatePerGram
                        else -> false
                    }
                }
            }.collect { triggered ->
                _triggeredAlerts.value = triggered
            }
        }
    }

    private fun observeAdminUsers() {
        viewModelScope.launch {
            repository.observeAllUsersForAdmin()
                .catch { error -> unwrapFirestoreCancellation(error, "adminUsers") }
                .collect { _adminUsers.value = it }
        }
    }

    fun refreshLiveRates() {
        viewModelScope.launch {
            val previous = when (val cur = _liveRatesState.value) {
                is LiveRatesState.Available -> cur.snapshot
                is LiveRatesState.Unavailable -> cur.cachedSnapshot
                LiveRatesState.Loading -> null
            } ?: preferences.loadCachedRates()

            if (previous == null) {
                _liveRatesState.value = LiveRatesState.Loading
            }
            val city = selectedCity.value
            val cfg = marketConfig.value
            val result = apiService.fetchLiveRates(city, cfg)
            result.fold(
                onSuccess = { snapshot ->
                    preferences.saveCachedRates(snapshot)
                    _liveRatesState.value = LiveRatesState.Available(snapshot)
                    // Auto-fill calculator rate if currently empty
                    if (_calculatorState.value.rateInput.isBlank()) {
                        val defaultRate = snapshot.rateForPurity(_calculatorState.value.purity)
                        _calculatorState.update { it.copy(rateInput = defaultRate.toString()) }
                        recalculate()
                    }
                    recomputePurityConverter()
                    recomputeBudgetPlanner()
                    loadHistory(_selectedChartRange.value)
                },
                onFailure = { error ->
                    _liveRatesState.value = LiveRatesState.Unavailable(
                        reason = error.message ?: "Unable to connect to live market data provider.",
                        cachedSnapshot = previous
                    )
                    recomputePurityConverter()
                    recomputeBudgetPlanner()
                    loadHistory(_selectedChartRange.value)
                }
            )
        }
    }

    fun selectCity(cityName: String) {
        _selectedCityName.value = cityName
        viewModelScope.launch {
            repository.updateUserPreferences(currentUserId, preferredCity = cityName)
            refreshLiveRates()
        }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDarkTheme(enabled)
            repository.updateUserPreferences(currentUserId, darkThemeEnabled = enabled)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(lang.code)
            repository.updateUserPreferences(currentUserId, preferredLanguage = lang.code)
        }
    }

    fun setFavoritePurity(purity: String) {
        viewModelScope.launch {
            repository.updateUserPreferences(currentUserId, favoritePurity = purity)
        }
    }

    fun selectChartRange(range: ChartRange) {
        _selectedChartRange.value = range
        loadHistory(range)
    }

    fun loadHistory(range: ChartRange = _selectedChartRange.value) {
        viewModelScope.launch {
            _historyState.value = HistoryUiState.Loading
            val usdInr = when (val cur = _liveRatesState.value) {
                is LiveRatesState.Available -> cur.snapshot.usdToInr
                is LiveRatesState.Unavailable -> cur.cachedSnapshot?.usdToInr ?: 0.0
                LiveRatesState.Loading -> 0.0
            }
            val result = apiService.fetchGoldHistory(range, usdInr, selectedCity.value, marketConfig.value)
            _historyState.value = result.fold(
                onSuccess = { (points, source) -> HistoryUiState.Success(points, source) },
                onFailure = { err -> HistoryUiState.Unavailable(err.message ?: "Historical market data unavailable.") }
            )
        }
    }

    // --- CALCULATOR ACTIONS ---
    fun updateMetalType(metalType: MetalType) {
        val defaultPurity = if (metalType == MetalType.GOLD) GoldPurity.K22.label else SilverPurity.S999.label
        val liveRate = currentSnapshotOrNull()?.rateForPurity(defaultPurity)
        _calculatorState.update {
            it.copy(
                metalType = metalType,
                purity = defaultPurity,
                rateInput = liveRate?.takeIf { r -> r > 0.0 }?.toString() ?: it.rateInput
            )
        }
        recalculate()
    }

    fun updatePurity(purity: String) {
        val liveRate = currentSnapshotOrNull()?.rateForPurity(purity)
        _calculatorState.update {
            it.copy(
                purity = purity,
                rateInput = liveRate?.takeIf { r -> r > 0.0 }?.toString() ?: it.rateInput
            )
        }
        recalculate()
    }

    fun applyLiveRateToCalculator() {
        val snapshot = currentSnapshotOrNull()
        if (snapshot == null) {
            _events.tryEmit("Live rate is currently unavailable. Please refresh or enter rate manually.")
            return
        }
        val rate = snapshot.rateForPurity(_calculatorState.value.purity)
        _calculatorState.update { it.copy(rateInput = rate.toString(), validationError = null) }
        recalculate()
    }

    fun updateCalculatorInputs(
        title: String? = null,
        shopName: String? = null,
        weightInput: String? = null,
        rateInput: String? = null,
        makingChargeType: MakingChargeType? = null,
        makingInput: String? = null,
        wastageInput: String? = null,
        stoneInput: String? = null,
        gstInput: String? = null
    ) {
        _calculatorState.update { s ->
            s.copy(
                title = title ?: s.title,
                shopName = shopName ?: s.shopName,
                weightInput = weightInput ?: s.weightInput,
                rateInput = rateInput ?: s.rateInput,
                makingChargeType = makingChargeType ?: s.makingChargeType,
                makingInput = makingInput ?: s.makingInput,
                wastageInput = wastageInput ?: s.wastageInput,
                stoneInput = stoneInput ?: s.stoneInput,
                gstInput = gstInput ?: s.gstInput,
                validationError = null
            )
        }
        recalculate()
    }

    fun recalculate(): Boolean {
        val s = _calculatorState.value
        val weight = s.weightInput.toDoubleOrNull()
        val rate = s.rateInput.toDoubleOrNull()
        val making = s.makingInput.toDoubleOrNull() ?: 0.0
        val wastage = s.wastageInput.toDoubleOrNull() ?: 0.0
        val stone = s.stoneInput.toDoubleOrNull() ?: 0.0
        val gst = s.gstInput.toDoubleOrNull() ?: 0.0

        val error = when {
            weight == null || weight <= 0.0 || weight > 100000.0 -> "Enter a valid weight between 0.01g and 100,000g."
            rate == null || rate < 0.0 || rate > 1000000.0 -> "Enter a valid rate per gram in ₹."
            making < 0.0 -> "Making charges cannot be negative."
            wastage < 0.0 || wastage > 100.0 -> "Wastage percentage must be between 0% and 100%."
            stone < 0.0 -> "Stone charges cannot be negative."
            gst < 0.0 || gst > 50.0 -> "GST percentage must be between 0% and 50%."
            else -> null
        }

        if (error != null) {
            _calculatorState.update { it.copy(validationError = error) }
            return false
        }

        val breakdown = GoldCalculatorEngine.calculate(
            weightGrams = weight!!,
            ratePerGram = rate!!,
            makingChargeType = s.makingChargeType,
            makingChargeInput = making,
            wastagePercentage = wastage,
            stoneCharges = stone,
            gstPercentage = gst
        )
        _calculatorState.update { it.copy(breakdown = breakdown, validationError = null) }
        return true
    }

    fun resetCalculator() {
        val cfg = marketConfig.value
        val liveRate = currentSnapshotOrNull()?.gold22kPerGram
        _calculatorState.value = CalculatorUiState(
            metalType = MetalType.GOLD,
            purity = "22K",
            weightInput = "10.0",
            rateInput = liveRate?.takeIf { it > 0.0 }?.toString() ?: "",
            makingInput = cfg.defaultMakingPercent.toString(),
            wastageInput = cfg.defaultWastagePercent.toString(),
            gstInput = cfg.defaultGstPercent.toString()
        )
        recalculate()
    }

    fun saveCurrentCalculation() {
        if (!recalculate()) return
        val s = _calculatorState.value
        val b = s.breakdown
        viewModelScope.launch {
            _calculatorState.update { it.copy(isSaving = true) }
            val calc = SavedCalculation(
                id = s.editingId,
                userId = currentUserId,
                title = s.title.trim().ifBlank { "${s.purity} ${s.metalType.name.lowercase().replaceFirstChar { it.uppercase() }} (${b.weightGrams}g)" },
                metalType = s.metalType.name,
                purity = s.purity,
                weightGrams = b.weightGrams,
                ratePerGram = b.ratePerGram,
                makingChargeType = s.makingChargeType.name,
                makingChargeInput = s.makingInput.toDoubleOrNull() ?: 0.0,
                makingChargeAmount = b.makingCharges,
                wastagePercentage = s.wastageInput.toDoubleOrNull() ?: 0.0,
                wastageAmount = b.wastageValue,
                stoneCharges = b.stoneCharges,
                gstPercentage = s.gstInput.toDoubleOrNull() ?: 3.0,
                gstAmount = b.gstAmount,
                metalValue = b.metalValue,
                subtotal = b.subtotal,
                finalPrice = b.finalPrice,
                shopName = s.shopName.trim().ifBlank { null }
            )
            val result = repository.saveCalculation(calc)
            _calculatorState.update { it.copy(isSaving = false, editingId = "") }
            result.fold(
                onSuccess = { _events.tryEmit("Calculation saved to your GoldMate history.") },
                onFailure = { err -> _events.tryEmit("Save failed: ${err.message}") }
            )
        }
    }

    fun loadCalculationIntoEditor(calc: SavedCalculation) {
        _calculatorState.value = CalculatorUiState(
            editingId = calc.id,
            title = calc.title,
            shopName = calc.shopName.orEmpty(),
            metalType = MetalType.fromRaw(calc.metalType),
            purity = calc.purity,
            weightInput = calc.weightGrams.toString(),
            rateInput = calc.ratePerGram.toString(),
            makingChargeType = MakingChargeType.fromRaw(calc.makingChargeType),
            makingInput = calc.makingChargeInput.toString(),
            wastageInput = calc.wastagePercentage.toString(),
            stoneInput = calc.stoneCharges.toString(),
            gstInput = calc.gstPercentage.toString()
        )
        recalculate()
    }

    fun deleteSavedCalculation(calcId: String) {
        viewModelScope.launch {
            repository.deleteCalculation(calcId).fold(
                onSuccess = { _events.tryEmit("Saved calculation deleted.") },
                onFailure = { err -> _events.tryEmit("Delete failed: ${err.message}") }
            )
        }
    }

    fun currentCalculatorAsSavedModel(): SavedCalculation {
        val s = _calculatorState.value
        val b = s.breakdown
        return SavedCalculation(
            id = s.editingId,
            userId = currentUserId,
            title = s.title.trim().ifBlank { "${s.purity} ${s.metalType.name} Quote" },
            metalType = s.metalType.name,
            purity = s.purity,
            weightGrams = b.weightGrams,
            ratePerGram = b.ratePerGram,
            makingChargeType = s.makingChargeType.name,
            makingChargeInput = s.makingInput.toDoubleOrNull() ?: 0.0,
            makingChargeAmount = b.makingCharges,
            wastagePercentage = s.wastageInput.toDoubleOrNull() ?: 0.0,
            wastageAmount = b.wastageValue,
            stoneCharges = b.stoneCharges,
            gstPercentage = s.gstInput.toDoubleOrNull() ?: 3.0,
            gstAmount = b.gstAmount,
            metalValue = b.metalValue,
            subtotal = b.subtotal,
            finalPrice = b.finalPrice,
            shopName = s.shopName.trim().ifBlank { null }
        )
    }

    // --- PURITY CONVERTER ---
    fun updatePurityConverter(weightInput: String? = null, sourcePurity: GoldPurity? = null) {
        _purityConverterState.update {
            it.copy(
                weightInput = weightInput ?: it.weightInput,
                sourcePurity = sourcePurity ?: it.sourcePurity
            )
        }
        recomputePurityConverter()
    }

    private fun recomputePurityConverter() {
        val s = _purityConverterState.value
        val weight = s.weightInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val rate24k = currentSnapshotOrNull()?.gold24kPerGram ?: 0.0
        val rows = GoldCalculatorEngine.convertPurity(weight, s.sourcePurity, rate24k)
        _purityConverterState.update { it.copy(rows = rows) }
    }

    // --- BUDGET PLANNER ---
    fun updateBudgetPlanner(
        budgetInput: String? = null,
        purity: GoldPurity? = null,
        makingPercentInput: String? = null,
        wastagePercentInput: String? = null,
        stoneChargesInput: String? = null,
        gstPercentInput: String? = null
    ) {
        _budgetPlannerState.update {
            it.copy(
                budgetInput = budgetInput ?: it.budgetInput,
                purity = purity ?: it.purity,
                makingPercentInput = makingPercentInput ?: it.makingPercentInput,
                wastagePercentInput = wastagePercentInput ?: it.wastagePercentInput,
                stoneChargesInput = stoneChargesInput ?: it.stoneChargesInput,
                gstPercentInput = gstPercentInput ?: it.gstPercentInput
            )
        }
        recomputeBudgetPlanner()
    }

    private fun recomputeBudgetPlanner() {
        val s = _budgetPlannerState.value
        val rate = currentSnapshotOrNull()?.rateForPurity(s.purity.label) ?: 0.0
        val grams = GoldCalculatorEngine.maxAffordableWeight(
            budgetInr = s.budgetInput.toDoubleOrNull() ?: 0.0,
            ratePerGram = rate,
            makingPercentage = s.makingPercentInput.toDoubleOrNull() ?: 0.0,
            wastagePercentage = s.wastagePercentInput.toDoubleOrNull() ?: 0.0,
            stoneCharges = s.stoneChargesInput.toDoubleOrNull() ?: 0.0,
            gstPercentage = s.gstPercentInput.toDoubleOrNull() ?: 3.0
        )
        _budgetPlannerState.update { it.copy(maxAffordableGrams = grams) }
    }

    // --- COMPARISON QUOTATIONS ---
    fun addQuotation(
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
    ) {
        val breakdown = GoldCalculatorEngine.calculate(
            weightGrams = weightGrams,
            ratePerGram = ratePerGram,
            makingChargeType = makingType,
            makingChargeInput = makingInput,
            wastagePercentage = wastagePercent,
            stoneCharges = stoneCharges,
            gstPercentage = gstPercent
        )
        viewModelScope.launch {
            val quote = ShopQuotation(
                userId = currentUserId,
                shopName = shopName.trim(),
                itemName = itemName.trim().ifBlank { "${purity.label} Jewellery" },
                purity = purity.label,
                weightGrams = weightGrams,
                ratePerGram = ratePerGram,
                makingChargeType = makingType.name,
                makingChargeInput = makingInput,
                makingChargeAmount = breakdown.makingCharges,
                wastagePercentage = wastagePercent,
                wastageAmount = breakdown.wastageValue,
                stoneCharges = breakdown.stoneCharges,
                gstPercentage = gstPercent,
                gstAmount = breakdown.gstAmount,
                finalPrice = breakdown.finalPrice
            )
            repository.saveQuotation(quote).fold(
                onSuccess = { _events.tryEmit("Shop quotation added to comparison.") },
                onFailure = { err -> _events.tryEmit("Failed to add quote: ${err.message}") }
            )
        }
    }

    fun deleteQuotation(quoteId: String) {
        viewModelScope.launch {
            repository.deleteQuotation(quoteId).fold(
                onSuccess = { _events.tryEmit("Quotation removed.") },
                onFailure = { err -> _events.tryEmit("Failed: ${err.message}") }
            )
        }
    }

    // --- PRICE ALERTS ---
    fun addPriceAlert(
        metalType: MetalType,
        purity: String,
        targetRate: Double,
        direction: String
    ) {
        viewModelScope.launch {
            val alert = PriceAlert(
                userId = currentUserId,
                metalType = metalType.name,
                purity = purity,
                city = selectedCity.value.name,
                targetRatePerGram = targetRate,
                direction = direction,
                active = true
            )
            repository.saveAlert(alert).fold(
                onSuccess = { _events.tryEmit("Price alert active for ${selectedCity.value.name}.") },
                onFailure = { err -> _events.tryEmit("Failed to create alert: ${err.message}") }
            )
        }
    }

    fun toggleAlert(alertId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleAlert(alertId, active)
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            repository.deleteAlert(alertId)
        }
    }

    // --- ADMIN ACTIONS ---
    fun saveAdminMarketConfig(config: MarketConfig) {
        viewModelScope.launch {
            repository.updateMarketConfig(config).fold(
                onSuccess = {
                    _events.tryEmit("Market & calculation settings updated.")
                    refreshLiveRates()
                },
                onFailure = { err -> _events.tryEmit("Admin update failed: ${err.message}") }
            )
        }
    }

    fun upsertAdminCity(city: SupportedCity) {
        viewModelScope.launch {
            repository.upsertCity(city).fold(
                onSuccess = { _events.tryEmit("City '${city.name}' saved.") },
                onFailure = { err -> _events.tryEmit("City save failed: ${err.message}") }
            )
        }
    }

    fun deleteAdminCity(cityId: String) {
        viewModelScope.launch {
            repository.deleteCity(cityId).fold(
                onSuccess = { _events.tryEmit("City removed.") },
                onFailure = { err -> _events.tryEmit("Delete failed: ${err.message}") }
            )
        }
    }

    fun currentSnapshotOrNull(): MarketRatesSnapshot? = when (val cur = _liveRatesState.value) {
        is LiveRatesState.Available -> cur.snapshot
        is LiveRatesState.Unavailable -> cur.cachedSnapshot
        LiveRatesState.Loading -> null
    }

    private fun unwrapFirestoreCancellation(error: Throwable, streamName: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w("GoldMateVM", "Stream error in $streamName", root)
        return root
    }
}
