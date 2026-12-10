package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.RashodDoc
import com.example.data.repository.RashodDraft
import com.example.domain.CategorySlice
import com.example.domain.FinanceFormatter
import com.example.ui.DashboardScope
import com.example.ui.FinanceUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpandableGroupCard
import com.example.ui.components.ExpenseCategoryDonutChart
import com.example.ui.components.FintechPeriodSelectorCard
import com.example.ui.components.GlassCard
import com.example.ui.components.HorizontalSwipeHint
import com.example.ui.components.MonoAmountText
import com.example.ui.components.MultiEntryRashodiDialog
import com.example.ui.components.NotebookChapterHeader
import com.example.ui.components.RashodEditDialog
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StaggeredSection
import com.example.ui.components.StatusBadge
import com.example.ui.components.TrendPill
import com.example.ui.components.fintechTextFieldColors
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalAppPalette
import kotlin.math.abs

private data class ExpenseCategoryStat(
    val category: String,
    val amountRsd: Double,
    val percentage: Float,
    val trendPct: Double,
    val entriesCount: Int
)

@Composable
fun RashodiScreen(
    state: FinanceUiState,
    openEntryOnStart: Boolean = false,
    onBack: () -> Unit,
    onSelectScope: (DashboardScope) -> Unit,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    onSaveBatch: (List<RashodDraft>) -> Unit,
    onUpdate: (String, RashodDraft) -> Unit,
    onDelete: (String) -> Unit
) {
    val p = LocalAppPalette.current
    val rate = state.settings.exchangeRate.coerceAtLeast(1.0)
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showMultiAdd by remember(openEntryOnStart) { mutableStateOf(openEntryOnStart) }
    var editingItem by remember { mutableStateOf<RashodDoc?>(null) }

    val scopedItems = remember(state.rashodi, state.dashboardScope, state.selectedYear, state.selectedMonth) {
        state.rashodi.filter { item ->
            item.year.toInt() == state.selectedYear &&
                (state.dashboardScope == DashboardScope.GODISNJI || item.month.toInt() == state.selectedMonth)
        }
    }

    val prevPeriodItems = remember(state.rashodi, state.dashboardScope, state.selectedYear, state.selectedMonth) {
        if (state.dashboardScope == DashboardScope.GODISNJI) {
            state.rashodi.filter { it.year.toInt() == state.selectedYear - 1 }
        } else {
            val prevM = if (state.selectedMonth == 1) 12 else state.selectedMonth - 1
            val prevY = if (state.selectedMonth == 1) state.selectedYear - 1 else state.selectedYear
            state.rashodi.filter { it.year.toInt() == prevY && it.month.toInt() == prevM }
        }
    }

    val categoryFiltered = remember(scopedItems, selectedCategory) {
        if (selectedCategory == null) scopedItems else scopedItems.filter { it.category == selectedCategory }
    }

    val totalScopedExpense = remember(scopedItems) { scopedItems.sumOf { it.amountRsd } }
    val activeDisplayedTotal = remember(categoryFiltered) { categoryFiltered.sumOf { it.amountRsd } }

    // Category Breakdown with Amount, Percentage, and Trend vs previous period
    val categoryStats = remember(scopedItems, prevPeriodItems, totalScopedExpense) {
        scopedItems.groupBy { it.category }.map { (cat, list) ->
            val currentSum = list.sumOf { it.amountRsd }
            val prevSum = prevPeriodItems.filter { it.category == cat }.sumOf { it.amountRsd }
            val trend = if (prevSum == 0.0) {
                if (currentSum > 0.0) 100.0 else 0.0
            } else {
                ((currentSum - prevSum) / abs(prevSum)) * 100.0
            }
            val pct = if (totalScopedExpense > 0.0) ((currentSum / totalScopedExpense) * 100.0).toFloat() else 0f
            ExpenseCategoryStat(cat, currentSum, pct, trend, list.size)
        }.sortedByDescending { it.amountRsd }
    }

    val categorySlices = remember(categoryStats) {
        categoryStats.map { CategorySlice(it.category, it.amountRsd, it.percentage) }
    }

    val allFilterCategories = remember(state.expenseCategories, scopedItems) {
        (state.expenseCategories + scopedItems.map { it.category }).distinct()
    }

    val daysWithTotals = remember(categoryFiltered, state.dashboardScope) {
        if (state.dashboardScope == DashboardScope.GODISNJI) emptyList()
        else categoryFiltered.groupBy { it.day.toInt() }
            .toSortedMap(compareByDescending { it })
            .map { (d, list) -> d to list.sumOf { it.amountRsd } }
    }

    val visibleItems = remember(categoryFiltered, selectedDay, searchQuery) {
        categoryFiltered.filter { item ->
            (selectedDay == null || item.day.toInt() == selectedDay) &&
                (searchQuery.isBlank() ||
                    item.description.contains(searchQuery, ignoreCase = true) ||
                    item.category.contains(searchQuery, ignoreCase = true))
        }.sortedWith(compareByDescending<RashodDoc> { it.dateIso }.thenByDescending { it.createdAt?.seconds ?: 0L })
    }
    val groupedByDate = remember(visibleItems) { visibleItems.groupBy { it.dateIso } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Rashodi",
                subtitle = "Analiza troškova, kategorije i trendovi",
                onBack = onBack,
                trailing = {
                    Button(
                        onClick = { showMultiAdd = true },
                        colors = ButtonDefaults.buttonColors(containerColor = p.expense),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp).testTag("rashodi_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dodaj", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Top Controls: Identical Glass Period Selector
        item {
            StaggeredSection(delayMillis = 0) {
                FintechPeriodSelectorCard(
                    scope = state.dashboardScope,
                    selectedYear = state.selectedYear,
                    selectedMonth = state.selectedMonth,
                    availableYears = state.availableYears,
                    accentColor = p.expense,
                    onSelectScope = {
                        selectedDay = null
                        onSelectScope(it)
                    },
                    onSelectYear = {
                        selectedDay = null
                        onSelectYear(it)
                    },
                    onSelectMonth = {
                        selectedDay = null
                        onSelectMonth(it)
                    }
                )
            }
        }

        // Expense Category Filter with Swipe Hint
        item {
            StaggeredSection(delayMillis = 40) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("FILTER KATEGORIJE", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                        HorizontalSwipeHint(text = "Prevuci za kategorije", accentColor = p.expense)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null; selectedDay = null },
                            label = { Text("Sve (${FinanceFormatter.formatRsd(totalScopedExpense)})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = p.expense.copy(alpha = 0.24f),
                                selectedLabelColor = p.expense
                            )
                        )
                        allFilterCategories.forEach { cat ->
                            val catAmt = scopedItems.filter { it.category == cat }.sumOf { it.amountRsd }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = if (selectedCategory == cat) null else cat
                                    selectedDay = null
                                },
                                label = { Text("$cat • ${FinanceFormatter.formatRsd(catAmt)}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = p.expense.copy(alpha = 0.24f),
                                    selectedLabelColor = p.expense
                                )
                            )
                        }
                    }
                }
            }
        }

        // Main Expense Display Hero Card
        item {
            StaggeredSection(delayMillis = 80) {
                GlassCard(
                    accentColor = p.expense,
                    elevatedGlow = true,
                    modifier = Modifier.fillMaxWidth().testTag("rashodi_total_hero_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(p.expense.copy(alpha = 0.20f))
                                    .border(1.dp, p.expense.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = p.expense, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = selectedCategory?.let { "RASHODI • $it" } ?: "UKUPNI RASHODI",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = p.expense,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (state.dashboardScope == DashboardScope.GODISNJI) {
                                        "Godina ${state.selectedYear}."
                                    } else {
                                        "${FinanceFormatter.monthName(state.selectedMonth)} ${state.selectedYear}."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textSecondary
                                )
                            }
                        }
                        TrendPill(trendPct = state.activeSummary.expenseTrendPct, invertPositiveMeaning = true)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    AnimatedContent(targetState = FinanceFormatter.formatRsd(activeDisplayedTotal), label = "totalExpenseAnim") { text ->
                        MonoAmountText(text = text, color = p.textPrimary, fontSize = 28, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(activeDisplayedTotal, rate))} • ${categoryFiltered.size} troškova",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.expense,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Expense Breakdown: Donut + Category Cards (Amount, Percentage, Trend)
        if (categoryStats.isNotEmpty()) {
            item {
                StaggeredSection(delayMillis = 120) {
                    GlassCard(accentColor = p.expense) {
                        Text(
                            text = "STRUKTURA RASHODA PO KATEGORIJAMA",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.expense,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ExpenseCategoryDonutChart(slices = categorySlices)
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val palette = listOf(IndigoAccent, p.expense, p.spending, p.debt, CyanHighlight, p.income)
                            categoryStats.forEachIndexed { idx, stat ->
                                val catColor = palette[idx % palette.size]
                                val ratio = (stat.percentage / 100f).coerceIn(0f, 1f)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(p.cardElevated.copy(alpha = 0.52f))
                                        .border(1.dp, catColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(catColor))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(stat.category, style = MaterialTheme.typography.titleSmall, color = p.textPrimary, fontWeight = FontWeight.Bold)
                                                Text("${stat.entriesCount} stavki • ${stat.percentage.toInt()}% ukupno", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TrendPill(trendPct = stat.trendPct, invertPositiveMeaning = true)
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(FinanceFormatter.formatRsd(stat.amountRsd), style = MaterialTheme.typography.labelLarge, color = catColor, fontWeight = FontWeight.Bold)
                                                Text(FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(stat.amountRsd, rate)), style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(p.cardBorder.copy(alpha = 0.22f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio.coerceAtLeast(0.04f))
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Brush.horizontalGradient(listOf(catColor, catColor.copy(alpha = 0.65f))))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (daysWithTotals.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("FILTRIRAJ PO DANU", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedDay == null,
                            onClick = { selectedDay = null },
                            label = { Text("Svi dani (${categoryFiltered.size})") }
                        )
                        daysWithTotals.forEach { (d, sum) ->
                            FilterChip(
                                selected = selectedDay == d,
                                onClick = { selectedDay = if (selectedDay == d) null else d },
                                label = { Text("$d. • ${FinanceFormatter.formatRsd(sum)}") }
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Pretraži troškove (npr. Struja, Gorivo, Računi)...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = p.textMuted) },
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("rashodi_search_input")
            )
        }

        item {
            NotebookChapterHeader(
                chapterLabel = if (state.dashboardScope == DashboardScope.GODISNJI) "ARHIVA • ${state.selectedYear}" else "ISTORIJA • ${FinanceFormatter.monthName(state.selectedMonth)}",
                title = selectedCategory ?: "Svi rashodi",
                trailingSummary = FinanceFormatter.formatRsd(visibleItems.sumOf { it.amountRsd }),
                accentColor = p.expense
            )
        }

        if (visibleItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "Još nema unetih rashoda",
                    message = "Klikni na Dodaj da evidentiraš račune ili troškove za ovaj period.",
                    accentColor = p.expense
                )
            }
        } else {
            val dateEntries = groupedByDate.entries.toList()
            items(dateEntries, key = { it.key }) { (dateIso, dayRecords) ->
                val dTotal = dayRecords.sumOf { it.amountRsd }
                ExpandableGroupCard(
                    title = FinanceFormatter.formatDateSr(dateIso),
                    subtitle = "${dayRecords.size} troškova",
                    totalText = "-${FinanceFormatter.formatRsd(dTotal)}",
                    accentColor = p.expense,
                    initiallyExpanded = true
                ) {
                    dayRecords.forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(color = p.divider)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("rashod_row_${item.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(p.expense.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = p.expense)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = p.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StatusBadge(text = item.category, color = p.expense)
                                }
                                Text(
                                    text = "-${FinanceFormatter.formatRsd(item.amountRsd)} (${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(item.amountRsd, rate))})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = p.expense,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = { editingItem = item }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Izmeni rashod", tint = p.textSecondary)
                            }
                            IconButton(onClick = { onDelete(item.id) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Obriši rashod", tint = p.expense)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMultiAdd) {
        MultiEntryRashodiDialog(
            initialDateIso = if (selectedDay != null) {
                FinanceFormatter.buildIsoDate(state.selectedYear, state.selectedMonth, selectedDay!!)
            } else {
                FinanceFormatter.todayIso()
            },
            defaultCategory = selectedCategory ?: state.expenseCategories.firstOrNull() ?: "RAČUNI",
            expenseCategories = state.expenseCategories,
            exchangeRate = rate,
            onDismiss = { showMultiAdd = false },
            onSaveAll = { drafts ->
                onSaveBatch(drafts)
                showMultiAdd = false
            }
        )
    }

    editingItem?.let { item ->
        RashodEditDialog(
            initial = item,
            expenseCategories = state.expenseCategories,
            onDismiss = { editingItem = null },
            onConfirm = { draft ->
                onUpdate(item.id, draft)
                editingItem = null
            }
        )
    }
}
