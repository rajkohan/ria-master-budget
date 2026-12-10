package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.FinanceFormatter
import com.example.ui.DashboardScope
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PurpleAccent
import kotlinx.coroutines.delay
import kotlin.math.abs

// --- MODAL FOCUS BLUR SYSTEM ---

@Stable
class ModalBlurController {
    var activeCount by mutableIntStateOf(0)
        private set

    val isAnyModalOpen: Boolean
        get() = activeCount > 0

    fun acquire() {
        activeCount += 1
    }

    fun release() {
        if (activeCount > 0) activeCount -= 1
    }
}

val LocalModalBlurController = staticCompositionLocalOf { ModalBlurController() }

@Composable
fun RegisterModalFocus() {
    val controller = LocalModalBlurController.current
    DisposableEffect(controller) {
        controller.acquire()
        onDispose { controller.release() }
    }
}

@Composable
fun ModalBlurContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val controller = remember { ModalBlurController() }
    val isBlurred = controller.isAnyModalOpen
    val blurRadius by animateDpAsState(
        targetValue = if (isBlurred) 14.dp else 0.dp,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "modalBgBlur"
    )
    val dimAlpha by animateFloatAsState(
        targetValue = if (isBlurred) 0.56f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "modalBgDim"
    )
    val bgScale by animateFloatAsState(
        targetValue = if (isBlurred) 0.968f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "modalBgScale"
    )

    CompositionLocalProvider(LocalModalBlurController provides controller) {
        Box(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = bgScale
                        scaleY = bgScale
                    }
                    .then(if (blurRadius > 0.5.dp) Modifier.blur(blurRadius) else Modifier),
                content = content
            )
            if (dimAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF030714).copy(alpha = dimAlpha))
                )
            }
        }
    }
}

@Composable
fun FintechGlassModal(
    accentColor: Color = IndigoAccent,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 710.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    RegisterModalFocus()
    val p = LocalAppPalette.current
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val modalAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "modalAlpha"
    )
    val modalScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "modalScale"
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030714).copy(alpha = 0.35f * modalAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(28.dp)
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .graphicsLayer {
                        alpha = modalAlpha
                        scaleX = modalScale
                        scaleY = modalScale
                    }
                    .shadow(
                        elevation = 28.dp,
                        shape = shape,
                        ambientColor = accentColor.copy(alpha = 0.55f),
                        spotColor = accentColor.copy(alpha = 0.65f)
                    )
                    .clip(shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .background(Brush.verticalGradient(listOf(p.modalBgTop, p.modalBgBottom)))
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.08f),
                                radius = size.width * 0.75f
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.08f),
                            radius = size.width * 0.75f
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent)
                            ),
                            start = Offset(24.dp.toPx(), 1.dp.toPx()),
                            end = Offset(size.width - 24.dp.toPx(), 1.dp.toPx()),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                    .border(
                        width = 1.3.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                accentColor.copy(alpha = 0.78f),
                                p.glassSpecular,
                                accentColor.copy(alpha = 0.25f)
                            )
                        ),
                        shape = shape
                    )
                    .padding(20.dp),
                content = content
            )
        }
    }
}

// --- CORE THEME INPUTS & ANIMATED BACKDROP ---

@Composable
fun fintechTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = IndigoAccent,
    unfocusedBorderColor = LocalAppPalette.current.cardBorder,
    focusedLabelColor = IndigoAccent,
    unfocusedLabelColor = LocalAppPalette.current.textMuted,
    focusedTextColor = LocalAppPalette.current.textPrimary,
    unfocusedTextColor = LocalAppPalette.current.textPrimary,
    focusedContainerColor = LocalAppPalette.current.cardElevated.copy(alpha = 0.35f),
    unfocusedContainerColor = LocalAppPalette.current.cardElevated.copy(alpha = 0.20f),
    cursorColor = CyanHighlight
)

@Composable
fun FintechGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalAppPalette.current
    val infinite = rememberInfiniteTransition(label = "bgOrbs")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bgDrift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bgBottom)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(p.bgTop, p.bgBottom)
                    )
                )
                val orb1Center = Offset(
                    x = size.width * (0.10f + 0.14f * drift),
                    y = size.height * (0.06f + 0.05f * drift)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            IndigoAccent.copy(alpha = if (p.isDark) 0.30f else 0.12f),
                            Color.Transparent
                        ),
                        center = orb1Center,
                        radius = size.width * 0.90f
                    ),
                    center = orb1Center,
                    radius = size.width * 0.90f
                )
                val orb2Center = Offset(
                    x = size.width * (0.92f - 0.12f * drift),
                    y = size.height * (0.34f + 0.08f * drift)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PurpleAccent.copy(alpha = if (p.isDark) 0.25f else 0.09f),
                            Color.Transparent
                        ),
                        center = orb2Center,
                        radius = size.width * 0.85f
                    ),
                    center = orb2Center,
                    radius = size.width * 0.85f
                )
                val orb3Center = Offset(
                    x = size.width * (0.28f + 0.18f * (1f - drift)),
                    y = size.height * 0.85f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyanHighlight.copy(alpha = if (p.isDark) 0.14f else 0.06f),
                            Color.Transparent
                        ),
                        center = orb3Center,
                        radius = size.width * 0.72f
                    ),
                    center = orb3Center,
                    radius = size.width * 0.72f
                )
            },
        content = content
    )
}

// --- 3D GLASS CARD WITH SPECULAR DEPTH & MICRO-INTERACTIONS ---

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    @Suppress("UNUSED_PARAMETER") notebookRuled: Boolean = false,
    elevatedGlow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalAppPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed && onClick != null -> 0.98f
            isHovered && onClick != null -> 1.012f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "cardScale"
    )
    val glowAlpha = when {
        isHovered || isPressed -> 0.42f
        elevatedGlow -> 0.30f
        else -> 0.18f
    }

    val effectiveAccent = accentColor ?: IndigoAccent
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            if (accentColor != null) accentColor.copy(alpha = 0.65f) else p.glassSpecular,
            p.cardBorder,
            if (accentColor != null) accentColor.copy(alpha = 0.22f) else p.cardBorder.copy(alpha = 0.25f)
        )
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (elevatedGlow || isHovered) 18.dp else 10.dp,
                shape = shape,
                ambientColor = effectiveAccent.copy(alpha = glowAlpha),
                spotColor = effectiveAccent.copy(alpha = glowAlpha)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (accentColor != null && elevatedGlow) {
                            accentColor.copy(alpha = if (p.isDark) 0.22f else 0.10f)
                        } else {
                            p.cardTop
                        },
                        p.cardBottom
                    )
                )
            )
            .drawBehind {
                // Top-right 3D radial sheen
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            effectiveAccent.copy(alpha = if (p.isDark) glowAlpha * 0.45f else glowAlpha * 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, 0f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.92f, 0f),
                    radius = size.width * 0.65f
                )
                // Crisp top edge specular highlight for Apple Vision / Revolut glass depth
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, p.glassSpecular, Color.Transparent)
                    ),
                    start = Offset(16.dp.toPx(), 1.dp.toPx()),
                    end = Offset(size.width - 16.dp.toPx(), 1.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
            .border(1.1.dp, borderBrush, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = effectiveAccent),
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun StaggeredSection(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(340, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it / 10 },
        modifier = modifier
    ) {
        content()
    }
}

// --- SHARED FINTECH PERIOD SELECTOR (IDENTICAL STYLE ACROSS DASHBOARD, PRIHODI, RASHODI, USTEDJENO) ---

@Composable
fun FintechPeriodSelectorCard(
    scope: DashboardScope,
    selectedYear: Int,
    selectedMonth: Int,
    availableYears: List<Int>,
    accentColor: Color = IndigoAccent,
    onSelectScope: (DashboardScope) -> Unit,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    var showModeMenu by remember { mutableStateOf(false) }
    var showYearMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }

    GlassCard(
        accentColor = accentColor,
        elevatedGlow = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (scope == DashboardScope.GODISNJI) "GODIŠNJI PREGLED" else "MESEČNI PREGLED",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (scope == DashboardScope.GODISNJI) {
                        "01.01.$selectedYear. – 31.12.$selectedYear."
                    } else {
                        "${FinanceFormatter.monthName(selectedMonth)} $selectedYear."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (scope == DashboardScope.GODISNJI) "$selectedYear." else FinanceFormatter.monthShort(selectedMonth),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // VIEW MODE DROPDOWN
            Box(modifier = Modifier.weight(1f)) {
                GlassDropdownTrigger(
                    label = "PRIKAZ",
                    value = if (scope == DashboardScope.GODISNJI) "Godišnji" else "Mesečni",
                    accentColor = accentColor,
                    onClick = { showModeMenu = true },
                    modifier = Modifier.testTag("period_view_mode_dropdown")
                )
                DropdownMenu(
                    expanded = showModeMenu,
                    onDismissRequest = { showModeMenu = false },
                    modifier = Modifier.background(p.modalBgTop)
                ) {
                    DropdownMenuItem(
                        text = { Text("Mesečni", color = p.textPrimary, fontWeight = FontWeight.SemiBold) },
                        onClick = {
                            onSelectScope(DashboardScope.MESECNI)
                            showModeMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Godišnji", color = p.textPrimary, fontWeight = FontWeight.SemiBold) },
                        onClick = {
                            onSelectScope(DashboardScope.GODISNJI)
                            showModeMenu = false
                        }
                    )
                }
            }

            // MONTH DROPDOWN (only when Monthly)
            if (scope == DashboardScope.MESECNI) {
                Box(modifier = Modifier.weight(1f)) {
                    GlassDropdownTrigger(
                        label = "MESEC",
                        value = FinanceFormatter.monthName(selectedMonth),
                        accentColor = accentColor,
                        onClick = { showMonthMenu = true },
                        modifier = Modifier.testTag("period_month_dropdown")
                    )
                    DropdownMenu(
                        expanded = showMonthMenu,
                        onDismissRequest = { showMonthMenu = false },
                        modifier = Modifier.background(p.modalBgTop)
                    ) {
                        (1..12).forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = FinanceFormatter.monthName(m),
                                        color = if (m == selectedMonth) accentColor else p.textPrimary,
                                        fontWeight = if (m == selectedMonth) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onSelectMonth(m)
                                    showMonthMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // YEAR DROPDOWN
            Box(modifier = Modifier.weight(if (scope == DashboardScope.MESECNI) 0.85f else 1f)) {
                GlassDropdownTrigger(
                    label = "GODINA",
                    value = "$selectedYear.",
                    accentColor = accentColor,
                    onClick = { showYearMenu = true },
                    modifier = Modifier.testTag("period_year_dropdown")
                )
                DropdownMenu(
                    expanded = showYearMenu,
                    onDismissRequest = { showYearMenu = false },
                    modifier = Modifier.background(p.modalBgTop)
                ) {
                    availableYears.forEach { yr ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "$yr. godina",
                                    color = if (yr == selectedYear) accentColor else p.textPrimary,
                                    fontWeight = if (yr == selectedYear) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                onSelectYear(yr)
                                showYearMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassDropdownTrigger(
    label: String,
    value: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.cardElevated.copy(alpha = if (p.isDark) 0.65f else 0.82f))
            .border(1.dp, accentColor.copy(alpha = 0.38f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = p.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = label,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
    }
}

// --- SWIPE DISCOVERABILITY HINT ---

@Composable
fun HorizontalSwipeHint(
    text: String = "Prevuci horizontalno za više opcija",
    accentColor: Color = CyanHighlight,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val infinite = rememberInfiniteTransition(label = "swipeHint")
    val arrowShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrowShift"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.50f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swipeGlow"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = if (p.isDark) 0.12f else 0.08f))
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.SwipeRight,
            contentDescription = null,
            tint = accentColor.copy(alpha = glowAlpha),
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = p.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = accentColor.copy(alpha = glowAlpha),
            modifier = Modifier
                .size(16.dp)
                .offset(x = arrowShift.dp)
        )
    }
}

// --- HEADERS, TYPOGRAPHY & BADGES ---

@Composable
fun NotebookChapterHeader(
    chapterLabel: String,
    title: String,
    trailingSummary: String,
    accentColor: Color = IndigoAccent,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, shape, ambientColor = accentColor.copy(alpha = 0.22f))
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accentColor.copy(alpha = if (p.isDark) 0.20f else 0.12f),
                        p.cardBottom
                    )
                )
            )
            .border(1.dp, accentColor.copy(alpha = 0.36f), shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = chapterLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = p.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = trailingSummary,
            style = MaterialTheme.typography.labelLarge,
            color = accentColor,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun MonoAmountText(
    text: String,
    color: Color? = null,
    fontSize: Int = 20,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier
) {
    val ink = color ?: LocalAppPalette.current.textPrimary
    Text(
        text = text,
        color = ink,
        style = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize.sp,
            letterSpacing = (-0.6).sp
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun TrendPill(
    trendPct: Double,
    invertPositiveMeaning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val isUp = trendPct >= 0.0
    val isGood = if (invertPositiveMeaning) !isUp else isUp
    val pillColor = if (isGood) p.income else p.expense
    val icon = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown
    val formatted = "${if (isUp) "+" else "-"}${abs(trendPct).toInt()}%"

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(pillColor.copy(alpha = 0.18f))
            .border(1.dp, pillColor.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = pillColor,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = formatted,
            color = pillColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val p = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(p.cardTop)
                        .border(1.dp, p.cardBorder, CircleShape)
                        .testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Nazad",
                        tint = p.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = p.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.42f))
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String = "Još nema unetih podataka",
    message: String = "Počni unos svojih finansija da bi video analitiku i preglede.",
    accentColor: Color = IndigoAccent,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = accentColor,
        elevatedGlow = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(accentColor.copy(alpha = 0.28f), PurpleAccent.copy(alpha = 0.18f))
                        )
                    )
                    .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = p.textPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = p.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

// --- BRAND LOGO & ANIMATED STARTUP SPLASH SCREEN ---

@Composable
fun RiALogoMark(
    size: Dp = 76.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "riaLogoPulse")
    val ringAlpha by if (animated) {
        infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ringAlpha"
        )
    } else {
        remember { mutableStateOf(0.85f) }
    }
    val orbitAngle by if (animated) {
        infinite.animateFloat(
            initialValue = -60f,
            targetValue = 300f,
            animationSpec = infiniteRepeatable(
                animation = tween(3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbitAngle"
        )
    } else {
        remember { mutableStateOf(-45f) }
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (animated) 22.dp else 10.dp,
                shape = RoundedCornerShape(size * 0.28f),
                ambientColor = CyanHighlight.copy(alpha = 0.45f),
                spotColor = IndigoAccent.copy(alpha = 0.65f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(IndigoAccent, PurpleAccent, Color(0xFF4338CA))
                ),
                cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(w * 0.3f, h * 0.2f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.3f, h * 0.2f),
                radius = w * 0.65f
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(CyanHighlight.copy(alpha = ringAlpha), Color.White.copy(alpha = 0.32f))
                ),
                style = Stroke(width = (w * 0.045f).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
            )
            drawArc(
                color = CyanHighlight.copy(alpha = 0.55f),
                startAngle = orbitAngle,
                sweepAngle = 115f,
                useCenter = false,
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round),
                topLeft = Offset(w * 0.14f, h * 0.14f),
                size = Size(w * 0.72f, h * 0.72f)
            )
        }
        Text(
            text = "RiA",
            style = TextStyle(
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.34f).sp,
                letterSpacing = (-0.5).sp
            ),
            color = Color.White
        )
    }
}

@Composable
fun RiaSplashScreen(
    onFinished: () -> Unit
) {
    val p = LocalAppPalette.current
    var showLogo by remember { mutableStateOf(false) }
    var showTitlePanel by remember { mutableStateOf(false) }
    var showStatusPanel by remember { mutableStateOf(false) }
    var progressTarget by remember { mutableStateOf(0f) }

    val logoAlpha by animateFloatAsState(
        targetValue = if (showLogo) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "splashLogoAlpha"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (showLogo) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "splashLogoScale"
    )
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "splashProgress"
    )

    LaunchedEffect(Unit) {
        showLogo = true
        delay(220L)
        showTitlePanel = true
        delay(240L)
        showStatusPanel = true
        progressTarget = 1f
        delay(1050L)
        onFinished()
    }

    FintechGradientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.testTag("ria_splash_screen")
            ) {
                RiALogoMark(
                    size = 112.dp,
                    animated = true,
                    modifier = Modifier
                        .alpha(logoAlpha)
                        .scale(logoScale)
                )

                AnimatedVisibility(
                    visible = showTitlePanel,
                    enter = fadeIn(tween(420)) + scaleIn(initialScale = 0.94f) + slideInVertically { it / 5 }
                ) {
                    GlassCard(
                        accentColor = IndigoAccent,
                        elevatedGlow = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "RiA - MASTER BUDGET",
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Pametno upravljanje ličnim finansijama",
                                style = MaterialTheme.typography.bodyLarge,
                                color = CyanHighlight,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showStatusPanel,
                    enter = fadeIn(tween(380)) + slideInVertically { it / 4 }
                ) {
                    GlassCard(
                        accentColor = PurpleAccent,
                        contentPadding = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Učitavanje finansijskog sistema...",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.textSecondary
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanHighlight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(p.cardBorder.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(IndigoAccent, CyanHighlight)))
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- CALENDAR DATE PICKER & EXPANDABLE GLASS GROUPS ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    selectedDateIso: String?,
    onDateSelected: (String) -> Unit,
    accentColor: Color = IndigoAccent,
    allowClear: Boolean = false,
    onClear: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    var showPicker by remember { mutableStateOf(false) }
    val displayText = if (!selectedDateIso.isNullOrBlank()) {
        FinanceFormatter.formatDateSr(selectedDateIso)
    } else {
        "Izaberi datum u kalendaru"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.cardElevated.copy(alpha = 0.72f))
            .border(1.1.dp, accentColor.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
            .clickable { showPicker = true }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = label,
                    tint = accentColor
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selectedDateIso.isNullOrBlank()) p.textMuted else p.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        if (allowClear && !selectedDateIso.isNullOrBlank() && onClear != null) {
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Očisti datum", tint = p.textMuted)
            }
        }
    }

    if (showPicker) {
        RegisterModalFocus()
        val initialMillis = remember(selectedDateIso) {
            FinanceFormatter.isoToUtcMillis(selectedDateIso ?: FinanceFormatter.todayIso())
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(FinanceFormatter.utcMillisToIso(millis))
                        }
                        showPicker = false
                    }
                ) {
                    Text("Potvrdi", color = accentColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Otkaži", color = p.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun ExpandableGroupCard(
    title: String,
    subtitle: String,
    totalText: String,
    accentColor: Color,
    initiallyExpanded: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalAppPalette.current
    var expanded by remember(title) { mutableStateOf(initiallyExpanded) }
    GlassCard(
        accentColor = accentColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = p.textPrimary, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(totalText, style = MaterialTheme.typography.labelLarge, color = accentColor, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Skupi" else "Proširi",
                    tint = p.textSecondary
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(260)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        }
    }
}
