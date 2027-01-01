package com.cantoneseenglishtravelhandbook.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    @Query("SELECT phrase_id FROM favorite_phrases ORDER BY added_at DESC")
    fun observeFavoriteIds(): Flow<List<Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_phrases WHERE phrase_id = :phraseId)")
    suspend fun isFavorite(phraseId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorite_phrases WHERE phrase_id = :phraseId")
    suspend fun removeFavorite(phraseId: Int)
}
