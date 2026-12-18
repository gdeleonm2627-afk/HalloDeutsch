package com.example.data

import com.example.model.DailyLesson
import com.example.model.DifficultyLevel
import com.example.model.ExerciseType
import com.example.model.LessonExercise
import com.example.model.VocabWord
import java.util.Calendar

object GermanCurriculum {

    val allLessons: List<DailyLesson> = listOf(
        // ==================== NIVEL FÁCIL (A1) ====================
        DailyLesson(
            id = "easy_greetings",
            title = "Saludos y Cortesía",
            subtitle = "Frases esenciales para presentarte y saludar cada día",
            level = DifficultyLevel.EASY,
            estimatedMinutes = 5,
            words = listOf(
                VocabWord("easy_guten_morgen", "Guten Morgen", "", "Buenos días", "gu-ten mor-gen", "Guten Morgen! Wie geht es dir?", "¡Buenos días! ¿Cómo estás?", DifficultyLevel.EASY, "Saludos"),
                VocabWord("easy_danke", "Dankeschön", "", "Muchas gracias", "dan-ke-shoen", "Dankeschön für deine Hilfe!", "¡Muchas gracias por tu ayuda!", DifficultyLevel.EASY, "Saludos"),
                VocabWord("easy_bitte", "Bitte", "", "Por favor / De nada", "bi-te", "Ein Wasser, bitte.", "Un agua, por favor.", DifficultyLevel.EASY, "Saludos"),
                VocabWord("easy_entschuldigung", "Entschuldigung", "", "Disculpa / Perdón", "ent-shul-di-gung", "Entschuldigung, wo ist der Bahnhof?", "Disculpa, ¿dónde está la estación?", DifficultyLevel.EASY, "Saludos"),
                VocabWord("easy_tschuss", "Tschüss", "", "Adiós / Chao", "chyus", "Tschüss, bis morgen!", "¡Adiós, hasta mañana!", DifficultyLevel.EASY, "Saludos"),
                VocabWord("easy_freund", "Freund", "der", "El amigo", "der froind", "Das ist mein guter Freund.", "Este es mi buen amigo.", DifficultyLevel.EASY, "Saludos")
            )
        ),
        DailyLesson(
            id = "easy_cafe",
            title = "En el Café Alemán",
            subtitle = "Pide bebidas, panadería y cuenta sin dudar",
            level = DifficultyLevel.EASY,
            estimatedMinutes = 6,
            words = listOf(
                VocabWord("easy_kaffee", "Kaffee", "der", "El café", "der ka-fe", "Ich trinke gern schwarzen Kaffee.", "Me gusta beber café solo.", DifficultyLevel.EASY, "Comida"),
                VocabWord("easy_wasser", "Wasser", "das", "El agua", "das va-ser", "Das Wasser ist sehr kalt.", "El agua está muy fría.", DifficultyLevel.EASY, "Comida"),
                VocabWord("easy_brot", "Brot", "das", "El pan", "das brot", "Frisches Brot riecht wunderbar.", "El pan fresco huele de maravilla.", DifficultyLevel.EASY, "Comida"),
                VocabWord("easy_milch", "Milch", "die", "La leche", "di milsh", "Möchtest du Milch im Tee?", "¿Quieres leche en el té?", DifficultyLevel.EASY, "Comida"),
                VocabWord("easy_apfel", "Apfel", "der", "La manzana", "der ap-fel", "Der rote Apfel ist süß.", "La manzana roja está dulce.", DifficultyLevel.EASY, "Comida"),
                VocabWord("easy_rechnung", "Rechnung", "die", "La cuenta / factura", "di rej-nung", "Die Rechnung, bitte!", "¡La cuenta, por favor!", DifficultyLevel.EASY, "Comida")
            )
        ),
        DailyLesson(
            id = "easy_home",
            title = "Casa y Familia",
            subtitle = "Palabras cotidianas sobre tu hogar y familia",
            level = DifficultyLevel.EASY,
            estimatedMinutes = 5,
            words = listOf(
                VocabWord("easy_haus", "Haus", "das", "La casa", "das jaus", "Unser Haus hat einen Garten.", "Nuestra casa tiene un jardín.", DifficultyLevel.EASY, "Hogar"),
                VocabWord("easy_mutter", "Mutter", "die", "La madre", "di mu-ter", "Meine Mutter kocht sehr gut.", "Mi madre cocina muy bien.", DifficultyLevel.EASY, "Familia"),
                VocabWord("easy_vater", "Vater", "der", "El padre", "der fa-ter", "Mein Vater liest die Zeitung.", "Mi padre lee el periódico.", DifficultyLevel.EASY, "Familia"),
                VocabWord("easy_tisch", "Tisch", "der", "La mesa", "der tish", "Das Buch liegt auf dem Tisch.", "El libro está sobre la mesa.", DifficultyLevel.EASY, "Hogar"),
                VocabWord("easy_buch", "Buch", "das", "El libro", "das buj", "Ich lese ein interessantes Buch.", "Leo un libro interesante.", DifficultyLevel.EASY, "Hogar"),
                VocabWord("easy_katze", "Katze", "die", "El gato / la gata", "di kat-se", "Die Katze schläft auf dem Sofa.", "El gato duerme en el sofá.", DifficultyLevel.EASY, "Hogar")
            )
        ),

        // ==================== NIVEL MEDIO (A2–B1) ====================
        DailyLesson(
            id = "medium_travel",
            title = "Viajes y Estación",
            subtitle = "Muévete en tren, reserva billetes y orienta tu ruta",
            level = DifficultyLevel.MEDIUM,
            estimatedMinutes = 7,
            words = listOf(
                VocabWord("medium_bahnhof", "Bahnhof", "der", "La estación de tren", "der ban-jof", "Der Zug fährt vom Hauptbahnhof ab.", "El tren sale de la estación central.", DifficultyLevel.MEDIUM, "Viajes"),
                VocabWord("medium_fahrkarte", "Fahrkarte", "die", "El billete de transporte", "di far-kar-te", "Hast du deine Fahrkarte schon gekauft?", "¿Ya compraste tu billete?", DifficultyLevel.MEDIUM, "Viajes"),
                VocabWord("medium_gepaeck", "Gepäck", "das", "El equipaje", "das gue-pek", "Mein Gepäck ist ziemlich schwer.", "Mi equipaje pesa bastante.", DifficultyLevel.MEDIUM, "Viajes"),
                VocabWord("medium_verspaetung", "Verspätung", "die", "El retraso", "di fer-shpe-tung", "Der Zug hat zehn Minuten Verspätung.", "El tren lleva diez minutos de retraso.", DifficultyLevel.MEDIUM, "Viajes"),
                VocabWord("medium_umsteigen", "umsteigen", "", "Hacer transbordo", "um-shtai-guen", "Wir müssen in München umsteigen.", "Tenemos que hacer transbordo en Múnich.", DifficultyLevel.MEDIUM, "Viajes"),
                VocabWord("medium_ankunft", "Ankunft", "die", "La llegada", "di an-kunft", "Die Ankunft ist um 18 Uhr.", "La llegada es a las 18 horas.", DifficultyLevel.MEDIUM, "Viajes")
            )
        ),
        DailyLesson(
            id = "medium_work",
            title = "Trabajo y Rutina",
            subtitle = "Vocabulario profesional, reuniones y organización",
            level = DifficultyLevel.MEDIUM,
            estimatedMinutes = 7,
            words = listOf(
                VocabWord("medium_besprechung", "Besprechung", "die", "La reunión", "di be-shpre-jung", "Um zehn Uhr beginnt die Besprechung.", "A las diez empieza la reunión.", DifficultyLevel.MEDIUM, "Trabajo"),
                VocabWord("medium_erfahrung", "Erfahrung", "die", "La experiencia", "di er-fa-rung", "Sie hat viel Erfahrung im Design.", "Ella tiene mucha experiencia en diseño.", DifficultyLevel.MEDIUM, "Trabajo"),
                VocabWord("medium_aufgabe", "Aufgabe", "die", "La tarea / deber", "di auf-ga-be", "Diese Aufgabe ist bis Freitag fertig.", "Esta tarea estará lista para el viernes.", DifficultyLevel.MEDIUM, "Trabajo"),
                VocabWord("medium_vorbereiten", "vorbereiten", "", "Preparar", "for-be-rai-ten", "Ich muss den Bericht vorbereiten.", "Tengo que preparar el informe.", DifficultyLevel.MEDIUM, "Trabajo"),
                VocabWord("medium_gehalt", "Gehalt", "das", "El salario / sueldo", "das gue-jalt", "Das Gehalt wird monatlich überwiesen.", "El salario se transfiere mensualmente.", DifficultyLevel.MEDIUM, "Trabajo"),
                VocabWord("medium_kollege", "Kollege", "der", "El compañero de trabajo", "der ko-le-gue", "Mein Kollege hilft mir beim Projekt.", "Mi compañero me ayuda con el proyecto.", DifficultyLevel.MEDIUM, "Trabajo")
            )
        ),
        DailyLesson(
            id = "medium_health",
            title = "Salud y Bienestar",
            subtitle = "Expresa síntomas, hábitos saludables y citas médicas",
            level = DifficultyLevel.MEDIUM,
            estimatedMinutes = 6,
            words = listOf(
                VocabWord("medium_gesundheit", "Gesundheit", "die", "La salud", "di gue-zund-jait", "Gesundheit ist das Wichtigste im Leben.", "La salud es lo más importante en la vida.", DifficultyLevel.MEDIUM, "Salud"),
                VocabWord("medium_kopfschmerzen", "Kopfschmerzen", "die", "El dolor de cabeza", "di kopf-shmer-tsen", "Ich habe heute starke Kopfschmerzen.", "Hoy tengo un fuerte dolor de cabeza.", DifficultyLevel.MEDIUM, "Salud"),
                VocabWord("medium_apotheke", "Apotheke", "die", "La farmacia", "di a-po-te-ke", "Die Apotheke ist gleich um die Ecke.", "La farmacia está justo a la vuelta.", DifficultyLevel.MEDIUM, "Salud"),
                VocabWord("medium_ernaehrung", "Ernährung", "die", "La alimentación", "di er-ne-rung", "Eine gesunde Ernährung gibt Energie.", "Una alimentación sana da energía.", DifficultyLevel.MEDIUM, "Salud"),
                VocabWord("medium_termin", "Termin", "der", "La cita (médica/agenda)", "der ter-min", "Ich habe morgen einen Arzttermin.", "Mañana tengo cita con el médico.", DifficultyLevel.MEDIUM, "Salud"),
                VocabWord("medium_bewegung", "Bewegung", "die", "El movimiento / ejercicio", "di be-ve-gung", "Tägliche Bewegung tut dem Körper gut.", "El ejercicio diario le hace bien al cuerpo.", DifficultyLevel.MEDIUM, "Salud")
            )
        ),

        // ==================== NIVEL DIFÍCIL (B2) ====================
        DailyLesson(
            id = "hard_society",
            title = "Debate y Sociedad",
            subtitle = "Argumenta ideas complejas con precisión y matices",
            level = DifficultyLevel.HARD,
            estimatedMinutes = 8,
            words = listOf(
                VocabWord("hard_verantwortung", "Verantwortung", "die", "La responsabilidad", "di fer-ant-vor-tung", "Wir tragen alle Verantwortung für die Zukunft.", "Todos tenemos responsabilidad por el futuro.", DifficultyLevel.HARD, "Sociedad"),
                VocabWord("hard_nachhaltigkeit", "Nachhaltigkeit", "die", "La sostenibilidad", "di naj-jal-tij-kait", "Nachhaltigkeit spielt in der Wirtschaft eine Rolle.", "La sostenibilidad juega un papel en la economía.", DifficultyLevel.HARD, "Sociedad"),
                VocabWord("hard_zusammenhang", "Zusammenhang", "der", "La relación / contexto", "der tsu-za-men-jang", "In diesem Zusammenhang ist das entscheidend.", "En este contexto eso es decisivo.", DifficultyLevel.HARD, "Sociedad"),
                VocabWord("hard_ueberzeugen", "überzeugen", "", "Convencer", "yu-ber-tsoi-guen", "Seine Argumente konnten mich überzeugen.", "Sus argumentos lograron convencerme.", DifficultyLevel.HARD, "Sociedad"),
                VocabWord("hard_gleichberechtigung", "Gleichberechtigung", "die", "La igualdad de derechos", "di glaij-be-rej-ti-gung", "Gleichberechtigung stärkt die Demokratie.", "La igualdad de derechos fortalece la democracia.", DifficultyLevel.HARD, "Sociedad"),
                VocabWord("hard_voraussetzung", "Voraussetzung", "die", "El requisito previo", "di fo-raus-ze-tsung", "Vertrauen ist eine wichtige Voraussetzung.", "La confianza es un requisito previo importante.", DifficultyLevel.HARD, "Sociedad")
            )
        ),
        DailyLesson(
            id = "hard_tech",
            title = "Ciencia y Futuro",
            subtitle = "Términos técnicos, innovación e investigación",
            level = DifficultyLevel.HARD,
            estimatedMinutes = 8,
            words = listOf(
                VocabWord("hard_wissenschaft", "Wissenschaft", "die", "La ciencia", "di vi-sen-shaft", "Die Wissenschaft entdeckt ständig Neues.", "La ciencia descubre cosas nuevas constantemente.", DifficultyLevel.HARD, "Ciencia"),
                VocabWord("hard_entwicklung", "Entwicklung", "die", "El desarrollo / evolución", "di ent-vik-lung", "Die technologische Entwicklung schreitet schnell voran.", "El desarrollo tecnológico avanza rápidamente.", DifficultyLevel.HARD, "Ciencia"),
                VocabWord("hard_kuenstlich", "künstliche Intelligenz", "die", "La inteligencia artificial", "di kyunst-li-je in-te-li-guents", "Künstliche Intelligenz verändert viele Berufe.", "La inteligencia artificial transforma muchas profesiones.", DifficultyLevel.HARD, "Ciencia"),
                VocabWord("hard_herausforderung", "Herausforderung", "die", "El desafío / reto", "di je-raus-for-de-rung", "Datenschutz bleibt eine große Herausforderung.", "La privacidad de datos sigue siendo un gran reto.", DifficultyLevel.HARD, "Ciencia"),
                VocabWord("hard_datenschutz", "Datenschutz", "der", "La protección de datos", "der da-ten-shuts", "In Deutschland ist der Datenschutz sehr streng.", "En Alemania la protección de datos es muy estricta.", DifficultyLevel.HARD, "Ciencia"),
                VocabWord("hard_zusammenfassung", "Zusammenfassung", "die", "El resumen", "di tsu-za-men-fa-sung", "Bitte schreibe eine kurze Zusammenfassung.", "Por favor escribe un breve resumen.", DifficultyLevel.HARD, "Ciencia")
            )
        ),
        DailyLesson(
            id = "hard_idioms",
            title = "Expresiones Idiomáticas",
            subtitle = "Domina giros naturales del alemán hablado",
            level = DifficultyLevel.HARD,
            estimatedMinutes = 8,
            words = listOf(
                VocabWord("hard_daumen_druecken", "die Daumen drücken", "", "Cruzar los dedos / desear suerte", "di dau-men dryu-ken", "Ich drücke dir für die Prüfung die Daumen!", "¡Cruzo los dedos por ti para el examen!", DifficultyLevel.HARD, "Modismos"),
                VocabWord("hard_schwein_haben", "Schwein haben", "", "Tener mucha suerte", "shvain ja-ben", "Da hast du wirklich Schwein gehabt!", "¡Ahí sí que tuviste mucha suerte!", DifficultyLevel.HARD, "Modismos"),
                VocabWord("hard_bahnhof_verstehen", "nur Bahnhof verstehen", "", "No entender ni jota", "nur ban-jof fer-shte-en", "Bei diesem Fachtext verstehe ich nur Bahnhof.", "Con este texto técnico no entiendo ni jota.", DifficultyLevel.HARD, "Modismos"),
                VocabWord("hard_ins_schwarze", "ins Schwarze treffen", "", "Dar en el clavo", "ins shvar-tse tre-fen", "Mit deiner Bemerkung hast du ins Schwarze getroffen.", "Con tu comentario diste en el clavo.", DifficultyLevel.HARD, "Modismos"),
                VocabWord("hard_ueber_schatten", "über seinen Schatten springen", "", "Superar su propio orgullo / miedo", "yu-ber zai-nen sha-ten shprin-guen", "Manchmal muss man über seinen Schatten springen.", "A veces hay que superar el propio orgullo.", DifficultyLevel.HARD, "Modismos"),
                VocabWord("hard_auf_nummer_sicher", "auf Nummer sicher gehen", "", "Ir a lo seguro", "auf nu-mer zi-jer gue-en", "Wir prüfen alles zweimal, um auf Nummer sicher zu gehen.", "Revisamos todo dos veces para ir a lo seguro.", DifficultyLevel.HARD, "Modismos")
            )
        )
    )

    val allWords: List<VocabWord> = allLessons.flatMap { it.words }

    fun lessonsForLevel(level: DifficultyLevel): List<DailyLesson> =
        allLessons.filter { it.level == level }

    fun dailyRecommendedLesson(level: DifficultyLevel): DailyLesson {
        val list = lessonsForLevel(level)
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return list[dayOfYear % list.size]
    }

    fun buildExercisesForLesson(lesson: DailyLesson): List<LessonExercise> {
        val words = lesson.words
        if (words.isEmpty()) return emptyList()
        val pool = allWords
        val exercises = mutableListOf<LessonExercise>()

        // 1. Introduce first 2 words as flashcards with AI audio
        words.take(2).forEachIndexed { idx, word ->
            exercises += LessonExercise(
                id = "${lesson.id}_fc_$idx",
                type = ExerciseType.FLASHCARD,
                word = word
            )
        }

        // 2. Multiple choice translations
        words.take(3).forEachIndexed { idx, word ->
            val distractors = pool
                .filter { it.id != word.id && it.spanish != word.spanish }
                .shuffled()
                .take(3)
                .map { it.spanish }
            val options = (distractors + word.spanish).shuffled()
            exercises += LessonExercise(
                id = "${lesson.id}_mc_$idx",
                type = ExerciseType.MULTIPLE_CHOICE,
                word = word,
                options = options,
                correctOption = word.spanish
            )
        }

        // 3. Article picker if any nouns have der/die/das
        val nounWord = words.firstOrNull { it.article in listOf("der", "die", "das") }
        if (nounWord != null) {
            exercises += LessonExercise(
                id = "${lesson.id}_art",
                type = ExerciseType.ARTICLE_PICKER,
                word = nounWord,
                options = listOf("der", "die", "das"),
                correctOption = nounWord.article
            )
        }

        // 4. AI Voice Dictation (Escucha y escribe) — at least 2 exercises
        val dictationWords = words.drop(1).take(2).ifEmpty { words.take(2) }
        dictationWords.forEachIndexed { idx, word ->
            exercises += LessonExercise(
                id = "${lesson.id}_lw_$idx",
                type = ExerciseType.LISTEN_WRITE,
                word = word
            )
        }

        // 5. AI Voice Speaking (Escucha, graba tu audio y evaluación IA) — at least 2 exercises
        val speakingWords = words.takeLast(2).ifEmpty { words.take(1) }
        speakingWords.forEachIndexed { idx, word ->
            exercises += LessonExercise(
                id = "${lesson.id}_ls_$idx",
                type = ExerciseType.LISTEN_SPEAK,
                word = word
            )
        }

        return exercises
    }
}
