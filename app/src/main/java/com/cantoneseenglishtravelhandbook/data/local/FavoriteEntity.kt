package com.cantoneseenglishtravelhandbook.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_phrases")
data class FavoriteEntity(
    @PrimaryKey
    @ColumnInfo(name = "phrase_id")
    val phraseId: Int,
    @ColumnInfo(name = "added_at")
    val addedAt: Long,
)
