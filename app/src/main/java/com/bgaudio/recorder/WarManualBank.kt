package com.bgaudio.recorder

data class PrayerSection(val title: String, val scripture: String, val text: String)

object WarManualBank {
    val morningDeclarations = listOf(
        PrayerSection("My day is established by the Lord", "Psalm 5:3; Psalm 90:17; Psalm 118:24; Psalm 121:7–8; Proverbs 16:3; Isaiah 54:17",
            "Father, I acknowledge You as my refuge, defender and shield. I declare that my life, future and household are in Your hands. Let Your wisdom guide my decisions, Your peace govern my heart and Your Spirit direct my actions."),
        PrayerSection("No weapon formed against me shall prosper", "Isaiah 54:15–17; Isaiah 8:9–10; Numbers 23:19–23; Psalm 33:10–11",
            "Heavenly Father, I stand upon Your Word. Let every false accusation be exposed by truth and every counsel contrary to Your purpose come to nothing. I declare that no weapon formed against me shall prosper."),
        PrayerSection("The Lord shall fight my battles", "Exodus 14:13–14; Deuteronomy 3:22; 2 Chronicles 20:15–17",
            "Father, I surrender every battle that is bigger than my strength. Fight for me according to Your righteousness and wisdom. Where I have no answer, be my answer and where I have no strength, be my strength."),
        PrayerSection("I shall not die, but live", "Psalm 118:17; Psalm 91:14–16; Psalm 121:7–8",
            "Father, preserve my life from evil and teach me to walk in wisdom. I shall not live in fear or recklessness. I shall live to testify of Your goodness."),
        PrayerSection("My destiny shall not be frustrated", "Jeremiah 29:11; Psalm 138:8; Isaiah 45:2; Philippians 1:6",
            "Father, let Your will be accomplished in my life. My future is not cancelled by rejection or delay. The Lord will perfect that which concerns me.")
    )
    val nightDeclarations = listOf(
        PrayerSection("Every battle belongs to the Lord", "Exodus 14:14; Psalm 46:10; Psalm 121:3–4",
            "As I prepare to rest, I surrender every burden into Your hands. I release bitterness and resentment and trust You for peaceful sleep."),
        PrayerSection("No evil shall have dominion over my household", "Psalm 91:5–11; Psalm 4:8; Proverbs 3:24–26",
            "Father, protect my home and family from danger, violence and every form of harm. Let Your peace fill our home."),
        PrayerSection("Every hidden matter shall come into the light", "Luke 8:17; Psalm 64:1–10; Daniel 2:22",
            "Reveal what I need to know for my protection and deliver me from deception, manipulation and false appearances."),
        PrayerSection("I shall not be afraid of the terror by night", "Psalm 91:5–7; Psalm 56:3–4; 2 Timothy 1:7",
            "I reject fear as the ruler of my heart. I acknowledge that God has given me power, love and a sound mind."),
        PrayerSection("My testimony shall be victory", "Psalm 40:1–3; Romans 8:28–39; 2 Corinthians 2:14",
            "I thank You for bringing me through every season. I am more than a conqueror through Christ.")
    )
    val sevenDay = listOf(
        "Day 1 — Divine protection: Psalm 91; Psalm 121; Proverbs 18:10.",
        "Day 2 — Victory over opposition: Isaiah 54:17; Psalm 33:10–11.",
        "Day 3 — Wisdom and direction: Proverbs 3:5–6; Psalm 32:8.",
        "Day 4 — Family and household: Joshua 24:15; Psalm 91; Psalm 121.",
        "Day 5 — Restoration: Joel 2:25–27; Psalm 126.",
        "Day 6 — Spiritual strength: Ephesians 6:10–18; James 4:7.",
        "Day 7 — Thanksgiving and testimony: Psalm 103; Psalm 118; 1 Thessalonians 5:18."
    )
    val specialPrayers = listOf(
        PrayerSection("People plotting against you", "Psalm 2; Psalm 21:11; Isaiah 8:9–10",
            "Father, frustrate every wicked plan and let Your righteous purpose stand."),
        PrayerSection("False accusations", "Psalm 35; Isaiah 54:17; Romans 8:33",
            "Judge every matter by truth and vindicate me according to Your wisdom."),
        PrayerSection("Fear and anxiety", "Psalm 56:3–4; Philippians 4:6–7",
            "Replace fear with Your perfect peace and keep my heart and mind in Christ."),
        PrayerSection("Family protection", "Psalm 91; Psalm 121; Joshua 24:15",
            "Place every member of my household under Your care, wisdom and protection."),
        PrayerSection("Restoration", "Joel 2:25–27; Psalm 126",
            "Restore what can be restored according to Your will and renew my hope.")
    )
}
