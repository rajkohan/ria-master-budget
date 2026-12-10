package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CategorySlice
import com.example.domain.FinanceFormatter
import com.example.domain.ReportExporter
import com.example.ui.FinanceUiState
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpenseCategoryDonutChart
import com.example.ui.components.GlassCard
import com.example.ui.components.HorizontalSwipeHint
import com.example.ui.components.MonoAmountText
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StaggeredSection
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.PurpleAccent

@Composable
fun ReportsScreen(
    state: FinanceUiState,
    profileName: String,
    onBack: () -> Unit
) {
    val p = LocalAppPalette.current
    val context = LocalContext.current
    var selectedYear by remember(state.selectedYear) { mutableIntStateOf(state.selectedYear) }
    var selectedMonth by remember { mutableStateOf<Int?>(null) }
    var fromDateIso by remember { mutableStateOf<String?>(null) }
    var toDateIso by remember { mutableStateOf<String?>(null) }
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val rate = state.settings.exchangeRate.coerceAtLeast(1.0)
    val useRange = fromDateIso != null || toDateIso != null

    val periodInc = remember(state.prihodi, selectedYear, selectedMonth, fromDateIso, toDateIso) {
        state.prihodi.filter {
            if (useRange) {
                (fromDateIso == null || it.dateIso >= fromDateIso!!) && (toDateIso == null || it.dateIso <= toDateIso!!)
            } else {
                it.year.toInt() == selectedYear && (selectedMonth == null || it.month.toInt() == selectedMonth)
            }
        }.sumOf { it.amountRsd }
    }
    val periodExpDocs = remember(state.rashodi, selectedYear, selectedMonth, fromDateIso, toDateIso) {
        state.rashodi.filter {
            if (useRange) {
                (fromDateIso == null || it.dateIso >= fromDateIso!!) && (toDateIso == null || it.dateIso <= toDateIso!!)
            } else {
                it.year.toInt() == selectedYear && (selectedMonth == null || it.month.toInt() == selectedMonth)
            }
        }
    }
    val periodExp = remember(periodExpDocs) { periodExpDocs.sumOf { it.amountRsd } }
    val periodSavEur = remember(state.ustedjeno, selectedYear, selectedMonth, fromDateIso, toDateIso) {
        state.ustedjeno.filter {
            val dIso = it.dateIso.ifBlank { FinanceFormatter.buildIsoDate(it.year.toInt(), it.month.toInt(), it.day.toInt()) }
            if (useRange) {
                (fromDateIso == null || dIso >= fromDateIso!!) && (toDateIso == null || dIso <= toDateIso!!)
            } else {
                it.year.toInt() == selectedYear && (selectedMonth == null || it.month.toInt() == selectedMonth)
            }
        }.sumOf { it.amountEur }
    }
    val periodSavRsd = FinanceFormatter.eurToRsd(periodSavEur, rate)
    val periodAvailable = periodInc - periodExp - periodSavRsd

    val slices = remember(periodExpDocs, periodExp) {
        periodExpDocs.groupBy { it.category }.map { (cat, list) ->
            val s = list.sumOf { it.amountRsd }
            CategorySlice(cat, s, if (periodExp > 0) ((s / periodExp) * 100.0).toFloat() else 0f)
        }.sortedByDescending { it.amountRsd }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val res = ReportExporter.exportPdfToUri(context, uri, profileName, state, selectedYear, selectedMonth, fromDateIso, toDateIso)
            exportStatus = res.fold(
                onSuccess = { "PDF izveštaj je uspešno sačuvan." },
                onFailure = { "Greška pri izvozu PDF-a: ${it.localizedMessage}" }
            )
        }
    }

    val xlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            val res = ReportExporter.exportXlsxToUri(context, uri, profileName, state, selectedYear, selectedMonth, fromDateIso, toDateIso)
            exportStatus = res.fold(
                onSuccess = { "Excel (.xlsx) izveštaj je uspešno sačuvan." },
                onFailure = { "Greška pri izvozu Excel-a: ${it.localizedMessage}" }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Izveštaji i izvoz",
                subtitle = "Mesečni, godišnji i kalendarski izveštaji • PDF i Excel",
                onBack = onBack
            )
        }

        // Calendar & Period Glass Control Panel
        item {
            StaggeredSection(delayMillis = 0) {
                GlassCard(accentColor = IndigoAccent, elevatedGlow = true) {
                    Text(
                        text = "OPSEG IZVEŠTAJA",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanHighlight,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DatePickerField(
                            label = "Od datuma",
                            selectedDateIso = fromDateIso,
                            onDateSelected = { fromDateIso = it },
                            allowClear = true,
                            onClear = { fromDateIso = null },
                            modifier = Modifier.weight(1f).testTag("report_from_date_picker")
                        )
                        DatePickerField(
                            label = "Do datuma",
                            selectedDateIso = toDateIso,
                            onDateSelected = { toDateIso = it },
                            allowClear = true,
                            onClear = { toDateIso = null },
                            modifier = Modifier.weight(1f).testTag("report_to_date_picker")
                        )
                    }

                    if (!useRange) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.availableYears.forEach { yr ->
                                FilterChip(
                                    selected = selectedYear == yr,
                                    onClick = { selectedYear = yr },
                                    label = { Text(yr.toString()) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = IndigoAccent.copy(alpha = 0.24f),
                                        selectedLabelColor = CyanHighlight
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalSwipeHint(text = "Prevuci za mesece", accentColor = CyanHighlight)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedMonth == null,
                                onClick = { selectedMonth = null },
                                label = { Text("Godišnji ($selectedYear)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurpleAccent.copy(alpha = 0.24f),
                                    selectedLabelColor = p.textPrimary
                                )
                            )
                            (1..12).forEach { m ->
                                FilterChip(
                                    selected = selectedMonth == m,
                                    onClick = { selectedMonth = m },
                                    label = { Text(FinanceFormatter.monthShort(m)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = IndigoAccent.copy(alpha = 0.24f),
                                        selectedLabelColor = CyanHighlight
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Report Summary 3D Hero Card
        item {
            StaggeredSection(delayMillis = 60) {
                GlassCard(accentColor = IndigoAccent, elevatedGlow = true) {
                    Text(
                        text = when {
                            useRange -> "KALENDARSKI IZVEŠTAJ"
                            selectedMonth == null -> "GODIŠNJI IZVEŠTAJ ($selectedYear)"
                            else -> "MESEČNI IZVEŠTAJ (${FinanceFormatter.monthName(selectedMonth!!)} $selectedYear)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = CyanHighlight,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ReportLine("Ukupni prihodi", periodInc, rate, p.income)
                    ReportLine("Ukupni rashodi", periodExp, rate, p.expense)
                    ReportLine("Ukupno ušteđeno", periodSavRsd, rate, p.savings)
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = p.divider)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Za trošak (Prihodi - Rashodi - Ušteđeno)", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                    Spacer(modifier = Modifier.height(2.dp))
                    MonoAmountText(FinanceFormatter.formatRsd(periodAvailable), color = p.spending, fontSize = 26, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(periodAvailable, rate)),
                        style = MaterialTheme.typography.labelMedium,
                        color = p.textSecondary
                    )
                }
            }
        }

        // Export Actions (3D Glass & Gradient Buttons)
        item {
            StaggeredSection(delayMillis = 120) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val pdfShape = RoundedCornerShape(16.dp)
                    Button(
                        onClick = {
                            val periodTag = selectedMonth?.let { "${selectedYear}_${it}" } ?: "$selectedYear"
                            pdfLauncher.launch("RiA_MasterBudget_${profileName}_$periodTag.pdf")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(),
                        shape = pdfShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .shadow(12.dp, pdfShape, ambientColor = p.expense.copy(alpha = 0.5f))
                            .background(Brush.horizontalGradient(listOf(p.expense, PurpleAccent)), pdfShape)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Izvoz PDF", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val periodTag = selectedMonth?.let { "${selectedYear}_${it}" } ?: "$selectedYear"
                            xlsxLauncher.launch("RiA_MasterBudget_${profileName}_$periodTag.xlsx")
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .background(p.cardTop, RoundedCornerShape(16.dp))
                            .border(1.1.dp, p.income.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .testTag("export_excel_button")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, tint = p.income)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Izvoz Excel", color = p.income, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (!exportStatus.isNullOrBlank()) {
            item {
                GlassCard(accentColor = CyanHighlight) {
                    Text(exportStatus!!, style = MaterialTheme.typography.bodyMedium, color = p.textPrimary)
                }
            }
        }

        if (slices.isNotEmpty()) {
            item {
                GlassCard(accentColor = PurpleAccent) {
                    Text("Struktura rashoda u izveštaju", style = MaterialTheme.typography.titleSmall, color = p.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    ExpenseCategoryDonutChart(slices = slices)
                }
            }
        } else if (!state.hasAnyFinancialData) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Assessment,
                    title = "Nema podataka za izveštaj",
                    message = "Dodaj prihode, rashode ili štednju da bi izveštaj sadržao realne finansijske podatke.",
                    accentColor = IndigoAccent
                )
            }
        }
    }
}

@Composable
private fun ReportLine(label: String, rsd: Double, rate: Double, color: Color) {
    val p = LocalAppPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
        Column(horizontalAlignment = Alignment.End) {
            Text(FinanceFormatter.formatRsd(rsd), style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
            Text(FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(rsd, rate)), style = MaterialTheme.typography.labelSmall, color = p.textMuted)
        }
    }
    Spacer(modifier = Modifier.height(6.dp))
}
