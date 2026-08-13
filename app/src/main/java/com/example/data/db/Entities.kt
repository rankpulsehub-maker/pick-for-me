package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val locationName: String = "Rawalpindi",
    val latitude: Double = 33.5651,
    val longitude: Double = 73.0169,
    val favoriteCuisines: String = "Pakistani, Fast Food, Pizza, Biryani",
    val dislikedFoods: String = "Seafood",
    val budgetPreference: String = "Rs. 1,000",
    val distancePreferenceKm: Double = 5.0
)

@Entity(tableName = "food_history")
data class FoodHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val foodItem: String,
    val restaurantName: String,
    val priceRs: Int,
    val rating: String = "PENDING", // LOVED, GOOD, OKAY, NOPE, PENDING
    val timestamp: Long = System.currentTimeMillis(),
    val locationName: String = "Rawalpindi",
    val reasonText: String = "",
    val availabilityStatus: String = "CONFIRMED" // CONFIRMED, LIKELY, NOT_FOUND
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val foodItem: String,
    val restaurantName: String,
    val priceRs: Int,
    val distanceKm: Double,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
)
