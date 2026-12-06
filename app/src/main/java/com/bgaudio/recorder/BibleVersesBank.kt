package com.bgaudio.recorder

data class BibleVerse(
    val reference: String,
    val text: String
)

object BibleVersesBank {

    val categories: List<Pair<String, List<BibleVerse>>> = listOf(
        "Verses Against Fear" to listOf(
            BibleVerse("2 Timothy 1:7", "For God has not given us a spirit of fear, but of power and of love and of a sound mind."),
            BibleVerse("Isaiah 41:10", "Fear not, for I am with you; be not dismayed, for I am your God. I will strengthen you, yes, I will help you."),
            BibleVerse("Psalm 23:4", "Even though I walk through the valley of the shadow of death, I will fear no evil, for You are with me."),
            BibleVerse("Psalm 27:1", "The Lord is my light and my salvation; whom shall I fear? The Lord is the strength of my life; of whom shall I be afraid?"),
            BibleVerse("Joshua 1:9", "Have I not commanded you? Be strong and of good courage; do not be afraid, nor be dismayed, for the Lord your God is with you wherever you go."),
            BibleVerse("Psalm 34:4", "I sought the Lord, and He heard me, and delivered me from all my fears."),
            BibleVerse("Isaiah 43:1", "Fear not, for I have redeemed you; I have called you by your name; you are Mine."),
            BibleVerse("Deuteronomy 31:6", "Be strong and of good courage, do not fear nor be afraid of them; for the Lord your God, He is the One who goes with you."),
            BibleVerse("Psalm 56:3", "Whenever I am afraid, I will trust in You."),
            BibleVerse("John 14:27", "Peace I leave with you, My peace I give to you; let not your heart be troubled, neither let it be afraid.")
        ),
        "Success & Prosperity" to listOf(
            BibleVerse("Joshua 1:8", "This Book of the Law shall not depart from your mouth, but you shall meditate in it day and night... For then you will make your way prosperous, and then you will have good success."),
            BibleVerse("Psalm 1:3", "He shall be like a tree planted by the rivers of water, that brings forth its fruit in its season... and whatever he does shall prosper."),
            BibleVerse("Deuteronomy 28:12", "The Lord will open to you His good treasure, the heavens, to give the rain to your land in its season, and to bless all the work of your hand."),
            BibleVerse("Proverbs 16:3", "Commit your works to the Lord, and your thoughts will be established."),
            BibleVerse("Jeremiah 29:11", "For I know the thoughts that I think toward you, says the Lord, thoughts of peace and not of evil, to give you a future and a hope."),
            BibleVerse("3 John 1:2", "Beloved, I pray that you may prosper in all things and be in health, just as your soul prospers."),
            BibleVerse("Proverbs 22:29", "Do you see a man who excels in his work? He will stand before kings; he will not stand before unknown men."),
            BibleVerse("Psalm 128:2", "When you eat the labor of your hands, you shall be happy, and it shall be well with you."),
            BibleVerse("Ecclesiastes 9:10", "Whatever your hand finds to do, do it with your might.")
        ),
        "Singles & Waiting on God" to listOf(
            BibleVerse("Proverbs 18:22", "He who finds a wife finds a good thing, and obtains favor from the Lord."),
            BibleVerse("Proverbs 19:14", "Houses and riches are an inheritance from fathers, but a prudent wife is from the Lord."),
            BibleVerse("Psalm 27:14", "Wait on the Lord; be of good courage, and He shall strengthen your heart; wait, I say, on the Lord!"),
            BibleVerse("Isaiah 34:16", "Search from the book of the Lord, and read: not one of these shall fail; not one shall lack her mate."),
            BibleVerse("Psalm 37:4", "Delight yourself also in the Lord, and He shall give you the desires of your heart."),
            BibleVerse("Ecclesiastes 3:11", "He has made everything beautiful in its time."),
            BibleVerse("Ruth 3:11", "And now, my daughter, do not fear. I will do for you all that you request, for all the people of my town know that you are a virtuous woman."),
            BibleVerse("1 Corinthians 7:32-34", "Focus on pleasing the Lord in your single season with undivided devotion, trusting His timing for your future.")
        ),
        "Waiting Mothers & Fruitfulness" to listOf(
            BibleVerse("Psalm 113:9", "He grants the barren woman a home, like a joyful mother of children. Praise the Lord!"),
            BibleVerse("Exodus 23:26", "No one shall suffer miscarriage or be barren in your land; I will fulfill the number of your days."),
            BibleVerse("Deuteronomy 7:14", "You shall be blessed above all peoples; there shall not be a male or female barren among you."),
            BibleVerse("1 Samuel 1:27", "For this child I prayed, and the Lord has granted me my petition which I asked of Him."),
            BibleVerse("Psalm 127:3", "Behold, children are a heritage from the Lord, the fruit of the womb is a reward."),
            BibleVerse("Genesis 21:1-2", "And the Lord visited Sarah as He had said, and the Lord did for Sarah as He had spoken. For Sarah conceived and bore Abraham a son in his old age."),
            BibleVerse("Isaiah 54:1", "Sing, O barren, you who have not borne! Break forth into singing, and cry aloud!"),
            BibleVerse("Luke 1:37", "For with God nothing will be impossible.")
        ),
        "Longevity & Good Health" to listOf(
            BibleVerse("Psalm 91:16", "With long life I will satisfy him, and show him My salvation."),
            BibleVerse("Proverbs 3:1-2", "My son, do not forget my law, but let your heart keep my commands; for length of days and long life and peace they will add to you."),
            BibleVerse("Exodus 23:25", "So you shall serve the Lord your God, and He will bless your bread and your water. And I will take sickness away from the midst of you."),
            BibleVerse("Psalm 118:17", "I shall not die, but live, and declare the works of the Lord."),
            BibleVerse("Isaiah 40:31", "But those who wait on the Lord shall renew their strength; they shall mount up with wings like eagles, they shall run and not be weary."),
            BibleVerse("Psalm 103:2-5", "Bless the Lord, O my soul... who heals all your diseases, who redeems your life from destruction, so that your youth is renewed like the eagle's."),
            BibleVerse("Proverbs 4:10", "Hear, my son, and receive my sayings, and the years of your life will be many."),
            BibleVerse("Isaiah 46:4", "Even to your old age, I am He, and even to gray hairs I will carry you!")
        ),
        "Academic & Wisdom" to listOf(
            BibleVerse("James 1:5", "If any of you lacks wisdom, let him ask of God, who gives to all liberally and without reproach, and it will be given to him."),
            BibleVerse("Daniel 1:17", "As for these four young men, God gave them knowledge and skill in all literature and wisdom; and Daniel had understanding in all visions and dreams."),
            BibleVerse("Proverbs 2:6", "For the Lord gives wisdom; from His mouth come knowledge and understanding."),
            BibleVerse("Psalm 119:99", "I have more understanding than all my teachers, for Your testimonies are my meditation."),
            BibleVerse("Proverbs 4:7", "Wisdom is the principal thing; therefore get wisdom. And in all your getting, get understanding."),
            BibleVerse("Proverbs 1:7", "The fear of the Lord is the beginning of knowledge, but fools despise wisdom and instruction."),
            BibleVerse("Colossians 2:3", "In Christ are hidden all the treasures of wisdom and knowledge."),
            BibleVerse("Deuteronomy 28:13", "And the Lord will make you the head and not the tail; you shall be above only, and not be beneath.")
        ),
        "Victory & Overcoming" to listOf(
            BibleVerse("Romans 8:37", "Yet in all these things we are more than conquerors through Him who loved us."),
            BibleVerse("1 John 5:4", "For whatever is born of God overcomes the world. And this is the victory that has overcome the world—our faith."),
            BibleVerse("1 Corinthians 15:57", "But thanks be to God, who gives us the victory through our Lord Jesus Christ."),
            BibleVerse("Isaiah 54:17", "No weapon formed against you shall prosper, and every tongue which rises against you in judgment You shall condemn."),
            BibleVerse("Deuteronomy 20:4", "For the Lord your God is He who goes with you, to fight for you against your enemies, to save you."),
            BibleVerse("2 Corinthians 2:14", "Now thanks be to God who always leads us in triumph in Christ."),
            BibleVerse("Psalm 44:5", "Through You we will push down our enemies; through Your name we will trample those who rise up against us."),
            BibleVerse("Exodus 14:14", "The Lord will fight for you, and you shall hold your peace.")
        ),
        "Peace & Comfort" to listOf(
            BibleVerse("Philippians 4:6-7", "Be anxious for nothing, but in everything by prayer and supplication, with thanksgiving, let your requests be made known to God; and the peace of God, which surpasses all understanding, will guard your hearts and minds."),
            BibleVerse("Psalm 46:1", "God is our refuge and strength, a very present help in trouble."),
            BibleVerse("Matthew 11:28", "Come to Me, all you who labor and are heavy laden, and I will give you rest."),
            BibleVerse("Isaiah 26:3", "You will keep him in perfect peace, whose mind is stayed on You, because he trusts in You."),
            BibleVerse("Psalm 34:18", "The Lord is near to those who have a broken heart, and saves such as have a contrite spirit.")
        ),
        "Strength & Faith" to listOf(
            BibleVerse("Philippians 4:13", "I can do all things through Christ who strengthens me."),
            BibleVerse("Mark 9:23", "If you can believe, all things are possible to him who believes."),
            BibleVerse("Hebrews 11:1", "Now faith is the substance of things hoped for, the evidence of things not seen."),
            BibleVerse("Nehemiah 8:10", "Do not sorrow, for the joy of the Lord is your strength."),
            BibleVerse("2 Corinthians 12:9", "My grace is sufficient for you, for My strength is made perfect in weakness.")
        ),
        "Protection & Safety" to listOf(
            BibleVerse("Psalm 91:1-2", "He who dwells in the secret place of the Most High shall abide under the shadow of the Almighty."),
            BibleVerse("Psalm 121:7-8", "The Lord shall preserve you from all evil; He shall preserve your soul. The Lord shall preserve your going out and your coming in from this time forth, and even forevermore."),
            BibleVerse("Proverbs 18:10", "The name of the Lord is a strong tower; the righteous run to it and are safe."),
            BibleVerse("Psalm 23:1", "The Lord is my shepherd; I shall not want."),
            BibleVerse("2 Thessalonians 3:3", "But the Lord is faithful, who will establish you and guard you from the evil one.")
        )
    )
}
