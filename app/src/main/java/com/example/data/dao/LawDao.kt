package com.example.data.dao

import androidx.room.*
import com.example.data.model.Law
import com.example.data.model.LawArticle
import com.example.data.model.UserNote
import kotlinx.coroutines.flow.Flow

@Dao
interface LawDao {
    // --- Laws ---
    @Query("SELECT * FROM laws ORDER BY id ASC")
    fun getAllLaws(): Flow<List<Law>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaws(laws: List<Law>)

    @Query("SELECT COUNT(*) FROM laws")
    suspend fun getLawsCount(): Int

    // --- Law Articles ---
    @Query("SELECT * FROM law_articles WHERE lawId = :lawId ORDER BY articleNumber ASC")
    fun getArticlesForLaw(lawId: Int): Flow<List<LawArticle>>

    @Query("""
        SELECT * FROM law_articles 
        WHERE CAST(articleNumber AS TEXT) = :rawQuery 
           OR CAST(articleNumber AS TEXT) LIKE :likeQuery 
           OR text LIKE :likeQuery 
           OR chapterTitle LIKE :likeQuery 
           OR explanation LIKE :likeQuery
    """)
    fun searchArticles(rawQuery: String, likeQuery: String): Flow<List<LawArticle>>

    @Query("SELECT * FROM law_articles WHERE isBookmarked = 1")
    fun getBookmarkedArticles(): Flow<List<LawArticle>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticles(articles: List<LawArticle>)

    @Query("UPDATE law_articles SET isBookmarked = :isBookmarked WHERE id = :articleId")
    suspend fun updateBookmark(articleId: Int, isBookmarked: Boolean)

    @Query("SELECT COUNT(*) FROM law_articles")
    suspend fun getArticlesCount(): Int

    @Query("SELECT * FROM law_articles ORDER BY lawId ASC, articleNumber ASC")
    suspend fun getAllArticlesDirect(): List<LawArticle>

    // --- User Notes ---
    @Query("SELECT * FROM user_notes WHERE articleId = :articleId ORDER BY timestamp DESC")
    fun getNotesForArticle(articleId: Int): Flow<List<UserNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: UserNote): Long

    @Query("DELETE FROM user_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: Int)

    @Transaction
    suspend fun seedDatabase(laws: List<Law>, articles: List<LawArticle>) {
        insertLaws(laws)
        insertArticles(articles)
    }
}
