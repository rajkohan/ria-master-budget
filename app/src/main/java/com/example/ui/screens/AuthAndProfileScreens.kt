package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.remote.UserProfileDoc
import com.example.ui.ProfileGateUiState
import com.example.ui.ProfilesLoadState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FintechGlassModal
import com.example.ui.components.FintechGradientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.RiALogoMark
import com.example.ui.components.fintechTextFieldColors
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.MidnightBlue
import com.example.ui.theme.PurpleAccent
import java.io.File
import java.util.UUID

@Composable
fun GoogleAuthScreen(
    onAuthSuccess: () -> Unit
) {
    val p = LocalAppPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    FintechGradientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                accentColor = IndigoAccent,
                notebookRuled = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RiALogoMark(size = 78.dp, animated = true)
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "RiA - MASTER BUDGET",
                        style = MaterialTheme.typography.headlineSmall,
                        color = p.textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pametno upravljanje ličnim finansijama sa sinhronizacijom u oblaku i radom van mreže.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textSecondary
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .background(
                                Brush.horizontalGradient(listOf(IndigoAccent, PurpleAccent)),
                                RoundedCornerShape(16.dp)
                            )
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Prijavi se putem Google-a",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.expense
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSelectionScreen(
    state: ProfileGateUiState,
    googleEmail: String?,
    onUnlockWithPassword: (UserProfileDoc, String, Boolean) -> Unit,
    onQuickLogin: (UserProfileDoc) -> Unit,
    onCreateProfile: (name: String, password: String, colorHex: String, avatarUri: String) -> Unit,
    onUpdateProfile: (profileId: String, name: String, newPassword: String?, colorHex: String, avatarUri: String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onClearError: () -> Unit,
    onSignOutGoogle: () -> Unit
) {
    val p = LocalAppPalette.current
    var passwordPromptProfile by remember { mutableStateOf<UserProfileDoc?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<UserProfileDoc?>(null) }
    var deletingProfile by remember { mutableStateOf<UserProfileDoc?>(null) }

    val profiles = (state.loadState as? ProfilesLoadState.Ready)?.profiles.orEmpty()
    val rememberedProfile = profiles.firstOrNull { it.id == state.rememberedProfileId }

    FintechGradientBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        RiALogoMark(size = 44.dp, animated = false)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "RiA - MASTER BUDGET",
                                style = MaterialTheme.typography.labelLarge,
                                color = IndigoAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "KO KORISTI APLIKACIJU?",
                                style = MaterialTheme.typography.titleLarge,
                                color = p.textPrimary
                            )
                            if (!googleEmail.isNullOrBlank()) {
                                Text(
                                    text = googleEmail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onSignOutGoogle,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(p.cardBorder.copy(alpha = 0.25f))
                            .testTag("sign_out_google_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Odjavi Google nalog",
                            tint = p.textPrimary
                        )
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                item {
                    GlassCard(accentColor = p.expense) {
                        Text(state.errorMessage, color = p.expense, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Remembered user quick welcome card
            if (rememberedProfile != null) {
                item {
                    GlassCard(
                        accentColor = PurpleAccent,
                        notebookRuled = true,
                        modifier = Modifier.fillMaxWidth().testTag("welcome_back_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProfileAvatarView(profile = rememberedProfile, size = 56.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dobrodošao nazad, ${rememberedProfile.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.textPrimary
                                )
                                Text(
                                    text = if (state.isQuickLoginEnabledForRemembered) {
                                        "Brza prijava je aktivna"
                                    } else {
                                        "Dodirnite za unos lozinke"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onClearError()
                                if (state.isQuickLoginEnabledForRemembered) {
                                    onQuickLogin(rememberedProfile)
                                } else {
                                    passwordPromptProfile = rememberedProfile
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quick_login_button")
                        ) {
                            Text(
                                text = if (state.isQuickLoginEnabledForRemembered) "Brza prijava" else "Otključaj profil",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            when (state.loadState) {
                ProfilesLoadState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = IndigoAccent)
                        }
                    }
                }
                is ProfilesLoadState.Error -> {
                    item {
                        GlassCard(accentColor = p.expense) {
                            Text(state.loadState.message, color = p.expense)
                        }
                    }
                }
                is ProfilesLoadState.Ready -> {
                    if (profiles.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Person,
                                title = "Još nema kreiranih profila",
                                message = "Kreiraj prvi korisnički profil (npr. Radivoje, Ivana, Marko) kako bi započeo vođenje finansija.",
                                accentColor = IndigoAccent
                            )
                        }
                    } else {
                        items(profiles, key = { it.id }) { profile ->
                            GlassCard(
                                accentColor = IndigoAccent,
                                onClick = {
                                    onClearError()
                                    passwordPromptProfile = profile
                                },
                                modifier = Modifier.fillMaxWidth().testTag("profile_card_${profile.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProfileAvatarView(profile = profile, size = 50.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = p.textPrimary
                                        )
                                        Text(
                                            text = "Zasebna baza finansija • Zaštićeno lozinkom",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.textMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingProfile = profile },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Izmeni profil", tint = p.textSecondary)
                                    }
                                    IconButton(
                                        onClick = { deletingProfile = profile },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Obriši profil", tint = p.expense)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("add_profile_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = IndigoAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Dodaj novi profil", color = p.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    passwordPromptProfile?.let { prof ->
        PasswordUnlockDialog(
            profile = prof,
            errorText = state.errorMessage,
            onDismiss = { passwordPromptProfile = null; onClearError() },
            onSubmit = { pwd, rememberQuick ->
                onUnlockWithPassword(prof, pwd, rememberQuick)
            }
        )
    }

    if (showCreateDialog) {
        ProfileEditorDialog(
            initial = null,
            onDismiss = { showCreateDialog = false },
            onSave = { name, pwd, colorHex, avatarUri ->
                onCreateProfile(name, pwd ?: "1234", colorHex, avatarUri)
                showCreateDialog = false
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
            Text(
                "Brišu se profil i svi njegovi prihodi, rashodi, štednja i dugovanja.",
                style = MaterialTheme.typography.bodyMedium,
                color = p.textSecondary
            )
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

@Composable
fun ProfileAvatarView(
    profile: UserProfileDoc,
    size: Dp = 44.dp
) {
    val bgColor = remember(profile.avatarColorHex) {
        try {
            Color(android.graphics.Color.parseColor(profile.avatarColorHex))
        } catch (_: Exception) {
            IndigoAccent
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor.copy(alpha = 0.25f))
            .border(2.dp, bgColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (profile.avatarUri.isNotBlank()) {
            AsyncImage(
                model = profile.avatarUri,
                contentDescription = profile.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            Text(
                text = profile.name.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PasswordUnlockDialog(
    profile: UserProfileDoc,
    errorText: String?,
    onDismiss: () -> Unit,
    onSubmit: (password: String, enableQuickLogin: Boolean) -> Unit
) {
    val p = LocalAppPalette.current
    var password by remember { mutableStateOf("") }
    var rememberQuick by remember { mutableStateOf(true) }

    FintechGlassModal(
        accentColor = IndigoAccent,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = IndigoAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Profil: ${profile.name}", style = MaterialTheme.typography.titleLarge, color = p.textPrimary, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Unesite lozinku profila") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("profile_password_input")
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { rememberQuick = !rememberQuick }
            ) {
                Checkbox(checked = rememberQuick, onCheckedChange = { rememberQuick = it })
                Text("Zapamti me (Brza prijava sledeći put)", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            }
            if (!errorText.isNullOrBlank()) {
                Text(errorText, color = p.expense, style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Otkaži", color = p.textSecondary)
                }
                Button(
                    onClick = { onSubmit(password, rememberQuick) },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("profile_unlock_button")
                ) {
                    Text("Otključaj", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ProfileEditorDialog(
    initial: UserProfileDoc?,
    onDismiss: () -> Unit,
    onSave: (name: String, password: String?, colorHex: String, avatarUri: String) -> Unit
) {
    val p = LocalAppPalette.current
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var password by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(initial?.avatarColorHex ?: "#3A4FFF") }
    var avatarUri by remember { mutableStateOf(initial?.avatarUri ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val colorChoices = listOf("#3A4FFF", "#7E4DFF", "#10B981", "#F59E0B", "#F43F5E", "#06B6D4")

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri: Uri? ->
        if (pickedUri != null) {
            val savedPath = copyAvatarToInternalStorage(context, pickedUri)
            if (savedPath != null) avatarUri = savedPath
        }
    }

    FintechGlassModal(
        accentColor = IndigoAccent,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (initial == null) "Novi korisnički profil" else "Izmeni profil",
                style = MaterialTheme.typography.titleLarge,
                color = p.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(android.graphics.Color.parseColor(selectedColor)).copy(alpha = 0.25f))
                        .border(2.dp, Color(android.graphics.Color.parseColor(selectedColor)), CircleShape)
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarUri.isNotBlank()) {
                        AsyncImage(
                            model = avatarUri,
                            contentDescription = "Slika profila",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = "Izaberi sliku", tint = Color.White)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                TextButton(onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Text("Izaberi sliku profila", color = IndigoAccent)
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorText = null },
                label = { Text("Ime korisnika (npr. Radivoje, Ivana)") },
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it; errorText = null },
                label = {
                    Text(if (initial == null) "Lozinka (min. 4 znaka)" else "Nova lozinka (ostavi prazno ako ne menjaš)")
                },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = p.textMuted) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                colors = fintechTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("profile_new_password_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                colorChoices.forEach { hex ->
                    val c = Color(android.graphics.Color.parseColor(hex))
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (selectedColor == hex) 3.dp else 0.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .clickable { selectedColor = hex }
                    )
                }
            }
            if (errorText != null) {
                Text(errorText!!, color = p.expense, style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Otkaži", color = p.textSecondary)
                }
                Button(
                    onClick = {
                        val cleanName = name.trim()
                        if (cleanName.isEmpty()) {
                            errorText = "Unesite ime korisnika."
                        } else if (initial == null && password.length < 4) {
                            errorText = "Lozinka mora imati najmanje 4 karaktera."
                        } else if (initial != null && password.isNotEmpty() && password.length < 4) {
                            errorText = "Nova lozinka mora imati najmanje 4 karaktera."
                        } else {
                            onSave(cleanName, password.ifBlank { null }, selectedColor, avatarUri)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("profile_save_button")
                ) {
                    Text("Sačuvaj", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun copyAvatarToInternalStorage(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "avatars").apply { mkdirs() }
        val file = File(dir, "avatar_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        Uri.fromFile(file).toString()
    } catch (_: Exception) {
        null
    }
}
