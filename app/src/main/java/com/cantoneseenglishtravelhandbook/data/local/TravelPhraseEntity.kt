package com.cantoneseenglishtravelhandbook.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "travelphrasesdb")
data class TravelPhraseEntity(
    @PrimaryKey
    @ColumnInfo(name = "_id")
    val id: Int,
    @ColumnInfo(name = "Category")
    val category: String?,
    @ColumnInfo(name = "homePhrase")
    val homePhrase: String?,
    @ColumnInfo(name = "travelPhrase")
    val travelPhrase: String?,
    @ColumnInfo(name = "pronounciation")
    val pronunciation: String?,
    @ColumnInfo(name = "Filename")
    val filename: String?,
)

data class CategorySummary(
    @ColumnInfo(name = "Category")
    val category: String,
    @ColumnInfo(name = "Filename")
    val filename: String?,
    val phraseCount: Int,
)
