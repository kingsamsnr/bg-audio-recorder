package com.bgaudio.recorder

data class BibleVerse(
    val reference: String,
    val text: String
)

data class BibleTopic(
    val title: String,
    val emoji: String,
    val verses: List<BibleVerse>
)

object BibleVersesBank {

    val topics: List<BibleTopic> = listOf(
        BibleTopic(
            "Verses Against Fear",
            "🛡",
            listOf(
                BibleVerse("2 Timothy 1:7", "For God hath not given us the spirit of fear; but of power, and of love, and of a sound mind."),
                BibleVerse("Isaiah 41:10", "Fear thou not; for I am with thee: be not dismayed; for I am thy God: I will strengthen thee; yea, I will help thee."),
                BibleVerse("Psalm 23:4", "Yea, though I walk through the valley of the shadow of death, I will fear no evil: for thou art with me."),
                BibleVerse("Joshua 1:9", "Be strong and of a good courage; be not afraid, neither be thou dismayed: for the LORD thy God is with thee whithersoever thou goest."),
                BibleVerse("Psalm 27:1", "The LORD is my light and my salvation; whom shall I fear? the LORD is the strength of my life; of whom shall I be afraid?"),
                BibleVerse("Psalm 56:3", "What time I am afraid, I will trust in thee."),
                BibleVerse("1 John 4:18", "There is no fear in love; but perfect love casteth out fear."),
                BibleVerse("Deuteronomy 31:6", "Be strong and of a good courage, fear not, nor be afraid of them: for the LORD thy God, he it is that doth go with thee."),
                BibleVerse("Psalm 34:4", "I sought the LORD, and he heard me, and delivered me from all my fears."),
                BibleVerse("Romans 8:15", "For ye have not received the spirit of bondage again to fear; but ye have received the Spirit of adoption.")
            )
        ),
        BibleTopic(
            "Success & Prosperity",
            "🏆",
            listOf(
                BibleVerse("Joshua 1:8", "This book of the law shall not depart out of thy mouth; but thou shalt meditate therein day and night... for then thou shalt make thy way prosperous, and then thou shalt have good success."),
                BibleVerse("Psalm 1:3", "And he shall be like a tree planted by the rivers of water, that bringeth forth his fruit in his season; his leaf also shall not wither; and whatsoever he doeth shall prosper."),
                BibleVerse("Deuteronomy 28:12", "The LORD shall open unto thee his good treasure, the heaven to give the rain unto thy land in his season, and to bless all the work of thine hand."),
                BibleVerse("Proverbs 16:3", "Commit thy works unto the LORD, and thy thoughts shall be established."),
                BibleVerse("3 John 1:2", "Beloved, I wish above all things that thou mayest prosper and be in health, even as thy soul prospereth."),
                BibleVerse("Proverbs 10:4", "He becometh poor that dealeth with a slack hand: but the hand of the diligent maketh rich."),
                BibleVerse("Deuteronomy 8:18", "But thou shalt remember the LORD thy God: for it is he that giveth thee power to get wealth."),
                BibleVerse("Psalm 118:25", "Save now, I beseech thee, O LORD: O LORD, I beseech thee, send now prosperity."),
                BibleVerse("Proverbs 22:29", "Seest thou a man diligent in his business? he shall stand before kings; he shall not stand before mean men."),
                BibleVerse("Isaiah 48:17", "I am the LORD thy God which teacheth thee to profit, which leadeth thee by the way that thou shouldest go.")
            )
        ),
        BibleTopic(
            "Singles & Waiting on God",
            "💍",
            listOf(
                BibleVerse("Proverbs 18:22", "Whoso findeth a wife findeth a good thing, and obtaineth favour of the LORD."),
                BibleVerse("Psalm 37:4", "Delight thyself also in the LORD; and he shall give thee the desires of thine heart."),
                BibleVerse("Ecclesiastes 3:11", "He hath made every thing beautiful in his time."),
                BibleVerse("Jeremiah 29:11", "For I know the thoughts that I think toward you, saith the LORD, thoughts of peace, and not of evil, to give you an expected end."),
                BibleVerse("Isaiah 34:16", "Seek ye out of the book of the LORD, and read: no one of these shall fail, none shall want her mate."),
                BibleVerse("Genesis 2:18", "And the LORD God said, It is not good that the man should be alone; I will make him an help meet for him."),
                BibleVerse("Proverbs 19:14", "House and riches are the inheritance of fathers: and a prudent wife is from the LORD."),
                BibleVerse("Ruth 3:11", "And now, my daughter, fear not; I will do to thee all that thou requirest: for all the city of my people doth know that thou art a virtuous woman."),
                BibleVerse("Psalm 84:11", "No good thing will he withhold from them that walk uprightly."),
                BibleVerse("Song of Solomon 8:7", "Many waters cannot quench love, neither can the floods drown it.")
            )
        ),
        BibleTopic(
            "Waiting Mothers & Fruitfulness",
            "👶",
            listOf(
                BibleVerse("Psalm 113:9", "He maketh the barren woman to keep house, and to be a joyful mother of children. Praise ye the LORD."),
                BibleVerse("1 Samuel 1:27", "For this child I prayed; and the LORD hath given me my petition which I asked of him."),
                BibleVerse("Exodus 23:26", "There shall nothing cast their young, nor be barren, in thy land: the number of thy days I will fulfil."),
                BibleVerse("Psalm 127:3", "Lo, children are an heritage of the LORD: and the fruit of the womb is his reward."),
                BibleVerse("Deuteronomy 7:14", "Thou shalt be blessed above all people: there shall not be male or female barren among you, or among your cattle."),
                BibleVerse("Genesis 21:1", "And the LORD visited Sarah as he had said, and the LORD did unto Sarah as he had spoken."),
                BibleVerse("Isaiah 54:1", "Sing, O barren, thou that didst not bear; break forth into singing, and cry aloud."),
                BibleVerse("Luke 1:37", "For with God nothing shall be impossible."),
                BibleVerse("Psalm 128:3", "Thy wife shall be as a fruitful vine by the sides of thine house: thy children like olive plants round about thy table."),
                BibleVerse("Genesis 30:22", "And God remembered Rachel, and God hearkened to her, and opened her womb.")
            )
        ),
        BibleTopic(
            "Longevity & Good Health",
            "🌿",
            listOf(
                BibleVerse("Psalm 91:16", "With long life will I satisfy him, and shew him my salvation."),
                BibleVerse("Proverbs 3:1-2", "My son, forget not my law; but let thine heart keep my commandments: For length of days, and long life, and peace, shall they add to thee."),
                BibleVerse("Exodus 23:25", "And ye shall serve the LORD your God, and he shall bless thy bread, and thy water; and I will take sickness away from the midst of thee."),
                BibleVerse("Psalm 103:2-3", "Bless the LORD, O my soul, and forget not all his benefits: Who forgiveth all thine iniquities; who healeth all thy diseases."),
                BibleVerse("Isaiah 46:4", "And even to your old age I am he; and even to hoar hairs will I carry you: I have made, and I will bear."),
                BibleVerse("Psalm 92:14", "They shall still bring forth fruit in old age; they shall be fat and flourishing."),
                BibleVerse("Proverbs 4:22", "For they are life unto those that find them, and health to all their flesh."),
                BibleVerse("Jeremiah 30:17", "For I will restore health unto thee, and I will heal thee of thy wounds, saith the LORD."),
                BibleVerse("Psalm 118:17", "I shall not die, but live, and declare the works of the LORD."),
                BibleVerse("Deuteronomy 34:7", "And Moses was an hundred and twenty years old when he died: his eye was not dim, nor his natural force abated.")
            )
        ),
        BibleTopic(
            "Academic & Wisdom",
            "🎓",
            listOf(
                BibleVerse("James 1:5", "If any of you lack wisdom, let him ask of God, that giveth to all men liberally, and upbraideth not; and it shall be given him."),
                BibleVerse("Daniel 1:17", "As for these four children, God gave them knowledge and skill in all learning and wisdom: and Daniel had understanding in all visions and dreams."),
                BibleVerse("Proverbs 2:6", "For the LORD giveth wisdom: out of his mouth cometh knowledge and understanding."),
                BibleVerse("Proverbs 4:7", "Wisdom is the principal thing; therefore get wisdom: and with all thy getting get understanding."),
                BibleVerse("Psalm 119:99", "I have more understanding than all my teachers: for thy testimonies are my meditation."),
                BibleVerse("Colossians 2:3", "In whom are hid all the treasures of wisdom and knowledge."),
                BibleVerse("Proverbs 1:5", "A wise man will hear, and will increase learning; and a man of understanding shall attain unto wise counsels."),
                BibleVerse("Daniel 1:20", "And in all matters of wisdom and understanding, that the king enquired of them, he found them ten times better than all."),
                BibleVerse("Proverbs 9:10", "The fear of the LORD is the beginning of wisdom: and the knowledge of the holy is understanding."),
                BibleVerse("Proverbs 16:16", "How much better is it to get wisdom than gold! and to get understanding rather to be chosen than silver!")
            )
        ),
        BibleTopic(
            "Victory & Overcoming",
            "👑",
            listOf(
                BibleVerse("Romans 8:37", "Nay, in all these things we are more than conquerors through him that loved us."),
                BibleVerse("1 Corinthians 15:57", "But thanks be to God, which giveth us the victory through our Lord Jesus Christ."),
                BibleVerse("1 John 5:4", "For whatsoever is born of God overcometh the world: and this is the victory that overcometh the world, even our faith."),
                BibleVerse("Isaiah 54:17", "No weapon that is formed against thee shall prosper; and every tongue that shall rise against thee in judgment thou shalt condemn."),
                BibleVerse("Deuteronomy 28:7", "The LORD shall cause thine enemies that rise up against thee to be smitten before thy face: they shall come out against thee one way, and flee before thee seven ways."),
                BibleVerse("2 Corinthians 2:14", "Now thanks be unto God, which always causeth us to triumph in Christ."),
                BibleVerse("Psalm 44:5", "Through thee will we push down our enemies: through thy name will we tread them under that rise up against us."),
                BibleVerse("Psalm 18:39", "For thou hast girded me with strength unto the battle: thou hast subdued under me those that rose up against me."),
                BibleVerse("Revelation 12:11", "And they overcame him by the blood of the Lamb, and by the word of their testimony."),
                BibleVerse("Exodus 14:14", "The LORD shall fight for you, and ye shall hold your peace.")
            )
        ),
        BibleTopic(
            "Peace & Comfort",
            "🕊",
            listOf(
                BibleVerse("John 14:27", "Peace I leave with you, my peace I give unto you: not as the world giveth, give I unto you. Let not your heart be troubled, neither let it be afraid."),
                BibleVerse("Philippians 4:7", "And the peace of God, which passeth all understanding, shall keep your hearts and minds through Christ Jesus."),
                BibleVerse("Isaiah 26:3", "Thou wilt keep him in perfect peace, whose mind is stayed on thee: because he trusteth in thee."),
                BibleVerse("Matthew 11:28", "Come unto me, all ye that labour and are heavy laden, and I will give you rest."),
                BibleVerse("Psalm 4:8", "I will both lay me down in peace, and sleep: for thou, LORD, only makest me dwell in safety."),
                BibleVerse("2 Corinthians 1:3-4", "Blessed be God, even the Father of our Lord Jesus Christ, the Father of mercies, and the God of all comfort."),
                BibleVerse("Psalm 29:11", "The LORD will give strength unto his people; the LORD will bless his people with peace."),
                BibleVerse("Psalm 34:18", "The LORD is nigh unto them that are of a broken heart; and saveth such as be of a contrite spirit."),
                BibleVerse("John 16:33", "These things I have spoken unto you, that in me ye might have peace. In the world ye shall have tribulation: but be of good cheer; I have overcome the world."),
                BibleVerse("Colossians 3:15", "And let the peace of God rule in your hearts, to the which also ye are called in one body; and be ye thankful.")
            )
        ),
        BibleTopic(
            "Strength & Faith",
            "💪",
            listOf(
                BibleVerse("Philippians 4:13", "I can do all things through Christ which strengtheneth me."),
                BibleVerse("Isaiah 40:31", "But they that wait upon the LORD shall renew their strength; they shall mount up with wings as eagles; they shall run, and not be weary."),
                BibleVerse("Hebrews 11:1", "Now faith is the substance of things hoped for, the evidence of things not seen."),
                BibleVerse("Mark 9:23", "Jesus said unto him, If thou canst believe, all things are possible to him that believeth."),
                BibleVerse("2 Corinthians 5:7", "For we walk by faith, not by sight."),
                BibleVerse("Nehemiah 8:10", "For the joy of the LORD is your strength."),
                BibleVerse("Psalm 46:1", "God is our refuge and strength, a very present help in trouble."),
                BibleVerse("Psalm 18:32", "It is God that girdeth me with strength, and maketh my way perfect."),
                BibleVerse("Matthew 17:20", "If ye have faith as a grain of mustard seed... nothing shall be impossible unto you."),
                BibleVerse("Habakkuk 3:19", "The LORD God is my strength, and he will make my feet like hinds' feet.")
            )
        ),
        BibleTopic(
            "Protection & Safety",
            "🏰",
            listOf(
                BibleVerse("Psalm 91:1-2", "He that dwelleth in the secret place of the most High shall abide under the shadow of the Almighty."),
                BibleVerse("Psalm 121:7-8", "The LORD shall preserve thee from all evil: he shall preserve thy soul. The LORD shall preserve thy going out and thy coming in from this time forth, and even for evermore."),
                BibleVerse("Proverbs 18:10", "The name of the LORD is a strong tower: the righteous runneth into it, and is safe."),
                BibleVerse("Psalm 91:11", "For he shall give his angels charge over thee, to keep thee in all thy ways."),
                BibleVerse("2 Thessalonians 3:3", "But the Lord is faithful, who shall stablish you, and keep you from evil."),
                BibleVerse("Psalm 34:7", "The angel of the LORD encampeth round about them that fear him, and delivereth them."),
                BibleVerse("Psalm 125:2", "As the mountains are round about Jerusalem, so the LORD is round about his people from henceforth even for ever."),
                BibleVerse("Isaiah 43:2", "When thou passest through the waters, I will be with thee; and through the rivers, they shall not overflow thee."),
                BibleVerse("Psalm 46:7", "The LORD of hosts is with us; the God of Jacob is our refuge."),
                BibleVerse("Proverbs 3:23", "Then shalt thou walk in thy way safely, and thy foot shall not stumble.")
            )
        ),
        BibleTopic(
            "Marriage & Family Love",
            "🏠",
            listOf(
                BibleVerse("1 Corinthians 13:4-5", "Charity suffereth long, and is kind; charity envieth not; charity vaunteth not itself, is not puffed up."),
                BibleVerse("Ecclesiastes 4:9-10", "Two are better than one; because they have a good reward for their labour. For if they fall, the one will lift up his fellow."),
                BibleVerse("Colossians 3:14", "And above all these things put on charity, which is the bond of perfectness."),
                BibleVerse("Joshua 24:15", "As for me and my house, we will serve the LORD."),
                BibleVerse("Proverbs 22:6", "Train up a child in the way he should go: and when he is old, he will not depart from it."),
                BibleVerse("Ephesians 4:2-3", "With all lowliness and meekness, with longsuffering, forbearing one another in love; endeavouring to keep the unity of the Spirit in the bond of peace."),
                BibleVerse("1 Peter 4:8", "And above all things have fervent charity among yourselves: for charity shall cover the multitude of sins."),
                BibleVerse("Mark 10:9", "What therefore God hath joined together, let not man put asunder."),
                BibleVerse("Proverbs 24:3", "Through wisdom is an house builded; and by understanding it is established."),
                BibleVerse("Psalm 128:1-2", "Blessed is every one that feareth the LORD; that walketh in his ways. For thou shalt eat the labour of thine hands: happy shalt thou be.")
            )
        ),
        BibleTopic(
            "Financial Breakthrough & Provision",
            "🌾",
            listOf(
                BibleVerse("Philippians 4:19", "But my God shall supply all your need according to his riches in glory by Christ Jesus."),
                BibleVerse("Malachi 3:10", "Bring ye all the tithes into the storehouse... and prove me now herewith, saith the LORD of hosts, if I will not open you the windows of heaven, and pour you out a blessing."),
                BibleVerse("Luke 6:38", "Give, and it shall be given unto you; good measure, pressed down, and shaken together, and running over."),
                BibleVerse("Psalm 23:1", "The LORD is my shepherd; I shall not want."),
                BibleVerse("2 Corinthians 9:8", "And God is able to make all grace abound toward you; that ye, always having all sufficiency in all things, may abound to every good work."),
                BibleVerse("Psalm 37:25", "I have been young, and now am old; yet have I not seen the righteous forsaken, nor his seed begging bread."),
                BibleVerse("Proverbs 11:25", "The liberal soul shall be made fat: and he that watereth shall be watered also himself."),
                BibleVerse("Deuteronomy 28:8", "The LORD shall command the blessing upon thee in thy storehouses, and in all that thou settest thine hand unto."),
                BibleVerse("Matthew 6:33", "But seek ye first the kingdom of God, and his righteousness; and all these things shall be added unto you."),
                BibleVerse("Psalm 34:10", "The young lions do lack, and suffer hunger: but they that seek the LORD shall not want any good thing.")
            )
        ),
        BibleTopic(
            "Forgiveness & Mercy",
            "🤍",
            listOf(
                BibleVerse("1 John 1:9", "If we confess our sins, he is faithful and just to forgive us our sins, and to cleanse us from all unrighteousness."),
                BibleVerse("Ephesians 4:32", "And be ye kind one to another, tenderhearted, forgiving one another, even as God for Christ's sake hath forgiven you."),
                BibleVerse("Psalm 103:12", "As far as the east is from the west, so far hath he removed our transgressions from us."),
                BibleVerse("Colossians 3:13", "Forbearing one another, and forgiving one another, if any man have a quarrel against any: even as Christ forgave you, so also do ye."),
                BibleVerse("Lamentations 3:22-23", "It is of the LORD'S mercies that we are not consumed, because his compassions fail not. They are new every morning: great is thy faithfulness."),
                BibleVerse("Micah 7:18", "Who is a God like unto thee, that pardoneth iniquity... he retaineth not his anger for ever, because he delighteth in mercy."),
                BibleVerse("Matthew 6:14", "For if ye forgive men their trespasses, your heavenly Father will also forgive you."),
                BibleVerse("Isaiah 1:18", "Though your sins be as scarlet, they shall be as white as snow."),
                BibleVerse("Psalm 86:5", "For thou, Lord, art good, and ready to forgive; and plenteous in mercy unto all them that call upon thee."),
                BibleVerse("Hebrews 4:16", "Let us therefore come boldly unto the throne of grace, that we may obtain mercy, and find grace to help in time of need.")
            )
        ),
        BibleTopic(
            "Healing & Restoration",
            "✨",
            listOf(
                BibleVerse("Isaiah 53:5", "But he was wounded for our transgressions, he was bruised for our iniquities: the chastisement of our peace was upon him; and with his stripes we are healed."),
                BibleVerse("Psalm 147:3", "He healeth the broken in heart, and bindeth up their wounds."),
                BibleVerse("Joel 2:25", "And I will restore to you the years that the locust hath eaten."),
                BibleVerse("Psalm 30:2", "O LORD my God, I cried unto thee, and thou hast healed me."),
                BibleVerse("James 5:15", "And the prayer of faith shall save the sick, and the Lord shall raise him up."),
                BibleVerse("Psalm 41:3", "The LORD will strengthen him upon the bed of languishing: thou wilt make all his bed in his sickness."),
                BibleVerse("Malachi 4:2", "But unto you that fear my name shall the Sun of righteousness arise with healing in his wings."),
                BibleVerse("Matthew 8:17", "Himself took our infirmities, and bare our sicknesses."),
                BibleVerse("Psalm 107:20", "He sent his word, and healed them, and delivered them from their destructions."),
                BibleVerse("1 Peter 5:10", "But the God of all grace... after that ye have suffered a while, make you perfect, stablish, strengthen, settle you.")
            )
        ),
        BibleTopic(
            "Guidance & Direction",
            "🧭",
            listOf(
                BibleVerse("Proverbs 3:5-6", "Trust in the LORD with all thine heart; and lean not unto thine own understanding. In all thy ways acknowledge him, and he shall direct thy paths."),
                BibleVerse("Psalm 32:8", "I will instruct thee and teach thee in the way which thou shalt go: I will guide thee with mine eye."),
                BibleVerse("Psalm 119:105", "Thy word is a lamp unto my feet, and a light unto my path."),
                BibleVerse("Isaiah 30:21", "And thine ears shall hear a word behind thee, saying, This is the way, walk ye in it."),
                BibleVerse("Psalm 37:23", "The steps of a good man are ordered by the LORD: and he delighteth in his way."),
                BibleVerse("John 16:13", "Howbeit when he, the Spirit of truth, is come, he will guide you into all truth."),
                BibleVerse("Psalm 25:9", "The meek will he guide in judgment: and the meek will he teach his way."),
                BibleVerse("Proverbs 16:9", "A man's heart deviseth his way: but the LORD directeth his steps."),
                BibleVerse("Isaiah 58:11", "And the LORD shall guide thee continually, and satisfy thy soul in drought."),
                BibleVerse("Psalm 48:14", "For this God is our God for ever and ever: he will be our guide even unto death.")
            )
        ),
        BibleTopic(
            "Gratitude & Thanksgiving",
            "🙌",
            listOf(
                BibleVerse("1 Thessalonians 5:18", "In every thing give thanks: for this is the will of God in Christ Jesus concerning you."),
                BibleVerse("Psalm 107:1", "O give thanks unto the LORD, for he is good: for his mercy endureth for ever."),
                BibleVerse("Psalm 100:4", "Enter into his gates with thanksgiving, and into his courts with praise: be thankful unto him, and bless his name."),
                BibleVerse("Colossians 3:17", "And whatsoever ye do in word or deed, do all in the name of the Lord Jesus, giving thanks to God and the Father by him."),
                BibleVerse("Psalm 118:24", "This is the day which the LORD hath made; we will rejoice and be glad in it."),
                BibleVerse("James 1:17", "Every good gift and every perfect gift is from above, and cometh down from the Father of lights."),
                BibleVerse("Psalm 136:1", "O give thanks unto the LORD; for he is good: for his mercy endureth for ever."),
                BibleVerse("Philippians 4:6", "Be careful for nothing; but in every thing by prayer and supplication with thanksgiving let your requests be made known unto God."),
                BibleVerse("Psalm 9:1", "I will praise thee, O LORD, with my whole heart; I will shew forth all thy marvellous works."),
                BibleVerse("Ephesians 5:20", "Giving thanks always for all things unto God and the Father in the name of our Lord Jesus Christ.")
            )
        ),
        BibleTopic(
            "Patience & Perseverance",
            "⏳",
            listOf(
                BibleVerse("Galatians 6:9", "And let us not be weary in well doing: for in due season we shall reap, if we faint not."),
                BibleVerse("James 1:12", "Blessed is the man that endureth temptation: for when he is tried, he shall receive the crown of life."),
                BibleVerse("Romans 12:12", "Rejoicing in hope; patient in tribulation; continuing instant in prayer."),
                BibleVerse("Hebrews 10:36", "For ye have need of patience, that, after ye have done the will of God, ye might receive the promise."),
                BibleVerse("Psalm 27:14", "Wait on the LORD: be of good courage, and he shall strengthen thine heart: wait, I say, on the LORD."),
                BibleVerse("Romans 5:3-4", "Knowing that tribulation worketh patience; and patience, experience; and experience, hope."),
                BibleVerse("Proverbs 14:29", "He that is slow to wrath is of great understanding: but he that is hasty of spirit exalteth folly."),
                BibleVerse("James 5:7", "Be patient therefore, brethren, unto the coming of the Lord. Behold, the husbandman waiteth for the precious fruit of the earth."),
                BibleVerse("Psalm 40:1", "I waited patiently for the LORD; and he inclined unto me, and heard my cry."),
                BibleVerse("2 Timothy 2:12", "If we suffer, we shall also reign with him.")
            )
        ),
        BibleTopic(
            "Prayer & Answered Prayers",
            "🙏",
            listOf(
                BibleVerse("Jeremiah 33:3", "Call unto me, and I will answer thee, and shew thee great and mighty things, which thou knowest not."),
                BibleVerse("Matthew 7:7", "Ask, and it shall be given you; seek, and ye shall find; knock, and it shall be opened unto you."),
                BibleVerse("Mark 11:24", "Therefore I say unto you, What things soever ye desire, when ye pray, believe that ye receive them, and ye shall have them."),
                BibleVerse("1 John 5:14", "And this is the confidence that we have in him, that, if we ask any thing according to his will, he heareth us."),
                BibleVerse("James 5:16", "The effectual fervent prayer of a righteous man availeth much."),
                BibleVerse("John 15:7", "If ye abide in me, and my words abide in you, ye shall ask what ye will, and it shall be done unto you."),
                BibleVerse("Psalm 65:2", "O thou that hearest prayer, unto thee shall all flesh come."),
                BibleVerse("Isaiah 65:24", "And it shall come to pass, that before they call, I will answer; and while they are yet speaking, I will hear."),
                BibleVerse("Matthew 21:22", "And all things, whatsoever ye shall ask in prayer, believing, ye shall receive."),
                BibleVerse("Psalm 34:17", "The righteous cry, and the LORD heareth, and delivereth them out of all their troubles.")
            )
        ),
        BibleTopic(
            "Youth & Purpose",
            "🌱",
            listOf(
                BibleVerse("1 Timothy 4:12", "Let no man despise thy youth; but be thou an example of the believers, in word, in conversation, in charity, in spirit, in faith, in purity."),
                BibleVerse("Ecclesiastes 12:1", "Remember now thy Creator in the days of thy youth."),
                BibleVerse("Jeremiah 1:5", "Before I formed thee in the belly I knew thee; and before thou camest forth out of the womb I sanctified thee."),
                BibleVerse("Psalm 119:9", "Wherewithal shall a young man cleanse his way? by taking heed thereto according to thy word."),
                BibleVerse("Proverbs 20:29", "The glory of young men is their strength: and the beauty of old men is the gray head."),
                BibleVerse("Ephesians 2:10", "For we are his workmanship, created in Christ Jesus unto good works."),
                BibleVerse("Lamentations 3:27", "It is good for a man that he bear the yoke in his youth."),
                BibleVerse("Matthew 5:16", "Let your light so shine before men, that they may see your good works, and glorify your Father which is in heaven."),
                BibleVerse("Romans 8:28", "And we know that all things work together for good to them that love God, to them who are the called according to his purpose."),
                BibleVerse("Psalm 138:8", "The LORD will perfect that which concerneth me: thy mercy, O LORD, endureth for ever.")
            )
        ),
        BibleTopic(
            "Leadership & Favor",
            "⭐",
            listOf(
                BibleVerse("Proverbs 3:4", "So shalt thou find favour and good understanding in the sight of God and man."),
                BibleVerse("Psalm 5:12", "For thou, LORD, wilt bless the righteous; with favour wilt thou compass him as with a shield."),
                BibleVerse("Esther 2:17", "And the king loved Esther above all the women, and she obtained grace and favour in his sight."),
                BibleVerse("Luke 2:52", "And Jesus increased in wisdom and stature, and in favour with God and man."),
                BibleVerse("Proverbs 11:14", "Where no counsel is, the people fall: but in the multitude of counsellors there is safety."),
                BibleVerse("Matthew 20:26", "Whosoever will be great among you, let him be your minister."),
                BibleVerse("Psalm 90:17", "And let the beauty of the LORD our God be upon us: and establish thou the work of our hands upon us."),
                BibleVerse("Proverbs 29:2", "When the righteous are in authority, the people rejoice."),
                BibleVerse("Genesis 39:21", "But the LORD was with Joseph, and shewed him mercy, and gave him favour in the sight of the keeper of the prison."),
                BibleVerse("Daniel 6:3", "Then this Daniel was preferred above the presidents and princes, because an excellent spirit was in him.")
            )
        )
    )
}
