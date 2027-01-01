package com.cantoneseenglishtravelhandbook.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notepaddb")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "_id")
    val id: Int = 0,
    @ColumnInfo(name = "Title")
    val title: String?,
    @ColumnInfo(name = "Body")
    val body: String?,
    @ColumnInfo(name = "Modified_Date")
    val modifiedDate: Long?,
)
