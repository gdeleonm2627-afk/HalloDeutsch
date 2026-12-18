package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.DailyLesson
import com.example.model.DifficultyLevel
import com.example.model.LessonProgress
import com.example.model.UserProfile
import com.example.model.VocabMastery
import com.example.model.VocabWord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para guardar tu progreso.")
        check(uid == expectedUid) { "El usuario autenticado cambió; operación cancelada." }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filter { it is com.google.firebase.firestore.FirebaseFirestoreException }
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLessonProgress(userId: String): Flow<List<LessonProgress>> = flow {
        val path = "users/$userId/lessonProgress"
        emitAll(
            db.collection("users").document(userId).collection("lessonProgress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LessonProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filter { it is com.google.firebase.firestore.FirebaseFirestoreException }
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeVocabMastery(userId: String): Flow<List<VocabMastery>> = flow {
        val path = "users/$userId/vocabMastery"
        emitAll(
            db.collection("users").document(userId).collection("vocabMastery")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VocabMastery::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filter { it is com.google.firebase.firestore.FirebaseFirestoreException }
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, displayName: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Estudiante" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "preferredLevel" to DifficultyLevel.EASY.id,
                    "xp" to 0,
                    "streakDays" to 0,
                    "dailyGoalWords" to 10,
                    "wordsPracticedToday" to 0,
                    "lastPracticeDate" to "",
                    "completedLessonsCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLevel(userId: String, level: DifficultyLevel): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLevel" to level.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDailyGoal(userId: String, goalWords: Int): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val bounded = goalWords.coerceIn(5, 50)
            db.collection("users").document(uid).update(
                mapOf(
                    "dailyGoalWords" to bounded,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordLessonCompletion(
        userId: String,
        lesson: DailyLesson,
        score: Int,
        xpEarned: Int,
        wordsCount: Int
    ): Result<Unit> {
        val lessonId = sanitizeDocId(lesson.id)
        val lessonPath = "users/$userId/lessonProgress/$lessonId"
        return try {
            val uid = requireUserId(userId)
            val safeScore = score.coerceIn(0, 100)
            val lessonRef = db.collection("users").document(uid)
                .collection("lessonProgress").document(lessonId)
            val existingLesson = lessonRef.get().await()
            val safeTitle = lesson.title.trim().take(100).ifBlank { "Lección diaria" }

            val wasCompletedBefore = existingLesson.exists() && (existingLesson.getBoolean("completed") == true)
            if (!existingLesson.exists()) {
                lessonRef.set(
                    mapOf(
                        "userId" to uid,
                        "lessonTitle" to safeTitle,
                        "level" to lesson.level.id,
                        "bestScore" to safeScore,
                        "attempts" to 1,
                        "completed" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val prevBest = (existingLesson.getLong("bestScore") ?: 0L).toInt()
                val prevAttempts = (existingLesson.getLong("attempts") ?: 1L).toInt()
                lessonRef.update(
                    mapOf(
                        "lessonTitle" to safeTitle,
                        "level" to lesson.level.id,
                        "bestScore" to maxOf(prevBest, safeScore),
                        "attempts" to (prevAttempts + 1).coerceAtMost(100000),
                        "completed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Update user profile XP, streak, and daily count
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                val today = todayIsoDate()
                val yesterday = yesterdayIsoDate()
                val lastDate = userSnap.getString("lastPracticeDate").orEmpty()
                val prevStreak = (userSnap.getLong("streakDays") ?: 0L).toInt()
                val prevTodayWords = (userSnap.getLong("wordsPracticedToday") ?: 0L).toInt()
                val prevXp = (userSnap.getLong("xp") ?: 0L).toInt()
                val prevCompleted = (userSnap.getLong("completedLessonsCount") ?: 0L).toInt()

                val newStreak = when (lastDate) {
                    today -> maxOf(1, prevStreak)
                    yesterday -> prevStreak + 1
                    else -> 1
                }
                val newWordsToday = if (lastDate == today) {
                    (prevTodayWords + wordsCount).coerceAtMost(10000)
                } else {
                    wordsCount.coerceIn(0, 10000)
                }

                userRef.update(
                    mapOf(
                        "xp" to (prevXp + xpEarned).coerceAtMost(10_000_000),
                        "streakDays" to newStreak.coerceAtMost(36500),
                        "wordsPracticedToday" to newWordsToday,
                        "lastPracticeDate" to today,
                        "completedLessonsCount" to (prevCompleted + if (wasCompletedBefore) 0 else 1).coerceAtMost(100000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, lessonPath)
            Result.failure(e)
        }
    }

    suspend fun recordWordPractice(
        userId: String,
        word: VocabWord,
        isCorrect: Boolean,
        awardXp: Int = 0
    ): Result<Unit> {
        val wordId = sanitizeDocId(word.id)
        val path = "users/$userId/vocabMastery/$wordId"
        return try {
            val uid = requireUserId(userId)
            val ref = db.collection("users").document(uid)
                .collection("vocabMastery").document(wordId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "german" to word.german.take(120).ifBlank { "Wort" },
                        "article" to word.article.take(10),
                        "spanish" to word.spanish.take(120).ifBlank { "Palabra" },
                        "level" to word.level.id,
                        "mastery" to if (isCorrect) 1 else 0,
                        "correctCount" to if (isCorrect) 1 else 0,
                        "practiceCount" to 1,
                        "favorite" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val prevMastery = (snap.getLong("mastery") ?: 0L).toInt()
                val prevCorrect = (snap.getLong("correctCount") ?: 0L).toInt()
                val prevPractice = (snap.getLong("practiceCount") ?: 0L).toInt()
                val nextMastery = if (isCorrect) (prevMastery + 1).coerceAtMost(5) else (prevMastery - 1).coerceAtLeast(0)
                ref.update(
                    mapOf(
                        "german" to word.german.take(120).ifBlank { "Wort" },
                        "article" to word.article.take(10),
                        "spanish" to word.spanish.take(120).ifBlank { "Palabra" },
                        "level" to word.level.id,
                        "mastery" to nextMastery,
                        "correctCount" to (prevCorrect + if (isCorrect) 1 else 0).coerceAtMost(100000),
                        "practiceCount" to (prevPractice + 1).coerceAtMost(100000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (awardXp > 0) {
                val userRef = db.collection("users").document(uid)
                val userSnap = userRef.get().await()
                if (userSnap.exists()) {
                    val today = todayIsoDate()
                    val yesterday = yesterdayIsoDate()
                    val lastDate = userSnap.getString("lastPracticeDate").orEmpty()
                    val prevStreak = (userSnap.getLong("streakDays") ?: 0L).toInt()
                    val prevTodayWords = (userSnap.getLong("wordsPracticedToday") ?: 0L).toInt()
                    val prevXp = (userSnap.getLong("xp") ?: 0L).toInt()
                    val newStreak = when (lastDate) {
                        today -> maxOf(1, prevStreak)
                        yesterday -> prevStreak + 1
                        else -> 1
                    }
                    val newWordsToday = if (lastDate == today) prevTodayWords + 1 else 1
                    userRef.update(
                        mapOf(
                            "xp" to (prevXp + awardXp).coerceAtMost(10_000_000),
                            "streakDays" to newStreak.coerceAtMost(36500),
                            "wordsPracticedToday" to newWordsToday.coerceAtMost(10000),
                            "lastPracticeDate" to today,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWordFavorite(
        userId: String,
        word: VocabWord,
        favorite: Boolean
    ): Result<Unit> {
        val wordId = sanitizeDocId(word.id)
        val path = "users/$userId/vocabMastery/$wordId"
        return try {
            val uid = requireUserId(userId)
            val ref = db.collection("users").document(uid)
                .collection("vocabMastery").document(wordId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "german" to word.german.take(120).ifBlank { "Wort" },
                        "article" to word.article.take(10),
                        "spanish" to word.spanish.take(120).ifBlank { "Palabra" },
                        "level" to word.level.id,
                        "mastery" to 0,
                        "correctCount" to 0,
                        "practiceCount" to 0,
                        "favorite" to favorite,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "favorite" to favorite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "item" }

    private fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() - 86_400_000L))
}
