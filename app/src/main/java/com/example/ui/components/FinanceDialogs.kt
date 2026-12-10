package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.DebtDirection
import com.example.data.remote.DebtStatus
import com.example.data.remote.DugovanjeDoc
import com.example.data.remote.PrihodDoc
import com.example.data.remote.RashodDoc
import com.example.data.remote.UstedjenoDoc
import com.example.data.repository.DugovanjeDraft
import com.example.data.repository.PrihodDraft
import com.example.data.repository.RashodDraft
import com.example.data.repository.UstedjenoDraft
import com.example.domain.FinanceFormatter
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.PurpleAccent

private fun parseAmount(raw: String): Double? =
    raw.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }

private fun datePartsFromIso(iso: String): Triple<Int, Int, Int> =
    FinanceFormatter.parseIsoDate(iso) ?: FinanceFormatter.todayTriple()

@Composable
fun MultiEntryPrihodiDialog(
    initialDateIso: String = FinanceFormatter.todayIso(),
    exchangeRate: Double = 117.0,
    onDismiss: () -> Unit,
    onSaveAll: (List<PrihodDraft>) -> Unit
) {
    val p = LocalAppPalette.current
    var selectedDateIso by remember { mutableStateOf(initialDateIso) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val staged = remember { mutableStateListOf<PrihodDraft>() }

    val descFocus = remember { FocusRequester() }
    val amountFocus = remember { FocusRequester() }
    val previewRsd = parseAmount(amountText) ?: 0.0

    fun addCurrentToStaged() {
        val amt = parseAmount(amountText)
        val desc = description.trim()
        if (desc.isEmpty()) {
            errorText = "Unesite opis prihoda."
            return
        }
        if (amt == null) {
            errorText = "Unesite ispravan pozitivan iznos."
            return
        }
        val (y, m, d) = datePartsFromIso(selectedDateIso)
        val draft = PrihodDraft(
            year = y,
            month = m,
            day = d,
            dateIso = FinanceFormatter.buildIsoDate(y, m, d),
            description = desc,
            amountRsd = amt
        )
        if (editingIndex in staged.indices) {
            staged[editingIndex] = draft
            editingIndex = -1
        } else {
            staged.add(draft)
        }
        description = ""
        amountText = ""
        errorText = null
        descFocus.requestFocus()
    }

    FintechGlassModal(
        accentColor = p.income,
        onDismissRequest = onDismiss,
        maxHeight = 700.dp
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text("UNOS PRIHODA", style = MaterialTheme.typography.titleLarge, color = p.income, fontWeight = FontWeight.ExtraBold)
            Text(
                "Polja: Datum, Opis prihoda, Iznos • Dodaj stavke i klikni SAČUVAJ SVE",
                style = MaterialTheme.typography.bodySmall,
                color = p.textSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))

            DatePickerField(
                label = "Datum prihoda",
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it; errorText = null },
                accentColor = p.income,
                modifier = Modifier.testTag("multi_prihod_date_picker")
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorText = null },
                label = { Text("Opis prihoda") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { amountFocus.requestFocus() }),
                colors = fintechTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(descFocus)
                    .testTag("multi_prihod_desc_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                label = { Text("Iznos (RSD)") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { addCurrentToStaged() }),
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(amountFocus)
                    .testTag("multi_prihod_amount_input")
            )
            if (previewRsd > 0.0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${FinanceFormatter.formatRsd(previewRsd)} ≈ ${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(previewRsd, exchangeRate))}",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.income
                )
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { addCurrentToStaged() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("prihod_add_staged_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = p.income)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (editingIndex >= 0) "AŽURIRAJ STAVKU" else "DODAJ STAVKU",
                    color = p.income,
                    fontWeight = FontWeight.Bold
                )
            }

            if (staged.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = p.divider)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Unete stavke (${staged.size}) • Ukupno: ${FinanceFormatter.formatRsd(staged.sumOf { it.amountRsd })}",
                    style = MaterialTheme.typography.labelLarge,
                    color = p.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                staged.forEachIndexed { idx, item ->
                    StagedRowCard(
                        title = item.description,
                        subtitle = FinanceFormatter.formatDateSr(item.dateIso),
                        amount = FinanceFormatter.formatRsd(item.amountRsd),
                        accentColor = p.income,
                        onEdit = {
                            editingIndex = idx
                            selectedDateIso = item.dateIso
                            description = item.description
                            amountText = item.amountRsd.toString()
                        },
                        onDelete = {
                            staged.removeAt(idx)
                            if (editingIndex == idx) editingIndex = -1
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Otkaži", color = p.textSecondary) }

                Button(
                    onClick = {
                        if (staged.isEmpty()) {
                            val amt = parseAmount(amountText)
                            val desc = description.trim()
                            if (desc.isNotEmpty() && amt != null) {
                                val (y, m, d) = datePartsFromIso(selectedDateIso)
                                onSaveAll(
                                    listOf(
                                        PrihodDraft(
                                            year = y,
                                            month = m,
                                            day = d,
                                            dateIso = FinanceFormatter.buildIsoDate(y, m, d),
                                            description = desc,
                                            amountRsd = amt
                                        )
                                    )
                                )
                            } else {
                                errorText = "Dodajte bar jednu stavku klikom na DODAJ STAVKU."
                            }
                        } else {
                            onSaveAll(staged.toList())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.income),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.5f).height(52.dp).testTag("prihod_save_all_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SAČUVAJ SVE", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MultiEntryRashodiDialog(
    initialDateIso: String = FinanceFormatter.todayIso(),
    defaultCategory: String = "RAČUNI",
    expenseCategories: List<String>,
    exchangeRate: Double = 117.0,
    onDismiss: () -> Unit,
    onSaveAll: (List<RashodDraft>) -> Unit
) {
    val p = LocalAppPalette.current
    var selectedDateIso by remember { mutableStateOf(initialDateIso) }
    var category by remember { mutableStateOf(defaultCategory.ifBlank { expenseCategories.firstOrNull() ?: "RAČUNI" }) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val staged = remember { mutableStateListOf<RashodDraft>() }

    val descFocus = remember { FocusRequester() }
    val amountFocus = remember { FocusRequester() }
    val previewRsd = parseAmount(amountText) ?: 0.0

    val quickSuggestions = remember(category) {
        when (category.uppercase()) {
            "RAČUNI", "RACUNI" -> listOf("Struja", "Telefon", "Internet", "Voda", "Komunalije")
            "DODATNO" -> listOf("Registracija", "Slava", "Rođendan")
            else -> emptyList()
        }
    }

    fun addCurrentToStaged() {
        val amt = parseAmount(amountText)
        val desc = description.trim()
        if (desc.isEmpty()) {
            errorText = "Unesite opis rashoda."
            return
        }
        if (amt == null) {
            errorText = "Unesite ispravan pozitivan iznos."
            return
        }
        val (y, m, d) = datePartsFromIso(selectedDateIso)
        val draft = RashodDraft(
            year = y,
            month = m,
            day = d,
            dateIso = FinanceFormatter.buildIsoDate(y, m, d),
            category = category,
            description = desc,
            amountRsd = amt
        )
        if (editingIndex in staged.indices) {
            staged[editingIndex] = draft
            editingIndex = -1
        } else {
            staged.add(draft)
        }
        description = ""
        amountText = ""
        errorText = null
        descFocus.requestFocus()
    }

    FintechGlassModal(
        accentColor = p.expense,
        onDismissRequest = onDismiss,
        maxHeight = 720.dp
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text("UNOS RASHODA", style = MaterialTheme.typography.titleLarge, color = p.expense, fontWeight = FontWeight.ExtraBold)
            Text(
                "Brzi unos: izaberi kategoriju, dodaj stavke pa SAČUVAJ SVE",
                style = MaterialTheme.typography.bodySmall,
                color = p.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            DatePickerField(
                label = "Datum rashoda",
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it; errorText = null },
                accentColor = p.expense,
                modifier = Modifier.testTag("multi_rashod_date_picker")
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                expenseCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = p.expense.copy(alpha = 0.24f),
                            selectedLabelColor = p.expense
                        )
                    )
                }
            }

            if (quickSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSuggestions.forEach { preset ->
                        AssistChip(
                            onClick = {
                                description = preset
                                errorText = null
                                amountFocus.requestFocus()
                            },
                            label = { Text(preset) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorText = null },
                label = { Text("Opis troška") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { amountFocus.requestFocus() }),
                colors = fintechTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(descFocus)
                    .testTag("multi_rashod_desc_input")
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                label = { Text("Iznos (RSD)") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { addCurrentToStaged() }),
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(amountFocus)
                    .testTag("multi_rashod_amount_input")
            )
            if (previewRsd > 0.0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${FinanceFormatter.formatRsd(previewRsd)} ≈ ${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(previewRsd, exchangeRate))}",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.expense
                )
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { addCurrentToStaged() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("rashod_add_staged_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = p.expense)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (editingIndex >= 0) "AŽURIRAJ STAVKU" else "DODAJ STAVKU",
                    color = p.expense,
                    fontWeight = FontWeight.Bold
                )
            }

            if (staged.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = p.divider)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Unete stavke (${staged.size}) • Ukupno: ${FinanceFormatter.formatRsd(staged.sumOf { it.amountRsd })}",
                    style = MaterialTheme.typography.labelLarge,
                    color = p.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                staged.forEachIndexed { idx, item ->
                    StagedRowCard(
                        title = item.description,
                        subtitle = "${FinanceFormatter.formatDateSr(item.dateIso)} • ${item.category}",
                        amount = FinanceFormatter.formatRsd(item.amountRsd),
                        accentColor = p.expense,
                        onEdit = {
                            editingIndex = idx
                            selectedDateIso = item.dateIso
                            category = item.category
                            description = item.description
                            amountText = item.amountRsd.toString()
                        },
                        onDelete = {
                            staged.removeAt(idx)
                            if (editingIndex == idx) editingIndex = -1
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Otkaži", color = p.textSecondary) }

                Button(
                    onClick = {
                        if (staged.isEmpty()) {
                            val amt = parseAmount(amountText)
                            val desc = description.trim()
                            if (desc.isNotEmpty() && amt != null) {
                                val (y, m, d) = datePartsFromIso(selectedDateIso)
                                onSaveAll(
                                    listOf(
                                        RashodDraft(
                                            year = y,
                                            month = m,
                                            day = d,
                                            dateIso = FinanceFormatter.buildIsoDate(y, m, d),
                                            category = category,
                                            description = desc,
                                            amountRsd = amt
                                        )
                                    )
                                )
                            } else {
                                errorText = "Dodajte bar jednu stavku klikom na DODAJ STAVKU."
                            }
                        } else {
                            onSaveAll(staged.toList())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.expense),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.5f).height(52.dp).testTag("rashod_save_all_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SAČUVAJ SVE", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MultiEntryUstedjenoDialog(
    initialDateIso: String = FinanceFormatter.todayIso(),
    defaultExchangeRate: Double,
    onDismiss: () -> Unit,
    onSaveAll: (List<UstedjenoDraft>) -> Unit
) {
    val p = LocalAppPalette.current
    var selectedDateIso by remember { mutableStateOf(initialDateIso) }
    var eurText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf(defaultExchangeRate.toString()) }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val staged = remember { mutableStateListOf<UstedjenoDraft>() }

    val eurFocus = remember { FocusRequester() }
    val rateFocus = remember { FocusRequester() }

    val previewEur = parseAmount(eurText) ?: 0.0
    val previewRate = parseAmount(rateText) ?: defaultExchangeRate
    val previewRsd = FinanceFormatter.eurToRsd(previewEur, previewRate)

    fun addCurrentToStaged() {
        val eur = parseAmount(eurText)
        val rate = parseAmount(rateText)
        if (eur == null) {
            errorText = "Unesite iznos u EUR."
            return
        }
        if (rate == null) {
            errorText = "Unesite ispravan kurs."
            return
        }
        val (y, m, d) = datePartsFromIso(selectedDateIso)
        val draft = UstedjenoDraft(
            year = y,
            month = m,
            day = d,
            dateIso = FinanceFormatter.buildIsoDate(y, m, d),
            amountEur = eur,
            exchangeRate = rate,
            amountRsd = FinanceFormatter.eurToRsd(eur, rate),
            note = ""
        )
        if (editingIndex in staged.indices) {
            staged[editingIndex] = draft
            editingIndex = -1
        } else {
            staged.add(draft)
        }
        eurText = ""
        errorText = null
        eurFocus.requestFocus()
    }

    FintechGlassModal(
        accentColor = p.savings,
        onDismissRequest = onDismiss,
        maxHeight = 700.dp
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text("UNOS ŠTEDNJE", style = MaterialTheme.typography.titleLarge, color = p.savings, fontWeight = FontWeight.ExtraBold)
            Text(
                "Polja: Datum, EUR, Kurs • Automatski RSD = EUR × Kurs",
                style = MaterialTheme.typography.bodySmall,
                color = p.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            DatePickerField(
                label = "Datum štednje",
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it; errorText = null },
                accentColor = p.savings,
                modifier = Modifier.testTag("multi_savings_date_picker")
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = eurText,
                    onValueChange = { eurText = it; errorText = null },
                    label = { Text("EUR") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { rateFocus.requestFocus() }),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(eurFocus)
                        .testTag("multi_savings_eur_input")
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it; errorText = null },
                    label = { Text("Kurs") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { addCurrentToStaged() }),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(rateFocus)
                        .testTag("multi_savings_rate_input")
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Automatski preračunato: ${FinanceFormatter.formatRsd(previewRsd)}",
                style = MaterialTheme.typography.labelLarge,
                color = p.savings
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { addCurrentToStaged() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("savings_add_staged_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = p.savings)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (editingIndex >= 0) "AŽURIRAJ STAVKU" else "DODAJ STAVKU",
                    color = p.savings,
                    fontWeight = FontWeight.Bold
                )
            }

            if (staged.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = p.divider)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Unete stavke (${staged.size}) • Ukupno: ${FinanceFormatter.formatEur(staged.sumOf { it.amountEur })} (${FinanceFormatter.formatRsd(staged.sumOf { it.amountRsd })})",
                    style = MaterialTheme.typography.labelLarge,
                    color = p.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                staged.forEachIndexed { idx, item ->
                    StagedRowCard(
                        title = "${FinanceFormatter.formatDateSr(item.dateIso)} (${FinanceFormatter.monthName(item.month)})",
                        subtitle = "Kurs: ${FinanceFormatter.formatRate(item.exchangeRate)}",
                        amount = "${FinanceFormatter.formatEur(item.amountEur)} • ${FinanceFormatter.formatRsd(item.amountRsd)}",
                        accentColor = p.savings,
                        onEdit = {
                            editingIndex = idx
                            selectedDateIso = item.dateIso
                            eurText = item.amountEur.toString()
                            rateText = item.exchangeRate.toString()
                        },
                        onDelete = {
                            staged.removeAt(idx)
                            if (editingIndex == idx) editingIndex = -1
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Otkaži", color = p.textSecondary) }

                Button(
                    onClick = {
                        if (staged.isEmpty()) {
                            val eur = parseAmount(eurText)
                            val rate = parseAmount(rateText)
                            if (eur != null && rate != null) {
                                val (y, m, d) = datePartsFromIso(selectedDateIso)
                                onSaveAll(
                                    listOf(
                                        UstedjenoDraft(
                                            year = y,
                                            month = m,
                                            day = d,
                                            dateIso = FinanceFormatter.buildIsoDate(y, m, d),
                                            amountEur = eur,
                                            exchangeRate = rate,
                                            amountRsd = FinanceFormatter.eurToRsd(eur, rate)
                                        )
                                    )
                                )
                            } else {
                                errorText = "Dodajte bar jednu stavku klikom na DODAJ STAVKU."
                            }
                        } else {
                            onSaveAll(staged.toList())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.savings),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.5f).height(52.dp).testTag("savings_save_all_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SAČUVAJ SVE", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MultiEntryDugovanjaDialog(
    defaultDirection: DebtDirection = DebtDirection.KO_MENI_DUGUJE,
    initialDateIso: String = FinanceFormatter.todayIso(),
    debtCategories: List<String>,
    exchangeRate: Double = 117.0,
    onDismiss: () -> Unit,
    onSaveAll: (List<DugovanjeDraft>) -> Unit
) {
    val p = LocalAppPalette.current
    var direction by remember { mutableStateOf(defaultDirection) }
    var selectedDateIso by remember { mutableStateOf(initialDateIso) }
    var person by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(DebtStatus.AKTIVNO) }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val staged = remember { mutableStateListOf<DugovanjeDraft>() }

    val personFocus = remember { FocusRequester() }
    val amountFocus = remember { FocusRequester() }
    val previewRsd = parseAmount(amountText) ?: 0.0

    fun addCurrentToStaged() {
        val amt = parseAmount(amountText)
        val cleanPerson = person.trim()
        if (cleanPerson.isEmpty()) {
            errorText = "Unesite ime osobe."
            return
        }
        if (amt == null) {
            errorText = "Unesite ispravan pozitivan iznos."
            return
        }
        val draft = DugovanjeDraft(
            dateIso = selectedDateIso,
            person = cleanPerson,
            category = debtCategories.firstOrNull() ?: "Pozajmica",
            amountRsd = amt,
            direction = direction,
            status = status,
            note = ""
        )
        if (editingIndex in staged.indices) {
            staged[editingIndex] = draft
            editingIndex = -1
        } else {
            staged.add(draft)
        }
        person = ""
        amountText = ""
        errorText = null
        personFocus.requestFocus()
    }

    FintechGlassModal(
        accentColor = p.debt,
        onDismissRequest = onDismiss,
        maxHeight = 720.dp
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text("UNOS DUGOVANJA", style = MaterialTheme.typography.titleLarge, color = p.debt, fontWeight = FontWeight.ExtraBold)
            Text(
                "Polja: Datum, Ime, Iznos, Status • Dodaj stavke i SAČUVAJ SVE",
                style = MaterialTheme.typography.bodySmall,
                color = p.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DebtDirection.entries.forEach { dir ->
                    val sel = direction == dir
                    FilterChip(
                        selected = sel,
                        onClick = { direction = dir },
                        label = { Text(dir.labelSr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = (if (dir == DebtDirection.KO_MENI_DUGUJE) p.income else p.expense).copy(alpha = 0.24f),
                            selectedLabelColor = if (dir == DebtDirection.KO_MENI_DUGUJE) p.income else p.expense
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            DatePickerField(
                label = "Datum dugovanja",
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it; errorText = null },
                accentColor = p.debt,
                modifier = Modifier.testTag("multi_debt_date_picker")
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = person,
                onValueChange = { person = it; errorText = null },
                label = { Text("Ime") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { amountFocus.requestFocus() }),
                colors = fintechTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(personFocus)
                    .testTag("multi_debt_person_input")
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                label = { Text("Iznos (RSD)") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { addCurrentToStaged() }),
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(amountFocus)
                    .testTag("multi_debt_amount_input")
            )
            if (previewRsd > 0.0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${FinanceFormatter.formatRsd(previewRsd)} ≈ ${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(previewRsd, exchangeRate))}",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.debt
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DebtStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label) }
                    )
                }
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { addCurrentToStaged() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("debt_add_staged_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = p.debt)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (editingIndex >= 0) "AŽURIRAJ STAVKU" else "DODAJ STAVKU",
                    color = p.debt,
                    fontWeight = FontWeight.Bold
                )
            }

            if (staged.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = p.divider)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Unete stavke (${staged.size}) • Ukupno: ${FinanceFormatter.formatRsd(staged.sumOf { it.amountRsd })}",
                    style = MaterialTheme.typography.labelLarge,
                    color = p.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                staged.forEachIndexed { idx, item ->
                    StagedRowCard(
                        title = item.person,
                        subtitle = "${FinanceFormatter.formatDateSr(item.dateIso)} • ${item.direction.labelSr} (${item.status.label})",
                        amount = FinanceFormatter.formatRsd(item.amountRsd),
                        accentColor = p.debt,
                        onEdit = {
                            editingIndex = idx
                            direction = item.direction
                            selectedDateIso = item.dateIso
                            person = item.person
                            amountText = item.amountRsd.toString()
                            status = item.status
                        },
                        onDelete = {
                            staged.removeAt(idx)
                            if (editingIndex == idx) editingIndex = -1
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Otkaži", color = p.textSecondary) }

                Button(
                    onClick = {
                        if (staged.isEmpty()) {
                            val amt = parseAmount(amountText)
                            val cleanPerson = person.trim()
                            if (cleanPerson.isNotEmpty() && amt != null) {
                                onSaveAll(
                                    listOf(
                                        DugovanjeDraft(
                                            dateIso = selectedDateIso,
                                            person = cleanPerson,
                                            category = debtCategories.firstOrNull() ?: "Pozajmica",
                                            amountRsd = amt,
                                            direction = direction,
                                            status = status,
                                            note = ""
                                        )
                                    )
                                )
                            } else {
                                errorText = "Dodajte bar jednu stavku klikom na DODAJ STAVKU."
                            }
                        } else {
                            onSaveAll(staged.toList())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.5f).height(52.dp).testTag("debt_save_all_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SAČUVAJ SVE", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StagedRowCard(
    title: String,
    subtitle: String,
    amount: String,
    accentColor: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val p = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(p.cardElevated.copy(alpha = 0.72f))
            .border(1.dp, accentColor.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = p.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(amount, style = MaterialTheme.typography.labelMedium, color = accentColor, fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = "Izmeni stavku", tint = p.textSecondary)
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Delete, contentDescription = "Ukloni stavku", tint = p.expense)
        }
    }
}

// --- SINGLE-RECORD 3D GLASS EDIT MODALS (WITH BLURRED BACKDROP) ---

@Composable
fun PrihodEditDialog(
    initial: PrihodDoc,
    onDismiss: () -> Unit,
    onConfirm: (PrihodDraft) -> Unit
) {
    val p = LocalAppPalette.current
    var selectedDateIso by remember { mutableStateOf(initial.dateIso) }
    var description by remember { mutableStateOf(initial.description) }
    var amountText by remember { mutableStateOf(initial.amountRsd.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    FintechGlassModal(
        accentColor = p.income,
        onDismissRequest = onDismiss,
        maxHeight = 520.dp
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("IZMENI PRIHOD", style = MaterialTheme.typography.titleLarge, color = p.income, fontWeight = FontWeight.ExtraBold)
            DatePickerField(
                label = "Datum prihoda",
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it },
                accentColor = p.income
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorText = null },
                label = { Text("Opis prihoda") },
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                label = { Text("Iznos (RSD)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            if (errorText != null) Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("Otkaži", color = p.textSecondary)
                }
                Button(
                    onClick = {
                        val amt = parseAmount(amountText)
                        if (description.trim().isEmpty() || amt == null) {
                            errorText = "Proverite opis prihoda i iznos."
                        } else {
                            val (y, m, d) = datePartsFromIso(selectedDateIso)
                            onConfirm(
                                PrihodDraft(
                                    year = y,
                                    month = m,
                                    day = d,
                                    dateIso = FinanceFormatter.buildIsoDate(y, m, d),
                                    description = description.trim(),
                                    amountRsd = amt
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.income),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) { Text("Sačuvaj", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun RashodEditDialog(
    initial: RashodDoc,
    expenseCategories: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (RashodDraft) -> Unit
) {
    val p = LocalAppPalette.current
    var selectedDateIso by remember { mutableStateOf(initial.dateIso) }
    var category by remember { mutableStateOf(initial.category) }
    var description by remember { mutableStateOf(initial.description) }
    var amountText by remember { mutableStateOf(initial.amountRsd.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    FintechGlassModal(
        accentColor = p.expense,
        onDismissRequest = onDismiss,
        maxHeight = 560.dp
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("IZMENI RASHOD", style = MaterialTheme.typography.titleLarge, color = p.expense, fontWeight = FontWeight.ExtraBold)
            DatePickerField(
                label = "Datum rashoda",
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it },
                accentColor = p.expense
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                expenseCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = p.expense.copy(alpha = 0.24f),
                            selectedLabelColor = p.expense
                        )
                    )
                }
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorText = null },
                label = { Text("Opis troška") },
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                label = { Text("Iznos (RSD)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            if (errorText != null) Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("Otkaži", color = p.textSecondary)
                }
                Button(
                    onClick = {
                        val amt = parseAmount(amountText)
                        if (description.trim().isEmpty() || amt == null) {
                            errorText = "Proverite opis i iznos."
                        } else {
                            val (y, m, d) = datePartsFromIso(selectedDateIso)
                            onConfirm(
                                RashodDraft(
                                    year = y,
                                    month = m,
                                    day = d,
                                    dateIso = FinanceFormatter.buildIsoDate(y, m, d),
                                    category = category,
                                    description = description.trim(),
                                    amountRsd = amt
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.expense),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) { Text("Sačuvaj", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun UstedjenoEditDialog(
    initial: UstedjenoDoc,
    onDismiss: () -> Unit,
    onConfirm: (UstedjenoDraft) -> Unit
) {
    val p = LocalAppPalette.current
    val initialIso = initial.dateIso.ifBlank {
        FinanceFormatter.buildIsoDate(initial.year.toInt(), initial.month.toInt(), initial.day.toInt())
    }
    var selectedDateIso by remember { mutableStateOf(initialIso) }
    var eurText by remember { mutableStateOf(initial.amountEur.toString()) }
    var rateText by remember { mutableStateOf(initial.exchangeRate.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewEur = parseAmount(eurText) ?: 0.0
    val previewRate = parseAmount(rateText) ?: initial.exchangeRate
    val previewRsd = FinanceFormatter.eurToRsd(previewEur, previewRate)

    FintechGlassModal(
        accentColor = p.savings,
        onDismissRequest = onDismiss,
        maxHeight = 500.dp
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("IZMENI ŠTEDNJU", style = MaterialTheme.typography.titleLarge, color = p.savings, fontWeight = FontWeight.ExtraBold)
            DatePickerField(
                label = "Datum štednje",
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it },
                accentColor = p.savings
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = eurText,
                    onValueChange = { eurText = it; errorText = null },
                    label = { Text("EUR") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it; errorText = null },
                    label = { Text("Kurs") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "Preračunato: ${FinanceFormatter.formatRsd(previewRsd)}",
                style = MaterialTheme.typography.labelMedium,
                color = p.savings
            )
            if (errorText != null) Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("Otkaži", color = p.textSecondary)
                }
                Button(
                    onClick = {
                        val eur = parseAmount(eurText)
                        val rate = parseAmount(rateText)
                        if (eur == null || rate == null) {
                            errorText = "Proverite iznos u EUR i kurs."
                        } else {
                            val (y, m, d) = datePartsFromIso(selectedDateIso)
                            onConfirm(
                                UstedjenoDraft(
                                    year = y,
                                    month = m,
                                    day = d,
                                    dateIso = FinanceFormatter.buildIsoDate(y, m, d),
                                    amountEur = eur,
                                    exchangeRate = rate,
                                    amountRsd = FinanceFormatter.eurToRsd(eur, rate),
                                    note = ""
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.savings),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) { Text("Sačuvaj", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun DugovanjeEditDialog(
    initial: DugovanjeDoc,
    debtCategories: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (DugovanjeDraft) -> Unit
) {
    val p = LocalAppPalette.current
    var direction by remember { mutableStateOf(DebtDirection.fromCode(initial.direction)) }
    var selectedDateIso by remember { mutableStateOf(initial.dateIso) }
    var person by remember { mutableStateOf(initial.person) }
    var amountText by remember { mutableStateOf(initial.amountRsd.toString()) }
    var status by remember { mutableStateOf(DebtStatus.fromLabel(initial.status)) }
    var errorText by remember { mutableStateOf<String?>(null) }

    FintechGlassModal(
        accentColor = p.debt,
        onDismissRequest = onDismiss,
        maxHeight = 600.dp
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("IZMENI DUGOVANJE", style = MaterialTheme.typography.titleLarge, color = p.debt, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DebtDirection.entries.forEach { d ->
                    FilterChip(selected = direction == d, onClick = { direction = d }, label = { Text(d.labelSr) })
                }
            }
            DatePickerField(
                label = "Datum dugovanja",
                selectedDateIso = selectedDateIso,
                onDateSelected = { selectedDateIso = it },
                accentColor = p.debt
            )
            OutlinedTextField(
                value = person,
                onValueChange = { person = it; errorText = null },
                label = { Text("Ime") },
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                label = { Text("Iznos (RSD)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DebtStatus.entries.forEach { st ->
                    FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
                }
            }
            if (errorText != null) Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("Otkaži", color = p.textSecondary)
                }
                Button(
                    onClick = {
                        val amt = parseAmount(amountText)
                        if (person.trim().isEmpty() || amt == null) {
                            errorText = "Proverite ime osobe i iznos."
                        } else {
                            onConfirm(
                                DugovanjeDraft(
                                    dateIso = selectedDateIso,
                                    person = person.trim(),
                                    category = initial.category.ifBlank { debtCategories.firstOrNull() ?: "Pozajmica" },
                                    amountRsd = amt,
                                    direction = direction,
                                    status = status,
                                    note = ""
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.debt),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) { Text("Sačuvaj", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
