package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.InvestmentRepository
import com.example.model.CurrencyConfig
import com.example.model.InvestmentCategory
import com.example.model.InvestmentPlan
import com.example.ui.PortfolioViewModel
import com.example.ui.UiState
import com.example.ui.components.AddEditInvestmentSheet
import com.example.ui.components.LogContributionSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.screens.ProjectionsScreen
import com.example.ui.theme.WealthFlowTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_OVERVIEW = "overview"
private const val ROUTE_PORTFOLIO = "portfolio"
private const val ROUTE_PROJECTIONS = "projections"

private data class NavDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val TOP_DESTINATIONS =
  listOf(
    NavDestination(
      route = ROUTE_OVERVIEW,
      labelRes = R.string.nav_overview,
      selectedIcon = Icons.Rounded.Dashboard,
      unselectedIcon = Icons.Outlined.Dashboard,
    ),
    NavDestination(
      route = ROUTE_PORTFOLIO,
      labelRes = R.string.nav_investments,
      selectedIcon = Icons.Rounded.AccountBalanceWallet,
      unselectedIcon = Icons.Outlined.AccountBalanceWallet,
    ),
    NavDestination(
      route = ROUTE_PROJECTIONS,
      labelRes = R.string.nav_projections,
      selectedIcon = Icons.Rounded.AutoGraph,
      unselectedIcon = Icons.Outlined.AutoGraph,
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      WealthFlowTheme {
        AppNavigation()
      }
    }
  }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
  val currentUser by
    auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    val uid = user.uid
    key(uid) {
      val viewModel: PortfolioViewModel =
        viewModel(
          key = uid,
          factory =
            viewModelFactory {
              initializer {
                val app =
                  checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                  }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PortfolioViewModel(
                  repository = InvestmentRepository(db = db),
                  currentUserId = uid,
                )
              }
            },
        )
      WealthFlowShell(viewModel = viewModel)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WealthFlowShell(viewModel: PortfolioViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_OVERVIEW

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  var showCurrencyMenu by remember { mutableStateOf(false) }
  var showAddEditSheet by remember { mutableStateOf(false) }
  var editingPlan by remember { mutableStateOf<InvestmentPlan?>(null) }
  var presetCategory by remember { mutableStateOf(InvestmentCategory.DIVIDEND_STOCK) }
  var showLogSheet by remember { mutableStateOf(false) }
  var preselectedLogPlan by remember { mutableStateOf<InvestmentPlan?>(null) }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { message -> snackbarHostState.showSnackbar(message) }
  }

  fun navigateTo(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val loadedData = (uiState as? UiState.Success)?.data

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 680.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
          actions = {
            if (loadedData != null) {
              Box {
                Surface(
                  onClick = { showCurrencyMenu = true },
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.padding(end = 4.dp).testTag("currency_selector_button"),
                ) {
                  Text(
                    text = "${loadedData.currency.symbol} ${loadedData.currency.code}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  )
                }
                DropdownMenu(
                  expanded = showCurrencyMenu,
                  onDismissRequest = { showCurrencyMenu = false },
                ) {
                  CurrencyConfig.entries.forEach { cfg ->
                    DropdownMenuItem(
                      text = { Text(cfg.label) },
                      onClick = {
                        showCurrencyMenu = false
                        viewModel.updateCurrency(cfg)
                      },
                    )
                  }
                }
              }
            }

            IconButton(
              onClick = { signOut(credentialManager = credentialManager, scope = scope) },
              modifier = Modifier.size(48.dp).testTag("sign_out_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = stringResource(R.string.sign_out),
              )
            }
          },
        )
      },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            TOP_DESTINATIONS.forEach { dest ->
              val selected = currentRoute == dest.route
              val label = stringResource(dest.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTo(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag("nav_${dest.route}"),
              )
            }
          }
        }
      },
      floatingActionButton = {
        if (loadedData != null && currentRoute != ROUTE_PROJECTIONS) {
          val hasPlans = loadedData.activePlans.isNotEmpty()
          ExtendedFloatingActionButton(
            onClick = {
              if (hasPlans && currentRoute == ROUTE_OVERVIEW) {
                preselectedLogPlan = null
                showLogSheet = true
              } else {
                editingPlan = null
                presetCategory = InvestmentCategory.DIVIDEND_STOCK
                showAddEditSheet = true
              }
            },
            icon = {
              Icon(
                imageVector =
                  if (hasPlans && currentRoute == ROUTE_OVERVIEW) Icons.Rounded.Payments
                  else Icons.Rounded.Add,
                contentDescription = null,
              )
            },
            text = {
              Text(
                if (hasPlans && currentRoute == ROUTE_OVERVIEW) "Log Month"
                else "Add Plan"
              )
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("main_fab"),
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavRail) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            Spacer(Modifier.height(12.dp))
            TOP_DESTINATIONS.forEach { dest ->
              val selected = currentRoute == dest.route
              val label = stringResource(dest.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTo(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag("rail_${dest.route}"),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (val state = uiState) {
            is UiState.Loading -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  CircularProgressIndicator()
                  Text(
                    text = "Loading portfolio…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            is UiState.Error -> {
              Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center,
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.errorContainer,
                  shape = MaterialTheme.shapes.large,
                ) {
                  Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                      text = "Unable to sync portfolio",
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                      text = state.message,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }
              }
            }
            is UiState.Success -> {
              val data = state.data
              NavHost(
                navController = navController,
                startDestination = ROUTE_OVERVIEW,
                modifier = Modifier.fillMaxSize(),
              ) {
                composable(ROUTE_OVERVIEW) {
                  OverviewScreen(
                    data = data,
                    onAddInvestmentClick = { cat ->
                      editingPlan = null
                      presetCategory = cat ?: InvestmentCategory.DIVIDEND_STOCK
                      showAddEditSheet = true
                    },
                    onLogContributionClick = { plan ->
                      preselectedLogPlan = plan
                      showLogSheet = true
                    },
                    onOpenProjectionsClick = { navigateTo(ROUTE_PROJECTIONS) },
                  )
                }
                composable(ROUTE_PORTFOLIO) {
                  PortfolioScreen(
                    data = data,
                    onAddInvestmentClick = {
                      editingPlan = null
                      presetCategory = InvestmentCategory.DIVIDEND_STOCK
                      showAddEditSheet = true
                    },
                    onEditInvestmentClick = { plan ->
                      editingPlan = plan
                      showAddEditSheet = true
                    },
                    onLogContributionClick = { plan ->
                      preselectedLogPlan = plan
                      showLogSheet = true
                    },
                    onDeleteContribution = { contrib -> viewModel.deleteContribution(contrib) },
                  )
                }
                composable(ROUTE_PROJECTIONS) {
                  ProjectionsScreen(
                    data = data,
                    onUpdateParams = { transform -> viewModel.updateProjectionParams(transform) },
                    onSelectHorizon = { yrs -> viewModel.setHorizonYears(yrs, persist = true) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddEditSheet && loadedData != null) {
    AddEditInvestmentSheet(
      existingPlan = editingPlan,
      initialCategory = presetCategory,
      currency = loadedData.currency,
      isSaving = isSaving,
      onDismiss = { showAddEditSheet = false },
      onSave = { name, cat, monthly, opening, retRate, divRate, comp, notes ->
        viewModel.saveInvestment(
          existingId = editingPlan?.id,
          name = name,
          category = cat,
          monthlyTarget = monthly,
          initialPrincipal = opening,
          annualReturnRate = retRate,
          dividendYieldRate = divRate,
          compoundingFrequency = comp,
          notes = notes,
          onDone = { showAddEditSheet = false },
        )
      },
      onDelete =
        editingPlan?.let { target ->
          {
            viewModel.deleteInvestment(target)
            showAddEditSheet = false
          }
        },
    )
  }

  if (showLogSheet && loadedData != null && loadedData.activePlans.isNotEmpty()) {
    LogContributionSheet(
      plans = loadedData.activePlans,
      initialPlan = preselectedLogPlan,
      currency = loadedData.currency,
      isSaving = isSaving,
      onDismiss = { showLogSheet = false },
      onLog = { plan, amount, yearMonth, notes ->
        viewModel.logContribution(
          investment = plan,
          amount = amount,
          yearMonth = yearMonth,
          notes = notes,
          onDone = { showLogSheet = false },
        )
      },
    )
  }
}
