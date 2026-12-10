package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.FinanceFormatter
import com.example.ui.FinanceUiState
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.HorizontalSwipeHint
import com.example.ui.components.NotebookChapterHeader
import com.example.ui.components.ScreenHeader
import com.example.ui.components.fintechTextFieldColors
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalAppPalette

private enum class SearchModuleFilter(val label: String) {
    SVE("Sve"),
    PRIHODI("Prihodi"),
    RASHODI("Rashodi"),
    STEDNJA("Štednja"),
    DUGOVANJA("Dugovanja")
}

private data class GlobalSearchHit(
    val id: String,
    val module: SearchModuleFilter,
    val title: String,
    val subtitle: String,
    val dateSort: String,
    val amountRsd: Double,
    val category: String,
    val person: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
fun SearchScreen(
    state: FinanceUiState,
    onBack: () -> Unit,
    onOpenModule: (String) -> Unit
) {
    val p = LocalAppPalette.current
    var query by remember { mutableStateOf("") }
    var selectedModule by remember { mutableStateOf(SearchModuleFilter.SVE) }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var fromDateIso by remember { mutableStateOf<String?>(null) }
    var toDateIso by remember { mutableStateOf<String?>(null) }
    var minAmountText by remember { mutableStateOf("") }
    var maxAmountText by remember { mutableStateOf("") }

    val rate = state.settings.exchangeRate.coerceAtLeast(1.0)
    val allHits = remember(state, p) {
        buildList {
            state.prihodi.forEach {
                add(
                    GlobalSearchHit(
                        id = "p_${it.id}",
                        module = SearchModuleFilter.PRIHODI,
                        title = it.description,
                        subtitle = "${FinanceFormatter.formatDateSr(it.dateIso)} • Prihod",
                        dateSort = it.dateIso,
                        amountRsd = it.amountRsd,
                        category = "",
                        person = "",
                        icon = Icons.Rounded.AttachMoney,
                        color = p.income
                    )
                )
            }
            state.rashodi.forEach {
                add(
                    GlobalSearchHit(
                        id = "r_${it.id}",
                        module = SearchModuleFilter.RASHODI,
                        title = it.description,
                        subtitle = "${FinanceFormatter.formatDateSr(it.dateIso)} • Rashod (${it.category})",
                        dateSort = it.dateIso,
                        amountRsd = it.amountRsd,
                        category = it.category,
                        person = "",
                        icon = Icons.Rounded.ReceiptLong,
                        color = p.expense
                    )
                )
            }
            state.ustedjeno.forEach {
                val rsd = FinanceFormatter.eurToRsd(it.amountEur, rate)
                val dateSort = it.dateIso.ifBlank {
                    FinanceFormatter.buildIsoDate(it.year.toInt(), it.month.toInt(), it.day.toInt())
                }
                add(
                    GlobalSearchHit(
                        id = "u_${it.id}",
                        module = SearchModuleFilter.STEDNJA,
                        title = "${FinanceFormatter.formatDateSr(dateSort)} (${FinanceFormatter.formatEur(it.amountEur)})",
                        subtitle = "Štednja • Kurs ${FinanceFormatter.formatRate(it.exchangeRate)}",
                        dateSort = dateSort,
                        amountRsd = rsd,
                        category = "Štednja",
                        person = "",
                        icon = Icons.Rounded.Savings,
                        color = p.savings
                    )
                )
            }
            state.dugovanja.forEach {
                add(
                    GlobalSearchHit(
                        id = "d_${it.id}",
                        module = SearchModuleFilter.DUGOVANJA,
                        title = it.person,
                        subtitle = "${FinanceFormatter.formatDateSr(it.dateIso)} • ${it.status}",
                        dateSort = it.dateIso,
                        amountRsd = it.amountRsd,
                        category = it.category,
                        person = it.person,
                        icon = Icons.Rounded.Handshake,
                        color = p.debt
                    )
                )
            }
        }.sortedByDescending { it.dateSort }
    }

    val minAmt = minAmountText.trim().replace(",", ".").toDoubleOrNull()
    val maxAmt = maxAmountText.trim().replace(",", ".").toDoubleOrNull()

    val filtered = remember(allHits, query, selectedModule, selectedYear, fromDateIso, toDateIso, minAmt, maxAmt) {
        allHits.filter { hit ->
            val modOk = selectedModule == SearchModuleFilter.SVE || hit.module == selectedModule
            val yrOk = selectedYear == null || hit.dateSort.startsWith(selectedYear.toString())
            val fromOk = fromDateIso == null || hit.dateSort >= fromDateIso!!
            val toOk = toDateIso == null || hit.dateSort <= toDateIso!!
            val qOk = query.isBlank() ||
                hit.title.contains(query, ignoreCase = true) ||
                hit.subtitle.contains(query, ignoreCase = true) ||
                hit.category.contains(query, ignoreCase = true) ||
                hit.person.contains(query, ignoreCase = true) ||
                hit.dateSort.contains(query, ignoreCase = true) ||
                FinanceFormatter.formatDateSr(hit.dateSort).contains(query, ignoreCase = true)
            val minOk = minAmt == null || hit.amountRsd >= minAmt
            val maxOk = maxAmt == null || hit.amountRsd <= maxAmt
            modOk && yrOk && fromOk && toOk && qOk && minOk && maxOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = "Globalna pretraga",
                subtitle = "Filteri kalendara, kategorije, osobe, opisa i iznosa",
                onBack = onBack
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Pretraži opis, osobu ili kategoriju...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = IndigoAccent) },
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("global_search_input")
            )
        }

        // Calendar Date Range Pickers
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField(
                    label = "Od datuma",
                    selectedDateIso = fromDateIso,
                    onDateSelected = { fromDateIso = it },
                    allowClear = true,
                    onClear = { fromDateIso = null },
                    modifier = Modifier.weight(1f).testTag("search_from_date_picker")
                )
                DatePickerField(
                    label = "Do datuma",
                    selectedDateIso = toDateIso,
                    onDateSelected = { toDateIso = it },
                    allowClear = true,
                    onClear = { toDateIso = null },
                    modifier = Modifier.weight(1f).testTag("search_to_date_picker")
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HorizontalSwipeHint(text = "Prevuci horizontalno za filtere", accentColor = CyanHighlight)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchModuleFilter.entries.forEach { mod ->
                        FilterChip(
                            selected = selectedModule == mod,
                            onClick = { selectedModule = mod },
                            label = { Text(mod.label) }
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedYear == null,
                    onClick = { selectedYear = null },
                    label = { Text("Sve godine") }
                )
                state.availableYears.forEach { yr ->
                    FilterChip(
                        selected = selectedYear == yr,
                        onClick = { selectedYear = if (selectedYear == yr) null else yr },
                        label = { Text(yr.toString()) }
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minAmountText,
                    onValueChange = { minAmountText = it },
                    label = { Text("Min RSD") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxAmountText,
                    onValueChange = { maxAmountText = it },
                    label = { Text("Max RSD") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            NotebookChapterHeader(
                chapterLabel = "REZULTATI PRETRAGE",
                title = "${filtered.size} pronađenih zapisa",
                trailingSummary = FinanceFormatter.formatRsd(filtered.sumOf { it.amountRsd }),
                accentColor = IndigoAccent
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Search,
                    title = "Nema rezultata",
                    message = if (!state.hasAnyFinancialData) {
                        "Još nema unetih podataka u bazi."
                    } else {
                        "Nijedan zapis ne odgovara zadatim filterima."
                    },
                    accentColor = IndigoAccent
                )
            }
        } else {
            items(filtered, key = { it.id }) { hit ->
                GlassCard(
                    accentColor = hit.color,
                    notebookRuled = true,
                    onClick = { onOpenModule(hit.module.name) }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(hit.color.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(hit.icon, contentDescription = null, tint = hit.color)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hit.title, style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                            Text(hit.subtitle, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                        }
                        Text(
                            text = FinanceFormatter.formatRsd(hit.amountRsd),
                            style = MaterialTheme.typography.labelLarge,
                            color = hit.color,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
