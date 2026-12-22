package com.gamenav.auto.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.core.model.NavigationState
import com.gamenav.auto.core.model.RouteOptions
import com.gamenav.auto.core.model.SearchPlace
import com.gamenav.auto.core.network.PlaceSearchService
import com.gamenav.auto.core.theme.MapTheme

enum class SearchTargetMode(val titleHint: String) {
    DESTINATION("Search destination, address, or POI..."),
    ADD_STOP("Search stop to add along route..."),
    SET_HOME("Search your Home address..."),
    SET_WORK("Search your Work address...")
}

@Composable
fun RoutePreviewPanel(
    navState: NavigationState,
    theme: MapTheme,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSharePlace: () -> Unit,
    onAddStopClick: () -> Unit,
    onRemoveStop: (String) -> Unit,
    onToggleRouteOption: ((RouteOptions) -> RouteOptions) -> Unit,
    onSelectAlternative: (Int) -> Unit,
    onStartLive: () -> Unit,
    onStartSimulate: () -> Unit,
    onShowSteps: () -> Unit,
    onClose: () -> Unit
) {
    val route = navState.activeRoute ?: return
    val accent = Color(theme.hudAccentHex)
    val secondary = Color(theme.hudSecondaryHex)

    Surface(
        color = Color(theme.hudCardHex).copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = route.destination.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${GeoMath.formatDuration(route.totalDurationSeconds)} (${GeoMath.formatDistance(route.totalDistanceMeters, navState.distanceUnit)}) • ETA ${GeoMath.formatEtaClock(route.totalDurationSeconds)}",
                        color = secondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Save favorite",
                        tint = if (isFavorite) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.8f)
                    )
                }
                IconButton(onClick = onSharePlace, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share place",
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            // Route Options & Multi-Stop Chips Row
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Surface(
                    onClick = onAddStopClick,
                    color = secondary.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, secondary.copy(alpha = 0.55f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLocationAlt,
                            contentDescription = "Add stop",
                            tint = secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Add Stop", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                RouteOptionChip(
                    label = "Avoid Tolls",
                    selected = navState.routeOptions.avoidTolls,
                    accent = accent,
                    onClick = { onToggleRouteOption { it.copy(avoidTolls = !it.avoidTolls) } }
                )
                RouteOptionChip(
                    label = "Avoid Highways",
                    selected = navState.routeOptions.avoidHighways,
                    accent = accent,
                    onClick = { onToggleRouteOption { it.copy(avoidHighways = !it.avoidHighways) } }
                )
                RouteOptionChip(
                    label = "Avoid Ferries",
                    selected = navState.routeOptions.avoidFerries,
                    accent = accent,
                    onClick = { onToggleRouteOption { it.copy(avoidFerries = !it.avoidFerries) } }
                )
            }

            // Active intermediate stops chips
            if (navState.waypoints.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    navState.waypoints.forEachIndexed { idx, stop ->
                        Surface(
                            color = Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}. ${stop.name}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove stop",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onRemoveStop(stop.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Alternate routes row
            if (navState.availableRoutes.size > 1) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    navState.availableRoutes.forEachIndexed { idx, alt ->
                        val selected = idx == navState.selectedRouteIndex
                        Surface(
                            onClick = { onSelectAlternative(idx) },
                            color = if (selected) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) accent else Color.White.copy(alpha = 0.14f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                                Text(
                                    text = GeoMath.formatDuration(alt.totalDurationSeconds),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${GeoMath.formatDistance(alt.totalDistanceMeters, navState.distanceUnit)} • ${alt.summary}",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onStartLive,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }

                OutlinedButton(
                    onClick = onStartSimulate,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, secondary),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Simulate", color = secondary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Surface(
                    onClick = onShowSteps,
                    color = Color.White.copy(alpha = 0.08f),
                    shape = CircleShape,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.List, contentDescription = "Steps", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteOptionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.07f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent else Color.White.copy(alpha = 0.16f)
        )
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun ActiveNavigationFooterBar(
    navState: NavigationState,
    theme: MapTheme,
    onShowSteps: () -> Unit,
    onStop: () -> Unit
) {
    val accent = Color(theme.hudAccentHex)
    val secondary = Color(theme.hudSecondaryHex)

    Surface(
        color = Color(theme.hudCardHex).copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            LinearProgressIndicator(
                progress = { navState.tripProgressFraction },
                color = secondary,
                trackColor = Color.White.copy(alpha = 0.10f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    onClick = onStop,
                    color = Color(0xFFE53935),
                    shape = CircleShape,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "End navigation", tint = Color.White)
                    }
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = GeoMath.formatDuration(navState.remainingDurationSeconds),
                            color = secondary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (navState.waypoints.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = accent.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "+${navState.waypoints.size} stop",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${GeoMath.formatDistance(navState.remainingDistanceMeters, navState.distanceUnit)} • ETA ${GeoMath.formatEtaClock(navState.remainingDurationSeconds)}",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                IconButton(onClick = onShowSteps) {
                    Icon(Icons.AutoMirrored.Rounded.List, contentDescription = "All steps", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun SearchOverlayPanel(
    targetMode: SearchTargetMode,
    query: String,
    onQueryChange: (String) -> Unit,
    onVoiceSearchClick: () -> Unit,
    results: List<SearchPlace>,
    homePlace: SearchPlace?,
    workPlace: SearchPlace?,
    favorites: List<SearchPlace>,
    recentPlaces: List<SearchPlace>,
    onClearRecents: () -> Unit,
    isSearching: Boolean,
    origin: GeoPoint,
    unit: DistanceUnit,
    theme: MapTheme,
    onSelectPlace: (SearchPlace) -> Unit,
    onSetHomeClick: () -> Unit,
    onSetWorkClick: () -> Unit,
    onClose: () -> Unit
) {
    val bg = Color(theme.hudSurfaceHex)
    val accent = Color(theme.hudAccentHex)
    val secondary = Color(theme.hudSecondaryHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(targetMode.titleHint, color = Color.White.copy(alpha = 0.55f), maxLines = 1) },
                singleLine = true,
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White)
                            }
                        }
                        IconButton(onClick = onVoiceSearchClick) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Voice search", tint = secondary)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    cursorColor = secondary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Quick nearby category chips
        val categories = PlaceSearchService.QUICK_CATEGORIES + listOf(
            "EV Charge" to "charging station",
            "Hospital" to "hospital",
            "Hotels" to "hotel"
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            categories.forEach { (label, queryTerm) ->
                Surface(
                    onClick = { onQueryChange(queryTerm) },
                    color = Color(theme.hudCardHex),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (isSearching) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                CircularProgressIndicator(color = secondary)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            if (query.isNotBlank()) {
                items(results) { place ->
                    PlaceListRow(
                        place = place,
                        origin = origin,
                        unit = unit,
                        icon = Icons.Rounded.Place,
                        theme = theme
                    ) {
                        onSelectPlace(place)
                    }
                }
            } else {
                // Home & Work quick access (when in normal destination search)
                if (targetMode == SearchTargetMode.DESTINATION) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                        ) {
                            SavedAnchorTile(
                                title = "Home",
                                subtitle = homePlace?.name ?: "Tap to set",
                                icon = Icons.Rounded.Home,
                                accent = secondary,
                                cardColor = Color(theme.hudCardHex),
                                onClick = {
                                    if (homePlace != null) onSelectPlace(homePlace) else onSetHomeClick()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SavedAnchorTile(
                                title = "Work",
                                subtitle = workPlace?.name ?: "Tap to set",
                                icon = Icons.Rounded.Work,
                                accent = accent,
                                cardColor = Color(theme.hudCardHex),
                                onClick = {
                                    if (workPlace != null) onSelectPlace(workPlace) else onSetWorkClick()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (favorites.isNotEmpty()) {
                    item {
                        Text(
                            text = "SAVED FAVORITES",
                            color = Color(0xFFFFD54F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    items(favorites) { place ->
                        PlaceListRow(
                            place = place,
                            origin = origin,
                            unit = unit,
                            icon = Icons.Rounded.Star,
                            iconTint = Color(0xFFFFD54F),
                            theme = theme
                        ) {
                            onSelectPlace(place)
                        }
                    }
                }

                if (recentPlaces.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "RECENT",
                                color = secondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Clear",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable(onClick = onClearRecents)
                            )
                        }
                    }
                    items(recentPlaces) { place ->
                        PlaceListRow(
                            place = place,
                            origin = origin,
                            unit = unit,
                            icon = Icons.Rounded.History,
                            theme = theme
                        ) {
                            onSelectPlace(place)
                        }
                    }
                }

                item {
                    Text(
                        text = "QUICK DEMO DRIVES",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
                items(PlaceSearchService.DEMO_DESTINATIONS) { demo ->
                    PlaceListRow(
                        place = demo,
                        origin = origin,
                        unit = unit,
                        icon = Icons.Rounded.Place,
                        theme = theme
                    ) {
                        onSelectPlace(demo)
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedAnchorTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    cardColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = cardColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PlaceListRow(
    place: SearchPlace,
    origin: GeoPoint,
    unit: DistanceUnit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color? = null,
    theme: MapTheme,
    onClick: () -> Unit
) {
    val dist = GeoMath.formatDistance(GeoMath.distanceMeters(origin, place.point), unit)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(theme.hudCardHex), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint ?: Color(theme.hudSecondaryHex),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = place.name,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = place.subtitle,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = dist,
            color = Color(theme.hudAccentHex),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
