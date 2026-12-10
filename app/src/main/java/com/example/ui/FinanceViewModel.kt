package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AppThemeMode
import com.example.data.remote.DebtDirection
import com.example.data.remote.DebtStatus
import com.example.data.remote.DugovanjeDoc
import com.example.data.remote.PrihodDoc
import com.example.data.remote.ProfileSettingsDoc
import com.example.data.remote.RashodDoc
import com.example.data.remote.UstedjenoDoc
import com.example.data.repository.DugovanjeDraft
import com.example.data.repository.FinanceFirestoreRepository
import com.example.data.repository.PrihodDraft
import com.example.data.repository.RashodDraft
import com.example.data.repository.UstedjenoDraft
import com.example.domain.CategorySlice
import com.example.domain.FinanceFormatter
import com.example.domain.MonthlyBarPoint
import com.example.domain.RecentTransactionItem
import com.example.domain.YearlyComparisonPoint
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DashboardScope {
    GODISNJI,
    MESECNI
}

data class PeriodFinancialSummary(
    val incomeRsd: Double = 0.0,
    val expenseRsd: Double = 0.0,
    val savingsRsd: Double = 0.0,
    val savingsEur: Double = 0.0,
    val availableSpendingRsd: Double = 0.0,
    val incomeTrendPct: Double = 0.0,
    val expenseTrendPct: Double = 0.0,
    val savingsTrendPct: Double = 0.0,
    val availableTrendPct: Double = 0.0
)

data class FinanceUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val actionFeedback: String? = null,
    val settings: ProfileSettingsDoc = ProfileSettingsDoc(),
    val dashboardScope: DashboardScope = DashboardScope.GODISNJI,
    val selectedYear: Int = 2026,
    val selectedMonth: Int = 12,
    val availableYears: List<Int> = listOf(2026, 2027, 2028, 2029, 2030),
    val prihodi: List<PrihodDoc> = emptyList(),
    val rashodi: List<RashodDoc> = emptyList(),
    val ustedjeno: List<UstedjenoDoc> = emptyList(),
    val dugovanja: List<DugovanjeDoc> = emptyList(),
    val monthlySummary: PeriodFinancialSummary = PeriodFinancialSummary(),
    val yearlySummary: PeriodFinancialSummary = PeriodFinancialSummary(),
    val activeOweMeRsd: Double = 0.0,
    val activeIOweRsd: Double = 0.0,
    val historicalOweMeRsd: Double = 0.0,
    val historicalIOweRsd: Double = 0.0,
    val monthlyChartPoints: List<MonthlyBarPoint> = emptyList(),
    val yearlyComparisonPoints: List<YearlyComparisonPoint> = emptyList(),
    val expenseCategorySlices: List<CategorySlice> = emptyList(),
    val recentTransactions: List<RecentTransactionItem> = emptyList()
) {
    val activeSummary: PeriodFinancialSummary
        get() = if (dashboardScope == DashboardScope.GODISNJI) yearlySummary else monthlySummary

    val isDarkMode: Boolean
        get() = AppThemeMode.fromCode(settings.themeMode) == AppThemeMode.DARK

    val expenseCategories: List<String>
        get() = settings.expenseCategories.ifEmpty { listOf("RAČUNI", "DODATNO", "OSTALO") }

    val incomeCategories: List<String>
        get() = settings.incomeCategories.ifEmpty { listOf("Plata", "Freelance", "Bonus", "Ostali prihodi") }

    val debtCategories: List<String>
        get() = settings.debtCategories.ifEmpty { listOf("Pozajmica", "Usluga", "Kupovina", "Ostalo") }

    val hasAnyFinancialData: Boolean
        get() = prihodi.isNotEmpty() || rashodi.isNotEmpty() || ustedjeno.isNotEmpty() || dugovanja.isNotEmpty()
}

class FinanceViewModel(
    private val repository: FinanceFirestoreRepository,
    private val currentUserId: String,
    private val profileId: String
) : ViewModel() {

    private val dashboardScopeFlow = MutableStateFlow(DashboardScope.GODISNJI)
    private val selectedYearOverride = MutableStateFlow<Int?>(null)
    private val selectedMonthOverride = MutableStateFlow<Int?>(null)
    private val streamErrorFlow = MutableStateFlow<String?>(null)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    private val coreDataFlow = combine(
        repository.observePrihodi(currentUserId, profileId),
        repository.observeRashodi(currentUserId, profileId),
        repository.observeUstedjeno(currentUserId, profileId),
        repository.observeDugovanja(currentUserId, profileId),
        repository.observeSettings(currentUserId, profileId)
    ) { prihodi, rashodi, ustedjeno, dugovanja, settings ->
        CoreBundle(prihodi, rashodi, ustedjeno, dugovanja, settings)
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        coreDataFlow,
        dashboardScopeFlow,
        selectedYearOverride,
        selectedMonthOverride,
        feedbackFlow
    ) { bundle, scope, yearOverride, monthOverride, feedback ->
        buildUiState(bundle, scope, yearOverride, monthOverride, feedback)
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        emit(
            FinanceUiState(
                isLoading = false,
                errorMessage = root.localizedMessage ?: "Greška pri sinhronizaciji sa bazom podataka."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FinanceUiState(isLoading = true)
    )

    private fun buildUiState(
        bundle: CoreBundle,
        scope: DashboardScope,
        yearOverride: Int?,
        monthOverride: Int?,
        feedback: String?
    ): FinanceUiState {
        val settings = bundle.settings
        val rate = settings.exchangeRate.coerceAtLeast(1.0)
        val year = yearOverride ?: settings.activeYear.toInt()
        val month = monthOverride ?: settings.activeMonth.toInt()

        val yearsSet = sortedSetOf(2026, 2027, 2028, 2029, 2030, settings.activeYear.toInt())
        bundle.prihodi.forEach { yearsSet.add(it.year.toInt()) }
        bundle.rashodi.forEach { yearsSet.add(it.year.toInt()) }
        bundle.ustedjeno.forEach { yearsSet.add(it.year.toInt()) }

        val monthIncome = bundle.prihodi.filter { it.year.toInt() == year && it.month.toInt() == month }.sumOf { it.amountRsd }
        val monthExpense = bundle.rashodi.filter { it.year.toInt() == year && it.month.toInt() == month }.sumOf { it.amountRsd }
        val monthSavingsDocs = bundle.ustedjeno.filter { it.year.toInt() == year && it.month.toInt() == month }
        val monthSavingsEur = monthSavingsDocs.sumOf { it.amountEur }
        val monthSavingsRsd = FinanceFormatter.eurToRsd(monthSavingsEur, rate)
        val monthAvailable = monthIncome - monthExpense - monthSavingsRsd

        val prevMonth = if (month == 1) 12 else month - 1
        val prevMonthYear = if (month == 1) year - 1 else year
        val prevMIncome = bundle.prihodi.filter { it.year.toInt() == prevMonthYear && it.month.toInt() == prevMonth }.sumOf { it.amountRsd }
        val prevMExpense = bundle.rashodi.filter { it.year.toInt() == prevMonthYear && it.month.toInt() == prevMonth }.sumOf { it.amountRsd }
        val prevMSavingsRsd = FinanceFormatter.eurToRsd(
            bundle.ustedjeno.filter { it.year.toInt() == prevMonthYear && it.month.toInt() == prevMonth }.sumOf { it.amountEur },
            rate
        )
        val prevMAvailable = prevMIncome - prevMExpense - prevMSavingsRsd

        val monthlySummary = PeriodFinancialSummary(
            incomeRsd = monthIncome,
            expenseRsd = monthExpense,
            savingsRsd = monthSavingsRsd,
            savingsEur = monthSavingsEur,
            availableSpendingRsd = monthAvailable,
            incomeTrendPct = calcTrendPct(monthIncome, prevMIncome),
            expenseTrendPct = calcTrendPct(monthExpense, prevMExpense),
            savingsTrendPct = calcTrendPct(monthSavingsRsd, prevMSavingsRsd),
            availableTrendPct = calcTrendPct(monthAvailable, prevMAvailable)
        )

        val yearIncome = bundle.prihodi.filter { it.year.toInt() == year }.sumOf { it.amountRsd }
        val yearExpense = bundle.rashodi.filter { it.year.toInt() == year }.sumOf { it.amountRsd }
        val yearSavingsEur = bundle.ustedjeno.filter { it.year.toInt() == year }.sumOf { it.amountEur }
        val yearSavingsRsd = FinanceFormatter.eurToRsd(yearSavingsEur, rate)
        val yearAvailable = yearIncome - yearExpense - yearSavingsRsd

        val prevYear = year - 1
        val prevYIncome = bundle.prihodi.filter { it.year.toInt() == prevYear }.sumOf { it.amountRsd }
        val prevYExpense = bundle.rashodi.filter { it.year.toInt() == prevYear }.sumOf { it.amountRsd }
        val prevYSavingsRsd = FinanceFormatter.eurToRsd(
            bundle.ustedjeno.filter { it.year.toInt() == prevYear }.sumOf { it.amountEur },
            rate
        )
        val prevYAvailable = prevYIncome - prevYExpense - prevYSavingsRsd

        val yearlySummary = PeriodFinancialSummary(
            incomeRsd = yearIncome,
            expenseRsd = yearExpense,
            savingsRsd = yearSavingsRsd,
            savingsEur = yearSavingsEur,
            availableSpendingRsd = yearAvailable,
            incomeTrendPct = calcTrendPct(yearIncome, prevYIncome),
            expenseTrendPct = calcTrendPct(yearExpense, prevYExpense),
            savingsTrendPct = calcTrendPct(yearSavingsRsd, prevYSavingsRsd),
            availableTrendPct = calcTrendPct(yearAvailable, prevYAvailable)
        )

        val activeDebts = bundle.dugovanja.filter { it.status == DebtStatus.AKTIVNO.label }
        val returnedDebts = bundle.dugovanja.filter { it.status == DebtStatus.VRACENO.label }
        val activeOweMe = activeDebts.filter { it.direction == DebtDirection.KO_MENI_DUGUJE.code }.sumOf { it.amountRsd }
        val activeIOwe = activeDebts.filter { it.direction == DebtDirection.KOME_JA_DUGUJEM.code }.sumOf { it.amountRsd }
        val histOweMe = returnedDebts.filter { it.direction == DebtDirection.KO_MENI_DUGUJE.code }.sumOf { it.amountRsd }
        val histIOwe = returnedDebts.filter { it.direction == DebtDirection.KOME_JA_DUGUJEM.code }.sumOf { it.amountRsd }

        val monthlyPoints = (1..12).map { m ->
            val inc = bundle.prihodi.filter { it.year.toInt() == year && it.month.toInt() == m }.sumOf { it.amountRsd }
            val exp = bundle.rashodi.filter { it.year.toInt() == year && it.month.toInt() == m }.sumOf { it.amountRsd }
            val sav = FinanceFormatter.eurToRsd(
                bundle.ustedjeno.filter { it.year.toInt() == year && it.month.toInt() == m }.sumOf { it.amountEur },
                rate
            )
            MonthlyBarPoint(
                month = m,
                label = FinanceFormatter.monthShort(m),
                incomeRsd = inc,
                expenseRsd = exp,
                savingsRsd = sav,
                availableRsd = inc - exp - sav
            )
        }

        val yearlyComparison = yearsSet.filter { y ->
            bundle.prihodi.any { it.year.toInt() == y } ||
                bundle.rashodi.any { it.year.toInt() == y } ||
                bundle.ustedjeno.any { it.year.toInt() == y }
        }.map { y ->
            val inc = bundle.prihodi.filter { it.year.toInt() == y }.sumOf { it.amountRsd }
            val exp = bundle.rashodi.filter { it.year.toInt() == y }.sumOf { it.amountRsd }
            val sav = FinanceFormatter.eurToRsd(
                bundle.ustedjeno.filter { it.year.toInt() == y }.sumOf { it.amountEur },
                rate
            )
            YearlyComparisonPoint(
                year = y,
                incomeRsd = inc,
                expenseRsd = exp,
                savingsRsd = sav,
                availableRsd = inc - exp - sav
            )
        }

        val scopedRashodi = if (scope == DashboardScope.GODISNJI) {
            bundle.rashodi.filter { it.year.toInt() == year }
        } else {
            bundle.rashodi.filter { it.year.toInt() == year && it.month.toInt() == month }
        }
        val totalScopedExpense = scopedRashodi.sumOf { it.amountRsd }
        val categorySlices = scopedRashodi
            .groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amountRsd }
                val pct = if (totalScopedExpense > 0) ((sum / totalScopedExpense) * 100.0).toFloat() else 0f
                CategorySlice(cat, sum, pct)
            }
            .sortedByDescending { it.amountRsd }

        val recentIncome = bundle.prihodi.map {
            RecentTransactionItem(
                id = it.id.hashCode().toLong(),
                dateIso = it.dateIso,
                title = it.description,
                category = it.category,
                amountRsd = it.amountRsd,
                isIncome = true,
                createdAt = it.createdAt?.seconds ?: 0L
            )
        }
        val recentExpense = bundle.rashodi.map {
            RecentTransactionItem(
                id = it.id.hashCode().toLong(),
                dateIso = it.dateIso,
                title = it.description,
                category = it.category,
                amountRsd = it.amountRsd,
                isIncome = false,
                createdAt = it.createdAt?.seconds ?: 0L
            )
        }
        val recentTransactions = (recentIncome + recentExpense)
            .sortedWith(compareByDescending<RecentTransactionItem> { it.dateIso }.thenByDescending { it.createdAt })
            .take(12)

        return FinanceUiState(
            isLoading = false,
            errorMessage = streamErrorFlow.value,
            actionFeedback = feedback,
            settings = settings,
            dashboardScope = scope,
            selectedYear = year,
            selectedMonth = month,
            availableYears = yearsSet.toList(),
            prihodi = bundle.prihodi,
            rashodi = bundle.rashodi,
            ustedjeno = bundle.ustedjeno,
            dugovanja = bundle.dugovanja,
            monthlySummary = monthlySummary,
            yearlySummary = yearlySummary,
            activeOweMeRsd = activeOweMe,
            activeIOweRsd = activeIOwe,
            historicalOweMeRsd = histOweMe,
            historicalIOweRsd = histIOwe,
            monthlyChartPoints = monthlyPoints,
            yearlyComparisonPoints = yearlyComparison,
            expenseCategorySlices = categorySlices,
            recentTransactions = recentTransactions
        )
    }

    private fun calcTrendPct(current: Double, previous: Double): Double {
        if (previous == 0.0) return if (current > 0.0) 100.0 else 0.0
        return ((current - previous) / kotlin.math.abs(previous)) * 100.0
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    fun setDashboardScope(scope: DashboardScope) {
        dashboardScopeFlow.value = scope
    }

    fun selectYear(year: Int) {
        selectedYearOverride.value = year
    }

    fun selectMonth(month: Int) {
        selectedMonthOverride.value = month.coerceIn(1, 12)
    }

    // Batch Multi-Entry Mutations (+ DODAJ STAVKU -> SAČUVAJ SVE)
    fun savePrihodiBatch(drafts: List<PrihodDraft>, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.addPrihodiBatch(currentUserId, profileId, drafts)
            feedbackFlow.value = res.fold(
                onSuccess = { "Sačuvano ${drafts.size} stavki prihoda." },
                onFailure = { "Greška pri čuvanju prihoda: ${it.localizedMessage}" }
            )
            onDone(res.isSuccess)
        }
    }

    fun updatePrihod(id: String, draft: PrihodDraft) {
        viewModelScope.launch {
            val res = repository.updatePrihod(currentUserId, profileId, id, draft)
            feedbackFlow.value = res.fold(
                onSuccess = { "Prihod ažuriran." },
                onFailure = { "Greška pri izmeni prihoda." }
            )
        }
    }

    fun deletePrihod(id: String) {
        viewModelScope.launch {
            val res = repository.deletePrihod(currentUserId, profileId, id)
            feedbackFlow.value = res.fold(
                onSuccess = { "Prihod obrisan." },
                onFailure = { "Greška pri brisanju prihoda." }
            )
        }
    }

    fun saveRashodiBatch(drafts: List<RashodDraft>, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.addRashodiBatch(currentUserId, profileId, drafts)
            feedbackFlow.value = res.fold(
                onSuccess = { "Sačuvano ${drafts.size} stavki rashoda." },
                onFailure = { "Greška pri čuvanju rashoda: ${it.localizedMessage}" }
            )
            onDone(res.isSuccess)
        }
    }

    fun updateRashod(id: String, draft: RashodDraft) {
        viewModelScope.launch {
            val res = repository.updateRashod(currentUserId, profileId, id, draft)
            feedbackFlow.value = res.fold(
                onSuccess = { "Rashod ažuriran." },
                onFailure = { "Greška pri izmeni rashoda." }
            )
        }
    }

    fun deleteRashod(id: String) {
        viewModelScope.launch {
            val res = repository.deleteRashod(currentUserId, profileId, id)
            feedbackFlow.value = res.fold(
                onSuccess = { "Rashod obrisan." },
                onFailure = { "Greška pri brisanju rashoda." }
            )
        }
    }

    fun saveUstedjenoBatch(drafts: List<UstedjenoDraft>, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.addUstedjenoBatch(currentUserId, profileId, drafts)
            feedbackFlow.value = res.fold(
                onSuccess = { "Sačuvano ${drafts.size} stavki štednje." },
                onFailure = { "Greška pri čuvanju štednje: ${it.localizedMessage}" }
            )
            onDone(res.isSuccess)
        }
    }

    fun updateUstedjeno(id: String, draft: UstedjenoDraft) {
        viewModelScope.launch {
            val res = repository.updateUstedjeno(currentUserId, profileId, id, draft)
            feedbackFlow.value = res.fold(
                onSuccess = { "Štednja ažurirana." },
                onFailure = { "Greška pri izmeni štednje." }
            )
        }
    }

    fun deleteUstedjeno(id: String) {
        viewModelScope.launch {
            val res = repository.deleteUstedjeno(currentUserId, profileId, id)
            feedbackFlow.value = res.fold(
                onSuccess = { "Stavka štednje obrisana." },
                onFailure = { "Greška pri brisanju štednje." }
            )
        }
    }

    fun saveDugovanjaBatch(drafts: List<DugovanjeDraft>, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.addDugovanjaBatch(currentUserId, profileId, drafts)
            feedbackFlow.value = res.fold(
                onSuccess = { "Sačuvano ${drafts.size} stavki dugovanja." },
                onFailure = { "Greška pri čuvanju dugovanja: ${it.localizedMessage}" }
            )
            onDone(res.isSuccess)
        }
    }

    fun updateDugovanje(id: String, draft: DugovanjeDraft) {
        viewModelScope.launch {
            val res = repository.updateDugovanje(currentUserId, profileId, id, draft)
            feedbackFlow.value = res.fold(
                onSuccess = { "Dugovanje ažurirano." },
                onFailure = { "Greška pri izmeni dugovanja." }
            )
        }
    }

    fun toggleDugovanjeStatus(doc: DugovanjeDoc) {
        viewModelScope.launch {
            repository.toggleDugovanjeStatus(currentUserId, profileId, doc)
        }
    }

    fun deleteDugovanje(id: String) {
        viewModelScope.launch {
            val res = repository.deleteDugovanje(currentUserId, profileId, id)
            feedbackFlow.value = res.fold(
                onSuccess = { "Dugovanje obrisano." },
                onFailure = { "Greška pri brisanju dugovanja." }
            )
        }
    }

    fun updateSettings(
        activeYear: Int,
        activeMonth: Int,
        exchangeRate: Double,
        expenseCategories: List<String>,
        incomeCategories: List<String>,
        debtCategories: List<String>,
        themeMode: AppThemeMode,
        notificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updateSettings(
                currentUserId,
                profileId,
                activeYear,
                activeMonth,
                exchangeRate,
                expenseCategories,
                incomeCategories,
                debtCategories,
                themeMode,
                notificationsEnabled
            )
            if (res.isSuccess) {
                selectedYearOverride.value = activeYear
                selectedMonthOverride.value = activeMonth.coerceIn(1, 12)
                feedbackFlow.value = "Podešavanja su sačuvana."
            } else {
                feedbackFlow.value = "Greška pri čuvanju podešavanja."
            }
        }
    }

    fun toggleThemeMode(currentSettings: ProfileSettingsDoc) {
        val nextTheme = if (AppThemeMode.fromCode(currentSettings.themeMode) == AppThemeMode.DARK) {
            AppThemeMode.LIGHT
        } else {
            AppThemeMode.DARK
        }
        updateSettings(
            activeYear = currentSettings.activeYear.toInt(),
            activeMonth = currentSettings.activeMonth.toInt(),
            exchangeRate = currentSettings.exchangeRate,
            expenseCategories = currentSettings.expenseCategories,
            incomeCategories = currentSettings.incomeCategories,
            debtCategories = currentSettings.debtCategories,
            themeMode = nextTheme,
            notificationsEnabled = currentSettings.notificationsEnabled
        )
    }

    private data class CoreBundle(
        val prihodi: List<PrihodDoc>,
        val rashodi: List<RashodDoc>,
        val ustedjeno: List<UstedjenoDoc>,
        val dugovanja: List<DugovanjeDoc>,
        val settings: ProfileSettingsDoc
    )
}
