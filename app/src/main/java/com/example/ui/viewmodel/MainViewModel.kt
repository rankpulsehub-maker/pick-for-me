package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.FavoriteEntity
import com.example.data.db.FoodHistoryEntity
import com.example.data.db.UserProfileEntity
import com.example.data.model.RecommendationResult
import com.example.data.model.UserPreferences
import com.example.data.model.WeatherInfo
import com.example.data.repository.FoodRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DecisionState {
    object Idle : DecisionState
    object Thinking : DecisionState
    data class Result(
        val result: RecommendationResult,
        val historyRecordId: Long,
        val feedbackRating: String? = null
    ) : DecisionState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repository = FoodRepository(application)

    // Reactive database flows
    val userProfile: StateFlow<UserProfileEntity?> = repository.userProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val historyList: StateFlow<List<FoodHistoryEntity>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoritesList: StateFlow<List<FavoriteEntity>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Decision Flow State
    private val _decisionState = MutableStateFlow<DecisionState>(DecisionState.Idle)
    val decisionState: StateFlow<DecisionState> = _decisionState.asStateFlow()

    // Loading Animation Step Message
    private val _thinkingStepText = MutableStateFlow("Thinking...")
    val thinkingStepText: StateFlow<String> = _thinkingStepText.asStateFlow()

    // User Selected Preferences
    private val _preferences = MutableStateFlow(UserPreferences())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    // Pick Again Exclusions during current decision session
    private val excludedItems = mutableListOf<String>()

    // Modal Sheet States
    private val _isVoiceSheetOpen = MutableStateFlow(false)
    val isVoiceSheetOpen: StateFlow<Boolean> = _isVoiceSheetOpen.asStateFlow()

    private val _isLocationPickerOpen = MutableStateFlow(false)
    val isLocationPickerOpen: StateFlow<Boolean> = _isLocationPickerOpen.asStateFlow()

    private val _isPreferencesSheetOpen = MutableStateFlow(false)
    val isPreferencesSheetOpen: StateFlow<Boolean> = _isPreferencesSheetOpen.asStateFlow()

    // Weather Context
    val weatherInfo: WeatherInfo
        get() = repository.getCurrentWeather()

    val timeOfDay: String
        get() = repository.getTimeOfDay()

    val currentLocationName: String
        get() = repository.currentLocationName

    // Actions
    fun setBudgetPreference(budget: String) {
        _preferences.value = _preferences.value.copy(budget = budget)
    }

    fun setCategoryPreference(category: String) {
        _preferences.value = _preferences.value.copy(category = category)
    }

    fun setDistancePreference(distance: String) {
        _preferences.value = _preferences.value.copy(distance = distance)
    }

    fun setVoiceConstraint(constraint: String?) {
        _preferences.value = _preferences.value.copy(voiceConstraint = constraint)
    }

    fun updateLocation(city: String) {
        repository.updateLocation(city)
        // Update user profile DB
        viewModelScope.launch {
            val currentProf = repository.userProfileFlow.stateIn(viewModelScope).value
                ?: UserProfileEntity()
            repository.saveProfile(currentProf.copy(locationName = city))
        }
    }

    fun openVoiceSheet(open: Boolean) {
        _isVoiceSheetOpen.value = open
    }

    fun openLocationPicker(open: Boolean) {
        _isLocationPickerOpen.value = open
    }

    fun openPreferencesSheet(open: Boolean) {
        _isPreferencesSheetOpen.value = open
    }

    // Core Decision Engine Trigger
    fun startPickForMe(fromPreferencesSheet: Boolean = false) {
        if (fromPreferencesSheet) {
            _isPreferencesSheetOpen.value = false
        }
        viewModelScope.launch {
            _decisionState.value = DecisionState.Thinking

            // Fun micro-loading step animation
            _thinkingStepText.value = "Checking what's nearby in $currentLocationName..."
            delay(600)

            _thinkingStepText.value = "Checking menus & verification statuses..."
            delay(600)

            _thinkingStepText.value = "Finding something you'll probably love..."
            delay(600)

            // Calculate Recommendation
            val recommendation = repository.pickForMe(
                preferences = _preferences.value,
                excludedFoodNames = excludedItems
            )

            // Save record in database history
            val recordId = repository.recordPick(
                foodItem = recommendation.foodItem,
                restaurantName = recommendation.bestMatch.restaurantName,
                priceRs = recommendation.bestMatch.priceRs,
                reasonText = recommendation.reason,
                availabilityStatus = recommendation.bestMatch.availability.name
            )

            _decisionState.value = DecisionState.Result(
                result = recommendation,
                historyRecordId = recordId
            )
        }
    }

    // "Pick Again" Button handler - excludes previous choice!
    fun pickAgain() {
        val currentState = _decisionState.value
        if (currentState is DecisionState.Result) {
            excludedItems.add(currentState.result.foodItem)
        }
        startPickForMe()
    }

    // Reset back to Home landing screen
    fun resetToHome() {
        _decisionState.value = DecisionState.Idle
        excludedItems.clear()
        _preferences.value = UserPreferences()
    }

    // Feedback Rating
    fun submitFeedback(historyRecordId: Long, rating: String) {
        viewModelScope.launch {
            repository.updateRating(historyRecordId, rating)
            val curr = _decisionState.value
            if (curr is DecisionState.Result && curr.historyRecordId == historyRecordId) {
                _decisionState.value = curr.copy(feedbackRating = rating)
            }
        }
    }

    // Favorite Toggle
    fun toggleFavorite(recommendation: RecommendationResult) {
        viewModelScope.launch {
            val best = recommendation.bestMatch
            repository.addFavorite(
                foodItem = recommendation.foodItem,
                restaurantName = best.restaurantName,
                priceRs = best.priceRs,
                distanceKm = best.distanceKm,
                reason = recommendation.reason
            )
        }
    }

    fun removeFavoriteItem(foodItem: String, restaurantName: String) {
        viewModelScope.launch {
            repository.removeFavorite(foodItem, restaurantName)
        }
    }

    fun deleteHistoryRecord(historyId: Long) {
        viewModelScope.launch {
            repository.deleteHistory(historyId)
        }
    }

    fun saveTasteProfile(favoriteCuisines: String, dislikedFoods: String) {
        viewModelScope.launch {
            val current = repository.userProfileFlow.stateIn(viewModelScope).value
                ?: UserProfileEntity()
            repository.saveProfile(
                current.copy(
                    favoriteCuisines = favoriteCuisines,
                    dislikedFoods = dislikedFoods
                )
            )
        }
    }
}
