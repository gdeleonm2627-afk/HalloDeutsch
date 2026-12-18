package com.example.ai

import android.util.Log
import com.example.model.DailyLesson
import com.example.model.DifficultyLevel
import com.example.model.VocabWord
import com.example.model.VoiceEvaluationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "GeminiGermanService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val TTS_TIMEOUT_MS = 30_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

@OptIn(PublicPreviewAPI::class)
class GeminiGermanService {

    private val ttsAudioCache = ConcurrentHashMap<String, Pair<ByteArray, String>>()

    // --- 1. AI Voice Text-to-Speech (gemini-3.1-flash-tts-preview) ---
    private val ttsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-tts-preview",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice("Kore"))
            }
        )
    }

    // --- 2. Pronunciation Evaluation (Structured JSON + Audio Input) ---
    private val pronunciationSchema = Schema.obj(
        properties = mapOf(
            "transcription" to Schema.string(description = "Exact German words heard in the user audio, or empty if silent"),
            "score" to Schema.integer(description = "Pronunciation and accuracy score from 0 to 100"),
            "isCorrect" to Schema.boolean(description = "True if the user pronounced the target German phrase understandably and accurately (score >= 65)"),
            "feedbackEs" to Schema.string(description = "Friendly, specific evaluation in Spanish explaining how they sounded"),
            "tipEs" to Schema.string(description = "One concrete pronunciation tip in Spanish (e.g. umlaut, ch, r, or stress)")
        )
    )

    private fun pronunciationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = pronunciationSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryEvalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = pronunciationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackEvalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = pronunciationConfig(ThinkingLevel.MINIMAL)
        )
    }

    // --- 3. Quick Dictation Tip (gemini-3.5-flash-lite) ---
    private val dictationTipModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 512
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    // --- 4. AI Daily Lesson Generator (Structured JSON) ---
    private val lessonSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short Spanish title for the German lesson"),
            "subtitle" to Schema.string(description = "Short Spanish subtitle describing what the user learns"),
            "words" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "german" to Schema.string(description = "German noun/verb/phrase without article"),
                        "article" to Schema.string(description = "der, die, das, or empty string if not a singular noun"),
                        "spanish" to Schema.string(description = "Spanish translation"),
                        "phonetic" to Schema.string(description = "Simple Spanish-friendly pronunciation guide"),
                        "exampleDe" to Schema.string(description = "Short natural German example sentence"),
                        "exampleEs" to Schema.string(description = "Spanish translation of the example sentence"),
                        "category" to Schema.string(description = "Short 1-word topic in Spanish")
                    )
                ),
                description = "5 German vocabulary items suited to the requested level"
            )
        )
    )

    private fun lessonGenConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = lessonSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryLessonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = lessonGenConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackLessonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = lessonGenConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateGermanSpeech(germanText: String): Result<Pair<ByteArray, String>> {
        val cleanText = germanText.trim()
        ttsAudioCache[cleanText]?.let { return Result.success(it) }

        return try {
            val utterance = if (cleanText.endsWith(".") || cleanText.endsWith("!") || cleanText.endsWith("?")) {
                cleanText
            } else {
                "$cleanText."
            }
            val response = withTimeout(TTS_TIMEOUT_MS) {
                ttsModel.generateContent(utterance)
            }
            val audioPart = response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }
                ?: response.candidates.firstOrNull()
                    ?.content?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull()

            if (audioPart != null && audioPart.inlineData.isNotEmpty()) {
                val result = audioPart.inlineData to audioPart.mimeType
                ttsAudioCache[cleanText] = result
                Result.success(result)
            } else {
                Result.failure(IllegalStateException("La voz de IA no devolvió audio."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "TTS generation timed out", e)
            Result.failure(IllegalStateException("La voz de IA tardó demasiado. Intenta de nuevo."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "TTS generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun evaluatePronunciation(
        expectedGerman: String,
        level: DifficultyLevel,
        audioBytes: ByteArray
    ): Result<VoiceEvaluationResult> {
        if (audioBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("No se grabó audio."))
        }

        val prompt = content {
            inlineData(audioBytes, "audio/mp4")
            text(
                """
                Eres un profesor amable de alemán evaluando a un estudiante hispanohablante (nivel ${level.labelEs} ${level.cefrTag}).
                El estudiante debía pronunciar en alemán: "$expectedGerman".
                Escucha el audio con atención:
                1. Transcribe exactamente lo que escuchaste en alemán (o cadena vacía si no hay voz clara).
                2. Puntúa de 0 a 100 la pronunciación y coincidencia con "$expectedGerman".
                3. Marca isCorrect=true si la palabra o frase es reconocible y corresponde al objetivo (score >= 65).
                4. Da un comentario breve y motivador en español (feedbackEs) y un consejo concreto (tipEs).
                """.trimIndent()
            )
        }

        return try {
            val jsonString = runWithFallback(primaryEvalModel, fallbackEvalModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("La IA no devolvió respuesta."))
            }
            val json = JSONObject(jsonString)
            Result.success(
                VoiceEvaluationResult(
                    transcription = json.optString("transcription", ""),
                    score = json.optInt("score", 0).coerceIn(0, 100),
                    isCorrect = json.optBoolean("isCorrect", false),
                    feedbackEs = json.optString("feedbackEs", "Sigue practicando tu pronunciación."),
                    tipEs = json.optString("tipEs", "Presta atención a las vocales con diéresis (ä, ö, ü).")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Pronunciation evaluation timed out", e)
            Result.failure(IllegalStateException("La evaluación tardó demasiado. Intenta de nuevo."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Pronunciation evaluation failed", e)
            Result.failure(e)
        }
    }

    suspend fun explainDictationMistake(
        expectedGerman: String,
        userTyped: String,
        level: DifficultyLevel
    ): Result<String> {
        return try {
            val prompt = """
                Un estudiante hispanohablante de alemán (nivel ${level.labelEs}) escuchó "$expectedGerman" y escribió "$userTyped".
                Explica en máximo 2 frases claras en español cuál fue la diferencia (por ejemplo diéresis ä/ö/ü, ß, mayúscula de sustantivo o sonido ch/sch) y cómo recordarlo.
            """.trimIndent()
            val result = withTimeout(PRIMARY_TIMEOUT_MS) {
                val buffer = StringBuilder()
                dictationTipModel.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString().trim()
            }
            if (result.isBlank()) {
                Result.failure(IllegalStateException("Sin explicación disponible."))
            } else {
                Result.success(result)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Dictation explanation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateCustomDailyLesson(
        level: DifficultyLevel,
        topicEs: String
    ): Result<DailyLesson> {
        val safeTopic = topicEs.trim().ifBlank { "Vida cotidiana en Alemania" }
        val prompt = """
            Crea una lección diaria de alemán de 5 palabras o expresiones útiles sobre el tema "$safeTopic"
            para un estudiante hispanohablante de nivel ${level.labelEs} (${level.cefrTag}).
            Incluye el artículo ("der", "die", "das") en el campo article cuando sea sustantivo singular,
            y "" cuando sea verbo, saludo o expresión.
        """.trimIndent()

        return try {
            val jsonString = runWithFallback(primaryLessonModel, fallbackLessonModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("No se pudo generar la lección."))
            }
            val json = JSONObject(jsonString)
            val title = json.optString("title", safeTopic).take(90)
            val subtitle = json.optString("subtitle", "Lección personalizada con IA").take(150)
            val wordsArr = json.getJSONArray("words")
            val stamp = System.currentTimeMillis()
            val words = (0 until wordsArr.length()).map { idx ->
                val item = wordsArr.getJSONObject(idx)
                VocabWord(
                    id = "ai_${level.id.lowercase()}_${stamp}_$idx",
                    german = item.optString("german", "Hallo"),
                    article = item.optString("article", ""),
                    spanish = item.optString("spanish", "Hola"),
                    phonetic = item.optString("phonetic", ""),
                    exampleDe = item.optString("exampleDe", ""),
                    exampleEs = item.optString("exampleEs", ""),
                    level = level,
                    category = item.optString("category", "IA")
                )
            }
            Result.success(
                DailyLesson(
                    id = "ai_lesson_${level.id.lowercase()}_$stamp",
                    title = title,
                    subtitle = subtitle,
                    level = level,
                    estimatedMinutes = 6,
                    words = words,
                    isAiGenerated = true
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Custom lesson generation timed out", e)
            Result.failure(IllegalStateException("La generación tardó demasiado. Intenta de nuevo."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Custom lesson generation failed", e)
            Result.failure(e)
        }
    }
}
