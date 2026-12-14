package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.local.GoldMatePreferences
import com.example.data.model.LiveRatesState
import com.example.data.remote.GoldMarketApiService
import com.example.data.repository.GoldMateRepository
import com.example.domain.MetalType
import com.example.export.QuotationExporter
import com.example.localization.AppLanguage
import com.example.localization.EnglishStrings
import com.example.localization.LocalGoldMateStrings
import com.example.localization.TamilStrings
import com.example.ui.GoldMateViewModel
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CompareScreen
import com.example.ui.screens.GoldRatesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.GoldMateTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

sealed class GoldMateTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Home : GoldMateTab("home", Icons.Filled.Home, Icons.Outlined.Home)
    data object Calculator : GoldMateTab("calculator", Icons.Filled.Calculate, Icons.Outlined.Calculate)
    data object GoldRates : GoldMateTab("gold_rates", Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Outlined.ShowChart)
    data object Compare : GoldMateTab("compare", Icons.AutoMirrored.Filled.CompareArrows, Icons.AutoMirrored.Outlined.CompareArrows)
    data object Profile : GoldMateTab("profile", Icons.Filled.Person, Icons.Outlined.Person)
}

private val ALL_TABS = listOf(
    GoldMateTab.Home,
    GoldMateTab.Calculator,
    GoldMateTab.GoldRates,
    GoldMateTab.Compare,
    GoldMateTab.Profile
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GoldMateRoot()
        }
    }
}

@Composable
fun GoldMateRoot(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val preferences = remember { GoldMatePreferences(context.applicationContext) }
    val darkThemePref by preferences.darkThemeFlow.collectAsStateWithLifecycle(initialValue = true)
    val langCodePref by preferences.languageFlow.collectAsStateWithLifecycle(initialValue = "en")
    val scope = rememberCoroutineScope()

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val language = AppLanguage.fromCode(langCodePref)
    val strings = if (language == AppLanguage.TAMIL) TamilStrings else EnglishStrings

    CompositionLocalProvider(LocalGoldMateStrings provides strings) {
        GoldMateTheme(darkTheme = darkThemePref) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    language = language,
                    onToggleLanguage = { next ->
                        scope.launch { preferences.setLanguage(next.code) }
                    },
                    onAuthSuccess = {}
                )
            } else {
                key(user.uid) {
                    GoldMateAuthenticatedApp(
                        currentUserId = user.uid,
                        currentUser = user
                    )
                }
            }
        }
    }
}

@Composable
fun GoldMateAuthenticatedApp(
    currentUserId: String,
    currentUser: FirebaseUser
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: GoldMateViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GoldMateViewModel(
                    repository = GoldMateRepository(db),
                    apiService = GoldMarketApiService(),
                    preferences = GoldMatePreferences(app),
                    currentUserId = currentUserId,
                    currentUser = currentUser
                )
            }
        }
    )

    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val marketConfig by viewModel.marketConfig.collectAsStateWithLifecycle()
    val cities by viewModel.cities.collectAsStateWithLifecycle()
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val liveRatesState by viewModel.liveRatesState.collectAsStateWithLifecycle()
    val selectedChartRange by viewModel.selectedChartRange.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val calculatorState by viewModel.calculatorState.collectAsStateWithLifecycle()
    val purityState by viewModel.purityConverterState.collectAsStateWithLifecycle()
    val budgetState by viewModel.budgetPlannerState.collectAsStateWithLifecycle()
    val savedCalculationsState by viewModel.savedCalculations.collectAsStateWithLifecycle()
    val quotationsState by viewModel.quotations.collectAsStateWithLifecycle()
    val alertsState by viewModel.priceAlerts.collectAsStateWithLifecycle()
    val triggeredAlerts by viewModel.triggeredAlerts.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()

    val strings = if (language == AppLanguage.TAMIL) TamilStrings else EnglishStrings
    val snackbarHostState = remember { SnackbarHostState() }
    var showAdminScreen by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    fun navigateToTab(tab: GoldMateTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun tabLabel(tab: GoldMateTab): String = when (tab) {
        GoldMateTab.Home -> strings.tabHome
        GoldMateTab.Calculator -> strings.tabCalculator
        GoldMateTab.GoldRates -> strings.tabGoldRates
        GoldMateTab.Compare -> strings.tabCompare
        GoldMateTab.Profile -> strings.tabProfile
    }

    CompositionLocalProvider(LocalGoldMateStrings provides strings) {
        GoldMateTheme(darkTheme = darkTheme) {
            if (showAdminScreen && isAdmin) {
                AdminDashboardScreen(
                    marketConfig = marketConfig,
                    cities = cities,
                    users = adminUsers,
                    onBack = { showAdminScreen = false },
                    onSaveMarketConfig = viewModel::saveAdminMarketConfig,
                    onUpsertCity = viewModel::upsertAdminCity,
                    onDeleteCity = viewModel::deleteAdminCity
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    ALL_TABS.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tabLabel(tab)
                                                )
                                            },
                                            label = { Text(tabLabel(tab), maxLines = 1) },
                                            modifier = Modifier.testTag("nav_tab_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    ALL_TABS.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tabLabel(tab)
                                                )
                                            },
                                            label = { Text(tabLabel(tab), maxLines = 1) }
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = GoldMateTab.Home.route,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(GoldMateTab.Home.route) {
                                    HomeScreen(
                                        cityName = selectedCity.name,
                                        darkTheme = darkTheme,
                                        liveRatesState = liveRatesState,
                                        savedCalculationsState = savedCalculationsState,
                                        triggeredAlerts = triggeredAlerts,
                                        onToggleTheme = viewModel::toggleDarkTheme,
                                        onCityClick = { navigateToTab(GoldMateTab.GoldRates) },
                                        onRefreshRates = viewModel::refreshLiveRates,
                                        onNavigateToCalculator = { navigateToTab(GoldMateTab.Calculator) },
                                        onNavigateToRates = { navigateToTab(GoldMateTab.GoldRates) },
                                        onNavigateToCompare = { navigateToTab(GoldMateTab.Compare) },
                                        onNavigateToSaved = { navigateToTab(GoldMateTab.Profile) },
                                        onOpenSavedCalculation = { calc ->
                                            viewModel.loadCalculationIntoEditor(calc)
                                            navigateToTab(GoldMateTab.Calculator)
                                        }
                                    )
                                }

                                composable(GoldMateTab.Calculator.route) {
                                    CalculatorScreen(
                                        calculatorState = calculatorState,
                                        purityState = purityState,
                                        budgetState = budgetState,
                                        onUpdateMetalType = viewModel::updateMetalType,
                                        onUpdatePurity = viewModel::updatePurity,
                                        onUseLiveRate = viewModel::applyLiveRateToCalculator,
                                        onUpdateInputs = viewModel::updateCalculatorInputs,
                                        onCalculate = { viewModel.recalculate() },
                                        onReset = viewModel::resetCalculator,
                                        onSave = viewModel::saveCurrentCalculation,
                                        onExportPdf = { calc ->
                                            QuotationExporter.generatePdfQuotation(context, calc).fold(
                                                onSuccess = { file -> QuotationExporter.sharePdfQuotation(context, file) },
                                                onFailure = { err ->
                                                    scope.launch { snackbarHostState.showSnackbar("PDF error: ${err.message}") }
                                                }
                                            )
                                        },
                                        onUpdatePurityConverter = viewModel::updatePurityConverter,
                                        onUpdateBudgetPlanner = viewModel::updateBudgetPlanner,
                                        onApplyBudgetToCalculator = { grams, purity ->
                                            viewModel.updateMetalType(MetalType.GOLD)
                                            viewModel.updatePurity(purity.label)
                                            viewModel.updateCalculatorInputs(
                                                null, null, grams.toString(), null, null, null, null, null, null
                                            )
                                        }
                                    )
                                }

                                composable(GoldMateTab.GoldRates.route) {
                                    GoldRatesScreen(
                                        cities = cities,
                                        selectedCity = selectedCity,
                                        liveRatesState = liveRatesState,
                                        selectedRange = selectedChartRange,
                                        historyState = historyState,
                                        alertsState = alertsState,
                                        onSelectCity = viewModel::selectCity,
                                        onRefreshRates = viewModel::refreshLiveRates,
                                        onSelectRange = viewModel::selectChartRange,
                                        onAddAlert = viewModel::addPriceAlert,
                                        onToggleAlert = viewModel::toggleAlert,
                                        onDeleteAlert = viewModel::deleteAlert
                                    )
                                }

                                composable(GoldMateTab.Compare.route) {
                                    val default22k = when (val cur = liveRatesState) {
                                        is LiveRatesState.Available -> cur.snapshot.gold22kPerGram
                                        is LiveRatesState.Unavailable -> cur.cachedSnapshot?.gold22kPerGram ?: 0.0
                                        LiveRatesState.Loading -> 0.0
                                    }
                                    CompareScreen(
                                        quotationsState = quotationsState,
                                        defaultRate22k = default22k,
                                        defaultGstPercent = marketConfig.defaultGstPercent,
                                        onAddQuotation = viewModel::addQuotation,
                                        onDeleteQuotation = viewModel::deleteQuotation
                                    )
                                }

                                composable(GoldMateTab.Profile.route) {
                                    ProfileScreen(
                                        userProfile = userProfile,
                                        userEmail = currentUser.email,
                                        isAdmin = isAdmin,
                                        darkTheme = darkTheme,
                                        language = language,
                                        savedCalculationsState = savedCalculationsState,
                                        onToggleTheme = viewModel::toggleDarkTheme,
                                        onSelectLanguage = viewModel::setLanguage,
                                        onSelectFavoritePurity = viewModel::setFavoritePurity,
                                        onEditCalculation = { calc ->
                                            viewModel.loadCalculationIntoEditor(calc)
                                            navigateToTab(GoldMateTab.Calculator)
                                        },
                                        onDeleteCalculation = viewModel::deleteSavedCalculation,
                                        onExportPdf = { calc ->
                                            QuotationExporter.generatePdfQuotation(context, calc).fold(
                                                onSuccess = { file -> QuotationExporter.sharePdfQuotation(context, file) },
                                                onFailure = { err ->
                                                    scope.launch { snackbarHostState.showSnackbar("PDF error: ${err.message}") }
                                                }
                                            )
                                        },
                                        onOpenAdminDashboard = { showAdminScreen = true },
                                        onSignOut = {
                                            signOut(credentialManager, scope)
                                        }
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
