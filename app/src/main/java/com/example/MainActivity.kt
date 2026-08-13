package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RecommendationScreen
import com.example.ui.screens.ThinkingScreen
import com.example.ui.sheets.LocationPickerSheet
import com.example.ui.sheets.PreferencesBottomSheet
import com.example.ui.sheets.VoiceConstraintSheet
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.PickForMeTheme
import com.example.ui.viewmodel.DecisionState
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PickForMeTheme {
                MainAppContainer(viewModel = viewModel)
            }
        }
    }
}

enum class NavigationTab(val title: String, val icon: ImageVector) {
    HOME("Pick", Icons.Default.Home),
    HISTORY("History", Icons.Default.History),
    FAVORITES("Favorites", Icons.Default.Favorite),
    PROFILE("Profile", Icons.Default.Person)
}

@Composable
fun MainAppContainer(viewModel: MainViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val decisionState by viewModel.decisionState.collectAsState()
    val thinkingStepText by viewModel.thinkingStepText.collectAsState()
    val preferences by viewModel.preferences.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val historyList by viewModel.historyList.collectAsState()
    val favoritesList by viewModel.favoritesList.collectAsState()

    val isVoiceSheetOpen by viewModel.isVoiceSheetOpen.collectAsState()
    val isLocationPickerOpen by viewModel.isLocationPickerOpen.collectAsState()
    val isPreferencesSheetOpen by viewModel.isPreferencesSheetOpen.collectAsState()

    Scaffold(
        bottomBar = {
            // Only show bottom navigation when not in the middle of a thinking animation
            if (decisionState !is DecisionState.Thinking) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    NavigationTab.values().forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                                // If switching tabs, reset decision state to home screen
                                if (index != 0) {
                                    viewModel.resetToHome()
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OrangePrimary,
                                selectedTextColor = OrangePrimary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.title.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (selectedTab) {
                0 -> {
                    // Home Decision Engine View Flow
                    when (val state = decisionState) {
                        is DecisionState.Idle -> {
                            HomeScreen(
                                viewModel = viewModel,
                                preferences = preferences,
                                onPickForMe = { viewModel.startPickForMe() }
                            )
                        }

                        is DecisionState.Thinking -> {
                            ThinkingScreen(stepText = thinkingStepText)
                        }

                        is DecisionState.Result -> {
                            RecommendationScreen(
                                viewModel = viewModel,
                                recommendation = state.result,
                                historyRecordId = state.historyRecordId,
                                feedbackRating = state.feedbackRating,
                                onPickAgain = { viewModel.pickAgain() },
                                onBackToHome = { viewModel.resetToHome() }
                            )
                        }
                    }
                }

                1 -> {
                    HistoryScreen(
                        historyList = historyList,
                        onDeleteHistory = { historyId -> viewModel.deleteHistoryRecord(historyId) }
                    )
                }

                2 -> {
                    FavoritesScreen(
                        favoritesList = favoritesList,
                        onRemoveFavorite = { food, rest -> viewModel.removeFavoriteItem(food, rest) }
                    )
                }

                3 -> {
                    val lovedCount = historyList.count { it.rating == "LOVED" }
                    ProfileScreen(
                        userProfile = userProfile,
                        totalPicksCount = historyList.size,
                        lovedCount = lovedCount,
                        onSaveProfile = { favs, dislikes -> viewModel.saveTasteProfile(favs, dislikes) }
                    )
                }
            }

            // Bottom Sheets
            if (isVoiceSheetOpen) {
                VoiceConstraintSheet(
                    initialConstraint = preferences.voiceConstraint,
                    onDismiss = { viewModel.openVoiceSheet(false) },
                    onSubmitConstraint = { constraint ->
                        viewModel.setVoiceConstraint(constraint)
                        viewModel.openVoiceSheet(false)
                        viewModel.startPickForMe()
                    }
                )
            }

            if (isLocationPickerOpen) {
                LocationPickerSheet(
                    currentLocation = viewModel.currentLocationName,
                    onDismiss = { viewModel.openLocationPicker(false) },
                    onSelectLocation = { location ->
                        viewModel.updateLocation(location)
                        viewModel.openLocationPicker(false)
                    }
                )
            }

            if (isPreferencesSheetOpen) {
                PreferencesBottomSheet(
                    preferences = preferences,
                    onDismiss = { viewModel.openPreferencesSheet(false) },
                    onUpdatePreferences = { newPrefs ->
                        viewModel.setBudgetPreference(newPrefs.budget)
                        viewModel.setCategoryPreference(newPrefs.category)
                        viewModel.setDistancePreference(newPrefs.distance)
                    },
                    onDecideForMe = {
                        viewModel.startPickForMe(fromPreferencesSheet = true)
                    }
                )
            }
        }
    }
}
