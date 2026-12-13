package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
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
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .windowInsetsPadding(WindowInsets.statusBars)
              .padding(horizontal = 18.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier =
                Modifier.size(36.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoGraph,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(Modifier.width(10.dp))
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (loadedData != null) {
              Box {
                Surface(
                  onClick = { showCurrencyMenu = true },
                  color = MaterialTheme.colorScheme.surface,
                  shape = RoundedCornerShape(50),
                  tonalElevation = 1.dp,
                  shadowElevation = 2.dp,
                  modifier = Modifier.height(40.dp).testTag("currency_selector_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "${loadedData.currency.symbol} ${loadedData.currency.code}",
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                      imageVector = Icons.Rounded.KeyboardArrowDown,
                      contentDescription = "Change currency",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                  }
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

            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = CircleShape,
              tonalElevation = 1.dp,
              shadowElevation = 2.dp,
              modifier = Modifier.size(40.dp),
            ) {
              IconButton(
                onClick = { signOut(credentialManager = credentialManager, scope = scope) },
                modifier = Modifier.fillMaxSize().testTag("sign_out_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Logout,
                  contentDescription = stringResource(R.string.sign_out),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      },
      floatingActionButton = {
        if (loadedData != null && currentRoute != ROUTE_PROJECTIONS) {
          val hasPlans = loadedData.activePlans.isNotEmpty()
          FloatingActionButton(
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
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
            modifier =
              Modifier.padding(bottom = if (useNavRail) 0.dp else 74.dp).testTag("main_fab"),
          ) {
            Icon(
              imageVector =
                if (hasPlans && currentRoute == ROUTE_OVERVIEW) Icons.Rounded.Payments
                else Icons.Rounded.Add,
              contentDescription =
                if (hasPlans && currentRoute == ROUTE_OVERVIEW) "Log contribution"
                else "Add investment plan",
            )
          }
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        Row(modifier = Modifier.fillMaxSize()) {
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

        // Floating Pill Bottom Dock on Compact Screens
        if (!useNavRail) {
          FloatingBottomNavDock(
            currentRoute = currentRoute,
            onNavigate = ::navigateTo,
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 12.dp),
          )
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
      onLog = { plan, amount, yearMonth, contributionDateMillis, notes ->
        viewModel.logContribution(
          investment = plan,
          amount = amount,
          yearMonth = yearMonth,
          contributionDateMillis = contributionDateMillis,
          notes = notes,
          onDone = { showLogSheet = false },
        )
      },
    )
  }
}

@Composable
private fun FloatingBottomNavDock(
  currentRoute: String,
  onNavigate: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(32.dp),
    tonalElevation = 4.dp,
    shadowElevation = 10.dp,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TOP_DESTINATIONS.forEach { dest ->
        val selected = currentRoute == dest.route
        val label = stringResource(dest.labelRes)
        Surface(
          onClick = { onNavigate(dest.route) },
          color =
            if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.height(48.dp).testTag("nav_${dest.route}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
              contentDescription = label,
              tint =
                if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
            AnimatedVisibility(visible = selected) {
              Row {
                Spacer(Modifier.width(7.dp))
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }
        }
      }
    }
  }
}
