package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InvestmentRepository
import com.example.domain.PortfolioProjectionSummary
import com.example.domain.ProjectionCalculator
import com.example.model.CompoundingFrequency
import com.example.model.CurrencyConfig
import com.example.model.InvestmentCategory
import com.example.model.InvestmentPlan
import com.example.model.MonthlyContribution
import com.example.model.currentYearMonth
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

data class CategoryBreakdown(
  val category: InvestmentCategory,
  val totalInvested: Double,
  val monthlyTarget: Double,
  val shareFraction: Float,
)

data class ProjectionParameters(
  val horizonYears: Int = 10,
  val stepUpPercent: Double = 0.0,
  val extraMonthlyAmount: Double = 0.0,
  val reinvestDividends: Boolean = true,
  val selectedPlanId: String? = null,
)

data class PortfolioDashboardData(
  val plans: List<InvestmentPlan>,
  val activePlans: List<InvestmentPlan>,
  val contributions: List<MonthlyContribution>,
  val currency: CurrencyConfig,
  val currentMonth: String,
  val totalInvestedToDate: Double,
  val totalMonthlyTarget: Double,
  val loggedThisMonth: Double,
  val contributedPlanIdsThisMonth: Set<String>,
  val contributionsByPlanId: Map<String, Double>,
  val categoryBreakdowns: List<CategoryBreakdown>,
  val projectionParams: ProjectionParameters,
  val projectionSummary: PortfolioProjectionSummary,
)

class PortfolioViewModel(
  private val repository: InvestmentRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _projectionParams = MutableStateFlow(ProjectionParameters())
  val projectionParams: StateFlow<ProjectionParameters> = _projectionParams.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  private val _events = MutableSharedFlow<String>()
  val events: SharedFlow<String> = _events.asSharedFlow()

  private var initializedHorizonFromPrefs = false

  private val investmentsStream =
    repository
      .observeInvestments(currentUserId)
      .mapSafe("investments")

  private val contributionsStream =
    repository
      .observeContributions(currentUserId)
      .mapSafe("contributions")

  private val preferencesStream =
    repository
      .observePreferences(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Preferences observation failed", firestoreError ?: error)
        emit(null)
      }

  val uiState: StateFlow<UiState<PortfolioDashboardData>> =
    combine(
        investmentsStream,
        contributionsStream,
        preferencesStream,
        _projectionParams,
      ) { plansResult, contribsResult, prefs, params ->
        when {
          plansResult is UiState.Error -> UiState.Error(plansResult.message)
          contribsResult is UiState.Error -> UiState.Error(contribsResult.message)
          plansResult is UiState.Success && contribsResult is UiState.Success -> {
            val plans = plansResult.data
            val contributions = contribsResult.data
            val activePlans = plans.filter { !it.archived }

            if (prefs != null && !initializedHorizonFromPrefs) {
              initializedHorizonFromPrefs = true
              val prefYears = prefs.defaultHorizonYears.toInt().coerceIn(1, 40)
              if (prefYears != params.horizonYears) {
                _projectionParams.value = params.copy(horizonYears = prefYears)
              }
            }

            val currency = prefs?.currencyConfig() ?: CurrencyConfig.INR
            val monthKey = currentYearMonth()
            val contribsByPlan =
              contributions
                .groupBy { it.investmentId }
                .mapValues { (_, list) -> list.sumOf { it.amount } }

            val totalOpening = activePlans.sumOf { it.initialPrincipal }
            val totalLogged = contributions.sumOf { it.amount }
            val totalInvested = totalOpening + totalLogged
            val totalMonthlyTarget = activePlans.sumOf { it.monthlyTarget }

            val thisMonthContribs = contributions.filter { it.yearMonth == monthKey }
            val loggedThisMonth = thisMonthContribs.sumOf { it.amount }
            val contributedIdsThisMonth = thisMonthContribs.map { it.investmentId }.toSet()

            val breakdowns =
              InvestmentCategory.entries
                .map { cat ->
                  val catPlans = activePlans.filter { it.categoryEnum() == cat }
                  val catInvested =
                    catPlans.sumOf { plan ->
                      plan.initialPrincipal + (contribsByPlan[plan.id] ?: 0.0)
                    }
                  val catMonthly = catPlans.sumOf { it.monthlyTarget }
                  val share =
                    if (totalInvested > 0.0) (catInvested / totalInvested).toFloat()
                    else if (totalMonthlyTarget > 0.0) (catMonthly / totalMonthlyTarget).toFloat()
                    else 0f
                  CategoryBreakdown(
                    category = cat,
                    totalInvested = catInvested,
                    monthlyTarget = catMonthly,
                    shareFraction = share,
                  )
                }
                .filter { it.totalInvested > 0.0 || it.monthlyTarget > 0.0 }

            val validSelectedPlanId =
              params.selectedPlanId?.takeIf { id -> activePlans.any { it.id == id } }
            val effectiveParams =
              if (validSelectedPlanId != params.selectedPlanId) {
                params.copy(selectedPlanId = null)
              } else {
                params
              }

            val projection =
              ProjectionCalculator.calculateProjections(
                plans = activePlans,
                contributions = contributions,
                horizonYears = effectiveParams.horizonYears,
                stepUpPercent = effectiveParams.stepUpPercent,
                extraMonthlyAmount = effectiveParams.extraMonthlyAmount,
                reinvestDividends = effectiveParams.reinvestDividends,
                selectedPlanId = effectiveParams.selectedPlanId,
              )

            UiState.Success(
              PortfolioDashboardData(
                plans = plans,
                activePlans = activePlans,
                contributions = contributions,
                currency = currency,
                currentMonth = monthKey,
                totalInvestedToDate = totalInvested,
                totalMonthlyTarget = totalMonthlyTarget,
                loggedThisMonth = loggedThisMonth,
                contributedPlanIdsThisMonth = contributedIdsThisMonth,
                contributionsByPlanId = contribsByPlan,
                categoryBreakdowns = breakdowns,
                projectionParams = effectiveParams,
                projectionSummary = projection,
              )
            )
          }
          else -> UiState.Loading
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private fun <T> kotlinx.coroutines.flow.Flow<T>.mapSafe(
    label: String
  ): kotlinx.coroutines.flow.Flow<UiState<T>> =
    kotlinx.coroutines.flow.flow {
      try {
        collect { value -> emit(UiState.Success(value)) }
      } catch (error: Throwable) {
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
      }
    }

  fun updateProjectionParams(transform: (ProjectionParameters) -> ProjectionParameters) {
    _projectionParams.value = transform(_projectionParams.value)
  }

  fun setHorizonYears(years: Int, persist: Boolean = false) {
    val clamped = years.coerceIn(1, 40)
    _projectionParams.value = _projectionParams.value.copy(horizonYears = clamped)
    if (persist) {
      val currentCurrency =
        (uiState.value as? UiState.Success)?.data?.currency ?: CurrencyConfig.INR
      viewModelScope.launch {
        repository.savePreferences(currentUserId, currentCurrency, clamped)
      }
    }
  }

  fun updateCurrency(currency: CurrencyConfig) {
    val horizon = _projectionParams.value.horizonYears
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.savePreferences(currentUserId, currency, horizon)
      _isSaving.value = false
      result.onSuccess { _events.emit("Currency switched to ${currency.label}") }
      result.onFailure { e -> _events.emit(e.localizedMessage ?: "Could not save currency") }
    }
  }

  fun saveInvestment(
    existingId: String?,
    name: String,
    category: InvestmentCategory,
    monthlyTarget: Double,
    initialPrincipal: Double,
    annualReturnRate: Double,
    dividendYieldRate: Double,
    compoundingFrequency: CompoundingFrequency,
    notes: String,
    onDone: () -> Unit,
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val result =
        if (existingId.isNullOrBlank()) {
          repository
            .addInvestment(
              userId = currentUserId,
              name = name,
              category = category,
              monthlyTarget = monthlyTarget,
              initialPrincipal = initialPrincipal,
              annualReturnRate = annualReturnRate,
              dividendYieldRate = dividendYieldRate,
              compoundingFrequency = compoundingFrequency,
              notes = notes,
            )
            .map { Unit }
        } else {
          repository.updateInvestment(
            userId = currentUserId,
            investmentId = existingId,
            name = name,
            category = category,
            monthlyTarget = monthlyTarget,
            initialPrincipal = initialPrincipal,
            annualReturnRate = annualReturnRate,
            dividendYieldRate = dividendYieldRate,
            compoundingFrequency = compoundingFrequency,
            notes = notes,
          )
        }
      _isSaving.value = false
      result
        .onSuccess {
          _events.emit(
            if (existingId.isNullOrBlank()) "Added \"$name\" to portfolio"
            else "Updated \"$name\""
          )
          onDone()
        }
        .onFailure { e -> _events.emit(e.localizedMessage ?: "Could not save investment") }
    }
  }

  fun deleteInvestment(investment: InvestmentPlan) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteInvestment(currentUserId, investment.id)
      _isSaving.value = false
      result
        .onSuccess { _events.emit("Removed \"${investment.name}\"") }
        .onFailure { e -> _events.emit(e.localizedMessage ?: "Could not delete investment") }
    }
  }

  fun logContribution(
    investment: InvestmentPlan,
    amount: Double,
    yearMonth: String,
    contributionDateMillis: Long,
    notes: String,
    onDone: () -> Unit,
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val result =
        repository.addContribution(
          userId = currentUserId,
          investment = investment,
          amount = amount,
          yearMonth = yearMonth,
          contributionDateMillis = contributionDateMillis,
          notes = notes,
        )
      _isSaving.value = false
      result
        .onSuccess {
          _events.emit("Saved contribution for ${investment.name}")
          onDone()
        }
        .onFailure { e -> _events.emit(e.localizedMessage ?: "Could not log contribution") }
    }
  }

  fun deleteContribution(contribution: MonthlyContribution) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteContribution(currentUserId, contribution.id)
      _isSaving.value = false
      result
        .onSuccess { _events.emit("Deleted contribution entry") }
        .onFailure { e -> _events.emit(e.localizedMessage ?: "Could not delete contribution") }
    }
  }

  private companion object {
    const val TAG = "PortfolioVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
