package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "laws")
data class Law(
    @PrimaryKey val id: Int,
    val title: String,
    val category: String,
    val description: String,
    val totalArticles: Int
)

@Entity(tableName = "law_articles")
data class LawArticle(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val lawId: Int,
    val articleNumber: Int,
    val chapterTitle: String,
    val text: String,
    val explanation: String,
    val isBookmarked: Boolean = false
)

@Entity(tableName = "user_notes")
data class UserNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val articleId: Int,
    val noteText: String,
    val timestamp: Long = System.currentTimeMillis()
)
