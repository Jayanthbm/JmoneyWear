package com.jayanth.jmoney.wear.presentation.dashboard

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.AccountBalanceWallet
import com.jayanth.jmoney.wear.data.database.CategoryEntity
import com.jayanth.jmoney.wear.data.database.PayeeEntity
import com.jayanth.jmoney.wear.presentation.common.buttons.ExpressiveButton
import com.jayanth.jmoney.wear.presentation.common.cards.MetricCard
import com.jayanth.jmoney.wear.presentation.common.cards.PayDayCard
import com.jayanth.jmoney.wear.presentation.common.cards.IconMetricCard
import com.jayanth.jmoney.wear.presentation.common.cards.ExpressiveCard
import com.jayanth.jmoney.wear.presentation.common.cards.TransactionCard
import com.jayanth.jmoney.wear.presentation.common.loading.LoadingIndicator
import com.jayanth.jmoney.wear.presentation.form.TransactionFormData
import com.jayanth.jmoney.wear.presentation.form.TransactionForm
import com.jayanth.jmoney.wear.presentation.utils.formatCurrency
import com.jayanth.jmoney.wear.presentation.utils.formatRelativeTime
import com.jayanth.jmoney.wear.presentation.utils.formatTransactionDate

import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.ArrowUpward

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = viewModel(),
    initialAction: String? = null,
    onConsumeAction: () -> Unit = {},
    onOverlayStateChanged: (isOpen: Boolean) -> Unit = {}
) {
    val state by viewModel.dashboardState.collectAsState()
    val lastAddedTx by viewModel.lastAddedTx.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val quickTxsListState = rememberTransformingLazyColumnState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Location permissions state
    var locationPermissionGranted by remember {
        mutableStateOf(
            context.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        locationPermissionGranted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    // Transaction Form Overlay State
    var showTransactionFormOverlay by remember { mutableStateOf(false) }
    var showQuickTransactionsOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(showTransactionFormOverlay, showQuickTransactionsOverlay) {
        onOverlayStateChanged(showTransactionFormOverlay || showQuickTransactionsOverlay)
    }

    var currentLocation by remember { mutableStateOf<android.location.Location?>(null) }

    // Request location permissions and fetch location when the transaction form is displayed
    LaunchedEffect(showTransactionFormOverlay, locationPermissionGranted) {
        if (showTransactionFormOverlay) {
            if (!locationPermissionGranted) {
                permissionLauncher.launch(
                    arrayOf(
                        android.Manifest.permission.ACCESS_FINE_LOCATION,
                        android.Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            } else {
                try {
                    val locationManager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as android.location.LocationManager
                    val hasPermission = context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                        context.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED

                    if (hasPermission) {
                        val isLocationOn = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                            locationManager.isLocationEnabled
                        } else {
                            locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ||
                                locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
                        }
                        if (!isLocationOn) {
                            Toast.makeText(context, "Turn on Location to tag entry", Toast.LENGTH_SHORT).show()
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        } else {
                        // Prefer the freshest cached fix across all providers (up to 24h fallback for indoor saves).
                        val providers = buildList {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                add(android.location.LocationManager.FUSED_PROVIDER)
                            }
                            add(android.location.LocationManager.GPS_PROVIDER)
                            add(android.location.LocationManager.NETWORK_PROVIDER)
                            add(android.location.LocationManager.PASSIVE_PROVIDER)
                        }
                        val bestLastKnown = providers
                            .mapNotNull { provider ->
                                runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
                            }
                            .maxByOrNull { it.time }

                        if (bestLastKnown != null && (System.currentTimeMillis() - bestLastKnown.time) < 24 * 60 * 60 * 1000L) {
                            currentLocation = bestLastKnown
                        }

                        // Request a fresh fix using FUSED_PROVIDER (API 31+) or NETWORK/GPS fallback.
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                            val freshProvider = when {
                                android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                                    locationManager.isProviderEnabled(android.location.LocationManager.FUSED_PROVIDER) ->
                                    android.location.LocationManager.FUSED_PROVIDER
                                locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER) ->
                                    android.location.LocationManager.NETWORK_PROVIDER
                                locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ->
                                    android.location.LocationManager.GPS_PROVIDER
                                else -> null
                            }
                            if (freshProvider != null) {
                                locationManager.getCurrentLocation(
                                    freshProvider,
                                    null,
                                    context.mainExecutor
                                ) { loc ->
                                    if (loc != null) {
                                        currentLocation = loc
                                    }
                                }
                            }
                        }
                        }
                    }
                } catch (_: Exception) {
                    // ignore
                }
            }
        } else {
            currentLocation = null
        }
    }
    var transactionFormData by remember { 
        mutableStateOf(
            TransactionFormData(
                amount = 0.0,
                type = "Expense",
                category = null,
                payee = null,
                description = ""
            )
        )
    }

    // Quick Transaction presets overlay state
    var activeQuickTxItem by remember { mutableStateOf<QuickTransactionItem?>(null) }

    // Default category names per type
    val defaultExpenseCategoryName = "General"
    val defaultIncomeCategoryName = "Salary"

    val launchCustomAdd = { type: String ->
        val defaultName = if (type == "Income") defaultIncomeCategoryName else defaultExpenseCategoryName
        val defaultCategory = state.categories.firstOrNull {
            it.type.equals(type, ignoreCase = true) && it.name.equals(defaultName, ignoreCase = true)
        } ?: state.categories.firstOrNull { it.type.equals(type, ignoreCase = true) }
        
        transactionFormData = TransactionFormData(
            amount = 0.0,
            type = type,
            category = defaultCategory,
            payee = null,
            description = ""
        )
        activeQuickTxItem = null
        showTransactionFormOverlay = true
    }

    LaunchedEffect(initialAction, state.categories) {
        if (initialAction != null && state.categories.isNotEmpty()) {
            if (initialAction == "add_expense") {
                launchCustomAdd("Expense")
            } else if (initialAction == "add_income") {
                launchCustomAdd("Income")
            } else if (initialAction == "open_quick_transactions") {
                showQuickTransactionsOverlay = true
            }
            onConsumeAction()
        }
    }

    // Back handlers
    BackHandler(enabled = showQuickTransactionsOverlay && !showTransactionFormOverlay) {
        showQuickTransactionsOverlay = false
    }
    BackHandler(enabled = showTransactionFormOverlay) {
        showTransactionFormOverlay = false
        activeQuickTxItem = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        ScreenScaffold(
            scrollState = listState,
            scrollIndicator = {
                if (!showQuickTransactionsOverlay && !showTransactionFormOverlay) {
                    ScrollIndicator(state = listState)
                }
            }
        ) { contentPadding ->
            TransformingLazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = contentPadding,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // Header: Jmoney
            item {
                Text(
                    text = "Jmoney",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 18.dp, bottom = 6.dp)
                )
            }

            // Quick Add Action Buttons (3 Large Centered Icon Buttons)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpressiveButton(
                        onClick = { launchCustomAdd("Expense") },
                        icon = Icons.Filled.Remove,
                        text = "Expense",
                        isError = true
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    ExpressiveButton(
                        onClick = { launchCustomAdd("Income") },
                        icon = Icons.Filled.Add,
                        text = "Income",
                        isPrimary = true
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    ExpressiveButton(
                        onClick = { showQuickTransactionsOverlay = true },
                        icon = Icons.Filled.Bolt,
                        text = "Quick Transaction",
                        isPrimary = false
                    )
                }
            }

            // 1. Remaining For Period / Extra Spent for period
            item {
                MetricCard(
                    label = if (state.isOverspent) "EXTRA SPENT" else "REMAINING FOR PERIOD",
                    value = formatCurrency(state.remainingForPeriod),
                    isError = state.isOverspent
                )
            }

            // 2. Spent Today
            item {
                IconMetricCard(
                    label = "SPENT TODAY",
                    value = formatCurrency(state.spentToday),
                    icon = Icons.Filled.Payments
                )
            }

            // 3. Upcoming Pay Day
            item {
                PayDayCard(
                    nextPayDate = state.payDayInfo.nextPayDate,
                    remainingDays = state.payDayInfo.remainingDays,
                    daysInMonth = state.payDayInfo.daysInMonth
                )
            }

            // 4. Monthly Expense
            item {
                val isExpenseOverIncome = state.monthlyExpense > state.monthlyIncome
                IconMetricCard(
                    label = "MONTHLY EXPENSE",
                    value = formatCurrency(state.monthlyExpense),
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    iconContainerColor = if (isExpenseOverIncome) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                    iconTint = if (isExpenseOverIncome) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            // 5. Monthly Income
            item {
                IconMetricCard(
                    label = "MONTHLY INCOME",
                    value = formatCurrency(state.monthlyIncome),
                    icon = Icons.AutoMirrored.Filled.TrendingUp
                )
            }

            // 6. Net Worth
            item {
                IconMetricCard(
                    label = "NET WORTH",
                    value = formatCurrency(state.netWorth),
                    icon = Icons.Filled.AccountBalanceWallet
                )
            }



            // 8. Refresh Sync
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 28.dp)
                ) {
                    if (state.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .height(20.dp)
                                .width(20.dp)
                                .padding(bottom = 4.dp)
                        )
                    } else {
                        ExpressiveButton(
                            onClick = { viewModel.syncNow() },
                            text = "Refresh",
                            isPrimary = true,
                            width = Dp.Unspecified,
                            height = 52.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = formatRelativeTime(state.lastSyncTimestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
        }
        }
        }

        // Full Screen Quick Transactions Overlay
        if (showQuickTransactionsOverlay) {
            val quickTxs = state.quickTransactions
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                if (quickTxs.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "No quick presets found",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { showQuickTransactionsOverlay = false }
                        ) {
                            Text("Back", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else {
                    ScreenScaffold(
                        scrollState = quickTxsListState,
                        scrollIndicator = {
                            ScrollIndicator(state = quickTxsListState)
                        }
                    ) { contentPadding ->
                        TransformingLazyColumn(
                            state = quickTxsListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            contentPadding = contentPadding,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            item {
                            Text(
                                text = "Quick Presets",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(quickTxs.size) { index ->
                            val qt = quickTxs[index]
                            val logoText = qt.template.identifier?.takeIf { it.isNotBlank() }
                                ?: qt.template.name.take(2).uppercase()

                            ExpressiveCard(
                                onClick = {
                                    transactionFormData = TransactionFormData(
                                        amount = qt.template.amount ?: 0.0,
                                        type = qt.template.type,
                                        category = state.categories.find { it.id == qt.template.categoryId },
                                        payee = state.payees.find { it.id == qt.template.payeeId },
                                        description = qt.template.description ?: qt.template.name
                                    )
                                    activeQuickTxItem = qt

                                    showQuickTransactionsOverlay = false
                                    showTransactionFormOverlay = true
                                },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isIncome = qt.template.type == "Income"
                                    val badgeBgColor = if (isIncome) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer
                                    val accentColor = if (isIncome) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(badgeBgColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = logoText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accentColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = qt.template.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = qt.categoryName ?: "Uncategorized",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = (if (isIncome) "+" else "-") + formatCurrency(qt.template.amount ?: 0.0),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isIncome) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            ExpressiveButton(
                                onClick = { showQuickTransactionsOverlay = false },
                                text = "Cancel",
                                isPrimary = false,
                                modifier = Modifier.padding(bottom = 16.dp),
                                size = 52.dp
                            )
                        }
                    }
                }
                }
            }
        }

        // Transaction Form Overlay
        if (showTransactionFormOverlay) {
            TransactionForm(
                initialData = transactionFormData,
                categories = state.categories,
                payees = state.payees,
                onConfirm = { formData ->
                    var lat: Double? = currentLocation?.latitude
                    var lon: Double? = currentLocation?.longitude
                    if (lat == null || lon == null) {
                        if (locationPermissionGranted) {
                            try {
                                val locationManager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as android.location.LocationManager
                                val hasPerm = context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                                    context.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val providers = buildList {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                        add(android.location.LocationManager.FUSED_PROVIDER)
                                    }
                                    add(android.location.LocationManager.GPS_PROVIDER)
                                    add(android.location.LocationManager.NETWORK_PROVIDER)
                                    add(android.location.LocationManager.PASSIVE_PROVIDER)
                                }
                                val lastKnown = if (hasPerm) {
                                    providers.mapNotNull { provider ->
                                        runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
                                    }.maxByOrNull { it.time }
                                } else null
                                if (lastKnown != null && (System.currentTimeMillis() - lastKnown.time) < 24 * 60 * 60 * 1000L) {
                                    lat = lastKnown.latitude
                                    lon = lastKnown.longitude
                                }
                            } catch (_: Exception) {
                                // ignore to avoid crash
                            }
                        }
                    }

                    viewModel.addTransaction(
                        amount = formData.amount,
                        type = formData.type,
                        categoryId = formData.category?.id,
                        categoryName = formData.category?.name,
                        categoryIcon = formData.category?.icon,
                        categoryAppIcon = formData.category?.appIcon,
                        payeeId = formData.payee?.id,
                        payeeName = formData.payee?.name,
                        payeeLogo = formData.payee?.logo,
                        description = formData.description,
                        productLink = activeQuickTxItem?.template?.productLink,
                        latitude = lat,
                        longitude = lon
                    )
                    showTransactionFormOverlay = false
                    val displayLabel = activeQuickTxItem?.template?.name ?: formData.category?.name ?: "Transaction"
                    activeQuickTxItem = null
                    Toast.makeText(context, "Logged ${formatCurrency(formData.amount)} under $displayLabel", Toast.LENGTH_SHORT).show()
                },
                onCancel = {
                    showTransactionFormOverlay = false
                    activeQuickTxItem = null
                }
            )
        }

        // Quick Undo Banner (10s after adding an entry on Watch)
        if (lastAddedTx != null && !showTransactionFormOverlay && !showQuickTransactionsOverlay) {
            val undoTx = lastAddedTx!!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 26.dp, start = 24.dp, end = 24.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatCurrency(undoTx.amount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = {
                            viewModel.undoLastTransaction()
                            Toast.makeText(context, "Entry undone", Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("Undo", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@WearPreviewDevices
@Composable
fun DashboardScreenPreview() {
    DashboardScreen()
}
