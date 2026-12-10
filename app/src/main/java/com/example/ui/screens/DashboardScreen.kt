package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.UserProfileDoc
import com.example.domain.FinanceFormatter
import com.example.ui.DashboardScope
import com.example.ui.FinanceUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpenseCategoryDonutChart
import com.example.ui.components.FintechPeriodSelectorCard
import com.example.ui.components.GlassCard
import com.example.ui.components.HorizontalSwipeHint
import com.example.ui.components.IncomeVsExpenseBarChart
import com.example.ui.components.MonoAmountText
import com.example.ui.components.NotebookChapterHeader
import com.example.ui.components.RiALogoMark
import com.example.ui.components.SmoothMetricLineChart
import com.example.ui.components.StaggeredSection
import com.example.ui.components.TrendPill
import com.example.ui.components.YearlyComparisonChart
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.PurpleAccent

@Composable
fun DashboardScreen(
    state: FinanceUiState,
    activeProfile: UserProfileDoc,
    onOpenDrawer: () -> Unit,
    onSelectScope: (DashboardScope) -> Unit,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    onOpenUnos: () -> Unit,
    onOpenPrihodi: () -> Unit,
    onOpenRashodi: () -> Unit,
    onOpenUstedjeno: () -> Unit,
    onOpenZaTrosak: () -> Unit,
    onOpenDugovanje: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenReports: () -> Unit,
    onSwitchProfile: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val p = LocalAppPalette.current
    val summary = state.activeSummary
    val rate = state.settings.exchangeRate.coerceAtLeast(1.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header + Profile switcher + Quick Actions
        item {
            StaggeredSection(delayMillis = 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(p.cardTop)
                                .border(1.dp, p.cardBorder, CircleShape)
                                .testTag("dashboard_drawer_button")
                        ) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Otvori meni", tint = p.textPrimary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        RiALogoMark(size = 38.dp, animated = false)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onSwitchProfile)
                                .padding(vertical = 2.dp, horizontal = 4.dp)
                                .testTag("dashboard_profile_chip")
                        ) {
                            Text(
                                text = "RiA - MASTER BUDGET",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanHighlight,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = activeProfile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Promeni profil",
                                    tint = p.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.size(48.dp).testTag("dashboard_search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Pretraga", tint = p.textPrimary)
                        }
                        IconButton(
                            onClick = onOpenReports,
                            modifier = Modifier.size(48.dp).testTag("dashboard_reports_button")
                        ) {
                            Icon(Icons.Rounded.Assessment, contentDescription = "Izveštaji i izvoz", tint = p.textPrimary)
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.size(48.dp).testTag("dashboard_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (state.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Promeni temu",
                                tint = p.textPrimary
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(48.dp).testTag("dashboard_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Podešavanja", tint = p.textPrimary)
                        }
                    }
                }
            }
        }

        // Subtle Swipe Discoverability Indicator (Menu / Horizontal Quick Strip)
        item {
            StaggeredSection(delayMillis = 30) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalSwipeHint(
                            text = "Prevuci horizontalno ili sleva za više opcija",
                            accentColor = CyanHighlight,
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("dashboard_swipe_hint")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickGlassPill("Za trošak", Icons.Rounded.AccountBalanceWallet, p.spending, onOpenZaTrosak)
                        QuickGlassPill("Izveštaji", Icons.Rounded.Assessment, IndigoAccent, onOpenReports)
                        QuickGlassPill("Pretraga", Icons.Rounded.Search, CyanHighlight, onOpenSearch)
                        QuickGlassPill("Dugovanja", Icons.Rounded.Handshake, p.debt, onOpenDugovanje)
                        QuickGlassPill("Podešavanja", Icons.Rounded.Settings, PurpleAccent, onOpenSettings)
                    }
                }
            }
        }

        // Dashboard Top Controls: VIEW MODE + PERIOD SELECTION
        item {
            StaggeredSection(delayMillis = 60) {
                FintechPeriodSelectorCard(
                    scope = state.dashboardScope,
                    selectedYear = state.selectedYear,
                    selectedMonth = state.selectedMonth,
                    availableYears = state.availableYears,
                    accentColor = IndigoAccent,
                    onSelectScope = onSelectScope,
                    onSelectYear = onSelectYear,
                    onSelectMonth = onSelectMonth
                )
            }
        }

        // Clean Primary CTA: UNOS PODATAKA (no double plus icon!)
        item {
            StaggeredSection(delayMillis = 90) {
                val ctaShape = RoundedCornerShape(20.dp)
                Button(
                    onClick = onOpenUnos,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    shape = ctaShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(16.dp, ctaShape, ambientColor = PurpleAccent.copy(alpha = 0.55f))
                        .background(
                            Brush.horizontalGradient(listOf(IndigoAccent, PurpleAccent)),
                            ctaShape
                        )
                        .border(
                            1.1.dp,
                            Brush.horizontalGradient(listOf(CyanHighlight.copy(alpha = 0.55f), Color.White.copy(alpha = 0.30f))),
                            ctaShape
                        )
                        .testTag("dashboard_add_data_button")
                ) {
                    Text(
                        text = "UNOS PODATAKA",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 5 Large 3D Summary Cards
        item {
            StaggeredSection(delayMillis = 120) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardKpiCard(
                        title = "Ukupni prihodi",
                        amountRsd = summary.incomeRsd,
                        amountEur = FinanceFormatter.rsdToEur(summary.incomeRsd, rate),
                        trendPct = summary.incomeTrendPct,
                        invertTrendMeaning = false,
                        accentColor = p.income,
                        icon = Icons.Rounded.AttachMoney,
                        onClick = onOpenPrihodi,
                        modifier = Modifier.weight(1f).testTag("kpi_prihodi")
                    )
                    DashboardKpiCard(
                        title = "Ukupni rashodi",
                        amountRsd = summary.expenseRsd,
                        amountEur = FinanceFormatter.rsdToEur(summary.expenseRsd, rate),
                        trendPct = summary.expenseTrendPct,
                        invertTrendMeaning = true,
                        accentColor = p.expense,
                        icon = Icons.Rounded.ReceiptLong,
                        onClick = onOpenRashodi,
                        modifier = Modifier.weight(1f).testTag("kpi_rashodi")
                    )
                }
            }
        }

        item {
            StaggeredSection(delayMillis = 150) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardKpiCard(
                        title = "Ukupna štednja",
                        amountRsd = summary.savingsRsd,
                        amountEur = summary.savingsEur,
                        trendPct = summary.savingsTrendPct,
                        invertTrendMeaning = false,
                        accentColor = p.savings,
                        icon = Icons.Rounded.Savings,
                        onClick = onOpenUstedjeno,
                        modifier = Modifier.weight(1f).testTag("kpi_ustedjeno")
                    )
                    DashboardKpiCard(
                        title = "Za Trošak",
                        amountRsd = summary.availableSpendingRsd,
                        amountEur = FinanceFormatter.rsdToEur(summary.availableSpendingRsd, rate),
                        trendPct = summary.availableTrendPct,
                        invertTrendMeaning = false,
                        accentColor = p.spending,
                        icon = Icons.Rounded.AccountBalanceWallet,
                        onClick = onOpenZaTrosak,
                        modifier = Modifier.weight(1f).testTag("kpi_za_trosak")
                    )
                }
            }
        }

        // 5th Card: Dugovanje Summary (Full Width 3D Glass Card)
        item {
            StaggeredSection(delayMillis = 180) {
                GlassCard(
                    accentColor = p.debt,
                    elevatedGlow = true,
                    onClick = onOpenDugovanje,
                    modifier = Modifier.fillMaxWidth().testTag("kpi_dugovanje")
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
                                    .background(p.debt.copy(alpha = 0.22f))
                                    .border(1.dp, p.debt.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Handshake, contentDescription = null, tint = p.debt)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Dugovanje", style = MaterialTheme.typography.titleMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                                Text("Aktivni bilans potraživanja", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                            }
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Otvori dugovanja", tint = p.debt)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Meni duguju", style = MaterialTheme.typography.labelSmall, color = p.income)
                            MonoAmountText(FinanceFormatter.formatRsd(state.activeOweMeRsd), color = p.textPrimary, fontSize = 18)
                            Text(
                                text = FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(state.activeOweMeRsd, rate)),
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textSecondary
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("Ja dugujem", style = MaterialTheme.typography.labelSmall, color = p.expense)
                            MonoAmountText(FinanceFormatter.formatRsd(state.activeIOweRsd), color = p.textPrimary, fontSize = 18)
                            Text(
                                text = FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(state.activeIOweRsd, rate)),
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textSecondary
                            )
                        }
                    }
                }
            }
        }

        if (!state.hasAnyFinancialData) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Počni unos svojih finansija",
                    message = "Baza je prazna (0 RSD). Klikni na UNOS PODATAKA da dodaš prvi prihod, rashod, štednju ili dugovanje.",
                    accentColor = IndigoAccent
                )
            }
        } else {
            // Income vs Expense Monthly Comparison
            item {
                GlassCard(accentColor = IndigoAccent, elevatedGlow = true) {
                    Text("Mesečno poređenje (Prihodi vs Rashodi)", style = MaterialTheme.typography.titleMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    IncomeVsExpenseBarChart(points = state.monthlyChartPoints, exchangeRate = rate)
                }
            }

            // Yearly comparison
            if (state.yearlyComparisonPoints.isNotEmpty()) {
                item {
                    GlassCard(accentColor = PurpleAccent) {
                        Text("Godišnje poređenje", style = MaterialTheme.typography.titleMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        YearlyComparisonChart(years = state.yearlyComparisonPoints)
                    }
                }
            }

            // Expense category chart
            item {
                GlassCard(accentColor = p.expense) {
                    Text("Struktura rashoda po kategorijama", style = MaterialTheme.typography.titleMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    ExpenseCategoryDonutChart(slices = state.expenseCategorySlices)
                }
            }

            // Savings chart
            item {
                GlassCard(accentColor = p.savings) {
                    Text("Grafik štednje (${state.selectedYear})", style = MaterialTheme.typography.titleMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    SmoothMetricLineChart(
                        points = state.monthlyChartPoints.map { it.label to it.savingsRsd },
                        lineColor = p.savings,
                        fillColor = p.savings,
                        valueFormatter = { FinanceFormatter.formatRsd(it) },
                        emptyMessage = "Još nema unete štednje za ${state.selectedYear}. godinu."
                    )
                }
            }

            // Debt chart
            item {
                GlassCard(accentColor = p.debt) {
                    Text("Pregled i struktura dugovanja", style = MaterialTheme.typography.titleMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    DebtComparisonChart(
                        activeOweMe = state.activeOweMeRsd,
                        activeIOwe = state.activeIOweRsd,
                        returnedOweMe = state.historicalOweMeRsd,
                        returnedIOwe = state.historicalIOweRsd
                    )
                }
            }

            // Recent Activities
            item {
                NotebookChapterHeader(
                    chapterLabel = "AKTIVNOSTI",
                    title = "Poslednje transakcije",
                    trailingSummary = "${state.recentTransactions.size} zapisa",
                    accentColor = IndigoAccent
                )
            }

            if (state.recentTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Nema zabeleženih transakcija",
                        message = "Poslednje aktivnosti će se automatski prikazati ovde.",
                        accentColor = IndigoAccent
                    )
                }
            } else {
                items(state.recentTransactions.take(8), key = { "${it.isIncome}_${it.dateIso}_${it.title}_${it.amountRsd}_${it.id}" }) { tx ->
                    val txColor = if (tx.isIncome) p.income else p.expense
                    GlassCard(
                        accentColor = txColor,
                        onClick = { if (tx.isIncome) onOpenPrihodi() else onOpenRashodi() }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(txColor.copy(alpha = 0.18f))
                                    .border(1.dp, txColor.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tx.isIncome) Icons.Rounded.AttachMoney else Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = txColor
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleSmall, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (tx.isIncome) "${FinanceFormatter.formatDateSr(tx.dateIso)} • Prihod" else "${FinanceFormatter.formatDateSr(tx.dateIso)} • ${tx.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted
                                )
                            }
                            Text(
                                text = FinanceFormatter.formatSignedRsd(tx.amountRsd, tx.isIncome),
                                style = MaterialTheme.typography.labelLarge,
                                color = txColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickGlassPill(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    val p = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(p.cardTop)
            .border(1.dp, accentColor.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = p.textPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun DashboardKpiCard(
    title: String,
    amountRsd: Double,
    amountEur: Double,
    trendPct: Double,
    invertTrendMeaning: Boolean,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val animatedRsd by animateFloatAsState(
        targetValue = amountRsd.toFloat(),
        animationSpec = tween(durationMillis = 550),
        label = "kpi_$title"
    )
    GlassCard(
        accentColor = accentColor,
        elevatedGlow = true,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.22f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(20.dp))
            }
            TrendPill(trendPct = trendPct, invertPositiveMeaning = invertTrendMeaning)
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(modifier = Modifier.height(4.dp))
        AnimatedContent(targetState = FinanceFormatter.formatRsd(animatedRsd.toDouble()), label = "amt_$title") { text ->
            MonoAmountText(text = text, color = p.textPrimary, fontSize = 18, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = FinanceFormatter.formatEur(amountEur),
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DebtComparisonChart(
    activeOweMe: Double,
    activeIOwe: Double,
    returnedOweMe: Double,
    returnedIOwe: Double
) {
    val p = LocalAppPalette.current
    val maxVal = maxOf(activeOweMe, activeIOwe, returnedOweMe, returnedIOwe)
    if (maxVal <= 0.0) {
        Text(
            text = "Još nema unetih dugovanja za grafički prikaz.",
            style = MaterialTheme.typography.bodyMedium,
            color = p.textMuted
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DebtBarRow("Ko meni duguje (Aktivno)", activeOweMe, maxVal, p.income)
        DebtBarRow("Kome ja dugujem (Aktivno)", activeIOwe, maxVal, p.expense)
        DebtBarRow("Vraćeno meni (Istorija)", returnedOweMe, maxVal, p.savings)
        DebtBarRow("Ja vratio (Istorija)", returnedIOwe, maxVal, p.debt)
    }
}

@Composable
private fun DebtBarRow(label: String, value: Double, max: Double, color: Color) {
    val p = LocalAppPalette.current
    val ratio = (value / max).toFloat().coerceIn(0f, 1f)
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
            Text(FinanceFormatter.formatRsd(value), style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(p.cardBorder.copy(alpha = 0.25f))
        ) {
            if (value > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceAtLeast(0.04f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.65f))))
                )
            }
        }
    }
}
