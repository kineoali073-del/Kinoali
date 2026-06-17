package com.example.data.repository

import com.example.data.dao.LawDao
import com.example.data.database.LawDatabaseSeeder
import com.example.data.model.Law
import com.example.data.model.LawArticle
import com.example.data.model.UserNote
import kotlinx.coroutines.flow.Flow

class LawRepository(private val lawDao: LawDao) {
    val allLaws: Flow<List<Law>> = lawDao.getAllLaws()
    val bookmarkedArticles: Flow<List<LawArticle>> = lawDao.getBookmarkedArticles()

    fun getArticlesForLaw(lawId: Int): Flow<List<LawArticle>> {
        return lawDao.getArticlesForLaw(lawId)
    }

    fun searchArticles(query: String): Flow<List<LawArticle>> {
        return lawDao.searchArticles(query, "%$query%")
    }

    fun getNotesForArticle(articleId: Int): Flow<List<UserNote>> {
        return lawDao.getNotesForArticle(articleId)
    }

    suspend fun getAllArticlesDirect(): List<LawArticle> {
        return lawDao.getAllArticlesDirect()
    }

    suspend fun toggleBookmark(articleId: Int, isBookmarked: Boolean) {
        lawDao.updateBookmark(articleId, isBookmarked)
    }

    suspend fun addNote(articleId: Int, noteText: String) {
        lawDao.insertNote(UserNote(articleId = articleId, noteText = noteText))
    }

    suspend fun deleteNote(noteId: Int) {
        lawDao.deleteNote(noteId)
    }

    suspend fun checkAndSeedDatabase() {
        if (lawDao.getLawsCount() == 0) {
            val laws = LawDatabaseSeeder.getPrepopulatedLaws()
            val articles = LawDatabaseSeeder.getPrepopulatedArticles()
            lawDao.seedDatabase(laws, articles)
        }
    }
}
