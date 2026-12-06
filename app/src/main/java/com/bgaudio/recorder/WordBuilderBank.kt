package com.bgaudio.recorder

data class WordEntry(
    val word: String,
    val meaning: String,
    val example: String
)

object WordBuilderBank {

    val longestWords: List<WordEntry> = listOf(
        WordEntry("Pneumonoultramicroscopicsilicovolcanoconiosis (45 letters)", "A lung disease caused by breathing in very fine volcanic ash or silica dust.", "Miners wear masks so they don't get pneumonoultramicroscopicsilicovolcanoconiosis."),
        WordEntry("Hippopotomonstrosesquippedaliophobia (36 letters)", "An ironic name for the fear of long words.", "Reading giant medical terms gave him hippopotomonstrosesquippedaliophobia."),
        WordEntry("Supercalifragilisticexpialidocious (34 letters)", "Extraordinarily good or wonderful.", "Her performance on stage was simply supercalifragilisticexpialidocious!"),
        WordEntry("Pseudopseudohypoparathyroidism (30 letters)", "A rare inherited medical condition affecting calcium levels.", "The doctor explained pseudopseudohypoparathyroidism in simple terms."),
        WordEntry("Floccinaucinihilipilification (29 letters)", "The habit of deciding that something has zero value or is worthless.", "Dismissing every new idea without testing it is pure floccinaucinihilipilification."),
        WordEntry("Antidisestablishmentarianism (28 letters)", "Opposition to removing state support from an established church.", "They debated antidisestablishmentarianism in history class."),
        WordEntry("Honorificabilitudinitatibus (27 letters)", "The state of being able to achieve honors (used by Shakespeare).", "Shakespeare joked with the giant word honorificabilitudinitatibus."),
        WordEntry("Electroencephalographically (27 letters)", "Measured by recording electrical activity in the brain.", "Sleep stages were tracked electroencephalographically in the lab."),
        WordEntry("Thyroparathyroidectomized (25 letters)", "Having had both the thyroid and parathyroid glands removed.", "The patient was carefully monitored after being thyroparathyroidectomized."),
        WordEntry("Psychoneuroendocrinology (24 letters)", "The study of how the brain, hormones, and emotions interact.", "Stress research often overlaps with psychoneuroendocrinology."),
        WordEntry("Incomprehensibilities (21 letters)", "Things that are impossible or very hard to understand.", "The dense legal contract was full of incomprehensibilities."),
        WordEntry("Uncharacteristically (20 letters)", "In a way that is unusual for a particular person.", "He arrived uncharacteristically late to the morning meeting."),
        WordEntry("Counterrevolutionary (20 letters)", "Opposing a political or social revolution.", "The museum displayed leaflets from counterrevolutionary groups."),
        WordEntry("Disproportionately (18 letters)", "To an extent that is much larger or smaller than expected.", "Small mistakes can disproportionately affect a final exam grade."),
        WordEntry("Telecommunications (18 letters)", "The sending of messages, voice, or data over long distances.", "Modern smartphones transformed global telecommunications."),
        WordEntry("Electrocardiogram (17 letters)", "A test that records the electrical signals of your heart.", "The nurse ran an electrocardiogram during his checkup."),
        WordEntry("Misunderstandings (17 letters)", "Failures to understand something correctly between people.", "Clear communication prevents most workplace misunderstandings."),
        WordEntry("Compartmentalize (16 letters)", "To separate thoughts or tasks into distinct mental boxes.", "She learned to compartmentalize work stress when she got home."),
        WordEntry("Environmentally (15 letters)", "In a way that relates to or protects the natural world.", "Solar panels are an environmentally friendly power choice."),
        WordEntry("Responsibilities (16 letters)", "Duties or tasks that you are expected to take care of.", "Managing a team comes with big responsibilities.")
    )

    val levels: List<Pair<String, List<WordEntry>>> by lazy {
        listOf(
            "Beginner (300+)" to WordBankBeginner.words,
            "Intermediate (300+)" to WordBankMid.words,
            "Advanced (300+)" to WordBankAdvanced.words,
            "Longest Words in the World" to longestWords
        )
    }
}
