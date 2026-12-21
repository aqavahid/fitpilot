package com.fitpilot.fitness.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitpilot.fitness.ui.theme.*

@Composable
fun SimpleLineTrendChart(
    values: List<Float>,
    emptyText: String,
    unitSuffix: String = "kg",
    lineColor: Color = PrimaryBlue,
    modifier: Modifier = Modifier
) {
    if (values.isEmpty()) {
        Surface(
            color = SurfaceBlueTint,
            shape = RoundedCornerShape(14.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MutedNavyText,
                modifier = Modifier.padding(14.dp)
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val latest = values.last()
            val first = values.first()
            val delta = latest - first
            Surface(color = PrimaryBlueSoft, shape = RoundedCornerShape(10.dp)) {
                Text(
                    text = "${"%.1f".format(latest)} $unitSuffix",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryBlue,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            if (values.size > 1) {
                val sign = if (delta > 0f) "+" else ""
                Text(
                    text = "$sign${"%.1f".format(delta)} $unitSuffix",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedNavyText
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val minVal = (values.minOrNull() ?: 0f) - 1f
            val maxVal = (values.maxOrNull() ?: 1f) + 1f
            val range = (maxVal - minVal).coerceAtLeast(1f)
            val count = values.size

            // Soft dashed grid
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            for (i in 0..2) {
                val gy = size.height * i / 2f
                drawLine(
                    color = BorderBlueTint,
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 2f,
                    pathEffect = dash
                )
            }

            if (count == 1) {
                val pt = Offset(size.width / 2f, size.height * 0.5f)
                drawCircle(color = lineColor.copy(alpha = 0.2f), radius = 18f, center = pt)
                drawCircle(color = lineColor, radius = 9f, center = pt)
                return@Canvas
            }

            val points = values.mapIndexed { idx, v ->
                val x = (idx.toFloat() / (count - 1)) * size.width
                val y = size.height - ((v - minVal) / range) * size.height
                Offset(x, y)
            }

            val linePath = Path()
            val fillPath = Path()
            points.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    linePath.moveTo(pt.x, pt.y)
                    fillPath.moveTo(pt.x, size.height)
                    fillPath.lineTo(pt.x, pt.y)
                } else {
                    linePath.lineTo(pt.x, pt.y)
                    fillPath.lineTo(pt.x, pt.y)
                }
            }
            fillPath.lineTo(points.last().x, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
            points.forEach { pt ->
                drawCircle(color = Color.White, radius = 8f, center = pt)
                drawCircle(color = lineColor, radius = 5f, center = pt)
            }
        }
    }
}

@Composable
fun SimpleBarComparisonChart(
    labels: List<String>,
    values: List<Float>,
    barColor: Color = PrimaryBlueLight,
    goalLine: Float? = null,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(values.maxOrNull() ?: 1f, goalLine ?: 1f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            val n = values.size.coerceAtLeast(1)
            val slotW = size.width / n
            val barW = (slotW * 0.54f).coerceAtMost(42f)

            if (goalLine != null && goalLine > 0f) {
                val gy = size.height - (goalLine / maxVal) * size.height
                drawLine(
                    color = GreenSuccess.copy(alpha = 0.75f),
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }

            values.forEachIndexed { idx, v ->
                val ratio = (v / maxVal).coerceIn(0f, 1f)
                val barH = (ratio * size.height).coerceAtLeast(10f)
                val left = idx * slotW + (slotW - barW) / 2f
                val activeColor = if (goalLine != null && v >= goalLine) GreenSuccess else barColor

                // Subtle track behind bar
                drawRoundRect(
                    color = PrimaryBlueSoft.copy(alpha = 0.5f),
                    topLeft = Offset(left, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(activeColor, activeColor.copy(alpha = 0.75f))
                    ),
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            labels.forEach { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedNavyText
                )
            }
        }
    }
}

@Composable
fun MacroBreakdownBar(
    proteinG: Int,
    carbsG: Int,
    fatG: Int,
    isFa: Boolean,
    modifier: Modifier = Modifier
) {
    val total = (proteinG + carbsG + fatG).coerceAtLeast(1)
    val pWeight = (proteinG.toFloat() / total).coerceAtLeast(0.05f)
    val cWeight = (carbsG.toFloat() / total).coerceAtLeast(0.05f)
    val fWeight = (fatG.toFloat() / total).coerceAtLeast(0.05f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(8.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(modifier = Modifier.weight(pWeight).fillMaxHeight().background(PrimaryBlue))
            Box(modifier = Modifier.weight(cWeight).fillMaxHeight().background(SecondaryPurple))
            Box(modifier = Modifier.weight(fWeight).fillMaxHeight().background(OrangeWarning))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MacroLegendChip(
                label = if (isFa) "پروتئین" else "Protein",
                grams = proteinG,
                color = PrimaryBlue
            )
            MacroLegendChip(
                label = if (isFa) "کربوهیدرات" else "Carbs",
                grams = carbsG,
                color = SecondaryPurple
            )
            MacroLegendChip(
                label = if (isFa) "چربی" else "Fat",
                grams = fatG,
                color = OrangeWarning
            )
        }
    }
}

@Composable
private fun MacroLegendChip(label: String, grams: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Text(
            text = "$label: ${grams}g",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = DarkNavyText
        )
    }
}
