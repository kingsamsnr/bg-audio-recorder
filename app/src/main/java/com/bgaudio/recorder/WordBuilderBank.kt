package com.bgaudio.recorder

data class WordEntry(
    val word: String,
    val meaning: String,
    val example: String,
    val meaning2: String = "",
    val example1b: String = "",
    val example2a: String = "",
    val example2b: String = ""
)

object WordBuilderBank {

    /** Formats a word's meanings & examples clearly with Meaning 1, Meaning 2, and multiple examples. */
    fun formatMeaningsAndExamples(entry: WordEntry): Pair<String, String> {
        val parts = entry.meaning.split(";").map { it.trim() }.filter { it.isNotEmpty() }
        val m1 = parts.firstOrNull() ?: entry.meaning
        val m2 = entry.meaning2.ifBlank { parts.drop(1).joinToString("; ") }

        val meaningText = buildString {
            append("Meaning 1: $m1")
            if (m2.isNotBlank()) {
                append("\n\nMeaning 2: $m2")
            }
        }

        val exampleText = buildString {
            append("• Example 1: ${entry.example}")
            if (entry.example1b.isNotBlank()) {
                append("\n• Example 2: ${entry.example1b}")
            }
            if (entry.example2a.isNotBlank()) {
                append("\n• Usage 2a: ${entry.example2a}")
            }
            if (entry.example2b.isNotBlank()) {
                append("\n• Usage 2b: ${entry.example2b}")
            }
        }
        return meaningText to exampleText
    }

    val longestWords: List<WordEntry> = listOf(
        WordEntry(
            "Pneumonoultramicroscopicsilicovolcanoconiosis (45 letters)",
            "A lung disease caused by breathing in very fine volcanic ash or silica dust.",
            "Miners wear masks so they don't get pneumonoultramicroscopicsilicovolcanoconiosis.",
            meaning2 = "Famous as the longest word in major English dictionaries.",
            example1b = "Volcanic ash researchers study how to prevent it.",
            example2a = "Spelling bee champions often memorize this 45-letter giant!",
            example2b = "Break it into chunks like 'pneumono-ultra-microscopic' to read it."
        ),
        WordEntry(
            "Hippopotomonstrosesquippedaliophobia (36 letters)",
            "An ironic name for the fear of long words.",
            "Reading giant medical terms gave him hippopotomonstrosesquippedaliophobia.",
            meaning2 = "A playful word coined by combining 'sesquipedalian' (long word) and 'phobia'.",
            example1b = "Breaking long words into syllables cures that fear fast!",
            example2a = "Teachers love sharing hippopotomonstrosesquippedaliophobia as a fun joke.",
            example2b = "It is ironically one of the longest words in English."
        ),
        WordEntry(
            "Supercalifragilisticexpialidocious (34 letters)",
            "Extraordinarily good, wonderful, or fantastic.",
            "Her performance on stage was simply supercalifragilisticexpialidocious!",
            meaning2 = "A joyful nonsense word popularized by the movie Mary Poppins.",
            example1b = "The kids cheered, 'Today's picnic is supercalifragilisticexpialidocious!'",
            example2a = "Use it when regular words like 'great' feel too small.",
            example2b = "It is one of the most famous long words in pop culture."
        ),
        WordEntry(
            "Pseudopseudohypoparathyroidism (30 letters)",
            "A rare inherited medical condition affecting calcium levels in the body.",
            "The doctor explained pseudopseudohypoparathyroidism in simple terms.",
            meaning2 = "The longest non-coined medical word in common dictionaries.",
            example1b = "Endocrinologists study how hormones balance calcium.",
            example2a = "Prefix 'pseudo-pseudo' means it mimics another condition.",
            example2b = "Medical students break it into root parts to remember it."
        ),
        WordEntry(
            "Floccinaucinihilipilification (29 letters)",
            "The habit of deciding that something has zero value or is worthless.",
            "Dismissing every new idea without testing it is pure floccinaucinihilipilification.",
            meaning2 = "Formed from four Latin words meaning 'at nothing' or 'little'.",
            example1b = "Good critics test fairly instead of practicing floccinaucinihilipilification.",
            example2a = "It is famous in British parliamentary debates.",
            example2b = "Four Latin roots combine to make 29 letters."
        ),
        WordEntry(
            "Antidisestablishmentarianism (28 letters)",
            "Opposition to removing state support from an established church.",
            "They debated antidisestablishmentarianism in history class.",
            meaning2 = "A classic 19th-century British political term.",
            example1b = "Notice how prefixes 'anti-' and 'dis-' stack together.",
            example2a = "Spelling bees use it to test prefix and suffix mastery.",
            example2b = "It has 28 letters and 12 syllables!"
        ),
        WordEntry(
            "Honorificabilitudinitatibus (27 letters)",
            "The state of being able to achieve honors.",
            "Shakespeare joked with the giant word honorificabilitudinitatibus.",
            meaning2 = "The longest word used in all of William Shakespeare's plays.",
            example1b = "It appears in Love's Labour's Lost.",
            example2a = "It alternates consonants and vowels almost all the way through!",
            example2b = "Actors practice saying it smoothly in one breath."
        ),
        WordEntry(
            "Electroencephalographically (27 letters)",
            "Measured by recording electrical activity in the brain.",
            "Sleep stages were tracked electroencephalographically in the lab.",
            meaning2 = "Relating to an EEG brain-wave scan.",
            example1b = "Neurologists study deep sleep electroencephalographically.",
            example2a = "'Electro' (electric) + 'encephalo' (brain) + 'graph' (record).",
            example2b = "Doctors use EEGs safely every day."
        ),
        WordEntry(
            "Prestidigitation (16 letters — Akeelah & the Bee!)",
            "Sleight of hand; clever magic tricks done with fast, skilled fingers.",
            "The magician's prestidigitation made coins vanish right before our eyes!",
            meaning2 = "From Latin 'praesto' (ready/nimble) + 'digitus' (finger).",
            example1b = "Card illusions rely on years of quiet prestidigitation practice.",
            example2a = "In 'Akeelah and the Bee', spelling 'prestidigitation' was a famous triumph!",
            example2b = "Pianists and magicians both train nimble prestidigitation."
        ),
        WordEntry(
            "Chiaroscurist (13 letters — Akeelah & the Bee!)",
            "An artist who uses strong contrasts between light and dark shadow.",
            "Rembrandt was a master chiaroscurist whose portraits glowed.",
            meaning2 = "From Italian 'chiaro' (bright/clear) + 'scuro' (dark).",
            example1b = "A chiaroscurist paints dramatic beams of light in dark rooms.",
            example2a = "Cinematographers borrow chiaroscurist lighting for moody films.",
            example2b = "Featured in classic spelling bee championships!"
        ),
        WordEntry(
            "Xanthosis (9 letters — Akeelah & the Bee!)",
            "A yellowish discoloration of the skin, often from eating lots of carrots.",
            "Eating too many carrots can cause harmless xanthosis on your palms!",
            meaning2 = "From Greek 'xanthos' meaning yellow.",
            example1b = "Doctors distinguish harmless xanthosis from jaundice quickly.",
            example2a = "Akeelah nailed 'xanthosis' by remembering Greek root 'xanth-'!",
            example2b = "Carotenoids give pumpkins and carrots their bright color."
        ),
        WordEntry(
            "Logorrhea (9 letters — Akeelah & the Bee!)",
            "Excessive, nonstop talking or wordiness.",
            "Nerves gave the speaker a sudden burst of logorrhea!",
            meaning2 = "From Greek 'logos' (word) + 'rhoia' (flow).",
            example1b = "Good editors trim logorrhea down to crisp sentences.",
            example2a = "Knowing Greek roots helps spell tricky words like logorrhea.",
            example2b = "Silence can be a nice break from logorrhea."
        ),
        WordEntry(
            "Pastiche (8 letters — Akeelah & the Bee!)",
            "An artistic work that imitates or blends styles from other famous works.",
            "The movie is a playful pastiche of classic 1960s spy films.",
            meaning2 = "A musical medley or mixed collection.",
            example1b = "Unlike a mean parody, a pastiche honors the original style.",
            example2a = "Her novel weaves a pastiche of letters, songs, and diary notes.",
            example2b = "Spelling bee champs know 'pastiche' comes from French/Italian."
        ),
        WordEntry(
            "Synecdoche (10 letters — Spelling Bee Classic)",
            "A figure of speech where a part represents the whole, or vice versa.",
            "Saying 'all hands on deck' is synecdoche—'hands' means whole sailors!",
            meaning2 = "Common in everyday idioms and poetry.",
            example1b = "Calling a car 'new wheels' is another fun synecdoche.",
            example2a = "'Nice threads!' uses threads to mean a whole outfit.",
            example2b = "Remember 'syn-' (together) + 'ekdoche' (receiving)."
        ),
        WordEntry(
            "Onomatopoeia (12 letters — Spelling Bee Classic)",
            "Words that imitate the actual natural sound they describe.",
            "'Buzz', 'splash', 'sizzle', and 'meow' are all onomatopoeia!",
            meaning2 = "The use of sound-imitating words in poetry and comics.",
            example1b = "Comic books love onomatopoeia like 'BAM!' and 'WHOOSH!'.",
            example2a = "Onomatopoeia makes bedtime stories fun to read aloud.",
            example2b = "Break it down: ono-mato-poeia."
        ),
        WordEntry(
            "Sesquipedalian (14 letters — Spelling Bee Classic)",
            "Given to using very long words, or a word that is very long.",
            "Skip sesquipedalian jargon when talking to beginners!",
            meaning2 = "Literally 'a foot and a half long' in Latin.",
            example1b = "Antidisestablishmentarianism is a famous sesquipedalian word.",
            example2a = "A sesquipedalian professor loved 15-letter adjectives.",
            example2b = "Short clear words beat sesquipedalian speeches."
        ),
        WordEntry(
            "Braggadocio (11 letters — Spelling Bee Classic)",
            "Boastful, arrogant bragging or empty show-off talk.",
            "Real champions let their work speak with zero braggadocio.",
            meaning2 = "A noisy braggart.",
            example1b = "His braggadocio faded fast when the race actually started.",
            example2a = "Humility wins friends faster than braggadocio.",
            example2b = "Named after a boastful character in Spenser's poetry."
        ),
        WordEntry(
            "Escutcheon (10 letters — Spelling Bee Classic)",
            "A shield or emblem bearing a family or city coat of arms.",
            "The stone escutcheon above the castle gate showed a golden lion.",
            meaning2 = "A protective metal plate around a keyhole or light switch.",
            example1b = "Brass escutcheons keep old wooden keyholes from wearing down.",
            example2a = "Keep your reputation clean—'a blot on the escutcheon'.",
            example2b = "A classic championship spelling word!"
        ),
        WordEntry(
            "Cymotrichous (12 letters — Scripps Bee Winner!)",
            "Having wavy hair.",
            "Many people with cymotrichous hair love natural wave creams.",
            meaning2 = "From Greek 'kyma' (wave) + 'thrix' (hair).",
            example1b = "Cymotrichous won the 2002 Scripps National Spelling Bee!",
            example2a = "Greek roots make even rare biology words logical.",
            example2b = "Compare 'cymo-' (wave) with 'lissotrichous' (smooth hair)."
        ),
        WordEntry(
            "Eudaemonia (10 letters — Philosophy & Bee Classic)",
            "Deep human flourishing, well-being, and lasting happiness.",
            "Aristotle taught that eudaemonia grows from virtue and purpose.",
            meaning2 = "A fulfilled, meaningful life.",
            example1b = "Helping others brings deeper eudaemonia than buying gadgets.",
            example2a = "Healthy habits, friendships, and purpose build eudaemonia.",
            example2b = "From Greek 'eu' (good) + 'daimon' (spirit)."
        ),
        WordEntry(
            "Chrysanthemum (13 letters — Spelling Bee Classic)",
            "A popular autumn garden flower with bright layered petals.",
            "Yellow chrysanthemums brightened the porch all October.",
            meaning2 = "From Greek 'chrysos' (gold) + 'anthemon' (flower).",
            example1b = "Chrysanthemum tea is soothing and caffeine-free.",
            example2a = "Remember 'chrys-' = gold, just like chrysalis!",
            example2b = "A beloved spelling test challenge."
        ),
        WordEntry(
            "Bougainvillea (13 letters — Spelling Bee Classic)",
            "A vibrant tropical climbing vine with papery pink, purple, or red bracts.",
            "Bright magenta bougainvillea spilled over the garden wall.",
            meaning2 = "Named after French explorer Louis Antoine de Bougainville.",
            example1b = "Bougainvillea thrives in warm sunshine with little water.",
            example2a = "Watch the silent 'i' before 'ea' when spelling bougainvillea!",
            example2b = "A common sight across West African and Mediterranean homes."
        ),
        WordEntry(
            "Otorhinolaryngological (22 letters)",
            "Relating to the medical study of the ear, nose, and throat (ENT).",
            "The hospital opened a new otorhinolaryngological clinic.",
            meaning2 = "Formed from 'oto' (ear) + 'rhino' (nose) + 'laryngo' (throat).",
            example1b = "Doctors call it ENT for short!",
            example2a = "ENT specialists treat sinus infections and hearing.",
            example2b = "Three Greek body roots combine into 22 letters."
        ),
        WordEntry(
            "Psychoneuroimmunology (21 letters)",
            "The study of how thoughts, the nervous system, and immunity interact.",
            "Psychoneuroimmunology explores how stress affects healing.",
            meaning2 = "Mind-body medical research.",
            example1b = "Laughter and sleep boost immune cells—studied in psychoneuroimmunology!",
            example2a = "Break it into psycho + neuro + immunology.",
            example2b = "Shows how closely mental peace and physical health connect."
        ),
        WordEntry(
            "Counterrevolutionaries (22 letters)",
            "People who oppose or fight against a political revolution.",
            "History books studied both revolutionaries and counterrevolutionaries.",
            meaning2 = "Opponents of rapid social upheaval.",
            example1b = "Prefix 'counter-' means against or opposite.",
            example2a = "Notice how 'counter' + 'revolution' + 'aries' builds cleanly.",
            example2b = "A 22-letter plural noun."
        ),
        WordEntry(
            "Incomprehensibilities (21 letters)",
            "Things that are impossible or very hard to understand.",
            "The dense legal contract was full of incomprehensibilities.",
            meaning2 = "Mysteries beyond easy grasp.",
            example1b = "Good teachers turn incomprehensibilities into simple steps.",
            example2a = "Prefix 'in-' + 'comprehend' + '-ibilities'.",
            example2b = "Clear writing avoids incomprehensibilities."
        ),
        WordEntry(
            "Uncharacteristically (20 letters)",
            "In a way that is unusual for a particular person.",
            "He arrived uncharacteristically late to the morning meeting.",
            meaning2 = "Out of character.",
            example1b = "The quiet library was uncharacteristically loud during the fair.",
            example2a = "Un- + character + -istic + -ally.",
            example2b = "A handy 20-letter adverb."
        ),
        WordEntry(
            "Disproportionately (18 letters)",
            "To an extent that is much larger or smaller than expected.",
            "Small mistakes can disproportionately affect a final exam grade.",
            meaning2 = "Out of balance.",
            example1b = "One loud speaker shouldn't disproportionately dominate a meeting.",
            example2a = "Dis- + proportion + -ate + -ly.",
            example2b = "Keep effort and rest balanced."
        ),
        WordEntry(
            "Telecommunications (18 letters)",
            "The sending of messages, voice, or data over long distances.",
            "Modern smartphones transformed global telecommunications.",
            meaning2 = "Phone, radio, fiber, and satellite networks.",
            example1b = "Fiber cables carry telecommunications under oceans.",
            example2a = "'Tele-' means far away in Greek.",
            example2b = "Engineers keep telecommunications fast and reliable."
        ),
        WordEntry(
            "Electrocardiogram (17 letters)",
            "A test that records the electrical signals of your heart.",
            "The nurse ran an electrocardiogram during his checkup.",
            meaning2 = "Commonly shortened to ECG or EKG.",
            example1b = "An electrocardiogram is quick and completely painless.",
            example2a = "'Cardio' means heart in Greek.",
            example2b = "Athletes sometimes get an ECG before marathons."
        ),
        WordEntry(
            "Misunderstandings (17 letters)",
            "Failures to understand something correctly between people.",
            "Clear communication prevents most workplace misunderstandings.",
            meaning2 = "Small disagreements caused by unclear words.",
            example1b = "Talking face-to-face clears up text misunderstandings fast.",
            example2a = "Mis- + understand + -ings.",
            example2b = "Patience solves misunderstandings."
        ),
        WordEntry(
            "Compartmentalize (16 letters)",
            "To separate thoughts or tasks into distinct mental boxes.",
            "She learned to compartmentalize work stress when she got home.",
            meaning2 = "To divide a space or drawer into sections.",
            example1b = "A bento box compartmentalizes rice, fruit, and veggies.",
            example2a = "Focus improves when you compartmentalize one task at a time.",
            example2b = "16 letters from 'compartment'."
        )
    )

    val beginnerWords: List<WordEntry> by lazy { WordBankBeginner.words + WordBankBeginnerExtra.words }
    val midWords: List<WordEntry> by lazy { WordBankMid.words + WordBankMidExtra.words }
    val advancedWords: List<WordEntry> by lazy { WordBankAdvanced.words + WordBankAdvancedExtra.words }

    val levels: List<Pair<String, List<WordEntry>>> by lazy {
        listOf(
            "Beginner (${beginnerWords.size}+)" to beginnerWords,
            "Intermediate (${midWords.size}+)" to midWords,
            "Advanced (${advancedWords.size}+)" to advancedWords,
            "Longest Words & Spelling Bee (${longestWords.size})" to longestWords
        )
    }

    val allPlayableWords: List<WordEntry> by lazy {
        (beginnerWords + midWords + advancedWords).filter { it.word.length in 3..14 }
    }
}
