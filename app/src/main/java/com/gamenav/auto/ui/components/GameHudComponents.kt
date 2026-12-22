package com.gamenav.auto.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.ForkLeft
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.RampLeft
import androidx.compose.material.icons.rounded.RampRight
import androidx.compose.material.icons.rounded.RoundaboutLeft
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSharpLeft
import androidx.compose.material.icons.rounded.TurnSharpRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.model.LaneDirection
import com.gamenav.auto.core.model.LaneInfo
import com.gamenav.auto.core.model.ManeuverType
import com.gamenav.auto.core.model.RouteStep
import com.gamenav.auto.core.theme.MapTheme

fun maneuverIcon(type: ManeuverType): ImageVector = when (type) {
    ManeuverType.DEPART -> Icons.Rounded.DirectionsCar
    ManeuverType.STRAIGHT -> Icons.Rounded.ArrowUpward
    ManeuverType.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    ManeuverType.LEFT -> Icons.Rounded.TurnLeft
    ManeuverType.SHARP_LEFT -> Icons.Rounded.TurnSharpLeft
    ManeuverType.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    ManeuverType.RIGHT -> Icons.Rounded.TurnRight
    ManeuverType.SHARP_RIGHT -> Icons.Rounded.TurnSharpRight
    ManeuverType.UTURN -> Icons.Rounded.UTurnLeft
    ManeuverType.MERGE_LEFT, ManeuverType.MERGE_RIGHT -> Icons.AutoMirrored.Rounded.MergeType
    ManeuverType.RAMP_LEFT -> Icons.Rounded.RampLeft
    ManeuverType.RAMP_RIGHT -> Icons.Rounded.RampRight
    ManeuverType.FORK_LEFT -> Icons.Rounded.ForkLeft
    ManeuverType.FORK_RIGHT -> Icons.Rounded.ForkRight
    ManeuverType.ROUNDABOUT -> Icons.Rounded.RoundaboutLeft
    ManeuverType.ARRIVE -> Icons.Rounded.Flag
}

private fun laneDirectionIcon(dir: LaneDirection): ImageVector = when (dir) {
    LaneDirection.SHARP_LEFT -> Icons.Rounded.TurnSharpLeft
    LaneDirection.LEFT -> Icons.Rounded.TurnLeft
    LaneDirection.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    LaneDirection.STRAIGHT -> Icons.Rounded.ArrowUpward
    LaneDirection.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    LaneDirection.RIGHT -> Icons.Rounded.TurnRight
    LaneDirection.SHARP_RIGHT -> Icons.Rounded.TurnSharpRight
    LaneDirection.UTURN -> Icons.Rounded.UTurnLeft
}

@Composable
fun NavigationManeuverBanner(
    currentStep: RouteStep,
    nextStep: RouteStep?,
    distanceToTurnMeters: Double,
    unit: DistanceUnit,
    isRerouting: Boolean,
    theme: MapTheme,
    modifier: Modifier = Modifier
) {
    val cardColor = Color(theme.hudCardHex).copy(alpha = 0.96f)
    val accent = Color(theme.hudAccentHex)
    val secondary = Color(theme.hudSecondaryHex)
    val hasLanes = currentStep.lanes.isNotEmpty() && !isRerouting
    val hasSubStrip = (nextStep != null && !isRerouting) || hasLanes

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (hasSubStrip) 4.dp else 20.dp,
                bottomEnd = if (hasSubStrip) 4.dp else 20.dp
            ),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.75f)),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.22f))
                ) {
                    Icon(
                        imageVector = maneuverIcon(currentStep.maneuverType),
                        contentDescription = currentStep.instruction,
                        tint = secondary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRerouting) "Rerouting..." else GeoMath.formatDistance(distanceToTurnMeters, unit),
                        color = secondary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = currentStep.instruction,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Google Maps-style Lane Guidance strip + "Then" upcoming maneuver pill
        if (hasSubStrip) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 12.dp, top = 2.dp)
            ) {
                if (hasLanes) {
                    LaneGuidanceStrip(
                        lanes = currentStep.lanes,
                        theme = theme
                    )
                }
                if (nextStep != null && !isRerouting) {
                    Surface(
                        color = Color(theme.hudSurfaceHex).copy(alpha = 0.94f),
                        shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Then",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = maneuverIcon(nextStep.maneuverType),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = nextStep.roadName,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LaneGuidanceStrip(
    lanes: List<LaneInfo>,
    theme: MapTheme,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(theme.hudSurfaceHex).copy(alpha = 0.96f),
        shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
        border = BorderStroke(1.dp, Color(theme.hudAccentHex).copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            lanes.take(6).forEach { lane ->
                val primaryDir = lane.directions.firstOrNull() ?: LaneDirection.STRAIGHT
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (lane.isValid) Color(theme.hudSecondaryHex).copy(alpha = 0.22f)
                            else Color.Transparent
                        )
                ) {
                    Icon(
                        imageVector = laneDirectionIcon(primaryDir),
                        contentDescription = null,
                        tint = if (lane.isValid) Color(theme.hudSecondaryHex) else Color.White.copy(alpha = 0.30f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Authentic Google Maps-style Road Speed Limit sign:
 * - US MUTCD white rectangular "SPEED LIMIT" sign with crisp black border in Imperial (MPH) mode
 * - European circular white sign with bold red outer ring in Metric (KM/H) mode
 */
@Composable
fun SpeedLimitSign(
    limitValue: Int,
    unit: DistanceUnit,
    isEstimated: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (unit == DistanceUnit.IMPERIAL) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(2.5.dp, Color(0xFF14161A)),
            shadowElevation = 8.dp,
            modifier = modifier.width(56.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 5.dp)
                    .border(1.dp, Color(0xFF14161A), RoundedCornerShape(6.dp))
                    .padding(horizontal = 3.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "SPEED",
                    color = Color(0xFF14161A),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 9.sp,
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = "LIMIT",
                    color = Color(0xFF14161A),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 9.sp,
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = limitValue.toString(),
                    color = Color(0xFF14161A),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 25.sp
                )
                if (isEstimated) {
                    Text(
                        text = "EST",
                        color = Color(0xFF5A6270),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 8.sp
                    )
                }
            }
        }
    } else {
        Surface(
            color = Color.White,
            shape = CircleShape,
            border = BorderStroke(5.dp, Color(0xFFD92D20)),
            shadowElevation = 8.dp,
            modifier = modifier.size(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = limitValue.toString(),
                        color = Color(0xFF14161A),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 22.sp
                    )
                    if (isEstimated) {
                        Text(
                            text = "EST",
                            color = Color(0xFF5A6270),
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 8.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpeedometerBadge(
    speedValue: Int,
    unitLabel: String,
    bearingDegrees: Float,
    theme: MapTheme,
    isSpeeding: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isSpeeding) {
        Color(0xE8C62828)
    } else {
        Color(theme.hudCardHex).copy(alpha = 0.94f)
    }
    val borderColor = if (isSpeeding) {
        Color(0xFFFF8A80)
    } else {
        Color(theme.hudAccentHex).copy(alpha = 0.65f)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.8.dp, borderColor),
        shadowElevation = 8.dp,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                text = speedValue.toString(),
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 24.sp
            )
            Text(
                text = "$unitLabel • ${GeoMath.compassCardinal(bearingDegrees)}",
                color = if (isSpeeding) Color.White else Color(theme.hudSecondaryHex),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Floating Google Maps-style "Re-center" pill shown whenever the user drags the map away from their vehicle.
 */
@Composable
fun RecenterPillButton(
    onClick: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = Color(0xF5FFFFFF),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, Color(0x22000000)),
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Navigation,
                contentDescription = "Re-center on vehicle",
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Re-center",
                color = Color(0xFF141820),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Google Maps-style bottom road name pill displaying the street/highway you are currently driving on.
 */
@Composable
fun CurrentRoadNamePill(
    roadName: String,
    modifier: Modifier = Modifier
) {
    if (roadName.isBlank()) return
    Surface(
        color = Color(0xDF1B1E24),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Text(
            text = roadName,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

/**
 * Live rotating Compass button (points North as the map rotates; tap to snap North).
 */
@Composable
fun CompassActionButton(
    bearingDegrees: Double,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        shadowElevation = 6.dp,
        modifier = modifier.size(46.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    rotationZ = (-bearingDegrees).toFloat()
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = "Compass North",
                    tint = Color(0xFFEF5350),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "N",
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 8.sp
                )
            }
        }
    }
}

@Composable
fun ThemePreviewCard(
    theme: MapTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(theme.hudAccentHex)
    Surface(
        color = Color(theme.hudCardHex),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.dp,
            color = if (isSelected) accent else Color.White.copy(alpha = 0.14f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(theme.previewSwatches[0]))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .padding(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(theme.previewSwatches[1]))
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(theme.previewSwatches[2]))
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(theme.previewSwatches[3]))
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = theme.title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = accent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = theme.gameTag,
                            color = Color(theme.hudSecondaryHex),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = theme.description,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingMapActionButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color = Color.White,
    borderColor: Color = Color.White.copy(alpha = 0.16f),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
