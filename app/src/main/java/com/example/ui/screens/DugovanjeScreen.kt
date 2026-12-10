package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.remote.DebtDirection
import com.example.data.remote.DebtStatus
import com.example.data.remote.DugovanjeDoc
import com.example.data.repository.DugovanjeDraft
import com.example.domain.FinanceFormatter
import com.example.ui.FinanceUiState
import com.example.ui.components.DugovanjeEditDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MonoAmountText
import com.example.ui.components.MultiEntryDugovanjaDialog
import com.example.ui.components.NotebookChapterHeader
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.PurpleAccent

@Composable
fun DugovanjeScreen(
    state: FinanceUiState,
    openEntryOnStart: Boolean = false,
    onBack: () -> Unit,
    onSaveBatch: (List<DugovanjeDraft>) -> Unit,
    onUpdate: (String, DugovanjeDraft) -> Unit,
    onToggleStatus: (DugovanjeDoc) -> Unit,
    onDelete: (String) -> Unit
) {
    val p = LocalAppPalette.current
    var showReturnedHistory by remember { mutableStateOf(false) }
    var directionFilter by remember { mutableStateOf<DebtDirection?>(null) }
    var showMultiAdd by remember(openEntryOnStart) { mutableStateOf(openEntryOnStart) }
    var editingItem by remember { mutableStateOf<DugovanjeDoc?>(null) }

    val rate = state.settings.exchangeRate.coerceAtLeast(1.0)
    val filteredStatus = remember(state.dugovanja, showReturnedHistory, directionFilter) {
        state.dugovanja.filter { doc ->
            val matchesStatus = if (showReturnedHistory) {
                doc.status == DebtStatus.VRACENO.label
            } else {
                doc.status == DebtStatus.AKTIVNO.label
            }
            val matchesDir = directionFilter == null || doc.direction == directionFilter?.code
            matchesStatus && matchesDir
        }
    }

    val oweMeList = remember(filteredStatus) { filteredStatus.filter { it.direction == DebtDirection.KO_MENI_DUGUJE.code } }
    val iOweList = remember(filteredStatus) { filteredStatus.filter { it.direction == DebtDirection.KOME_JA_DUGUJEM.code } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = "Dugovanje",
                subtitle = "Aktivna dugovanja i istorija vraćenih stavki",
                onBack = onBack,
                trailing = {
                    Button(
                        onClick = { showMultiAdd = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp).testTag("debt_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dodaj", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Debt summary & statistics
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(accentColor = p.income, notebookRuled = true, modifier = Modifier.weight(1f)) {
                    Text("KO MENI DUGUJE", style = MaterialTheme.typography.labelSmall, color = p.income)
                    Spacer(modifier = Modifier.height(4.dp))
                    MonoAmountText(FinanceFormatter.formatRsd(state.activeOweMeRsd), color = p.textPrimary, fontSize = 16)
                    Text(
                        text = FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(state.activeOweMeRsd, rate)),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Vraćeno ranije: ${FinanceFormatter.formatRsd(state.historicalOweMeRsd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted
                    )
                }
                GlassCard(accentColor = p.expense, notebookRuled = true, modifier = Modifier.weight(1f)) {
                    Text("KOME JA DUGUJEM", style = MaterialTheme.typography.labelSmall, color = p.expense)
                    Spacer(modifier = Modifier.height(4.dp))
                    MonoAmountText(FinanceFormatter.formatRsd(state.activeIOweRsd), color = p.textPrimary, fontSize = 16)
                    Text(
                        text = FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(state.activeIOweRsd, rate)),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Vraćeno ranije: ${FinanceFormatter.formatRsd(state.historicalIOweRsd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted
                    )
                }
            }
        }

        // Active vs Returned filter + Direction filter
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showReturnedHistory,
                    onClick = { showReturnedHistory = false },
                    label = { Text("Aktivno") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = p.debt.copy(alpha = 0.22f),
                        selectedLabelColor = p.debt
                    ),
                    modifier = Modifier.testTag("debt_filter_active")
                )
                FilterChip(
                    selected = showReturnedHistory,
                    onClick = { showReturnedHistory = true },
                    label = { Text("Istorija (Vraćeno)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = p.income.copy(alpha = 0.22f),
                        selectedLabelColor = p.income
                    ),
                    modifier = Modifier.testTag("debt_filter_returned")
                )
            }
        }

        if (filteredStatus.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Handshake,
                    title = if (showReturnedHistory) "Nema vraćenih dugovanja u istoriji" else "Nema aktivnih dugovanja",
                    message = "Dodaj novo dugovanje klikom na Dodaj. Kada označiš stavku kao Vraćeno, automatski izlazi iz aktivnog bilansa.",
                    accentColor = p.debt
                )
            }
        } else {
            if (oweMeList.isNotEmpty()) {
                item {
                    NotebookChapterHeader(
                        chapterLabel = if (showReturnedHistory) "ISTORIJA • VRAĆENO" else "AKTIVNO",
                        title = "KO MENI DUGUJE",
                        trailingSummary = FinanceFormatter.formatRsd(oweMeList.sumOf { it.amountRsd }),
                        accentColor = p.income
                    )
                }
                items(oweMeList, key = { it.id }) { doc ->
                    DebtRecordRow(
                        doc = doc,
                        exchangeRate = rate,
                        accentColor = p.income,
                        onToggleStatus = { onToggleStatus(doc) },
                        onEdit = { editingItem = doc },
                        onDelete = { onDelete(doc.id) }
                    )
                }
            }

            if (iOweList.isNotEmpty()) {
                item {
                    NotebookChapterHeader(
                        chapterLabel = if (showReturnedHistory) "ISTORIJA • VRAĆENO" else "AKTIVNO",
                        title = "KOME JA DUGUJEM",
                        trailingSummary = FinanceFormatter.formatRsd(iOweList.sumOf { it.amountRsd }),
                        accentColor = p.expense
                    )
                }
                items(iOweList, key = { it.id }) { doc ->
                    DebtRecordRow(
                        doc = doc,
                        exchangeRate = rate,
                        accentColor = p.expense,
                        onToggleStatus = { onToggleStatus(doc) },
                        onEdit = { editingItem = doc },
                        onDelete = { onDelete(doc.id) }
                    )
                }
            }
        }
    }

    if (showMultiAdd) {
        MultiEntryDugovanjaDialog(
            defaultDirection = directionFilter ?: DebtDirection.KO_MENI_DUGUJE,
            initialDateIso = FinanceFormatter.todayIso(),
            debtCategories = state.debtCategories,
            exchangeRate = state.settings.exchangeRate,
            onDismiss = { showMultiAdd = false },
            onSaveAll = { drafts ->
                onSaveBatch(drafts)
                showMultiAdd = false
            }
        )
    }

    editingItem?.let { item ->
        DugovanjeEditDialog(
            initial = item,
            debtCategories = state.debtCategories,
            onDismiss = { editingItem = null },
            onConfirm = { draft ->
                onUpdate(item.id, draft)
                editingItem = null
            }
        )
    }
}

@Composable
private fun DebtRecordRow(
    doc: DugovanjeDoc,
    exchangeRate: Double,
    accentColor: Color,
    onToggleStatus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val p = LocalAppPalette.current
    val isReturned = doc.status == DebtStatus.VRACENO.label
    GlassCard(
        accentColor = if (isReturned) p.textMuted else accentColor,
        notebookRuled = true,
        modifier = Modifier.fillMaxWidth().testTag("debt_row_${doc.id}")
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleStatus,
                modifier = Modifier.size(48.dp).testTag("debt_toggle_${doc.id}")
            ) {
                Icon(
                    imageVector = if (isReturned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isReturned) "Vrati u aktivno" else "Označi kao vraćeno",
                    tint = if (isReturned) p.income else accentColor
                )
            }
            Column(modifier = Modifier.weight(1f).clickable(onClick = onToggleStatus)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = doc.person,
                        style = MaterialTheme.typography.titleSmall.copy(
                            textDecoration = if (isReturned) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = p.textPrimary
                    )
                    StatusBadge(text = doc.status, color = if (isReturned) p.income else accentColor)
                }
                Text(
                    text = "${FinanceFormatter.formatDateSr(doc.dateIso)} • ${doc.category}" + if (doc.note.isNotBlank()) " • ${doc.note}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted
                )
                Text(
                    text = "${FinanceFormatter.formatRsd(doc.amountRsd)} (${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(doc.amountRsd, exchangeRate))})",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isReturned) p.textMuted else accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "Izmeni dugovanje", tint = p.textSecondary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Obriši dugovanje", tint = p.expense)
            }
        }
    }
}
