package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.data.remote.UstedjenoDoc
import com.example.data.repository.UstedjenoDraft
import com.example.domain.FinanceFormatter
import com.example.ui.DashboardScope
import com.example.ui.FinanceUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpandableGroupCard
import com.example.ui.components.FintechPeriodSelectorCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MonoAmountText
import com.example.ui.components.MultiEntryUstedjenoDialog
import com.example.ui.components.NotebookChapterHeader
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SmoothMetricLineChart
import com.example.ui.components.StaggeredSection
import com.example.ui.components.TrendPill
import com.example.ui.components.UstedjenoEditDialog
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.LocalAppPalette

@Composable
fun UstedjenoScreen(
    state: FinanceUiState,
    openEntryOnStart: Boolean = false,
    onBack: () -> Unit,
    onSelectScope: (DashboardScope) -> Unit,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    onSaveBatch: (List<UstedjenoDraft>) -> Unit,
    onUpdate: (String, UstedjenoDraft) -> Unit,
    onDelete: (String) -> Unit
) {
    val p = LocalAppPalette.current
    var showMultiAdd by remember(openEntryOnStart) { mutableStateOf(openEntryOnStart) }
    var editingItem by remember { mutableStateOf<UstedjenoDoc?>(null) }

    val rate = state.settings.exchangeRate.coerceAtLeast(1.0)
    val yearRecords = remember(state.ustedjeno, state.selectedYear) {
        state.ustedjeno.filter { it.year.toInt() == state.selectedYear }.sortedByDescending { it.dateIso }
    }
    val visibleRecords = remember(yearRecords, state.dashboardScope, state.selectedMonth) {
        if (state.dashboardScope == DashboardScope.GODISNJI) {
            yearRecords
        } else {
            yearRecords.filter { it.month.toInt() == state.selectedMonth }
        }
    }

    val totalEur = remember(visibleRecords) { visibleRecords.sumOf { it.amountEur } }
    val totalRsd = remember(totalEur, rate) { FinanceFormatter.eurToRsd(totalEur, rate) }
    val yearTotalEur = remember(yearRecords) { yearRecords.sumOf { it.amountEur } }

    val monthChartPts = remember(yearRecords, rate) {
        (1..12).map { m ->
            val eur = yearRecords.filter { it.month.toInt() == m }.sumOf { it.amountEur }
            FinanceFormatter.monthShort(m) to FinanceFormatter.eurToRsd(eur, rate)
        }
    }

    val distributionByMonth = remember(visibleRecords, yearTotalEur) {
        visibleRecords.groupBy { it.month.toInt() }
            .toSortedMap(compareByDescending { it })
            .map { (m, list) ->
                val eur = list.sumOf { it.amountEur }
                val pct = if (yearTotalEur > 0.0) ((eur / yearTotalEur) * 100.0).toFloat() else 0f
                Triple(m, eur, pct)
            }
    }

    val groupedByMonth = remember(visibleRecords) {
        visibleRecords.groupBy { it.month.toInt() }.toSortedMap(compareByDescending { it })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Ušteđeno",
                subtitle = "Praćenje štednje u EUR i RSD • Kurs ${FinanceFormatter.formatRate(rate)}",
                onBack = onBack,
                trailing = {
                    Button(
                        onClick = { showMultiAdd = true },
                        colors = ButtonDefaults.buttonColors(containerColor = p.savings),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp).testTag("savings_add_button")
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
                    accentColor = p.savings,
                    onSelectScope = onSelectScope,
                    onSelectYear = onSelectYear,
                    onSelectMonth = onSelectMonth
                )
            }
        }

        // Main Value Hero Card: TOTAL SAVINGS
        item {
            StaggeredSection(delayMillis = 60) {
                GlassCard(
                    accentColor = p.savings,
                    elevatedGlow = true,
                    modifier = Modifier.fillMaxWidth().testTag("savings_total_hero_card")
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
                                    .background(p.savings.copy(alpha = 0.20f))
                                    .border(1.dp, p.savings.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Savings, contentDescription = null, tint = p.savings, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("UKUPNA ŠTEDNJA", style = MaterialTheme.typography.labelMedium, color = p.savings, fontWeight = FontWeight.Bold)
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
                        TrendPill(trendPct = state.activeSummary.savingsTrendPct, invertPositiveMeaning = false)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    AnimatedContent(targetState = FinanceFormatter.formatEur(totalEur), label = "totalSavingsAnim") { text ->
                        MonoAmountText(text = text, color = p.textPrimary, fontSize = 28, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "= ${FinanceFormatter.formatRsd(totalRsd)} (po kursu ${FinanceFormatter.formatRate(rate)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.savings,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Savings Progress & Distribution Visualization
        item {
            StaggeredSection(delayMillis = 120) {
                GlassCard(accentColor = p.savings) {
                    Text("Napredak štednje (${state.selectedYear})", style = MaterialTheme.typography.titleSmall, color = p.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    SmoothMetricLineChart(
                        points = monthChartPts,
                        lineColor = p.savings,
                        fillColor = p.savings,
                        valueFormatter = { FinanceFormatter.formatRsd(it) },
                        emptyMessage = "Još nema evidentirane štednje za ${state.selectedYear}. godinu."
                    )

                    if (distributionByMonth.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = p.divider)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("RASPODELA ŠTEDNJE PO MESECIMA", style = MaterialTheme.typography.labelMedium, color = p.savings, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            distributionByMonth.forEach { (m, eur, pct) ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(p.cardElevated.copy(alpha = 0.50f))
                                        .border(1.dp, p.savings.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(FinanceFormatter.monthName(m), style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                                        Text(
                                            text = "${FinanceFormatter.formatEur(eur)} (${pct.toInt()}%)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = p.savings,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(p.cardBorder.copy(alpha = 0.22f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((pct / 100f).coerceIn(0.04f, 1f))
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Brush.horizontalGradient(listOf(p.savings, CyanHighlight)))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            NotebookChapterHeader(
                chapterLabel = "ISTORIJA ŠTEDNJE • ${state.selectedYear}",
                title = if (state.dashboardScope == DashboardScope.MESECNI) FinanceFormatter.monthName(state.selectedMonth) else "Mesečni zapisi",
                trailingSummary = FinanceFormatter.formatEur(totalEur),
                accentColor = p.savings
            )
        }

        if (visibleRecords.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Savings,
                    title = "Još nema unetih podataka za štednju",
                    message = "Dodaj štednju klikom na Dodaj — izaberi datum iz kalendara, unesi EUR i kurs.",
                    accentColor = p.savings
                )
            }
        } else {
            val monthEntries = groupedByMonth.entries.toList()
            items(monthEntries, key = { it.key }) { (m, monthList) ->
                val mEur = monthList.sumOf { it.amountEur }
                ExpandableGroupCard(
                    title = "${FinanceFormatter.monthName(m)} ${state.selectedYear}",
                    subtitle = "${monthList.size} stavki",
                    totalText = FinanceFormatter.formatEur(mEur),
                    accentColor = p.savings,
                    initiallyExpanded = true
                ) {
                    monthList.forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(color = p.divider)
                        val computedRsd = FinanceFormatter.eurToRsd(item.amountEur, rate)
                        val displayDate = item.dateIso.ifBlank {
                            FinanceFormatter.buildIsoDate(item.year.toInt(), item.month.toInt(), item.day.toInt())
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("savings_row_${item.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(p.savings.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Savings, contentDescription = null, tint = p.savings)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FinanceFormatter.formatDateSr(displayDate),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.textPrimary
                                )
                                Text(
                                    text = "Kurs: ${FinanceFormatter.formatRate(item.exchangeRate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted
                                )
                                Text(
                                    text = "${FinanceFormatter.formatEur(item.amountEur)} • ${FinanceFormatter.formatRsd(computedRsd)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = p.savings,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = { editingItem = item }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Izmeni štednju", tint = p.textSecondary)
                            }
                            IconButton(onClick = { onDelete(item.id) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Obriši štednju", tint = p.expense)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMultiAdd) {
        MultiEntryUstedjenoDialog(
            initialDateIso = FinanceFormatter.todayIso(),
            defaultExchangeRate = rate,
            onDismiss = { showMultiAdd = false },
            onSaveAll = { drafts ->
                onSaveBatch(drafts)
                showMultiAdd = false
            }
        )
    }

    editingItem?.let { item ->
        UstedjenoEditDialog(
            initial = item,
            onDismiss = { editingItem = null },
            onConfirm = { draft ->
                onUpdate(item.id, draft)
                editingItem = null
            }
        )
    }
}
