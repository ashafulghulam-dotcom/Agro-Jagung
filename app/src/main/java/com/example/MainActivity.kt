package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.remote.FarmRepository
import com.example.data.remote.WeatherRepository
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceAndInventoryScreen
import com.example.ui.screens.HarvestAndPlotsScreen
import com.example.ui.screens.MarketAndCollectorsScreen
import com.example.ui.screens.SmartAlertsScreen
import com.example.ui.screens.WeatherAndCareScreen
import com.example.ui.theme.AgroJagungTheme
import com.example.util.NetworkMonitor
import com.example.util.SmartNotificationHelper
import com.example.viewmodel.AgroJagungViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SmartNotificationHelper.ensureChannel(this)
        setContent {
            AgroJagungTheme {
                AgroJagungAppRoot()
            }
        }
    }
}

private enum class AgroTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    HARVEST(R.string.nav_harvest, Icons.Filled.Agriculture, Icons.Outlined.Agriculture, "nav_harvest"),
    MARKET(R.string.nav_market, Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Outlined.ShowChart, "nav_market"),
    FINANCE(R.string.nav_finance, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
    WEATHER(R.string.nav_weather, Icons.Filled.WbSunny, Icons.Outlined.WbSunny, "nav_weather")
}

@Composable
fun AgroJagungAppRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null || user.uid.isBlank()) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedAgroShell(
                currentUserId = user.uid,
                farmerName = user.displayName?.takeIf { it.isNotBlank() } ?: "Petani Jagung",
                farmerEmail = user.email.orEmpty()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAgroShell(
    currentUserId: String,
    farmerName: String,
    farmerEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AgroJagungViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FarmRepository.createConfiguredFirestore(databaseId)
                AgroJagungViewModel(
                    repository = FarmRepository(firestore),
                    weatherRepository = WeatherRepository(app),
                    networkMonitor = NetworkMonitor(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val hasPendingWrites by viewModel.hasPendingSyncWrites.collectAsStateWithLifecycle()
    val plotsState by viewModel.plotsState.collectAsStateWithLifecycle()
    val harvestsState by viewModel.harvestsState.collectAsStateWithLifecycle()
    val collectorsState by viewModel.collectorsState.collectAsStateWithLifecycle()
    val marketPricesState by viewModel.marketPricesState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val selectedCareStage by viewModel.selectedCareStage.collectAsStateWithLifecycle()
    val careTips by viewModel.careRecommendations.collectAsStateWithLifecycle()
    val smartAlerts by viewModel.smartAlertsFeed.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val plots = (plotsState as? UiState.Success)?.data?.items.orEmpty()
    val harvests = (harvestsState as? UiState.Success)?.data?.items.orEmpty()
    val collectors = (collectorsState as? UiState.Success)?.data?.items.orEmpty()
    val marketPrices = (marketPricesState as? UiState.Success)?.data?.items.orEmpty()
    val allTransactions = (transactionsState as? UiState.Success)?.data?.items.orEmpty()
    val inventory = (inventoryState as? UiState.Success)?.data?.items.orEmpty()

    val activeAlertsCount = smartAlerts.count { !it.acknowledged }

    var activeTab by rememberSaveable { mutableStateOf(AgroTab.HOME) }
    var showAlertsScreen by rememberSaveable { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    if (showAlertsScreen) {
        SmartAlertsScreen(
            alerts = smartAlerts,
            onBack = { showAlertsScreen = false },
            onAddCustomAlert = viewModel::addSmartAlert,
            onToggleAcknowledge = viewModel::toggleAlertAcknowledged,
            onDeleteAlert = viewModel::deleteAlert,
            onNotifyFeedback = viewModel::postMessage
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                            ConnectionStatusPill(
                                isOnline = isOnline,
                                hasPendingWrites = hasPendingWrites
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showAlertsScreen = true },
                            modifier = Modifier.testTag("top_alerts_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (activeAlertsCount > 0) {
                                        Badge { Text(activeAlertsCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications)
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showAccountMenu = true },
                                modifier = Modifier.testTag("account_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = stringResource(R.string.cd_account_menu)
                                )
                            }
                            DropdownMenu(
                                expanded = showAccountMenu,
                                onDismissRequest = { showAccountMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(farmerName, style = MaterialTheme.typography.titleSmall)
                                            if (farmerEmail.isNotBlank()) {
                                                Text(
                                                    farmerEmail,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    },
                                    onClick = { showAccountMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.sign_out)) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                                    },
                                    onClick = {
                                        showAccountMenu = false
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.copyright_notice),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    },
                                    enabled = false,
                                    onClick = {}
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        AgroTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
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
                if (useNavigationRail) {
                    NavigationRail {
                        AgroTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        when (activeTab) {
                            AgroTab.HOME -> DashboardScreen(
                                farmerName = farmerName,
                                plots = plots,
                                harvests = harvests,
                                marketPrices = marketPrices,
                                inventory = inventory,
                                monthlySummary = monthlySummary,
                                weatherState = weatherState,
                                alerts = smartAlerts,
                                onOpenHarvestTab = { activeTab = AgroTab.HARVEST },
                                onOpenMarketTab = { activeTab = AgroTab.MARKET },
                                onOpenFinanceTab = { activeTab = AgroTab.FINANCE },
                                onOpenWeatherTab = { activeTab = AgroTab.WEATHER },
                                onOpenAlertsSheet = { showAlertsScreen = true }
                            )

                            AgroTab.HARVEST -> HarvestAndPlotsScreen(
                                plots = plots,
                                harvests = harvests,
                                collectors = collectors,
                                onAddPlot = viewModel::addPlot,
                                onAdvancePlotStage = viewModel::advancePlotStage,
                                onDeletePlot = viewModel::deletePlot,
                                onAddHarvest = viewModel::addHarvest,
                                onUpdateHarvestStatus = viewModel::updateHarvestStatus,
                                onDeleteHarvest = viewModel::deleteHarvest
                            )

                            AgroTab.MARKET -> MarketAndCollectorsScreen(
                                marketPrices = marketPrices,
                                collectors = collectors,
                                onAddMarketPrice = viewModel::addMarketPrice,
                                onDeleteMarketPrice = viewModel::deleteMarketPrice,
                                onAddCollector = viewModel::addCollector,
                                onSyncCollectorQuote = viewModel::syncCollectorQuote,
                                onDeleteCollector = viewModel::deleteCollector
                            )

                            AgroTab.FINANCE -> FinanceAndInventoryScreen(
                                selectedMonthKey = selectedMonthKey,
                                monthlySummary = monthlySummary,
                                allTransactions = allTransactions,
                                inventory = inventory,
                                onShiftMonth = viewModel::shiftSelectedMonth,
                                onAddTransaction = viewModel::addTransaction,
                                onDeleteTransaction = viewModel::deleteTransaction,
                                onAddInventoryItem = viewModel::addInventoryItem,
                                onAdjustInventory = viewModel::adjustInventory,
                                onDeleteInventoryItem = viewModel::deleteInventoryItem
                            )

                            AgroTab.WEATHER -> WeatherAndCareScreen(
                                weatherState = weatherState,
                                selectedStage = selectedCareStage,
                                recommendations = careTips,
                                onSelectRegion = viewModel::refreshWeatherForRegion,
                                onRefreshCurrentRegion = {
                                    viewModel.refreshWeatherForRegion(weatherState.selectedRegion)
                                },
                                onUseGpsCoordinates = viewModel::refreshWeatherByCoordinates,
                                onSelectStage = viewModel::selectCareStage,
                                onShowMessage = viewModel::postMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
