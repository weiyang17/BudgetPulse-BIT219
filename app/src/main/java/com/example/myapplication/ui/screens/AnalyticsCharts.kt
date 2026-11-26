package com.example.myapplication.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.ui.theme.LocalBudgetPulseColors
import com.example.myapplication.ui.util.categoryIconAndDescription
import com.example.myapplication.ui.viewmodel.CategoryBreakdown
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

enum class AnalyticsOverviewMode(
    val pillLabel: String,
    val menuLabel: String,
    val centerLabel: String,
    val isIncome: Boolean,
) {
    EXPENSE(
        pillLabel = "EXPENSE OVERVIEW",
        menuLabel = "Expense Overview",
        centerLabel = "Expenses",
        isIncome = false,
    ),
    INCOME(
        pillLabel = "INCOME OVERVIEW",
        menuLabel = "Income Overview",
        centerLabel = "Income",
        isIncome = true,
    ),
    BUDGET(
        pillLabel = "BUDGET OVERVIEW",
        menuLabel = "Budget Overview",
        centerLabel = "Budget",
        isIncome = false,
    ),
}

// Distinct, consistent category palette with strong legibility on Light & Dark themes
private val ColorFoodDining = Color(0xFFF57C00)
private val ColorTransport = Color(0xFF1E88E5)
private val ColorBillsUtilities = Color(0xFFE53935)
private val ColorShopping = Color(0xFF8E24AA)
private val ColorEntertainment = Color(0xFFD81B60)
private val ColorEducation = Color(0xFF3949AB)

private val ColorSalary = Color(0xFF2E7D32)
private val ColorAllowance = Color(0xFF00897B)
private val ColorFreelance = Color(0xFF0288D1)
private val ColorInvestment = Color(0xFFD97706)

private val ColorOtherDefault = Color(0xFF546E7A)

private val CustomOtherPalette = listOf(
    Color(0xFF546E7A), // Blue Grey
    Color(0xFF6D4C41), // Warm Brown
    Color(0xFF7CB342), // Olive Green
    Color(0xFFFF5722), // Deep Orange
    Color(0xFF5E35B1), // Deep Purple
    Color(0xFF00ACC1), // Cyan
)

/**
 * Returns a consistent, distinct color for each fixed BudgetPulse category as well as
 * custom "Other: ..." labels.
 */
fun analyticsCategoryColor(category: String): Color {
    val normalized = category.trim().lowercase(Locale.getDefault())
    val otherPrefix = TransactionEntity.CATEGORY_OTHER_PREFIX.lowercase(Locale.getDefault())

    return when {
        normalized == "food & dining" || normalized == "food" ||
            normalized == "groceries" || normalized == "dining" -> ColorFoodDining

        normalized == "transport" || normalized == "travel" ||
            normalized == "commute" -> ColorTransport

        normalized == "bills & utilities" || normalized == "bills" ||
            normalized == "utilities" || normalized == "housing" ||
            normalized == "rent" || normalized == "home" -> ColorBillsUtilities

        normalized == "shopping" -> ColorShopping
        normalized == "entertainment" -> ColorEntertainment
        normalized == "education" -> ColorEducation

        normalized == "salary" || normalized == "paycheck" -> ColorSalary
        normalized == "allowance" -> ColorAllowance
        normalized == "freelance" || normalized == "work" ||
            normalized == "business" -> ColorFreelance
        normalized == "investment" -> ColorInvestment

        normalized == "other" || normalized.isEmpty() -> ColorOtherDefault
        normalized.startsWith(otherPrefix) -> {
            val customLabel = normalized.removePrefix(otherPrefix).trim()
            if (customLabel.isEmpty()) {
                ColorOtherDefault
            } else {
                val index = abs(customLabel.hashCode()) % CustomOtherPalette.size
                CustomOtherPalette[index]
            }
        }

        else -> {
            val index = abs(normalized.hashCode()) % CustomOtherPalette.size
            CustomOtherPalette[index]
        }
    }
}

/**
 * Formats currency tightly for analytics headers and breakdown rows (e.g., RM1,179.48, -RM800.00, +RM3,000.00).
 */
fun formatAnalyticsCurrency(
    amount: Double,
    currencySymbol: String,
    showSign: Boolean = false,
    isIncome: Boolean = true,
): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val formattedNumber = formatter.format(abs(amount))
    val sign = when {
        showSign -> if (isIncome) "+" else "-"
        amount < 0.0 -> "-"
        else -> ""
    }
    return "$sign$currencySymbol$formattedNumber"
}

/**
 * Formats exact category percentage with two decimals (e.g., 67.83%).
 */
fun formatExactPercentage(
    amount: Double,
    totalAmount: Double,
    fallbackRatio: Float,
): String {
    val percentage = if (totalAmount > 0.0) {
        (amount / totalAmount) * 100.0
    } else {
        fallbackRatio.toDouble() * 100.0
    }
    return String.format(Locale.US, "%.2f%%", percentage.coerceIn(0.0, 100.0))
}

@Composable
fun DonutChartWithLegendCard(
    breakdowns: List<CategoryBreakdown>,
    totalAmount: Double,
    overviewMode: AnalyticsOverviewMode,
    currencySymbol: String,
    animationKey: Any,
    modifier: Modifier = Modifier,
    donutDiameter: Dp = 152.dp,
    strokeWidth: Dp = 22.dp,
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AnimatedDonutChart(
                breakdowns = breakdowns,
                totalAmount = totalAmount,
                centerLabel = overviewMode.centerLabel,
                currencySymbol = currencySymbol,
                animationKey = animationKey,
                donutDiameter = donutDiameter,
                strokeWidth = strokeWidth,
            )

            DonutLegendColumn(
                breakdowns = breakdowns,
                totalAmount = totalAmount,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AnimatedDonutChart(
    breakdowns: List<CategoryBreakdown>,
    totalAmount: Double,
    centerLabel: String,
    currencySymbol: String,
    animationKey: Any,
    donutDiameter: Dp,
    strokeWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val isInspectionMode = LocalInspectionMode.current

    val animatedSweeps = key(animationKey) {
        var hasEntered by remember { mutableStateOf(isInspectionMode) }
        LaunchedEffect(Unit) {
            hasEntered = true
        }
        breakdowns.map { breakdown ->
            key(breakdown.category) {
                val exactFraction = if (totalAmount > 0.0) {
                    (breakdown.amount / totalAmount).toFloat().coerceIn(0f, 1f)
                } else {
                    breakdown.ratio.coerceIn(0f, 1f)
                }
                val sweep by animateFloatAsState(
                    targetValue = if (hasEntered) exactFraction * 360f else 0f,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    label = "donutSliceSweep_${breakdown.category}",
                )
                sweep
            }
        }
    }

    val sliceColors = remember(breakdowns) {
        breakdowns.map { analyticsCategoryColor(it.category) }
    }

    val innerContentMaxWidth = (donutDiameter - (strokeWidth * 2) - 12.dp).coerceAtLeast(64.dp)

    Box(
        modifier = modifier.size(donutDiameter),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(donutDiameter)) {
            val strokePx = strokeWidth.toPx()
            val arcDiameter = size.minDimension - strokePx
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            val arcSize = Size(arcDiameter, arcDiameter)

            // Base track ring
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            val sliceCount = animatedSweeps.size
            val separatorDegrees = if (sliceCount > 1) 1.6f else 0f
            var currentStartAngle = -90f

            animatedSweeps.forEachIndexed { index, rawSweep ->
                if (rawSweep > 0.05f) {
                    val effectiveGap = if (rawSweep > separatorDegrees * 2f) separatorDegrees else 0f
                    val drawSweep = (rawSweep - effectiveGap).coerceAtLeast(0.4f)
                    drawArc(
                        color = sliceColors[index],
                        startAngle = currentStartAngle + effectiveGap / 2f,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = strokePx,
                            cap = if (sliceCount == 1) StrokeCap.Round else StrokeCap.Butt,
                        ),
                    )
                    currentStartAngle += rawSweep
                }
            }
        }

        Column(
            modifier = Modifier.widthIn(max = innerContentMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = formatAnalyticsCurrency(totalAmount, currencySymbol),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DonutLegendColumn(
    breakdowns: List<CategoryBreakdown>,
    totalAmount: Double,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        breakdowns.forEach { breakdown ->
            val sliceColor = analyticsCategoryColor(breakdown.category)
            val pct = if (totalAmount > 0.0) {
                (breakdown.amount / totalAmount) * 100.0
            } else {
                breakdown.ratio.toDouble() * 100.0
            }
            val compactPct = String.format(Locale.US, "%.1f%%", pct.coerceIn(0.0, 100.0))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(sliceColor),
                )
                Text(
                    text = breakdown.category,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = compactPct,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun CategoryBreakdownRow(
    breakdown: CategoryBreakdown,
    totalAmount: Double,
    isIncome: Boolean,
    currencySymbol: String,
    animationKey: Any,
    modifier: Modifier = Modifier,
) {
    val semanticColors = LocalBudgetPulseColors.current
    val categoryColor = analyticsCategoryColor(breakdown.category)
    val (categoryIcon, iconDescription) = categoryIconAndDescription(
        category = breakdown.category,
        isIncome = isIncome,
    )
    val amountColor = if (isIncome) semanticColors.income else semanticColors.expense
    val formattedAmount = formatAnalyticsCurrency(
        amount = breakdown.amount,
        currencySymbol = currencySymbol,
        showSign = true,
        isIncome = isIncome,
    )
    val formattedPercent = formatExactPercentage(
        amount = breakdown.amount,
        totalAmount = totalAmount,
        fallbackRatio = breakdown.ratio,
    )

    val exactRatio = if (totalAmount > 0.0) {
        (breakdown.amount / totalAmount).toFloat().coerceIn(0f, 1f)
    } else {
        breakdown.ratio.coerceIn(0f, 1f)
    }
    val isInspectionMode = LocalInspectionMode.current

    val animatedProgress = key(animationKey, breakdown.category) {
        var hasEntered by remember { mutableStateOf(isInspectionMode) }
        LaunchedEffect(Unit) {
            hasEntered = true
        }
        val progress by animateFloatAsState(
            targetValue = if (hasEntered) exactRatio else 0f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
            label = "categoryBarProgress_${breakdown.category}",
        )
        progress
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(categoryColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = categoryIcon,
                contentDescription = iconDescription,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = breakdown.category,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = amountColor,
                    maxLines = 1,
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = formattedPercent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.widthIn(min = 52.dp),
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = categoryColor,
                trackColor = categoryColor.copy(alpha = 0.16f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
    }
}
