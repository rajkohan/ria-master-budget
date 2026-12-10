package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.remote.AppThemeMode
import com.example.data.remote.UserProfileDoc
import com.example.domain.FinanceFormatter
import com.example.ui.FinanceUiState
import com.example.ui.components.FintechGlassModal
import com.example.ui.components.GlassCard
import com.example.ui.components.HorizontalSwipeHint
import com.example.ui.components.RiALogoMark
import com.example.ui.components.ScreenHeader
import com.example.ui.components.fintechTextFieldColors
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.PurpleAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: FinanceUiState,
    activeProfile: UserProfileDoc,
    allProfiles: List<UserProfileDoc>,
    googleEmail: String?,
    onBack: () -> Unit,
    onSaveSettings: (
        activeYear: Int,
        activeMonth: Int,
        exchangeRate: Double,
        expenseCategories: List<String>,
        incomeCategories: List<String>,
        debtCategories: List<String>,
        themeMode: AppThemeMode,
        notificationsEnabled: Boolean
    ) -> Unit,
    onCreateProfile: (name: String, password: String, colorHex: String, avatarUri: String) -> Unit,
    onUpdateProfile: (profileId: String, name: String, newPassword: String?, colorHex: String, avatarUri: String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onSwitchProfile: () -> Unit,
    onSignOutGoogle: () -> Unit
) {
    val p = LocalAppPalette.current
    var activeYear by remember(state.settings.activeYear) { mutableIntStateOf(state.settings.activeYear.toInt()) }
    var activeMonth by remember(state.settings.activeMonth) { mutableIntStateOf(state.settings.activeMonth.toInt()) }
    var exchangeRateText by remember(state.settings.exchangeRate) { mutableStateOf(state.settings.exchangeRate.toString()) }
    var isDarkMode by remember(state.settings.themeMode) {
        mutableStateOf(AppThemeMode.fromCode(state.settings.themeMode) == AppThemeMode.DARK)
    }
    var notificationsEnabled by remember(state.settings.notificationsEnabled) {
        mutableStateOf(state.settings.notificationsEnabled)
    }

    val expCats = remember(state.expenseCategories) {
        mutableStateListOf<String>().apply { addAll(state.expenseCategories) }
    }
    val incCats = remember(state.incomeCategories) {
        mutableStateListOf<String>().apply { addAll(state.incomeCategories) }
    }
    val debtCats = remember(state.debtCategories) {
        mutableStateListOf<String>().apply { addAll(state.debtCategories) }
    }

    var newExpCat by remember { mutableStateOf("") }
    var newIncCat by remember { mutableStateOf("") }
    var newDebtCat by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    var showCreateProfile by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<UserProfileDoc?>(null) }
    var deletingProfile by remember { mutableStateOf<UserProfileDoc?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Podešavanja",
                subtitle = "RiA - MASTER BUDGET • Period, kurs, kategorije i profili",
                onBack = onBack
            )
        }

        item {
            GlassCard(accentColor = IndigoAccent) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RiALogoMark(size = 44.dp, animated = false)
                    Column {
                        Text(
                            text = "RiA - MASTER BUDGET",
                            style = MaterialTheme.typography.titleMedium,
                            color = p.textPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Pametno upravljanje ličnim finansijama",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textSecondary
                        )
                    }
                }
            }
        }

        // Theme & Notifications
        item {
            GlassCard(accentColor = IndigoAccent, notebookRuled = true) {
                Text("IZGLED I OBAVEŠTENJA", style = MaterialTheme.typography.labelMedium, color = IndigoAccent)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = IndigoAccent)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Tamna tema (Dark Mode)", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                            Text(
                                if (isDarkMode) "Tamni 3D fintech izgled" else "Svetli prozračni glass izgled",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted
                            )
                        }
                    }
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { isDarkMode = it },
                        modifier = Modifier.testTag("settings_theme_switch")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = p.spending)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Podsetnici i obaveštenja", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                            Text("Upozorenja za račune i dugovanja", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                        }
                    }
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { notificationsEnabled = it },
                        modifier = Modifier.testTag("settings_notifications_switch")
                    )
                }
            }
        }

        // Active Period & Exchange Rate
        item {
            GlassCard(accentColor = p.savings, notebookRuled = true) {
                Text("AKTIVNI PERIOD I KURS EVRA", style = MaterialTheme.typography.labelMedium, color = p.savings)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Aktivna godina", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (2025..2032).forEach { yr ->
                        FilterChip(
                            selected = activeYear == yr,
                            onClick = { activeYear = yr },
                            label = { Text(yr.toString()) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalSwipeHint(text = "Prevuci za mesece", accentColor = CyanHighlight)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..12).forEach { m ->
                        FilterChip(
                            selected = activeMonth == m,
                            onClick = { activeMonth = m },
                            label = { Text(FinanceFormatter.monthShort(m)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = exchangeRateText,
                    onValueChange = { exchangeRateText = it; errorText = null },
                    label = { Text("Kurs EUR u RSD (podrazumevano 117.0)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("settings_exchange_rate_input")
                )
            }
        }

        // Categories Editors
        item {
            CategoryEditorCard(
                title = "KATEGORIJE RASHODA",
                accentColor = p.expense,
                categories = expCats,
                newValue = newExpCat,
                onNewValueChange = { newExpCat = it },
                onAdd = {
                    val clean = newExpCat.trim()
                    if (clean.isNotEmpty() && !expCats.any { it.equals(clean, ignoreCase = true) }) {
                        expCats.add(clean)
                        newExpCat = ""
                    }
                },
                onRemove = { cat -> if (expCats.size > 1) expCats.remove(cat) }
            )
        }

        item {
            CategoryEditorCard(
                title = "KATEGORIJE DUGOVANJA",
                accentColor = p.debt,
                categories = debtCats,
                newValue = newDebtCat,
                onNewValueChange = { newDebtCat = it },
                onAdd = {
                    val clean = newDebtCat.trim()
                    if (clean.isNotEmpty() && !debtCats.any { it.equals(clean, ignoreCase = true) }) {
                        debtCats.add(clean)
                        newDebtCat = ""
                    }
                },
                onRemove = { cat -> if (debtCats.size > 1) debtCats.remove(cat) }
            )
        }

        if (errorText != null) {
            item {
                Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)
            }
        }

        // Save Settings Button
        item {
            Button(
                onClick = {
                    val rate = exchangeRateText.trim().replace(",", ".").toDoubleOrNull()
                    if (rate == null || rate <= 0.0) {
                        errorText = "Unesite ispravan pozitivan kurs."
                    } else {
                        onSaveSettings(
                            activeYear,
                            activeMonth,
                            rate,
                            expCats.toList(),
                            incCats.toList(),
                            debtCats.toList(),
                            if (isDarkMode) AppThemeMode.DARK else AppThemeMode.LIGHT,
                            notificationsEnabled
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(Brush.horizontalGradient(listOf(IndigoAccent, PurpleAccent)), RoundedCornerShape(16.dp))
                    .testTag("settings_save_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("SAČUVAJ PODEŠAVANJA", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        // Multi-User Profiles Section
        item {
            GlassCard(accentColor = PurpleAccent, notebookRuled = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("KORISNIČKI PROFILI", style = MaterialTheme.typography.labelMedium, color = PurpleAccent)
                        Text(
                            text = "Aktivni profil: ${activeProfile.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = p.textPrimary
                        )
                        if (!googleEmail.isNullOrBlank()) {
                            Text("Google nalog: $googleEmail", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                        }
                    }
                    OutlinedButton(onClick = onSwitchProfile, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = PurpleAccent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Promeni", color = p.textPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                allProfiles.forEach { prof ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatarView(profile = prof, size = 38.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prof.name + if (prof.id == activeProfile.id) " (Aktivan)" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = { editingProfile = prof }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Izmeni profil", tint = p.textSecondary)
                        }
                        if (allProfiles.size > 1) {
                            IconButton(onClick = { deletingProfile = prof }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Obriši profil", tint = p.expense)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showCreateProfile = true },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = IndigoAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Novi profil", color = p.textPrimary)
                    }
                    OutlinedButton(
                        onClick = onSignOutGoogle,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = p.expense)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Google odjava", color = p.expense)
                    }
                }
            }
        }
    }

    if (showCreateProfile) {
        ProfileEditorDialog(
            initial = null,
            onDismiss = { showCreateProfile = false },
            onSave = { name, pwd, colorHex, avatarUri ->
                onCreateProfile(name, pwd ?: "1234", colorHex, avatarUri)
                showCreateProfile = false
            }
        )
    }

    editingProfile?.let { prof ->
        ProfileEditorDialog(
            initial = prof,
            onDismiss = { editingProfile = null },
            onSave = { name, newPwd, colorHex, avatarUri ->
                onUpdateProfile(prof.id, name, newPwd, colorHex, avatarUri)
                editingProfile = null
            }
        )
    }

    deletingProfile?.let { prof ->
        FintechGlassModal(
            accentColor = p.expense,
            onDismissRequest = { deletingProfile = null }
        ) {
            Text("Obriši profil ${prof.name}?", style = MaterialTheme.typography.titleLarge, color = p.expense, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Svi podaci ovog profila biće trajno uklonjeni.", style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { deletingProfile = null }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Otkaži", color = p.textSecondary)
                }
                Button(
                    onClick = {
                        onDeleteProfile(prof.id)
                        deletingProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.expense),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.2f).height(48.dp)
                ) { Text("Obriši", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorCard(
    title: String,
    accentColor: Color,
    categories: List<String>,
    newValue: String,
    onNewValueChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit
) {
    val p = LocalAppPalette.current
    GlassCard(accentColor = accentColor, notebookRuled = true) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = accentColor)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            categories.forEach { cat ->
                InputChip(
                    selected = false,
                    onClick = { onRemove(cat) },
                    label = { Text(cat) },
                    trailingIcon = {
                        if (categories.size > 1) {
                            Icon(Icons.Rounded.Close, contentDescription = "Ukloni kategoriju $cat", modifier = Modifier.size(16.dp))
                        }
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = newValue,
                onValueChange = onNewValueChange,
                label = { Text("Nova kategorija") },
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onAdd,
                modifier = Modifier
                    .size(48.dp)
                    .background(accentColor.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Dodaj kategoriju", tint = accentColor)
            }
        }
    }
}
