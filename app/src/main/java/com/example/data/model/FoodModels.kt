package com.example.data.model

enum class MenuAvailability {
    CONFIRMED, // 🟢 Confirmed: reliable/current menu source
    LIKELY,    // 🟡 Likely: menu listing found, availability may vary
    NOT_FOUND  // 🔴 Not Found: item could not be found on available menu
}

data class RestaurantOption(
    val id: String,
    val restaurantName: String,
    val foodItem: String,
    val priceRs: Int,
    val distanceKm: Double,
    val isOpen: Boolean = true,
    val availability: MenuAvailability = MenuAvailability.CONFIRMED,
    val availabilityNote: String = "Found on verified menu listing",
    val reasonBadge: String? = null,
    val latitude: Double = 33.5651,
    val longitude: Double = 73.0169,
    val address: String = "Main Market Road"
)

data class RecommendationResult(
    val foodItem: String,
    val emoji: String,
    val reason: String,
    val bestMatch: RestaurantOption,
    val otherOptions: List<RestaurantOption>
)

data class UserPreferences(
    val budget: String = "Any", // "Rs. 500", "Rs. 1,000", "Rs. 1,500", "Any"
    val category: String = "Surprise Me", // "🍔 Fast Food", "🍛 Pakistani", "🍕 Pizza", "🍜 Asian", "🍗 Chicken", "🥗 Healthy", "☕ Cafe", "🎲 Surprise Me"
    val distance: String = "Anywhere", // "1 km", "3 km", "5 km", "Anywhere"
    val voiceConstraint: String? = null
)

data class WeatherInfo(
    val temperatureC: Int = 28,
    val condition: String = "Sunny", // Sunny, Rainy, Cold, Hot
    val icon: String = "☀️",
    val suggestionText: String = "Great weather for outdoor dining or a classic meal!"
)
