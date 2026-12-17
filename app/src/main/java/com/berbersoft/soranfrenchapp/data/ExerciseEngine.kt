package com.berbersoft.soranfrenchapp.data

import java.text.Normalizer
import kotlin.random.Random

/**
 * Domain engine responsible for practice exercise generation, distractor selection,
 * answer evaluation, and scoring calculations.
 */
object ExerciseEngine {

    /**
     * Generates a randomized list of options (distractors + correct answer) for an exercise.
     *
     * @param correctItem The vocabulary item representing the target question.
     * @param allItems The pool of available vocabulary items to sample distractors from.
     * @param count Desired total number of options (default: 4).
     * @param useKurdish Whether to return Kurdish text (true) or English text (false).
     * @return Shuffled list of unique answer options containing the correct answer.
     */
    fun generateOptions(
        correctItem: VocabularyItem,
        allItems: List<VocabularyItem>,
        count: Int = 4,
        useKurdish: Boolean = true
    ): List<String> {
        val correctAnswer = if (useKurdish) correctItem.kurdish else correctItem.english
        val options = mutableListOf(correctAnswer)

        val distractors = allItems
            .filter { it.id != correctItem.id }
            .map { if (useKurdish) it.kurdish else it.english }
            .distinct()
            .filter { it != correctAnswer }
            .shuffled()
            .take((count - 1).coerceAtLeast(0))

        options.addAll(distractors)
        return options.shuffled()
    }

    /**
     * Selects the next vocabulary item for practice, prioritizing items not yet in [masteredIds]
     * and avoiding immediate repeats from [recentItemIds].
     *
     * @throws IllegalArgumentException if [vocabularyItems] is empty.
     */
    fun selectNextVocabularyItem(
        vocabularyItems: List<VocabularyItem>,
        recentItemIds: List<String> = emptyList(),
        masteredIds: Set<String> = emptySet()
    ): VocabularyItem {
        require(vocabularyItems.isNotEmpty()) { "Cannot select from an empty vocabulary list." }
        if (vocabularyItems.size == 1) return vocabularyItems.first()

        val unmastered = vocabularyItems.filter { it.id !in masteredIds }
        val basePool = if (unmastered.isNotEmpty()) unmastered else vocabularyItems

        val recentSet = recentItemIds.toSet()
        val nonRecent = basePool.filter { it.id !in recentSet }
        if (nonRecent.isNotEmpty()) {
            return nonRecent.random()
        }

        val lastId = recentItemIds.lastOrNull()
        val withoutImmediateRepeat = vocabularyItems.filter { it.id != lastId }
        return if (withoutImmediateRepeat.isNotEmpty()) {
            withoutImmediateRepeat.random()
        } else {
            vocabularyItems.random()
        }
    }

    /**
     * Generates a single exercise from a list of vocabulary items.
     *
     * @param vocabularyItems Non-empty list of available vocabulary items.
     * @param type Optional specific exercise type. If null, a type is chosen randomly.
     * @param recentItemIds Recently practiced item IDs to avoid back-to-back repeats.
     * @param masteredIds Mastered item IDs so unmastered items are prioritized.
     * @return Constructed [Exercise].
     * @throws IllegalArgumentException if [vocabularyItems] is empty.
     */
    fun generateExercise(
        vocabularyItems: List<VocabularyItem>,
        type: ExerciseType? = null,
        recentItemIds: List<String> = emptyList(),
        masteredIds: Set<String> = emptySet()
    ): Exercise {
        require(vocabularyItems.isNotEmpty()) { "Cannot generate exercise from an empty vocabulary list." }

        val randomItem = selectNextVocabularyItem(
            vocabularyItems = vocabularyItems,
            recentItemIds = recentItemIds,
            masteredIds = masteredIds
        )
        val exerciseType = type ?: ExerciseType.values().random()

        val options = when (exerciseType) {
            ExerciseType.MULTIPLE_CHOICE, ExerciseType.MATCHING -> {
                generateOptions(
                    correctItem = randomItem,
                    allItems = vocabularyItems,
                    count = 4,
                    useKurdish = true
                )
            }
            ExerciseType.TRANSLATION -> emptyList()
        }

        return Exercise(
            id = "exercise_${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}",
            type = exerciseType,
            vocabularyItem = randomItem,
            options = options
        )
    }

    /**
     * Extracts normalized translation variants from text that may include slash-separated
     * alternatives or parenthesized transliterations/notes, e.g. `"سڵاو / ڕۆژباش (sa-law / rozh-bash)"`.
     */
    fun extractAcceptableTranslations(rawText: String): List<String> {
        val trimmed = normalizeWhitespace(rawText)
        if (trimmed.isEmpty()) return emptyList()

        val candidates = linkedSetOf(trimmed)
        val outsideParens = normalizeWhitespace(PARENTHESIZED_REGEX.replace(trimmed, " "))
        if (outsideParens.isNotEmpty()) {
            candidates.add(outsideParens)
            outsideParens.split("/").forEach { part ->
                val cleanPart = normalizeWhitespace(part)
                if (cleanPart.isNotEmpty()) candidates.add(cleanPart)
            }
        }

        PARENTHESIZED_REGEX.findAll(trimmed).forEach { match ->
            val inside = normalizeWhitespace(match.groupValues[1])
            if (inside.isNotEmpty()) {
                candidates.add(inside)
                inside.split("/").forEach { part ->
                    val cleanPart = normalizeWhitespace(part)
                    if (cleanPart.isNotEmpty()) candidates.add(cleanPart)
                }
            }
        }

        return candidates.toList()
    }

    /**
     * Validates a user's answer against an exercise.
     *
     * @param exercise The exercise being answered.
     * @param answer The raw user response.
     * @return True if the answer matches the expected solution, false otherwise.
     */
    fun checkAnswer(exercise: Exercise, answer: String?): Boolean {
        if (answer.isNullOrBlank()) return false
        val normalizedAnswer = normalizeWhitespace(answer)

        return when (exercise.type) {
            ExerciseType.MULTIPLE_CHOICE,
            ExerciseType.MATCHING -> {
                normalizedAnswer.equals(normalizeWhitespace(exercise.vocabularyItem.kurdish), ignoreCase = true) ||
                normalizedAnswer.equals(normalizeWhitespace(exercise.vocabularyItem.english), ignoreCase = true)
            }
            ExerciseType.TRANSLATION -> {
                val acceptable = buildList {
                    add(normalizeWhitespace(exercise.vocabularyItem.french))
                    addAll(extractAcceptableTranslations(exercise.vocabularyItem.kurdish))
                    addAll(extractAcceptableTranslations(exercise.vocabularyItem.english))
                }
                val strippedAnswer = stripLatinDiacritics(normalizedAnswer)
                acceptable.any { candidate ->
                    candidate.equals(normalizedAnswer, ignoreCase = true) ||
                        stripLatinDiacritics(candidate).equals(strippedAnswer, ignoreCase = true)
                }
            }
        }
    }

    private fun normalizeWhitespace(value: String): String {
        return value.trim().replace(WHITESPACE_REGEX, " ")
    }

    /**
     * Strips Latin combining diacritics (U+0300..U+036F) while preserving non-Latin scripts
     * such as Sorani Kurdish characters.
     */
    private fun stripLatinDiacritics(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        return LATIN_DIACRITIC_REGEX.replace(decomposed, "")
    }

    private val PARENTHESIZED_REGEX = Regex("\\(([^)]*)\\)")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val LATIN_DIACRITIC_REGEX = Regex("[\\u0300-\\u036F]")

    /**
     * Calculates the accuracy ratio from a collection of exercise results.
     *
     * @param results List of completed exercise results.
     * @return Score between 0.0f and 1.0f. Returns 0.0f when [results] is empty.
     */
    fun calculateScore(results: List<ExerciseResult>): Float {
        if (results.isEmpty()) return 0f
        val correctCount = results.count { it.isCorrect }
        return (correctCount.toFloat() / results.size.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Calculates percentage accuracy between correct count and total count safely.
     */
    fun calculateAccuracy(correctCount: Int, totalCount: Int): Float {
        if (totalCount <= 0 || correctCount <= 0) return 0f
        return (correctCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    }
}
