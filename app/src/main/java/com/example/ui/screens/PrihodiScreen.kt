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
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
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
import com.example.data.remote.PrihodDoc
import com.example.data.repository.PrihodDraft
import com.example.domain.FinanceFormatter
import com.example.ui.DashboardScope
import com.example.ui.FinanceUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpandableGroupCard
import com.example.ui.components.FintechPeriodSelectorCard
import com.example.ui.components.GlassCard
import com.example.ui.components.HorizontalSwipeHint
import com.example.ui.components.MonoAmountText
import com.example.ui.components.MultiEntryPrihodiDialog
import com.example.ui.components.NotebookChapterHeader
import com.example.ui.components.PrihodEditDialog
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StaggeredSection
import com.example.ui.components.TrendPill
import com.example.ui.components.fintechTextFieldColors
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.LocalAppPalette

private data class IncomeSourceBreakdown(
    val sourceName: String,
    val amountRsd: Double,
    val sharePct: Float,
    val entriesCount: Int
)

@Composable
fun PrihodiScreen(
    state: FinanceUiState,
    openEntryOnStart: Boolean = false,
    onBack: () -> Unit,
    onSelectScope: (DashboardScope) -> Unit,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    onSaveBatch: (List<PrihodDraft>) -> Unit,
    onUpdate: (String, PrihodDraft) -> Unit,
    onDelete: (String) -> Unit
) {
    val p = LocalAppPalette.current
    val rate = state.settings.exchangeRate.coerceAtLeast(1.0)
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showMultiAdd by remember(openEntryOnStart) { mutableStateOf(openEntryOnStart) }
    var editingItem by remember { mutableStateOf<PrihodDoc?>(null) }

    val scopedItems = remember(state.prihodi, state.dashboardScope, state.selectedYear, state.selectedMonth) {
        state.prihodi.filter { item ->
            item.year.toInt() == state.selectedYear &&
                (state.dashboardScope == DashboardScope.GODISNJI || item.month.toInt() == state.selectedMonth)
        }
    }

    val totalIncomeRsd = remember(scopedItems) { scopedItems.sumOf { it.amountRsd } }
    val trendPct = state.activeSummary.incomeTrendPct

    // Income Breakdown aggregated by description (preserving category-free Prihodi design)
    val sourceBreakdown = remember(scopedItems, totalIncomeRsd) {
        scopedItems.groupBy { it.description.trim().ifBlank { "Prihod" } }
            .map { (name, list) ->
                val sum = list.sumOf { it.amountRsd }
                val pct = if (totalIncomeRsd > 0.0) ((sum / totalIncomeRsd) * 100.0).toFloat() else 0f
                IncomeSourceBreakdown(name, sum, pct, list.size)
            }
            .sortedByDescending { it.amountRsd }
    }

    val daysWithTotals = remember(scopedItems, state.dashboardScope) {
        if (state.dashboardScope == DashboardScope.GODISNJI) emptyList()
        else scopedItems.groupBy { it.day.toInt() }
            .toSortedMap(compareByDescending { it })
            .map { (day, list) -> day to list.sumOf { it.amountRsd } }
    }

    val visibleItems = remember(scopedItems, selectedDay, searchQuery) {
        scopedItems.filter { item ->
            (selectedDay == null || item.day.toInt() == selectedDay) &&
                (searchQuery.isBlank() || item.description.contains(searchQuery, ignoreCase = true))
        }.sortedWith(compareByDescending<PrihodDoc> { it.dateIso }.thenByDescending { it.createdAt?.seconds ?: 0L })
    }

    val groupedByDate = remember(visibleItems) { visibleItems.groupBy { it.dateIso } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Prihodi",
                subtitle = "Pregled ukupnih prihoda i strukture izvora",
                onBack = onBack,
                trailing = {
                    Button(
                        onClick = { showMultiAdd = true },
                        colors = ButtonDefaults.buttonColors(containerColor = p.income),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp).testTag("prihodi_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dodaj", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Top Section: Identical Period Selector as Dashboard
        item {
            StaggeredSection(delayMillis = 0) {
                FintechPeriodSelectorCard(
                    scope = state.dashboardScope,
                    selectedYear = state.selectedYear,
                    selectedMonth = state.selectedMonth,
                    availableYears = state.availableYears,
                    accentColor = p.income,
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

        // Main Value Hero Card: TOTAL INCOME
        item {
            StaggeredSection(delayMillis = 60) {
                GlassCard(
                    accentColor = p.income,
                    elevatedGlow = true,
                    modifier = Modifier.fillMaxWidth().testTag("prihodi_total_hero_card")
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
                                    .background(p.income.copy(alpha = 0.20f))
                                    .border(1.dp, p.income.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AttachMoney, contentDescription = null, tint = p.income, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("UKUPNI PRIHODI", style = MaterialTheme.typography.labelMedium, color = p.income, fontWeight = FontWeight.Bold)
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
                        TrendPill(trendPct = trendPct, invertPositiveMeaning = false)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    AnimatedContent(targetState = FinanceFormatter.formatRsd(totalIncomeRsd), label = "totalIncomeAnim") { text ->
                        MonoAmountText(text = text, color = p.textPrimary, fontSize = 28, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(totalIncomeRsd, rate))} • ${scopedItems.size} evidentiranih zapisa",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.income,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // INCOME BREAKDOWN
        if (sourceBreakdown.isNotEmpty()) {
            item {
                StaggeredSection(delayMillis = 120) {
                    GlassCard(accentColor = p.income) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STRUKTURA PRIHODA",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.income,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${sourceBreakdown.size} izvora",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            sourceBreakdown.forEach { src ->
                                val ratio = (src.sharePct / 100f).coerceIn(0f, 1f)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(p.cardElevated.copy(alpha = 0.50f))
                                        .border(1.dp, p.income.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = src.sourceName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = p.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${src.entriesCount} unosa • ${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(src.amountRsd, rate))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = p.textMuted
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = FinanceFormatter.formatRsd(src.amountRsd),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = p.income,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${src.sharePct.toInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanHighlight,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(p.cardBorder.copy(alpha = 0.22f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio.coerceAtLeast(0.04f))
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Brush.horizontalGradient(listOf(p.income, CyanHighlight)))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Day Filter Strip (in Monthly mode when records exist)
        if (daysWithTotals.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("FILTRIRAJ PO DANU", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                        if (daysWithTotals.size > 2) {
                            HorizontalSwipeHint(text = "Prevuci za dane", accentColor = p.income)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedDay == null,
                            onClick = { selectedDay = null },
                            label = { Text("Svi dani (${scopedItems.size})") }
                        )
                        daysWithTotals.forEach { (d, sum) ->
                            FilterChip(
                                selected = selectedDay == d,
                                onClick = { selectedDay = if (selectedDay == d) null else d },
                                label = { Text("$d. • ${FinanceFormatter.formatRsd(sum)}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = p.income.copy(alpha = 0.22f),
                                    selectedLabelColor = p.income
                                )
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
                placeholder = { Text("Pretraži prihode po opisu...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = p.textMuted) },
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("prihodi_search_input")
            )
        }

        item {
            NotebookChapterHeader(
                chapterLabel = if (state.dashboardScope == DashboardScope.GODISNJI) "ARHIVA • ${state.selectedYear}" else "ISTORIJA • ${FinanceFormatter.monthName(state.selectedMonth)}",
                title = "Evidentirani prihodi",
                trailingSummary = FinanceFormatter.formatRsd(visibleItems.sumOf { it.amountRsd }),
                accentColor = p.income
            )
        }

        if (visibleItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AttachMoney,
                    title = "Još nema unetih prihoda",
                    message = "Klikni na Dodaj da uneseš prihode za izabrani period.",
                    accentColor = p.income
                )
            }
        } else {
            val dateEntries = groupedByDate.entries.toList()
            items(dateEntries, key = { it.key }) { (dateIso, dayRecords) ->
                val dTotal = dayRecords.sumOf { it.amountRsd }
                ExpandableGroupCard(
                    title = FinanceFormatter.formatDateSr(dateIso),
                    subtitle = "${dayRecords.size} unosa",
                    totalText = "+${FinanceFormatter.formatRsd(dTotal)}",
                    accentColor = p.income,
                    initiallyExpanded = true
                ) {
                    dayRecords.forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(color = p.divider)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("prihod_row_${item.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(p.income.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AttachMoney, contentDescription = null, tint = p.income)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "+${FinanceFormatter.formatRsd(item.amountRsd)} (${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(item.amountRsd, rate))})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = p.income,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = { editingItem = item }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Izmeni prihod", tint = p.textSecondary)
                            }
                            IconButton(onClick = { onDelete(item.id) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Obriši prihod", tint = p.expense)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMultiAdd) {
        MultiEntryPrihodiDialog(
            initialDateIso = if (selectedDay != null) {
                FinanceFormatter.buildIsoDate(state.selectedYear, state.selectedMonth, selectedDay!!)
            } else {
                FinanceFormatter.todayIso()
            },
            exchangeRate = rate,
            onDismiss = { showMultiAdd = false },
            onSaveAll = { drafts ->
                onSaveBatch(drafts)
                showMultiAdd = false
            }
        )
    }

    editingItem?.let { item ->
        PrihodEditDialog(
            initial = item,
            onDismiss = { editingItem = null },
            onConfirm = { draft ->
                onUpdate(item.id, draft)
                editingItem = null
            }
        )
    }
}
