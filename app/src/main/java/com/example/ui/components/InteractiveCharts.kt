package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CategorySlice
import com.example.domain.FinanceFormatter
import com.example.domain.MonthlyBarPoint
import com.example.domain.YearlyComparisonPoint
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.PurpleAccent

@Composable
fun IncomeVsExpenseBarChart(
    points: List<MonthlyBarPoint>,
    exchangeRate: Double,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val activeMonths = points.filter { it.incomeRsd > 0 || it.expenseRsd > 0 }
    if (activeMonths.isEmpty()) {
        Text(
            text = "Još nema unetih podataka — grafik prihoda i rashoda će se pojaviti nakon prvog unosa.",
            style = MaterialTheme.typography.bodyMedium,
            color = p.textMuted
        )
        return
    }

    var selectedIndex by remember(activeMonths) { mutableIntStateOf(activeMonths.lastIndex.coerceAtLeast(0)) }
    val anim by animateFloatAsState(targetValue = 1f, animationSpec = tween(700), label = "barAnim")
    val maxVal = remember(activeMonths) {
        activeMonths.maxOfOrNull { maxOf(it.incomeRsd, it.expenseRsd) }?.coerceAtLeast(1000.0) ?: 1000.0
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LegendDot(color = p.income, label = "Prihodi")
                Spacer(modifier = Modifier.width(14.dp))
                LegendDot(color = p.expense, label = "Rashodi")
            }
            activeMonths.getOrNull(selectedIndex)?.let { pt ->
                Text(
                    text = "${FinanceFormatter.monthName(pt.month)}: +${FinanceFormatter.formatRsd(pt.incomeRsd)} / -${FinanceFormatter.formatRsd(pt.expenseRsd)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .pointerInput(activeMonths) {
                    detectTapGestures { offset ->
                        val slotWidth = size.width.toFloat() / activeMonths.size
                        selectedIndex = (offset.x / slotWidth).toInt().coerceIn(0, activeMonths.lastIndex)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = activeMonths.size
                val slotWidth = size.width / count
                val chartHeight = size.height - 20.dp.toPx()

                for (i in 0..3) {
                    val y = chartHeight * (i / 3f)
                    drawLine(
                        color = p.divider,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                activeMonths.forEachIndexed { idx, pt ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val barW = (slotWidth * 0.26f).coerceIn(8.dp.toPx(), 18.dp.toPx())
                    val gap = 4.dp.toPx()

                    if (idx == selectedIndex) {
                        drawRoundRect(
                            color = p.cardBorder.copy(alpha = 0.25f),
                            topLeft = Offset(slotWidth * idx + 2.dp.toPx(), 0f),
                            size = Size(slotWidth - 4.dp.toPx(), chartHeight),
                            cornerRadius = CornerRadius(10.dp.toPx())
                        )
                    }

                    val incH = ((pt.incomeRsd / maxVal).toFloat() * chartHeight * anim)
                    val expH = ((pt.expenseRsd / maxVal).toFloat() * chartHeight * anim)

                    if (incH > 0f) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(p.income, IncomeGreen)),
                            topLeft = Offset(centerX - barW - gap / 2f, chartHeight - incH.coerceAtLeast(4.dp.toPx())),
                            size = Size(barW, incH.coerceAtLeast(4.dp.toPx())),
                            cornerRadius = CornerRadius(6.dp.toPx())
                        )
                    }

                    if (expH > 0f) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(p.expense, ExpenseRed)),
                            topLeft = Offset(centerX + gap / 2f, chartHeight - expH.coerceAtLeast(4.dp.toPx())),
                            size = Size(barW, expH.coerceAtLeast(4.dp.toPx())),
                            cornerRadius = CornerRadius(6.dp.toPx())
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            activeMonths.forEachIndexed { idx, pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx == selectedIndex) p.textPrimary else p.textMuted,
                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.clickable { selectedIndex = idx }
                )
            }
        }

        activeMonths.getOrNull(selectedIndex)?.let { pt ->
            Spacer(modifier = Modifier.height(10.dp))
            val net = pt.incomeRsd - pt.expenseRsd
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.cardElevated.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Bilans (${pt.label})", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                    Text(
                        text = FinanceFormatter.formatSignedRsd(net, net >= 0),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (net >= 0) p.income else p.expense
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("U EUR", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                    Text(
                        text = FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(net, exchangeRate)),
                        style = MaterialTheme.typography.labelLarge,
                        color = p.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun YearlyComparisonChart(
    years: List<YearlyComparisonPoint>,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    if (years.isEmpty()) {
        Text(
            text = "Još nema godišnjih podataka za poređenje.",
            style = MaterialTheme.typography.bodyMedium,
            color = p.textMuted
        )
        return
    }
    val displayYears = years.take(4)
    val maxVal = remember(displayYears) {
        displayYears.maxOfOrNull { maxOf(it.incomeRsd, it.expenseRsd, it.savingsRsd) }?.coerceAtLeast(1000.0) ?: 1000.0
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendDot(color = p.income, label = "Prihodi")
            LegendDot(color = p.expense, label = "Rashodi")
            LegendDot(color = p.savings, label = "Štednja")
        }
        Spacer(modifier = Modifier.height(14.dp))
        displayYears.forEach { yr ->
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "${yr.year}. godina", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                    Text(
                        text = "Za trošak: ${FinanceFormatter.formatRsd(yr.availableRsd)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.spending
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                StackedMetricBar("Prihodi", yr.incomeRsd, maxVal, p.income)
                StackedMetricBar("Rashodi", yr.expenseRsd, maxVal, p.expense)
                StackedMetricBar("Štednja", yr.savingsRsd, maxVal, p.savings)
            }
        }
    }
}

@Composable
private fun StackedMetricBar(label: String, value: Double, max: Double, color: Color) {
    val p = LocalAppPalette.current
    val ratio = (value / max).toFloat().coerceIn(0f, 1f)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = p.textMuted, modifier = Modifier.width(54.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(p.cardBorder.copy(alpha = 0.28f))
        ) {
            if (value > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceAtLeast(0.04f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = FinanceFormatter.formatRsd(value), style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
    }
}

@Composable
fun ExpenseCategoryDonutChart(
    slices: List<CategorySlice>,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val palette = listOf(IndigoAccent, p.expense, p.spending, p.debt, CyanHighlight, p.income)
    val total = slices.sumOf { it.amountRsd }
    var selectedSliceIndex by remember(slices) { mutableIntStateOf(0) }

    if (slices.isEmpty() || total <= 0.0) {
        Text(
            text = "Još nema unetih rashoda za prikaz strukture kategorija.",
            style = MaterialTheme.typography.bodyMedium,
            color = p.textMuted
        )
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(144.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 22.dp.toPx()
                var startAngle = -90f
                slices.forEachIndexed { idx, slice ->
                    val sweep = ((slice.amountRsd / total) * 360.0).toFloat().coerceAtLeast(4f)
                    val color = palette[idx % palette.size]
                    val isSelected = idx == selectedSliceIndex
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                        useCenter = false,
                        style = Stroke(width = if (isSelected) strokeWidth + 4.dp.toPx() else strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val active = slices.getOrNull(selectedSliceIndex)
                Text(
                    text = active?.category ?: "Ukupno",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${active?.percentage?.toInt() ?: 100}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slices.forEachIndexed { idx, slice ->
                val color = palette[idx % palette.size]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (idx == selectedSliceIndex) p.cardElevated.copy(alpha = 0.6f) else Color.Transparent)
                        .clickable { selectedSliceIndex = idx }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = slice.category,
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = FinanceFormatter.formatRsd(slice.amountRsd), style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
                }
            }
        }
    }
}

@Composable
fun SmoothMetricLineChart(
    points: List<Pair<String, Double>>,
    lineColor: Color,
    fillColor: Color,
    valueFormatter: (Double) -> String,
    emptyMessage: String = "Još nema unetih podataka za grafik.",
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val displayPoints = points.filter { it.second != 0.0 }
    if (displayPoints.isEmpty()) {
        Text(text = emptyMessage, style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
        return
    }

    var selectedIdx by remember(displayPoints) { mutableIntStateOf(displayPoints.lastIndex.coerceAtLeast(0)) }
    val minVal = remember(displayPoints) { displayPoints.minOfOrNull { it.second }?.coerceAtMost(0.0) ?: 0.0 }
    val maxVal = remember(displayPoints) { displayPoints.maxOfOrNull { it.second }?.coerceAtLeast(minVal + 100.0) ?: 100.0 }

    Column(modifier = modifier.fillMaxWidth()) {
        displayPoints.getOrNull(selectedIdx)?.let { sel ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = sel.first, style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                Text(text = valueFormatter(sel.second), style = MaterialTheme.typography.labelLarge, color = lineColor, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .pointerInput(displayPoints) {
                    detectTapGestures { offset ->
                        if (displayPoints.size > 1) {
                            val step = size.width.toFloat() / (displayPoints.size - 1)
                            selectedIdx = ((offset.x + step / 2f) / step).toInt().coerceIn(0, displayPoints.lastIndex)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val paddingV = 14.dp.toPx()
                val usableH = size.height - paddingV * 2
                val range = (maxVal - minVal).coerceAtLeast(1.0)

                val coords = displayPoints.mapIndexed { idx, pair ->
                    val x = if (displayPoints.size == 1) size.width / 2f else (size.width / (displayPoints.size - 1)) * idx
                    val norm = ((pair.second - minVal) / range).toFloat()
                    val y = paddingV + usableH * (1f - norm)
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            val prev = coords[i - 1]
                            val curr = coords[i]
                            val ctrlX = (prev.x + curr.x) / 2f
                            cubicTo(ctrlX, prev.y, ctrlX, curr.y, curr.x, curr.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, size.height)
                        lineTo(coords.first().x, size.height)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(listOf(fillColor.copy(alpha = 0.35f), Color.Transparent))
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                coords.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = if (idx == selectedIdx) PurpleAccent else lineColor,
                        radius = if (idx == selectedIdx) 5.5.dp.toPx() else 3.5.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            displayPoints.forEachIndexed { idx, pair ->
                Text(
                    text = pair.first,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx == selectedIdx) p.textPrimary else p.textMuted
                )
            }
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    val p = LocalAppPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
    }
}
