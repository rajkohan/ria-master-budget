package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.DugovanjeDraft
import com.example.data.repository.PrihodDraft
import com.example.data.repository.RashodDraft
import com.example.data.repository.UstedjenoDraft
import com.example.domain.FinanceFormatter
import com.example.ui.FinanceUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.MultiEntryDugovanjaDialog
import com.example.ui.components.MultiEntryPrihodiDialog
import com.example.ui.components.MultiEntryRashodiDialog
import com.example.ui.components.MultiEntryUstedjenoDialog
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StaggeredSection
import com.example.ui.theme.LocalAppPalette

private enum class ActiveMultiEntryType {
    NONE, PRIHOD, RASHOD, STEDNJA, DUGOVANJE
}

@Composable
fun UnosPodatakaScreen(
    state: FinanceUiState,
    onBack: () -> Unit,
    onSavePrihodiBatch: (List<PrihodDraft>) -> Unit,
    onSaveRashodiBatch: (List<RashodDraft>) -> Unit,
    onSaveUstedjenoBatch: (List<UstedjenoDraft>) -> Unit,
    onSaveDugovanjaBatch: (List<DugovanjeDraft>) -> Unit
) {
    val p = LocalAppPalette.current
    var activeEntry by remember { mutableStateOf(ActiveMultiEntryType.NONE) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Unos podataka",
                subtitle = "Izaberi tip transakcije — unesi više stavki i klikni SAČUVAJ SVE",
                onBack = onBack
            )
        }

        item {
            StaggeredSection(delayMillis = 0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EntryHubCard(
                        title = "UNOS PRIHODA",
                        subtitle = "Plata, bonus, honorari",
                        icon = Icons.Rounded.AttachMoney,
                        accentColor = p.income,
                        onClick = { activeEntry = ActiveMultiEntryType.PRIHOD },
                        modifier = Modifier.weight(1f).testTag("hub_unos_prihoda")
                    )
                    EntryHubCard(
                        title = "UNOS RASHODA",
                        subtitle = "Računi, dodatno, ostalo",
                        icon = Icons.Rounded.ReceiptLong,
                        accentColor = p.expense,
                        onClick = { activeEntry = ActiveMultiEntryType.RASHOD },
                        modifier = Modifier.weight(1f).testTag("hub_unos_rashoda")
                    )
                }
            }
        }

        item {
            StaggeredSection(delayMillis = 70) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EntryHubCard(
                        title = "UNOS ŠTEDNJE",
                        subtitle = "Ušteđeno u EUR / RSD",
                        icon = Icons.Rounded.Savings,
                        accentColor = p.savings,
                        onClick = { activeEntry = ActiveMultiEntryType.STEDNJA },
                        modifier = Modifier.weight(1f).testTag("hub_unos_stednje")
                    )
                    EntryHubCard(
                        title = "UNOS DUGOVANJA",
                        subtitle = "Ko meni duguje / Kome ja",
                        icon = Icons.Rounded.Handshake,
                        accentColor = p.debt,
                        onClick = { activeEntry = ActiveMultiEntryType.DUGOVANJE },
                        modifier = Modifier.weight(1f).testTag("hub_unos_dugovanja")
                    )
                }
            }
        }

        item {
            StaggeredSection(delayMillis = 140) {
                GlassCard(accentColor = p.spending, elevatedGlow = true) {
                    Text("Višestruki unos (DODAJ STAVKU → SAČUVAJ SVE)", style = MaterialTheme.typography.titleSmall, color = p.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Svaki obrazac omogućava da dodaš više stavki u privremenu listu, pregledaš zbir i sačuvaš sve odjednom u oblak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary
                    )
                }
            }
        }
    }

    when (activeEntry) {
        ActiveMultiEntryType.PRIHOD -> MultiEntryPrihodiDialog(
            initialDateIso = FinanceFormatter.todayIso(),
            exchangeRate = state.settings.exchangeRate,
            onDismiss = { activeEntry = ActiveMultiEntryType.NONE },
            onSaveAll = { drafts ->
                onSavePrihodiBatch(drafts)
                activeEntry = ActiveMultiEntryType.NONE
            }
        )
        ActiveMultiEntryType.RASHOD -> MultiEntryRashodiDialog(
            initialDateIso = FinanceFormatter.todayIso(),
            expenseCategories = state.expenseCategories,
            exchangeRate = state.settings.exchangeRate,
            onDismiss = { activeEntry = ActiveMultiEntryType.NONE },
            onSaveAll = { drafts ->
                onSaveRashodiBatch(drafts)
                activeEntry = ActiveMultiEntryType.NONE
            }
        )
        ActiveMultiEntryType.STEDNJA -> MultiEntryUstedjenoDialog(
            initialDateIso = FinanceFormatter.todayIso(),
            defaultExchangeRate = state.settings.exchangeRate,
            onDismiss = { activeEntry = ActiveMultiEntryType.NONE },
            onSaveAll = { drafts ->
                onSaveUstedjenoBatch(drafts)
                activeEntry = ActiveMultiEntryType.NONE
            }
        )
        ActiveMultiEntryType.DUGOVANJE -> MultiEntryDugovanjaDialog(
            initialDateIso = FinanceFormatter.todayIso(),
            debtCategories = state.debtCategories,
            exchangeRate = state.settings.exchangeRate,
            onDismiss = { activeEntry = ActiveMultiEntryType.NONE },
            onSaveAll = { drafts ->
                onSaveDugovanjaBatch(drafts)
                activeEntry = ActiveMultiEntryType.NONE
            }
        )
        ActiveMultiEntryType.NONE -> Unit
    }
}

@Composable
private fun EntryHubCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    GlassCard(
        accentColor = accentColor,
        elevatedGlow = true,
        onClick = onClick,
        modifier = modifier.height(172.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.22f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(26.dp))
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = accentColor)
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = accentColor,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = p.textSecondary
        )
    }
}
