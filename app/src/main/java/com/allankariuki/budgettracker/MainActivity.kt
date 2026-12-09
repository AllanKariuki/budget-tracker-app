package com.allankariuki.budgettracker

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.reconcile.Notifications
import com.allankariuki.budgettracker.ui.MainViewModel
import com.allankariuki.budgettracker.ui.screens.ActivityScreen
import com.allankariuki.budgettracker.ui.screens.AddTransactionSheet
import com.allankariuki.budgettracker.ui.screens.BudgetDialog
import com.allankariuki.budgettracker.ui.screens.HomeScreen
import com.allankariuki.budgettracker.ui.screens.InsightsScreen
import com.allankariuki.budgettracker.ui.screens.OnboardingScreen
import com.allankariuki.budgettracker.ui.screens.ReviewScreen
import com.allankariuki.budgettracker.ui.screens.TransactionSheet
import com.allankariuki.budgettracker.ui.theme.BT
import com.allankariuki.budgettracker.ui.theme.BudgetTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()
    private var deepLink by mutableStateOf<String?>(null)
    private var theme by mutableStateOf("system")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLink = intent?.getStringExtra(Notifications.EXTRA_OPEN)
        theme = getSharedPreferences("app", Context.MODE_PRIVATE).getString("theme", "system") ?: "system"
        setContent {
            val dark = when (theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
            }
            BudgetTheme(dark = dark) {
                App(vm, deepLink, { deepLink = null }, theme) {
                    theme = when (theme) { "system" -> "light"; "light" -> "dark"; else -> "system" }
                    getSharedPreferences("app", Context.MODE_PRIVATE).edit().putString("theme", theme).apply()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        deepLink = intent.getStringExtra(Notifications.EXTRA_OPEN)
    }

    override fun onResume() {
        super.onResume()
        // Catch anything that arrived while the receiver could not run (e.g. after force-stop).
        if (hasSms(this)) vm.importInbox()
    }
}

private fun hasSms(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Rounded.Home),
    ACTIVITY("activity", "Activity", Icons.AutoMirrored.Rounded.ReceiptLong),
    INSIGHTS("insights", "Insights", Icons.Rounded.PieChart),
    REVIEW("review", "Review", Icons.Rounded.Checklist),
}

@Composable
private fun App(vm: MainViewModel, deepLink: String?, onDeepLinkHandled: () -> Unit, themeMode: String, onCycleTheme: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("app", Context.MODE_PRIVATE) }
    var onboarded by remember { mutableStateOf(prefs.getBoolean("onboarded", false) || hasSms(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        prefs.edit().putBoolean("onboarded", true).apply()
        onboarded = true
        if (result[Manifest.permission.READ_SMS] == true) vm.importInbox()
    }

    if (!onboarded) {
        OnboardingScreen(
            onAllow = {
                val perms = buildList {
                    add(Manifest.permission.RECEIVE_SMS)
                    add(Manifest.permission.READ_SMS)
                    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                }
                permissionLauncher.launch(perms.toTypedArray())
            },
            onSkip = {
                prefs.edit().putBoolean("onboarded", true).apply()
                onboarded = true
            },
        )
        return
    }

    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val importing by vm.importing.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }

    var openTxId by remember { mutableStateOf<String?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var showBudget by remember { mutableStateOf(false) }

    LaunchedEffect(deepLink) {
        if (deepLink == Notifications.OPEN_REVIEW) {
            nav.navigateTab(Tab.REVIEW.route)
            onDeepLinkHandled()
        }
    }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.consumeMessage() }
    }

    val pending = ledger.transactions.filter { it.needsReview }
    val pad = WindowInsets.statusBars.asPaddingValues()
    val open: (Transaction) -> Unit = { openTxId = it.id }

    Box(Modifier.fillMaxSize().background(BT.colors.bg)) {
        NavHost(nav, startDestination = Tab.HOME.route) {
            composable(Tab.HOME.route) {
                HomeScreen(
                    ledger, importing, pad, open,
                    onSeeAll = { nav.navigateTab(Tab.ACTIVITY.route) },
                    onReview = { nav.navigateTab(Tab.REVIEW.route) },
                    onEditBudget = { showBudget = true },
                    onToggleHide = vm::toggleHideAmounts,
                    themeMode = themeMode,
                    onCycleTheme = onCycleTheme,
                    onSync = {
                        if (hasSms(context)) vm.importInbox()
                        else permissionLauncher.launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS))
                    },
                )
            }
            composable(Tab.ACTIVITY.route) { ActivityScreen(ledger.transactions, pad, open) }
            composable(Tab.INSIGHTS.route) { InsightsScreen(ledger.transactions, pad) }
            composable(Tab.REVIEW.route) {
                ReviewScreen(
                    pending, pad,
                    onResolve = { tx, cat, learn -> vm.resolve(tx, cat, learn) },
                    onConfirmAll = { pending.forEach { vm.confirm(it) } },
                )
            }
        }

        BottomBar(nav, pendingCount = pending.size, onAdd = { showAdd = true }, modifier = Modifier.align(Alignment.BottomCenter))
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 90.dp))
    }

    ledger.transactions.firstOrNull { it.id == openTxId }?.let { tx ->
        TransactionSheet(
            tx,
            onDismiss = { openTxId = null },
            onRecategorize = { vm.resolve(tx, it, remember = true) },
            onSaveNote = { vm.setNote(tx, it) },
            onDelete = { vm.delete(tx); openTxId = null },
        )
    }
    if (showAdd) {
        AddTransactionSheet(onDismiss = { showAdd = false }) { amt, dir, cat, label ->
            vm.addManual(amt, dir, cat, label); showAdd = false
        }
    }
    if (showBudget) {
        BudgetDialog(ledger.monthlyBudget, onDismiss = { showBudget = false }) { vm.setBudget(it); showBudget = false }
    }
}

private fun NavHostController.navigateTab(route: String) = navigate(route) {
    popUpTo(graph.startDestinationId) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Full-width white bar with icon tabs and a raised centre "+" button that opens the add sheet. */
@Composable
private fun BottomBar(nav: NavHostController, pendingCount: Int, onAdd: () -> Unit, modifier: Modifier) {
    val c = BT.colors
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    val barShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    @Composable
    fun RowScope.TabItem(tab: Tab) {
        val selected = current == tab.route
        Box(Modifier.weight(1f).clip(CircleShape).clickable { nav.navigateTab(tab.route) }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Box {
                Icon(tab.icon, tab.label, tint = if (selected) c.accent else c.navFg, modifier = Modifier.size(24.dp))
                if (tab == Tab.REVIEW && pendingCount > 0) {
                    Box(
                        Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp).size(16.dp).background(c.expense, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (pendingCount > 9) "9+" else "$pendingCount", color = androidx.compose.ui.graphics.Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .shadow(16.dp, barShape, clip = false)
            .background(c.navBg, barShape)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.take(2).forEach { TabItem(it) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(
                Modifier.offset(y = (-24).dp).shadow(10.dp, CircleShape).size(60.dp).clip(CircleShape).background(c.accent).clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, "Add transaction", tint = c.onAccent, modifier = Modifier.size(30.dp)) }
        }
        Tab.entries.drop(2).forEach { TabItem(it) }
    }
}
