package com.fitpilot.fitness.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitpilot.fitness.domain.BodyZone
import com.fitpilot.fitness.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyMapSelector(
    selectedZone: BodyZone,
    selectedSide: String,
    activeZoneIds: Set<String>,
    isFa: Boolean,
    onSelectSide: (String) -> Unit,
    onSelectZone: (BodyZone) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedSide == "FRONT",
                onClick = { onSelectSide("FRONT") },
                label = { Text(if (isFa) "نمای جلو" else "Front Body") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = selectedSide == "BACK",
                onClick = { onSelectSide("BACK") },
                label = { Text(if (isFa) "نمای پشت" else "Back Body") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Interactive visual body silhouette with zone markers
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceBlueTint)
                .border(1.dp, BorderBlueTint, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val h = size.height
                // Silhouette
                drawCircle(color = PrimaryBlueSoft, radius = h * 0.09f, center = Offset(cx, h * 0.16f))
                drawLine(PrimaryBlueSoft, Offset(cx, h * 0.25f), Offset(cx, h * 0.56f), strokeWidth = 42f)
                drawLine(PrimaryBlueSoft, Offset(cx - 50f, h * 0.30f), Offset(cx + 50f, h * 0.30f), strokeWidth = 22f)
                drawLine(PrimaryBlueSoft, Offset(cx - 22f, h * 0.56f), Offset(cx - 26f, h * 0.90f), strokeWidth = 18f)
                drawLine(PrimaryBlueSoft, Offset(cx + 22f, h * 0.56f), Offset(cx + 26f, h * 0.90f), strokeWidth = 18f)

                // Highlight selected zone marker
                val marker = when (selectedZone) {
                    BodyZone.NECK -> Offset(cx, h * 0.25f)
                    BodyZone.SHOULDERS -> Offset(cx + 42f, h * 0.30f)
                    BodyZone.CHEST, BodyZone.UPPER_BACK -> Offset(cx, h * 0.36f)
                    BodyZone.CORE, BodyZone.LOWER_BACK -> Offset(cx, h * 0.48f)
                    BodyZone.WRISTS -> Offset(cx - 56f, h * 0.48f)
                    BodyZone.HIPS -> Offset(cx, h * 0.57f)
                    BodyZone.KNEES -> Offset(cx + 24f, h * 0.74f)
                    BodyZone.ANKLES -> Offset(cx - 26f, h * 0.89f)
                }
                drawCircle(color = OrangeWarning.copy(alpha = 0.35f), radius = 26f, center = marker)
                drawCircle(color = OrangeWarning, radius = 12f, center = marker)
            }
            Text(
                text = if (selectedSide == "FRONT") {
                    if (isFa) "نمای روبه‌رو" else "Front View"
                } else {
                    if (isFa) "نمای پشت" else "Back View"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MutedNavyText,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        val visibleZones = BodyZone.entries.filter { it.side == "BOTH" || it.side == selectedSide }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleZones.forEach { zone ->
                val isSelected = zone == selectedZone
                val hasActivePain = zone.id in activeZoneIds
                Surface(
                    color = when {
                        isSelected -> PrimaryBlue
                        hasActivePain -> OrangeWarningSoft
                        else -> SurfaceWhite
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            1.dp,
                            if (hasActivePain && !isSelected) OrangeWarning else BorderBlueTint,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectZone(zone) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isFa) zone.titleFa else zone.titleEn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isSelected -> Color.White
                                hasActivePain -> OrangeWarning
                                else -> DarkNavyText
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
