package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    // User Profile
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUserProfileFlow(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getUserProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUserProfile(profile: UserProfileEntity)

    // Food History
    @Query("SELECT * FROM food_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<FoodHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: FoodHistoryEntity): Long

    @Query("UPDATE food_history SET rating = :rating WHERE id = :id")
    suspend fun updateHistoryRating(id: Long, rating: String)

    @Query("DELETE FROM food_history WHERE id = :id")
    suspend fun deleteHistoryItem(id: Long)

    @Query("SELECT foodItem FROM food_history ORDER BY timestamp DESC LIMIT 10")
    suspend fun getRecentFoodItems(): List<String>

    @Query("SELECT foodItem FROM food_history WHERE rating = 'NOPE'")
    suspend fun getRejectedFoodItems(): List<String>

    @Query("SELECT foodItem FROM food_history WHERE rating IN ('LOVED', 'GOOD')")
    suspend fun getLikedFoodItems(): List<String>

    // Favorites
    @Query("SELECT * FROM favorites ORDER BY timestamp DESC")
    fun getAllFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE foodItem = :foodItem AND restaurantName = :restaurantName")
    suspend fun deleteFavorite(foodItem: String, restaurantName: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE foodItem = :foodItem AND restaurantName = :restaurantName)")
    fun isFavoriteFlow(foodItem: String, restaurantName: String): Flow<Boolean>
}
