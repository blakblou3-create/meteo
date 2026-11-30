package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.SavedSpot
import com.example.domain.SearchLocationResult
import com.example.domain.TempUnit
import com.example.domain.ThemePreference
import com.example.domain.WindUnit
import com.example.domain.WindUtils
import com.example.ui.MeteoUiState

@Composable
fun SpotsSettingsScreen(
    uiState: MeteoUiState,
    onSearchQueryChanged: (String) -> Unit,
    onAddSearchResult: (SearchLocationResult) -> Unit,
    onSelectSpot: (Long) -> Unit,
    onDeleteSpot: (Long) -> Unit,
    onWindUnitSelected: (WindUnit) -> Unit,
    onTempUnitSelected: (TempUnit) -> Unit,
    onThemeSelected: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = uiState.preferences

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "Spots & Réglages",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // City / Spot Search Field
            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spot_search_input"),
                    placeholder = { Text("Rechercher une ville, plage ou sommet…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Rechercher",
                        )
                    },
                    trailingIcon = {
                        if (uiState.isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChanged("") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Effacer la recherche",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                )
            }

            if (uiState.searchError != null) {
                item {
                    Text(
                        text = uiState.searchError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            if (uiState.searchResults.isNotEmpty()) {
                item {
                    Text(
                        text = "Résultats de recherche",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                items(uiState.searchResults, key = { it.id }) { result ->
                    SearchResultRow(
                        result = result,
                        onClick = { onAddSearchResult(result) },
                    )
                }
            } else if (uiState.searchQuery.trim().length >= 2 && !uiState.isSearching && uiState.searchError == null) {
                item {
                    Text(
                        text = "Aucun lieu trouvé pour « ${uiState.searchQuery} ».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Saved Spots List
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Spots enregistrés",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            items(uiState.savedSpots, key = { it.id }) { spot ->
                SavedSpotCard(
                    spot = spot,
                    isActive = spot.id == prefs.activeSpotId,
                    windUnit = prefs.windUnit,
                    tempUnit = prefs.tempUnit,
                    canDelete = uiState.savedSpots.size > 1,
                    onSelect = { onSelectSpot(spot.id) },
                    onDelete = { onDeleteSpot(spot.id) },
                )
            }

            // Settings & Units Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Préférences & Unités",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Unité de vent",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                WindUnit.entries.forEachIndexed { idx, unit ->
                                    SegmentedButton(
                                        selected = prefs.windUnit == unit,
                                        onClick = { onWindUnitSelected(unit) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = WindUnit.entries.size,
                                        ),
                                        modifier = Modifier.testTag("wind_unit_${unit.name}"),
                                    ) {
                                        Text(unit.shortUnit)
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Unité de température",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                TempUnit.entries.forEachIndexed { idx, unit ->
                                    SegmentedButton(
                                        selected = prefs.tempUnit == unit,
                                        onClick = { onTempUnitSelected(unit) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = TempUnit.entries.size,
                                        ),
                                        modifier = Modifier.testTag("temp_unit_${unit.name}"),
                                    ) {
                                        Text(unit.symbol)
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Apparence",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                ThemePreference.entries.forEachIndexed { idx, theme ->
                                    SegmentedButton(
                                        selected = prefs.themePreference == theme,
                                        onClick = { onThemeSelected(theme) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = ThemePreference.entries.size,
                                        ),
                                        modifier = Modifier.testTag("theme_pref_${theme.name}"),
                                    ) {
                                        Text(theme.label)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    result: SearchLocationResult,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("search_result_${result.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddLocationAlt,
                    contentDescription = "Ajouter ce lieu",
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = result.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val sub = listOf(result.region, result.country)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                    if (sub.isNotBlank()) {
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Text(
                text = "Ajouter",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SavedSpotCard(
    spot: SavedSpot,
    isActive: Boolean,
    windUnit: WindUnit,
    tempUnit: TempUnit,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onSelect)
            .testTag("saved_spot_${spot.id}"),
        shape = MaterialTheme.shapes.large,
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        tonalElevation = if (isActive) 3.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (spot.isCurrentLocation) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                    contentDescription = spot.name,
                    tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = spot.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Actif",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    val subtitle = if (spot.lastWindKmh != null && spot.lastTempC != null) {
                        "${WindUtils.formatTemp(spot.lastTempC, tempUnit, withUnit = true)} · Vent ${WindUtils.formatWind(spot.lastWindKmh, windUnit)}"
                    } else {
                        listOf(spot.region, spot.country).filter { it.isNotBlank() }.joinToString(", ")
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_spot_${spot.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Supprimer ${spot.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
