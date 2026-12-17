package com.berbersoft.soranfrenchapp.data

/**
 * Identifies the study guide resource category shown inside lesson details.
 */
enum class StudyGuideSectionType {
    GRAMMAR,
    PRONUNCIATION
}

/**
 * A single tip inside a [LessonStudyGuide], pairing a rule explanation with an example.
 */
data class StudyGuideTip(
    val heading: String,
    val explanation: String,
    val example: String
)

/**
 * Structured French-to-Sorani study guide for a specific lesson and resource type.
 */
data class LessonStudyGuide(
    val lessonId: String,
    val title: String,
    val summary: String,
    val tips: List<StudyGuideTip>
)

/**
 * Supplies structured Grammar Notes and Pronunciation Guides for each lesson.
 */
object LessonStudyGuideProvider {

    fun getGuide(lessonId: String, type: StudyGuideSectionType): LessonStudyGuide {
        return when (lessonId) {
            "1" -> greetingsGuide(type)
            "2" -> numbersAndDaysGuide(type)
            "3" -> commonPhrasesGuide(type)
            else -> fallbackGuide(lessonId, type)
        }
    }

    private fun greetingsGuide(type: StudyGuideSectionType): LessonStudyGuide {
        return when (type) {
            StudyGuideSectionType.GRAMMAR -> LessonStudyGuide(
                lessonId = "1",
                title = "Grammar Notes: Greetings & Register",
                summary = "French distinguishes formal (vous) and informal (tu) greetings depending on who you are addressing.",
                tips = listOf(
                    StudyGuideTip(
                        heading = "Formal vs. Informal Greetings",
                        explanation = "Use 'Bonjour' and 'Vous' with strangers, elders, or in shops. Use 'Salut' and 'Tu' with friends and family, similar to respectful Sorani forms.",
                        example = "Bonjour, comment allez-vous? (Formal) / Salut, ça va? (Informal)"
                    ),
                    StudyGuideTip(
                        heading = "Polite Requests with S'il vous plaît",
                        explanation = "Add 'S'il vous plaît' (formal) or 'S'il te plaît' (informal) at the end of requests, just like 'تکایە (tikaya)' in Sorani.",
                        example = "Un café, s'il vous plaît. — تکایە قاوەیەک"
                    ),
                    StudyGuideTip(
                        heading = "Time-of-Day Switching",
                        explanation = "French switches from 'Bonjour' to 'Bonsoir' in the evening, while 'Bonne nuit' is used only when going to sleep.",
                        example = "Bonsoir! (Arrival) -> Bonne nuit! (Before bed)"
                    )
                )
            )
            StudyGuideSectionType.PRONUNCIATION -> LessonStudyGuide(
                lessonId = "1",
                title = "Pronunciation Guide: Greetings",
                summary = "Focus on French nasal vowels and soft final consonants that differ from Sorani Kurdish.",
                tips = listOf(
                    StudyGuideTip(
                        heading = "Nasal 'on' in Bonjour / Bonsoir",
                        explanation = "Do not pronounce a hard 'n' at the end of 'bon'. Let the vowel resonate lightly through the nose before moving to 'j' or 's'.",
                        example = "Bonjour -> bohn-ZHOOR"
                    ),
                    StudyGuideTip(
                        heading = "Silent Final Consonants",
                        explanation = "In 'Salut' and 'Comment', the final '-t' is silent unless linked to a following vowel.",
                        example = "Salut -> sah-LU (silent 't')"
                    ),
                    StudyGuideTip(
                        heading = "French 'r' vs. Sorani 'ڕ'",
                        explanation = "French 'r' is pronounced gently at the back of the throat (uvular), rather than rolled at the tip of the tongue like Sorani 'ڕ'.",
                        example = "Merci -> mehr-SEE"
                    )
                )
            )
        }
    }

    private fun numbersAndDaysGuide(type: StudyGuideSectionType): LessonStudyGuide {
        return when (type) {
            StudyGuideSectionType.GRAMMAR -> LessonStudyGuide(
                lessonId = "2",
                title = "Grammar Notes: Numbers & Days",
                summary = "Days of the week in French are masculine and not capitalized, and numbers combine predictably after 16.",
                tips = listOf(
                    StudyGuideTip(
                        heading = "Lowercase Days of the Week",
                        explanation = "Unlike English, French days of the week ('lundi', 'mardi', etc.) start with a lowercase letter unless they begin a sentence.",
                        example = "Nous avons cours lundi. (We have class on Monday.)"
                    ),
                    StudyGuideTip(
                        heading = "Habitual vs. One-Time Days",
                        explanation = "Place 'le' before a day to mean 'every [day]' (e.g., 'le lundi' = every Monday). Omit 'le' for a single upcoming day.",
                        example = "Le vendredi (every Friday) / Vendredi (this Friday)"
                    ),
                    StudyGuideTip(
                        heading = "Compound Numbers (17–19)",
                        explanation = "From 17 to 19, French combines 'dix' (10) with the single digit using a hyphen.",
                        example = "dix-sept (17), dix-huit (18), dix-neuf (19)"
                    )
                )
            )
            StudyGuideSectionType.PRONUNCIATION -> LessonStudyGuide(
                lessonId = "2",
                title = "Pronunciation Guide: Numbers & Days",
                summary = "Watch for silent endings on numbers and liaison before vowels.",
                tips = listOf(
                    StudyGuideTip(
                        heading = "Silent Final Letters in Numbers",
                        explanation = "Numbers like 'deux' (2), 'trois' (3), and 'vingt' (20) drop their final consonant when standing alone.",
                        example = "deux -> duh / trois -> twah / vingt -> van"
                    ),
                    StudyGuideTip(
                        heading = "Special 'Six' and 'Dix' Endings",
                        explanation = "When counted alone, 'six' and 'dix' end in an 's' sound (sees, dees), but before a consonant-initial noun the 'x' becomes silent.",
                        example = "six (sees) vs. six jours (see zhoor)"
                    ),
                    StudyGuideTip(
                        heading = "The '-di' Ending on Days",
                        explanation = "Monday through Saturday all share the crisp ending '-di' (dee), with 'dimanche' placing the stress at the front.",
                        example = "lundi (luhn-DEE), mardi (mar-DEE), dimanche (dee-MAHNSH)"
                    )
                )
            )
        }
    }

    private fun commonPhrasesGuide(type: StudyGuideSectionType): LessonStudyGuide {
        return when (type) {
            StudyGuideSectionType.GRAMMAR -> LessonStudyGuide(
                lessonId = "3",
                title = "Grammar Notes: Everyday Phrases",
                summary = "Negation wraps around the verb with 'ne ... pas', and polite questions often begin with 'Est-ce que' or inversion.",
                tips = listOf(
                    StudyGuideTip(
                        heading = "Two-Part Negation (ne ... pas)",
                        explanation = "To negate a French verb, place 'ne' (or 'n'' before a vowel) before the verb and 'pas' after it.",
                        example = "Je ne comprends pas. (I don't understand.)"
                    ),
                    StudyGuideTip(
                        heading = "Polite Modals with Pouvoir / Vouloir",
                        explanation = "Combine 'Pouvez-vous' or 'Je voudrais' with an infinitive verb to ask politely for help or service.",
                        example = "Pouvez-vous répéter? / Je voudrais de l'eau."
                    ),
                    StudyGuideTip(
                        heading = "Asking Locations with Où est / Où sont",
                        explanation = "Use 'Où est' for singular nouns and 'Où sont' for plural nouns, matching Sorani 'لەکوێیە / لەکوێن'.",
                        example = "Où est l'hôpital? / Où sont les toilettes?"
                    )
                )
            )
            StudyGuideSectionType.PRONUNCIATION -> LessonStudyGuide(
                lessonId = "3",
                title = "Pronunciation Guide: Everyday Phrases",
                summary = "Flow words smoothly across elisions (l', d', n') and soften 'j' and 'ch' sounds.",
                tips = listOf(
                    StudyGuideTip(
                        heading = "Elision Smooths Vowel Collisions",
                        explanation = "Pronounce 'l'hôpital' or 'j'ai' as a single connected syllable without pausing at the apostrophe.",
                        example = "l'hôpital -> loh-pee-TAHL / j'ai -> zhay"
                    ),
                    StudyGuideTip(
                        heading = "Soft 'ch' vs. Soft 'j'",
                        explanation = "French 'ch' sounds like Sorani 'ش' (sh), whereas 'j' and 'g' (before e/i) sound like Sorani 'ژ' (zh).",
                        example = "chambre (SHAHM-bruh) vs. je (zhuh)"
                    ),
                    StudyGuideTip(
                        heading = "Question Intonation",
                        explanation = "Raise your pitch slightly at the end of yes/no phrases like 'Ça va?' or 'Pouvez-vous m'aider?' just as in natural Sorani speech.",
                        example = "Pouvez-vous répéter? (rising pitch at the end)"
                    )
                )
            )
        }
    }

    private fun fallbackGuide(lessonId: String, type: StudyGuideSectionType): LessonStudyGuide {
        return LessonStudyGuide(
            lessonId = lessonId,
            title = if (type == StudyGuideSectionType.GRAMMAR) "Grammar Notes" else "Pronunciation Guide",
            summary = "Key French-to-Sorani study tips for this lesson.",
            tips = listOf(
                StudyGuideTip(
                    heading = "Practice Active Recall",
                    explanation = "Listen to each French phrase first, then recall its Sorani meaning before revealing the card.",
                    example = "Listen -> Recall -> Check"
                )
            )
        )
    }
}
