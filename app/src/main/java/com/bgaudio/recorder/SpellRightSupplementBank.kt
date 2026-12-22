package com.bgaudio.recorder

data class SpellRightWordGroup(
    val title: String,
    val tip: String,
    val words: List<String>
)

private data class ConfusedWordPair(
    val first: String,
    val second: String,
    val tip: String
)

private fun spellingGroup(title: String, tip: String, words: String) =
    SpellRightWordGroup(title, tip, words.split(',').map(String::trim))

object SpellRightSupplementBank {
    private val groups = listOf(
        spellingGroup(
            "Silent letters - B",
            "The b is silent; say the word without adding a b sound.",
            "lamb,comb,thumb,climb,bomb,crumb,numb,limb,debt,doubt,plumb,plumber,tomb,womb,jamb,succumb,aplomb,subtle,dumb,catacomb"
        ),
        spellingGroup(
            "Tricky C patterns",
            "Soft c before e or i usually sounds like s; in some clusters the c is silent.",
            "muscle,scissors,scene,science,scent,ascend,descend,fascinate,crescent,indict"
        ),
        spellingGroup(
            "Tricky D and -dge patterns",
            "Wednesday drops a d; in -dge, d and g work together to spell the j sound.",
            "Wednesday,handkerchief,handsome,sandwich,bridge,edge,judge,hedge,ledge,badge"
        ),
        spellingGroup(
            "Silent letters - G",
            "In these words, g is silent or part of a spelling pattern; do not add a separate hard g sound.",
            "gnat,gnaw,gnome,gnash,gnu,sign,design,resign,align,assign,foreign,reign,sovereign,campaign,champagne,consign,benign,feign,deign,phlegm"
        ),
        spellingGroup(
            "Silent letters - GH",
            "gh is silent in these words; the vowel sound varies, so learn each word's pronunciation.",
            "knight,night,light,right,fight,sight,tight,flight,bright,might,high,sigh,thigh,weigh,eight,weight,neighbour,daughter,caught,taught"
        ),
        spellingGroup(
            "Tricky H combinations",
            "In h, gh, wh and rh combinations, h may be silent or part of a different sound; learn the whole word.",
            "hour,honest,honour,heir,rhyme,rhythm,ghost,ghetto,ghastly,gherkin,vehicle,vehement,exhaust,exhibit,exhilarate,shepherd,whale,wheat,wheel,khaki"
        ),
        spellingGroup(
            "Silent letters - K",
            "The initial k is silent before n.",
            "knife,knee,kneel,know,knowledge,knock,knit,knot,knob,knuckle,knack,knave,knead,knoll,knell"
        ),
        spellingGroup(
            "Silent letters - L",
            "The l is silent in these words; do not add an l sound.",
            "calm,palm,psalm,half,calf,talk,walk,chalk,yolk,folk,could,should,would,salmon,almond"
        ),
        spellingGroup(
            "Silent letters - N",
            "The n is silent in these words.",
            "autumn,column,hymn,solemn,condemn,damn"
        ),
        spellingGroup(
            "Silent letters - P",
            "Initial p is silent in pn-, ps- and pt- words; p is also silent in several borrowed spellings.",
            "pneumonia,pneumatic,psychology,psychiatrist,pseudonym,pterodactyl,receipt,coup,corps,raspberry"
        ),
        spellingGroup(
            "Silent letters - S",
            "The s is silent in these words.",
            "island,isle,aisle,islet,debris,viscount,chassis,précis"
        ),
        spellingGroup(
            "Tricky T patterns",
            "The t is silent in many of these spellings; often is also pronounced with or without t in British English.",
            "castle,listen,fasten,whistle,bustle,hustle,wrestle,soften,often,Christmas,mortgage,ballet,gourmet,depot,rapport"
        ),
        spellingGroup(
            "Silent letters - W",
            "The w is silent before r and in several other words in this group.",
            "write,wrong,wrist,wrap,wreck,wrinkle,wrench,wrath,wring,writhe,answer,sword,two,whole,playwright"
        ),
        spellingGroup(
            "Commonly misspelt - A",
            "Say the word in syllables and check its consonant and vowel sequence as you spell it.",
            "accommodate,achieve,acquaintance,acquire,address,aggressive,amateur,apparent,argument,awkward"
        ),
        spellingGroup(
            "Commonly misspelt - B-C",
            "Say the word in syllables and check its consonant and vowel sequence as you spell it.",
            "beginning,believe,bureaucracy,business,calendar,category,ceiling,cemetery,changeable,colleague,committee,conscience,conscientious,conscious,consensus,curiosity"
        ),
        spellingGroup(
            "Commonly misspelt - D-F",
            "Say the word in syllables and check its consonant and vowel sequence as you spell it.",
            "deceive,definitely,desperate,dilemma,disappear,disappoint,ecstasy,embarrass,environment,equipment,exaggerate,excellent,existence,familiar,February,fluorescent,forty,friend"
        ),
        spellingGroup(
            "Commonly misspelt - G-L",
            "Say the word in syllables and check its consonant and vowel sequence as you spell it.",
            "gauge,government,grammar,grateful,guarantee,guard,harass,height,hierarchy,humorous,hygiene,immediately,independent,jewellery,leisure,library,licence,lightning"
        ),
        spellingGroup(
            "Commonly misspelt - M-O",
            "Say the word in syllables and check its consonant and vowel sequence as you spell it.",
            "maintenance,millennium,miniature,minuscule,mischievous,misspell,necessary,niece,ninth,noticeable,occasion,occurrence"
        ),
        spellingGroup(
            "Commonly misspelt - P-R",
            "Say the word in syllables and check its consonant and vowel sequence as you spell it.",
            "parallel,parliament,pastime,perseverance,personnel,possession,precede,privilege,proceed,pronunciation,publicly,questionnaire,receive,recommend,referred,relevant,restaurant,rhinoceros"
        ),
        spellingGroup(
            "Commonly misspelt - S-W",
            "Say the word in syllables and check its consonant and vowel sequence as you spell it.",
            "separate,siege,successful,supersede,threshold,truly,until,weird"
        ),
        spellingGroup(
            "Borrowed words",
            "Borrowed words may keep French spelling patterns; learn their spoken forms rather than sounding every letter.",
            "entrepreneur,manoeuvre,liaison,faux,bouquet,buffet,genre,queue,rendezvous,chauffeur,chic,chalet,charade,cliché,façade,fiancé,résumé,silhouette,souvenir,connoisseur,reservoir,crochet,croissant,cuisine,debut,encore,ensemble,etiquette,lingerie,memoir,mirage,naïve,niche,pâté,plateau,regime,sabotage,suede,suite,unique"
        ),
        spellingGroup(
            "British spelling",
            "Keep the British form shown; do not replace its spelling with the American variant.",
            "colour,favour,flavour,humour,labour,behaviour,rumour,harbour,centre,theatre,fibre,litre,metre,spectre,sombre,defence,offence,pretence,catalogue,dialogue,programme,cheque,tyre,kerb,plough,aluminium,paediatric,encyclopaedia,oesophagus,diarrhoea"
        ),
        spellingGroup(
            "Surprising pronunciation",
            "Use the pronunciation cue shown; these words are not pronounced by sounding each letter in order.",
            "colonel,choir,yacht,chaos,sergeant,quay,bury,women,busy,schedule,cough,tough,though,through,thorough,bough,dough,rough,enough,draught,lieutenant,recipe,epitome,hyperbole,anemone,Worcester,Leicester,gaol,victuals,boatswain,one,once,people,leopard,jeopardy,biscuit,circuit,iron,clothes,brooch"
        )
    )

    private val pronunciationCues = mapOf(
        "chaos" to "KAY-oss",
        "sergeant" to "SAR-jent",
        "quay" to "KEE",
        "bury" to "BERR-ee",
        "women" to "WIM-in",
        "busy" to "BIZ-ee",
        "schedule" to "SHED-yool",
        "cough" to "KOFF",
        "tough" to "TUFF",
        "though" to "THOH",
        "through" to "THROO",
        "thorough" to "THUH-ruh",
        "bough" to "BOW (rhymes with cow)",
        "dough" to "DOH",
        "rough" to "RUFF",
        "enough" to "i-NUF",
        "lieutenant" to "lef-TEN-uhnt (British)",
        "recipe" to "RESS-ih-pee",
        "epitome" to "ih-PIT-uh-mee",
        "hyperbole" to "hy-PER-buh-lee",
        "anemone" to "uh-NEM-uh-nee",
        "worcester" to "WUSS-tuh",
        "leicester" to "LES-tuh",
        "victuals" to "VIT-ulz",
        "boatswain" to "BOH-sun",
        "one" to "WUN",
        "once" to "WUNS",
        "people" to "PEE-puhl",
        "leopard" to "LEP-uhd",
        "biscuit" to "BISS-kit",
        "circuit" to "SUR-kit",
        "iron" to "EYE-uhn",
        "clothes" to "KLOHZ",
        "brooch" to "BROHCH"
    )

    private val confusedPairs = listOf(
        ConfusedWordPair("their", "there", "Their shows ownership; there points to a place or situation."),
        ConfusedWordPair("your", "you're", "Your shows ownership; you're means you are."),
        ConfusedWordPair("its", "it's", "Its shows ownership; it's means it is or it has."),
        ConfusedWordPair("affect", "effect", "Affect is usually a verb meaning influence; effect is usually a noun meaning result."),
        ConfusedWordPair("principal", "principle", "A principal is a person or main item; a principle is a rule or belief."),
        ConfusedWordPair("stationary", "stationery", "Stationary means not moving; stationery is writing paper and supplies."),
        ConfusedWordPair("advice", "advise", "Advice is a noun; advise is the verb meaning to give advice."),
        ConfusedWordPair("practice", "practise", "In British English, practice is the noun; practise is the verb."),
        ConfusedWordPair("loose", "lose", "Loose means not tight; lose means fail to keep or win."),
        ConfusedWordPair("complement", "compliment", "Complement completes or improves; compliment is praise."),
        ConfusedWordPair("accept", "except", "Accept means receive or agree; except means excluding."),
        ConfusedWordPair("allowed", "aloud", "Allowed means permitted; aloud means spoken so it can be heard."),
        ConfusedWordPair("altar", "alter", "An altar is a religious table; alter means to change."),
        ConfusedWordPair("bare", "bear", "Bare means uncovered; bear can mean the animal or to carry/endure."),
        ConfusedWordPair("board", "bored", "A board is a plank or committee; bored means uninterested."),
        ConfusedWordPair("brake", "break", "A brake slows a vehicle; break means damage or separate."),
        ConfusedWordPair("cereal", "serial", "Cereal is a grain food; serial means arranged in a series."),
        ConfusedWordPair("council", "counsel", "A council is a governing group; counsel is advice or a lawyer."),
        ConfusedWordPair("desert", "dessert", "A desert is dry land or to abandon; dessert is a sweet course."),
        ConfusedWordPair("dual", "duel", "Dual means having two parts; a duel is a contest or fight."),
        ConfusedWordPair("fair", "fare", "Fair means just or an event; fare is a travel price or range of food."),
        ConfusedWordPair("flour", "flower", "Flour is used in baking; a flower is a plant bloom."),
        ConfusedWordPair("hear", "here", "Hear means perceive sound; here means this place."),
        ConfusedWordPair("peace", "piece", "Peace means calm or absence of conflict; a piece is a part."),
        ConfusedWordPair("plain", "plane", "Plain means simple or a flat region; a plane is an aircraft or flat surface."),
        ConfusedWordPair("stair", "stare", "A stair is a step; stare means look fixedly."),
        ConfusedWordPair("weather", "whether", "Weather is atmospheric conditions; whether introduces alternatives or uncertainty."),
        ConfusedWordPair("who's", "whose", "Who's means who is or who has; whose asks who something belongs to."),
        ConfusedWordPair("led", "lead", "Led is the past tense of lead; lead is a present-tense verb or a metal."),
        ConfusedWordPair("passed", "past", "Passed is the past tense of pass; past refers to an earlier time or position.")
    )

    val entries: List<SpellRightEntry> =
        groups.flatMap { group ->
            group.words.map { word ->
                val cue = pronunciationCues[word.lowercase(java.util.Locale.ROOT)]
                SpellRightEntry(
                    word = word,
                    sound = cue?.let { "Sounds like: \"$it\"" }.orEmpty(),
                    meaning = "",
                    example = "",
                    category = group.title,
                    learningTip = cue?.let { "British pronunciation: $it." } ?: group.tip
                )
            }
        } + confusedPairs.flatMap { pair ->
            listOf(pair.first, pair.second).map { word ->
                SpellRightEntry(
                    word = word,
                    sound = "",
                    meaning = "",
                    example = "",
                    category = "Confused pair: ${pair.first} / ${pair.second}",
                    learningTip = pair.tip
                )
            }
        }
}
