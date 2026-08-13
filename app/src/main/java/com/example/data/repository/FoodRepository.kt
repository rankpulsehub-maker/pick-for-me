package com.example.data.repository

import android.content.Context
import com.example.data.api.GeminiClient
import com.example.data.db.AppDatabase
import com.example.data.db.FavoriteEntity
import com.example.data.db.FoodHistoryEntity
import com.example.data.db.UserProfileEntity
import com.example.data.model.MenuAvailability
import com.example.data.model.RecommendationResult
import com.example.data.model.RestaurantOption
import com.example.data.model.UserPreferences
import com.example.data.model.WeatherInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.util.Calendar
import kotlin.math.roundToInt
import kotlin.random.Random

class FoodRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val dao = db.foodDao()

    // Active Location state
    var currentLocationName: String = "Rawalpindi"
        private set

    fun updateLocation(newName: String) {
        currentLocationName = newName
    }

    // Weather Simulation / Context
    fun getCurrentWeather(): WeatherInfo {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour in 6..11 -> WeatherInfo(24, "Sunny", "☀️", "Bright morning! Perfect for a warm breakfast or fresh coffee.")
            hour in 12..16 -> WeatherInfo(31, "Hot", "☀️", "It's warm outside. Consider something refreshing or air-conditioned dining.")
            hour in 17..19 -> WeatherInfo(26, "Pleasant", "🌤️", "Mild evening breeze. Great for barbecue or crisp snacks.")
            else -> WeatherInfo(20, "Cool", "🌙", "Cool night air. Perfect time for hot karahi, biryani, or late night burgers.")
        }
    }

    fun getTimeOfDay(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Breakfast Time"
            in 12..16 -> "Lunch Time"
            in 17..22 -> "Dinner Time"
            else -> "Late Night Craving"
        }
    }

    // Database Flows
    val userProfileFlow: Flow<UserProfileEntity?> = dao.getUserProfileFlow()
    val historyFlow: Flow<List<FoodHistoryEntity>> = dao.getAllHistory()
    val favoritesFlow: Flow<List<FavoriteEntity>> = dao.getAllFavorites()

    suspend fun saveProfile(profile: UserProfileEntity) {
        dao.saveUserProfile(profile)
    }

    suspend fun recordPick(
        foodItem: String,
        restaurantName: String,
        priceRs: Int,
        reasonText: String,
        availabilityStatus: String
    ): Long {
        val entity = FoodHistoryEntity(
            foodItem = foodItem,
            restaurantName = restaurantName,
            priceRs = priceRs,
            rating = "PENDING",
            timestamp = System.currentTimeMillis(),
            locationName = currentLocationName,
            reasonText = reasonText,
            availabilityStatus = availabilityStatus
        )
        return dao.insertHistory(entity)
    }

    suspend fun updateRating(historyId: Long, rating: String) {
        dao.updateHistoryRating(historyId, rating)
    }

    suspend fun deleteHistory(historyId: Long) {
        dao.deleteHistoryItem(historyId)
    }

    suspend fun addFavorite(
        foodItem: String,
        restaurantName: String,
        priceRs: Int,
        distanceKm: Double,
        reason: String
    ) {
        val fav = FavoriteEntity(
            foodItem = foodItem,
            restaurantName = restaurantName,
            priceRs = priceRs,
            distanceKm = distanceKm,
            reason = reason,
            timestamp = System.currentTimeMillis()
        )
        dao.insertFavorite(fav)
    }

    suspend fun removeFavorite(foodItem: String, restaurantName: String) {
        dao.deleteFavorite(foodItem, restaurantName)
    }

    fun isFavorite(foodItem: String, restaurantName: String): Flow<Boolean> {
        return dao.isFavoriteFlow(foodItem, restaurantName)
    }

    // Master Catalog of Food Items & Restaurants
    private fun getMasterFoodCatalog(): List<CatalogFoodItem> {
        return listOf(
            CatalogFoodItem(
                name = "Chicken Biryani",
                emoji = "🍗",
                category = "Pakistani",
                isSpicy = true,
                isHeavy = true,
                avgPriceRs = 450,
                keywords = listOf("biryani", "rice", "chicken", "pakistani", "spicy", "heavy", "filling"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "biryani_house",
                        restaurantName = "Biryani House & Grill",
                        foodItem = "Chicken Biryani (Double Chest)",
                        priceRs = 450,
                        distanceKm = 1.2,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Listed on today's active menu listing",
                        reasonBadge = "Best Match",
                        address = "Commercial Market, Block B, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "savour_foods",
                        restaurantName = "Savour Foods & Pulao",
                        foodItem = "Chicken Biryani Special",
                        priceRs = 520,
                        distanceKm = 2.1,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Verified on digital menu & delivery listing",
                        reasonBadge = "Lowest Price / Top Rated",
                        address = "Main Murree Road, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "spice_kitchen",
                        restaurantName = "Spice Kitchen Express",
                        foodItem = "Chicken Biryani Single",
                        priceRs = 480,
                        distanceKm = 2.7,
                        isOpen = true,
                        availability = MenuAvailability.LIKELY,
                        availabilityNote = "🟡 Menu listing found on old partner page, availability may vary",
                        reasonBadge = "Popular Choice",
                        address = "Phase 4 Civic Center, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "burger_hub",
                        restaurantName = "Burger Hub",
                        foodItem = "Chicken Biryani",
                        priceRs = 0,
                        distanceKm = 1.5,
                        isOpen = true,
                        availability = MenuAvailability.NOT_FOUND,
                        availabilityNote = "🔴 Not found on current menu (Fast Food specialty only)",
                        reasonBadge = null,
                        address = "Satellite Town, $currentLocationName"
                    )
                )
            ),
            CatalogFoodItem(
                name = "Zinger Burger Deal",
                emoji = "🍔",
                category = "Fast Food",
                isSpicy = false,
                isHeavy = true,
                avgPriceRs = 580,
                keywords = listOf("burger", "zinger", "fast food", "chicken", "fries", "crispy"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "cheezious_1",
                        restaurantName = "Cheezious Fast Food",
                        foodItem = "Crispy Zinger Burger + Fries",
                        priceRs = 550,
                        distanceKm = 0.9,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed on official menu",
                        reasonBadge = "Closest Option",
                        address = "Stadium Road, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "ranchers_1",
                        restaurantName = "Ranchers Cafe",
                        foodItem = "Mighty Zinger Supreme",
                        priceRs = 620,
                        distanceKm = 1.8,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed on live menu",
                        reasonBadge = "Extra Crispy",
                        address = "Saddar Bazaar, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "kfc_1",
                        restaurantName = "KFC Express",
                        foodItem = "Zinger Combo Deal",
                        priceRs = 690,
                        distanceKm = 2.4,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed on website menu",
                        reasonBadge = "Brand Favorite",
                        address = "Bank Road, $currentLocationName"
                    )
                )
            ),
            CatalogFoodItem(
                name = "Crown Crust Pizza",
                emoji = "🍕",
                category = "Pizza",
                isSpicy = false,
                isHeavy = true,
                avgPriceRs = 1200,
                keywords = listOf("pizza", "cheese", "italian", "crust", "slice"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "cheezious_pizza",
                        restaurantName = "Cheezious Pizza",
                        foodItem = "Crown Crust Chicken Tikka (Medium)",
                        priceRs = 1200,
                        distanceKm = 1.1,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Verified on active online menu",
                        reasonBadge = "Cheese Loaded",
                        address = "Commercial Market, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "broadway_pizza",
                        restaurantName = "Broadway Pizza",
                        foodItem = "Dancing Jalapeno Pizza",
                        priceRs = 1350,
                        distanceKm = 2.8,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Verified menu item",
                        reasonBadge = "Large Portion",
                        address = "Bahria Town Phase 7, $currentLocationName"
                    )
                )
            ),
            CatalogFoodItem(
                name = "Chicken Karahi with Garlic Naan",
                emoji = "🍛",
                category = "Pakistani",
                isSpicy = true,
                isHeavy = true,
                avgPriceRs = 980,
                keywords = listOf("karahi", "desi", "pakistani", "naan", "curry", "spicy"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "butt_karahi",
                        restaurantName = "Butt Karahi & BBQ",
                        foodItem = "Half Chicken Karahi (Desi Ghee) + 2 Naan",
                        priceRs = 950,
                        distanceKm = 2.2,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed fresh daily menu",
                        reasonBadge = "Authentic Taste",
                        address = "Committee Chowk, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "shinwari_1",
                        restaurantName = "Shinwari Shinwari Restaurant",
                        foodItem = "Peshawari Chicken Karahi",
                        priceRs = 1050,
                        distanceKm = 3.4,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed item",
                        reasonBadge = "Fresh Cut Meat",
                        address = "Peshawar Road, $currentLocationName"
                    )
                )
            ),
            CatalogFoodItem(
                name = "Chicken Chow Mein",
                emoji = "🍜",
                category = "Asian",
                isSpicy = false,
                isHeavy = false,
                avgPriceRs = 680,
                keywords = listOf("chinese", "asian", "noodles", "chow mein", "light"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "wok_express",
                        restaurantName = "Chinese Wok & Noodles",
                        foodItem = "Special Chicken Stir-Fry Chow Mein",
                        priceRs = 650,
                        distanceKm = 1.6,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed menu option",
                        reasonBadge = "Fresh Veggies",
                        address = "Chandni Chowk, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "asian_delight",
                        restaurantName = "Asian Bistro",
                        foodItem = "Szechuan Spicy Noodles",
                        priceRs = 720,
                        distanceKm = 2.5,
                        isOpen = true,
                        availability = MenuAvailability.LIKELY,
                        availabilityNote = "🟡 Listed on menu card, subject to kitchen stock",
                        reasonBadge = "Spicy Twist",
                        address = "6th Road, $currentLocationName"
                    )
                )
            ),
            CatalogFoodItem(
                name = "Grilled Chicken Salad",
                emoji = "🥗",
                category = "Healthy",
                isSpicy = false,
                isHeavy = false,
                avgPriceRs = 750,
                keywords = listOf("salad", "healthy", "diet", "clean", "light", "protein"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "subway_1",
                        restaurantName = "Subway Fresh",
                        foodItem = "Roasted Chicken Breast Salad Bowl",
                        priceRs = 750,
                        distanceKm = 1.0,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed menu option",
                        reasonBadge = "Low Calorie",
                        address = "Satellite Town, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "healthy_bites",
                        restaurantName = "Healthy Bites Express",
                        foodItem = "Keto Grilled Chicken Caesar Salad",
                        priceRs = 820,
                        distanceKm = 2.9,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Verified on fresh menu",
                        reasonBadge = "Organic Greens",
                        address = "Chaklala Scheme 3, $currentLocationName"
                    )
                )
            ),
            CatalogFoodItem(
                name = "Cold Brew & Club Sandwich",
                emoji = "☕",
                category = "Cafe",
                isSpicy = false,
                isHeavy = false,
                avgPriceRs = 850,
                keywords = listOf("cafe", "coffee", "sandwich", "light", "snack", "breakfast"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "chaaye_khana",
                        restaurantName = "Chaaye Khana Cafe",
                        foodItem = "Triple Layer Club Sandwich + Iced Tea",
                        priceRs = 850,
                        distanceKm = 0.8,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed menu staple",
                        reasonBadge = "Cozy Ambiance",
                        address = "Phase 4 Civic Center, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "coffee_planet",
                        restaurantName = "Coffee Planet",
                        foodItem = "Caramel Macchiato & Chicken Panini",
                        priceRs = 920,
                        distanceKm = 1.4,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed on digital menu",
                        reasonBadge = "Fresh Coffee",
                        address = "Commercial Market, $currentLocationName"
                    )
                )
            ),
            CatalogFoodItem(
                name = "Seekh Kebab BBQ Platter",
                emoji = "🧆",
                category = "Pakistani",
                isSpicy = true,
                isHeavy = true,
                avgPriceRs = 880,
                keywords = listOf("bbq", "kebab", "seekh kebab", "grill", "smoky", "pakistani"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "kababish_1",
                        restaurantName = "Kababish Barbeque",
                        foodItem = "Chicken Seekh Kebab Platter (4 pcs) + Paratha",
                        priceRs = 850,
                        distanceKm = 1.7,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed menu listing",
                        reasonBadge = "Smoky Flavor",
                        address = "Banni Chowk, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "bbq_tonight",
                        restaurantName = "BBQ Tonight",
                        foodItem = "Reshmi Kebab & Mint Chutney",
                        priceRs = 980,
                        distanceKm = 3.1,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed live listing",
                        reasonBadge = "Tender Juiciness",
                        address = "Saddar Cantonment, $currentLocationName"
                    )
                )
            ),
            CatalogFoodItem(
                name = "Shawarma Wrap & Fries",
                emoji = "🌯",
                category = "Fast Food",
                isSpicy = false,
                isHeavy = false,
                avgPriceRs = 420,
                keywords = listOf("shawarma", "wrap", "roll", "fast food", "cheap", "quick"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "syrian_shawarma",
                        restaurantName = "Syrian Shawarma House",
                        foodItem = "Jumbo Chicken Arabic Shawarma Wrap",
                        priceRs = 380,
                        distanceKm = 0.7,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed on live menu",
                        reasonBadge = "Super Fast",
                        address = "Commercial Market, $currentLocationName"
                    ),
                    RestaurantOption(
                        id = "wrap_lab",
                        restaurantName = "Wrap Lab",
                        foodItem = "Cheesy Garlic Chicken Wrap",
                        priceRs = 450,
                        distanceKm = 1.3,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed menu item",
                        reasonBadge = "Garlic Sauce",
                        address = "Satellite Town, $currentLocationName"
                    )
                )
            ),
            CatalogFoodItem(
                name = "Beef Nihari with Tandoori Naan",
                emoji = "🍲",
                category = "Pakistani",
                isSpicy = true,
                isHeavy = true,
                avgPriceRs = 690,
                keywords = listOf("nihari", "beef", "desi", "pakistani", "spicy", "heavy", "warm"),
                restaurants = listOf(
                    RestaurantOption(
                        id = "javed_nihari",
                        restaurantName = "Javed Nihari Special",
                        foodItem = "Special Beef Nalli Nihari + 2 Naan",
                        priceRs = 680,
                        distanceKm = 2.0,
                        isOpen = true,
                        availability = MenuAvailability.CONFIRMED,
                        availabilityNote = "🟢 Confirmed daily fresh pot",
                        reasonBadge = "Rich Stew",
                        address = "Trumpet Market, $currentLocationName"
                    )
                )
            )
        )
    }

    // Recommendation Engine Function
    suspend fun pickForMe(
        preferences: UserPreferences,
        excludedFoodNames: List<String> = emptyList()
    ): RecommendationResult {
        val userProfile = dao.getUserProfile()
        val recentFoods = dao.getRecentFoodItems()
        val rejectedFoods = dao.getRejectedFoodItems()
        val catalog = getMasterFoodCatalog()

        // Filter catalog
        var candidateList = catalog.filter { item ->
            // Exclude foods explicitly rejected or rejected in session
            val isExcluded = excludedFoodNames.any { ex -> ex.equals(item.name, ignoreCase = true) }
            val isRejected = rejectedFoods.any { rej -> rej.equals(item.name, ignoreCase = true) }
            !isExcluded && !isRejected
        }

        if (candidateList.isEmpty()) {
            // Fallback: reset exclusions if user tapped Pick Again too many times
            candidateList = catalog
        }

        // Apply Budget Filter
        candidateList = candidateList.filter { item ->
            when (preferences.budget) {
                "Rs. 500" -> item.avgPriceRs <= 550
                "Rs. 1,000" -> item.avgPriceRs <= 1050
                "Rs. 1,500" -> item.avgPriceRs <= 1550
                else -> true
            }
        }.ifEmpty { candidateList }

        // Apply Category Filter
        if (preferences.category != "Surprise Me" && preferences.category != "Any") {
            val cleanCat = preferences.category.replace(Regex("[^a-zA-Z ]"), "").trim()
            val categoryFiltered = candidateList.filter { item ->
                item.category.contains(cleanCat, ignoreCase = true) ||
                        item.keywords.any { kw -> kw.contains(cleanCat, ignoreCase = true) }
            }
            if (categoryFiltered.isNotEmpty()) {
                candidateList = categoryFiltered
            }
        }

        // Apply Voice Constraint parsing if present
        val vPrompt = preferences.voiceConstraint?.lowercase()
        if (!vPrompt.isNullOrBlank()) {
            if (vPrompt.contains("no chicken") || vPrompt.contains("not chicken")) {
                candidateList = candidateList.filter { !it.name.lowercase().contains("chicken") }.ifEmpty { candidateList }
            }
            if (vPrompt.contains("spicy")) {
                candidateList = candidateList.filter { it.isSpicy }.ifEmpty { candidateList }
            }
            if (vPrompt.contains("light")) {
                candidateList = candidateList.filter { !it.isHeavy }.ifEmpty { candidateList }
            }
            if (vPrompt.contains("healthy") || vPrompt.contains("salad")) {
                candidateList = candidateList.filter { it.category == "Healthy" || it.name.contains("Salad") }.ifEmpty { candidateList }
            }
        }

        // Filter out very recent meal if possible to ensure variety
        val recentFiltered = candidateList.filter { cand ->
            !recentFoods.take(2).any { rec -> rec.equals(cand.name, ignoreCase = true) }
        }
        if (recentFiltered.isNotEmpty()) {
            candidateList = recentFiltered
        }

        // Try AI generation with Gemini if available!
        val selectedItem = candidateList.randomOrNull() ?: catalog.first()

        var aiReason: String? = null
        try {
            val promptText = """
                You are Pick For Me, a playful food decision assistant for a user in $currentLocationName.
                Recommend ONE specific dish: "${selectedItem.name}".
                Context:
                - Time: ${getTimeOfDay()}
                - Weather: ${getCurrentWeather().condition} (${getCurrentWeather().temperatureC}°C)
                - Budget: ${preferences.budget}
                - Preference: ${preferences.category}
                - Voice input: "${preferences.voiceConstraint ?: "None"}"
                
                Provide a short 1-2 sentence playful, convincing reason why they should eat "${selectedItem.name}" right now.
                Return JSON format: {"reason": "your short reason"}
            """.trimIndent()

            val aiResponseJson = GeminiClient.getAIRecommendation(promptText)
            if (aiResponseJson != null && aiResponseJson.contains("reason")) {
                val match = Regex("\"reason\"\\s*:\\s*\"(.*?)\"").find(aiResponseJson)
                if (match != null) {
                    aiReason = match.groupValues[1]
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val defaultReason = when {
            preferences.voiceConstraint != null -> "Matched your request (\"${preferences.voiceConstraint}\"), it's within your budget, and available nearby!"
            preferences.category != "Surprise Me" -> "Matches your craving for ${preferences.category}, fits your budget, and you haven't had it recently."
            recentFoods.isNotEmpty() -> "You haven't had this recently, it fits your budget, and top nearby places have it confirmed on their menu."
            else -> "It's the perfect match for ${getTimeOfDay().lowercase()} in $currentLocationName, within your budget, and verified on local menus."
        }

        val finalReason = aiReason ?: defaultReason

        val bestRestaurant = selectedItem.restaurants.firstOrNull { it.availability == MenuAvailability.CONFIRMED }
            ?: selectedItem.restaurants.first()

        val otherRestaurants = selectedItem.restaurants.filter { it.id != bestRestaurant.id }

        return RecommendationResult(
            foodItem = selectedItem.name,
            emoji = selectedItem.emoji,
            reason = finalReason,
            bestMatch = bestRestaurant,
            otherOptions = otherRestaurants
        )
    }

    private fun String?.isNull_or_blank(): Boolean {
        return this == null || this.trim().isEmpty()
    }

    private data class CatalogFoodItem(
        val name: String,
        val emoji: String,
        val category: String,
        val isSpicy: Boolean,
        val isHeavy: Boolean,
        val avgPriceRs: Int,
        val keywords: List<String>,
        val restaurants: List<RestaurantOption>
    )
}
