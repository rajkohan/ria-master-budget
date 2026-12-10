package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ShoppingBag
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.RashodDoc
import com.example.data.repository.RashodDraft
import com.example.domain.FinanceFormatter
import com.example.ui.FinanceUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MonoAmountText
import com.example.ui.components.NotebookChapterHeader
import com.example.ui.components.RashodEditDialog
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SmoothMetricLineChart
import com.example.ui.components.TrendPill
import com.example.ui.theme.LocalAppPalette

@Composable
fun ZaTrosakScreen(
    state: FinanceUiState,
    onBack: () -> Unit,
    onUpdateRashod: (String, RashodDraft) -> Unit,
    onDeleteRashod: (String) -> Unit
) {
    val p = LocalAppPalette.current
    var editingItem by remember { mutableStateOf<RashodDoc?>(null) }
    val rate = state.settings.exchangeRate.coerceAtLeast(1.0)
    val ostaloItems = remember(state.rashodi, state.selectedYear) {
        state.rashodi.filter {
            it.year.toInt() == state.selectedYear && it.category.equals("OSTALO", ignoreCase = true)
        }.sortedByDescending { it.dateIso }
    }
    val ostaloSum = remember(ostaloItems) { ostaloItems.sumOf { it.amountRsd } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = "Za Trošak",
                subtitle = "Formula: Prihodi - Rashodi - Ušteđeno",
                onBack = onBack
            )
        }

        // Yearly & Monthly Available Spending Cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(accentColor = p.spending, notebookRuled = true, modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("GODIŠNJE (${state.selectedYear})", style = MaterialTheme.typography.labelSmall, color = p.spending)
                        TrendPill(trendPct = state.yearlySummary.availableTrendPct)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    MonoAmountText(FinanceFormatter.formatRsd(state.yearlySummary.availableSpendingRsd), color = p.textPrimary, fontSize = 17)
                    Text(
                        text = FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(state.yearlySummary.availableSpendingRsd, rate)),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textSecondary
                    )
                }
                GlassCard(accentColor = p.spending, notebookRuled = true, modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(FinanceFormatter.monthName(state.selectedMonth).uppercase(), style = MaterialTheme.typography.labelSmall, color = p.spending)
                        TrendPill(trendPct = state.monthlySummary.availableTrendPct)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    MonoAmountText(FinanceFormatter.formatRsd(state.monthlySummary.availableSpendingRsd), color = p.textPrimary, fontSize = 17)
                    Text(
                        text = FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(state.monthlySummary.availableSpendingRsd, rate)),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textSecondary
                    )
                }
            }
        }

        // Calculation Breakdown Card
        item {
            GlassCard(accentColor = p.spending, notebookRuled = true) {
                Text("Obračun raspoloživog iznosa (${state.selectedYear})", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                FormulaRow("+ Prihodi", state.yearlySummary.incomeRsd, p.income)
                FormulaRow("- Rashodi", state.yearlySummary.expenseRsd, p.expense)
                FormulaRow("- Ušteđeno", state.yearlySummary.savingsRsd, p.savings)
                Spacer(modifier = Modifier.height(6.dp))
                FormulaRow("= Za Trošak", state.yearlySummary.availableSpendingRsd, p.spending, bold = true)
            }
        }

        // Spending Trend Chart
        item {
            GlassCard(accentColor = p.spending) {
                Text("Trend raspoloživog budžeta (${state.selectedYear})", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                SmoothMetricLineChart(
                    points = state.monthlyChartPoints.map { it.label to it.availableRsd },
                    lineColor = p.spending,
                    fillColor = p.spending,
                    valueFormatter = { FinanceFormatter.formatRsd(it) },
                    emptyMessage = "Još nema unetih podataka za obračun trenda."
                )
            }
        }

        item {
            NotebookChapterHeader(
                chapterLabel = "KATEGORIJA • OSTALO",
                title = "Slobodna potrošnja (${state.selectedYear})",
                trailingSummary = FinanceFormatter.formatRsd(ostaloSum),
                accentColor = p.spending
            )
        }

        if (ostaloItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Nema stavki u kategoriji OSTALO",
                    message = "Troškovi koje uneseš pod kategorijom OSTALO pojaviće se ovde radi lakšeg praćenja budžeta.",
                    accentColor = p.spending
                )
            }
        } else {
            items(ostaloItems, key = { it.id }) { item ->
                GlassCard(accentColor = p.spending, notebookRuled = true) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(p.spending.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = p.spending)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.description, style = MaterialTheme.typography.titleSmall, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(FinanceFormatter.formatDateSr(item.dateIso), style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                            Text(FinanceFormatter.formatRsd(item.amountRsd), style = MaterialTheme.typography.labelLarge, color = p.spending, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { editingItem = item }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Izmeni", tint = p.textSecondary)
                        }
                        IconButton(onClick = { onDeleteRashod(item.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Obriši", tint = p.expense)
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { item ->
        RashodEditDialog(
            initial = item,
            expenseCategories = state.expenseCategories,
            onDismiss = { editingItem = null },
            onConfirm = { draft ->
                onUpdateRashod(item.id, draft)
                editingItem = null
            }
        )
    }
}

@Composable
private fun FormulaRow(label: String, valueRsd: Double, color: androidx.compose.ui.graphics.Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = LocalAppPalette.current.textSecondary,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = FinanceFormatter.formatRsd(valueRsd),
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}
