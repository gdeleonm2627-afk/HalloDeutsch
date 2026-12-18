package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val preferredLevel: String = DifficultyLevel.EASY.id,
    val xp: Long = 0L,
    val streakDays: Long = 0L,
    val dailyGoalWords: Long = 10L,
    val wordsPracticedToday: Long = 0L,
    val lastPracticeDate: String = "",
    val completedLessonsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lessonTitle: String = "",
    val level: String = DifficultyLevel.EASY.id,
    val bestScore: Long = 0L,
    val attempts: Long = 1L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VocabMastery(
    @DocumentId val id: String = "",
    val userId: String = "",
    val german: String = "",
    val article: String = "",
    val spanish: String = "",
    val level: String = DifficultyLevel.EASY.id,
    val mastery: Long = 0L,
    val correctCount: Long = 0L,
    val practiceCount: Long = 0L,
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
