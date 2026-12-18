package com.example.model

enum class DifficultyLevel(
    val id: String,
    val labelEs: String,
    val cefrTag: String,
    val descriptionEs: String
) {
    EASY(
        id = "EASY",
        labelEs = "Fácil",
        cefrTag = "A1",
        descriptionEs = "Vocabulario esencial, saludos y frases cotidianas."
    ),
    MEDIUM(
        id = "MEDIUM",
        labelEs = "Medio",
        cefrTag = "A2–B1",
        descriptionEs = "Conversaciones diarias, viajes, trabajo y verbos compuestos."
    ),
    HARD(
        id = "HARD",
        labelEs = "Difícil",
        cefrTag = "B2",
        descriptionEs = "Debate, expresiones idiomáticas y vocabulario avanzado."
    );

    companion object {
        fun fromId(raw: String?): DifficultyLevel =
            entries.firstOrNull { it.id == raw } ?: EASY
    }
}
