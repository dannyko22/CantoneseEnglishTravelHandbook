package com.cantoneseenglishtravelhandbook.data.local

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelPhraseDao {

    @Query(
        """
        SELECT Category, Filename, COUNT(*) AS phraseCount
        FROM travelphrasesdb
        WHERE Category IS NOT NULL
        GROUP BY Category
        ORDER BY MIN(_id) ASC
        """
    )
    fun observeCategories(): Flow<List<CategorySummary>>

    @Query(
        """
        SELECT * FROM travelphrasesdb
        WHERE Category = :category
        ORDER BY _id ASC
        """
    )
    fun observePhrasesByCategory(category: String): Flow<List<TravelPhraseEntity>>

    @Query(
        """
        SELECT * FROM travelphrasesdb
        WHERE _id IN (:ids)
        """
    )
    fun observePhrasesByIds(ids: List<Int>): Flow<List<TravelPhraseEntity>>

    @Query(
        """
        SELECT * FROM travelphrasesdb
        WHERE homePhrase LIKE '%' || :query || '%'
           OR travelPhrase LIKE '%' || :query || '%'
           OR pronounciation LIKE '%' || :query || '%'
           OR Category LIKE '%' || :query || '%'
        ORDER BY _id ASC
        """
    )
    fun searchPhrases(query: String): Flow<List<TravelPhraseEntity>>
}
