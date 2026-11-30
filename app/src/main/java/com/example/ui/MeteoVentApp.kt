package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.ThemePreference
import com.example.ui.screens.ForecastScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.SpotsSettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.MeteoVentTheme
import com.example.ui.theme.isAppInDarkTheme

const val ROUTE_TODAY = "today"
const val ROUTE_FORECAST = "forecast"
const val ROUTE_MAP = "map"
const val ROUTE_SPOTS = "spots"

private data class MeteoNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navItems = listOf(
    MeteoNavItem(
        route = ROUTE_TODAY,
        label = "Aujourd'hui",
        selectedIcon = Icons.Rounded.Explore,
        unselectedIcon = Icons.Outlined.Explore,
    ),
    MeteoNavItem(
        route = ROUTE_FORECAST,
        label = "7 Jours",
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
    ),
    MeteoNavItem(
        route = ROUTE_MAP,
        label = "Carte",
        selectedIcon = Icons.Rounded.Map,
        unselectedIcon = Icons.Outlined.Map,
    ),
    MeteoNavItem(
        route = ROUTE_SPOTS,
        label = "Spots",
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
    ),
)

@Composable
fun MeteoVentApp(viewModel: MeteoViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.fetchCurrentGpsLocation()
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }

    val requestLocationAction = {
        if (viewModel.hasLocationPermission()) {
            viewModel.fetchCurrentGpsLocation()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_TODAY

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isDarkTheme = isAppInDarkTheme(uiState.preferences.themePreference)

    MeteoVentTheme(themePreference = uiState.preferences.themePreference) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag("nav_${item.route}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag("rail_${item.route}"),
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TODAY,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable(ROUTE_TODAY) {
                            TodayScreen(
                                uiState = uiState,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = {
                                    viewModel.setThemePreference(
                                        if (isDarkTheme) ThemePreference.LIGHT else ThemePreference.DARK,
                                    )
                                },
                                onSelectSpot = viewModel::selectSpot,
                                onRefresh = viewModel::refreshCurrentSpot,
                                onRequestLocation = requestLocationAction,
                                onOpenSearch = { navigateTo(ROUTE_SPOTS) },
                                onOpenMap = { navigateTo(ROUTE_MAP) },
                                onSelectHour = viewModel::selectHourIndex,
                            )
                        }
                        composable(ROUTE_FORECAST) {
                            ForecastScreen(uiState = uiState)
                        }
                        composable(ROUTE_MAP) {
                            MapScreen(
                                uiState = uiState,
                                isDarkTheme = isDarkTheme,
                                onInspectCoordinates = viewModel::inspectMapCoordinates,
                                onClearInspection = viewModel::clearMapInspection,
                                onSaveInspectedSpot = {
                                    viewModel.saveInspectedMapSpot {
                                        navigateTo(ROUTE_TODAY)
                                    }
                                },
                                onSelectSpot = viewModel::selectSpot,
                                onRequestLocation = requestLocationAction,
                            )
                        }
                        composable(ROUTE_SPOTS) {
                            SpotsSettingsScreen(
                                uiState = uiState,
                                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                                onAddSearchResult = { result ->
                                    viewModel.addAndSelectSearchResult(result) {
                                        navigateTo(ROUTE_TODAY)
                                    }
                                },
                                onSelectSpot = { spotId ->
                                    viewModel.selectSpot(spotId)
                                    navigateTo(ROUTE_TODAY)
                                },
                                onDeleteSpot = viewModel::deleteSpot,
                                onWindUnitSelected = viewModel::setWindUnit,
                                onTempUnitSelected = viewModel::setTempUnit,
                                onThemeSelected = viewModel::setThemePreference,
                            )
                        }
                    }
                }
            }
        }
    }
}
