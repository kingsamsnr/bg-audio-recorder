package com.bgaudio.recorder

data class SpellRightEntry(
    val word: String,
    val sound: String,
    val meaning: String,
    val example: String
)

object SpellRightBank {
    val words: List<SpellRightEntry> = listOf(
        SpellRightEntry("Plumber", "Sounds like: \"PLUM-mer\" (silent 'b')", "A person who installs and repairs water pipes, sinks, and drains.", "Call the plumber right away if the kitchen pipe leaks."),
        SpellRightEntry("Maneuver", "Sounds like: \"muh-NOO-ver\" (tricky 'eu')", "A careful, skillful movement or planned action.", "The driver had to maneuver carefully through narrow market streets."),
        SpellRightEntry("Colonel", "Sounds like: \"KER-nul\" (no 'r', silent 'l')", "A senior military officer rank.", "The colonel led the peacekeeping brigade."),
        SpellRightEntry("Wednesday", "Sounds like: \"WENZ-day\" (silent 'd')", "The fourth day of the week, between Tuesday and Thursday.", "Our study group meets every Wednesday evening."),
        SpellRightEntry("Receipt", "Sounds like: \"ri-SEET\" (silent 'p')", "A printed or digital paper proving you paid for something.", "Keep your receipt in case you need to exchange the shoes."),
        SpellRightEntry("Subtle", "Sounds like: \"SUT-ul\" (silent 'b')", "So delicate or slight that it is hard to notice right away.", "Fresh mint adds a subtle, refreshing flavor to lemonade."),
        SpellRightEntry("Island", "Sounds like: \"EYE-land\" (silent 's')", "A piece of land completely surrounded by water.", "We took a ferry boat to the peaceful green island."),
        SpellRightEntry("Knight", "Sounds like: \"NITE\" (silent 'k' and 'gh')", "A medieval armored warrior on horseback.", "Move the knight in an L-shape on the chessboard."),
        SpellRightEntry("Pneumonia", "Sounds like: \"noo-MOH-nyuh\" (silent 'p')", "A serious lung infection causing fever and cough.", "Early medical care treats pneumonia effectively."),
        SpellRightEntry("Psychology", "Sounds like: \"sy-KOL-uh-jee\" (silent 'p')", "The scientific study of the human mind and behavior.", "She studied psychology to become a school counselor."),
        SpellRightEntry("Debt", "Sounds like: \"DET\" (silent 'b')", "Money that you owe to someone else.", "Paying off small debt early brings huge peace of mind."),
        SpellRightEntry("Doubt", "Sounds like: \"DOWT\" (silent 'b')", "A feeling of being unsure whether something is true.", "Without a doubt, daily practice makes you faster."),
        SpellRightEntry("Honest", "Sounds like: \"ON-ist\" (silent 'h')", "Truthful, fair, and not lying or stealing.", "An honest friend tells you the truth kindly."),
        SpellRightEntry("Rhythm", "Sounds like: \"RITH-um\" (no standard vowels!)", "A strong regular repeated beat in music or movement.", "Everyone clapped along to the lively drum rhythm."),
        SpellRightEntry("Choir", "Sounds like: \"KWIRE\" ('ch' = kw)", "An organized group of singers performing together.", "The church choir practiced harmonies every Saturday."),
        SpellRightEntry("Queue", "Sounds like: \"KYOO\" (4 silent letters 'ueue'!)", "A line of people or vehicles waiting their turn.", "Stand patiently in the ticket queue."),
        SpellRightEntry("Aisle", "Sounds like: \"ILE\" (silent 's')", "A walkway between rows of seats or supermarket shelves.", "Find rice and pasta in Aisle 4."),
        SpellRightEntry("Bologna", "Sounds like: \"buh-LOH-nee\"", "A large seasoned smoked sausage.", "He made a quick bologna sandwich for lunch."),
        SpellRightEntry("Coup", "Sounds like: \"KOO\" (silent 'p')", "A sudden takeover, or a brilliant unexpected success.", "Signing the star player was a major coup for the team."),
        SpellRightEntry("Debris", "Sounds like: \"duh-BREE\" (silent 's')", "Scattered broken pieces left after a storm or crash.", "Volunteers cleared fallen branch debris off the road."),
        SpellRightEntry("Faux", "Sounds like: \"FOH\" (silent 'x')", "Artificial or imitation, not genuine (like faux leather).", "She wore a stylish faux fur winter collar."),
        SpellRightEntry("Gnome", "Sounds like: \"NOHM\" (silent 'g')", "A tiny bearded garden statue or mythical creature.", "Grandma placed a cheerful gnome beside her roses."),
        SpellRightEntry("Heir", "Sounds like: \"AIR\" (silent 'h')", "A person legally entitled to inherit property or a title.", "The eldest daughter became heir to the family bakery."),
        SpellRightEntry("Indict", "Sounds like: \"in-DITE\" (silent 'c')", "To formally charge someone with a serious crime.", "A grand jury decides whether to indict a suspect."),
        SpellRightEntry("Jeopardy", "Sounds like: \"JEP-er-dee\" (silent 'o')", "Danger of loss, harm, or failure.", "Skipping backups puts your work in jeopardy."),
        SpellRightEntry("Liaison", "Sounds like: \"lee-AY-zon\"", "A person who connects and coordinates between two groups.", "She serves as the parent-teacher liaison."),
        SpellRightEntry("Mortgage", "Sounds like: \"MOR-gij\" (silent 't')", "A bank loan used to buy a house or land.", "They paid off their home mortgage after fifteen years."),
        SpellRightEntry("Nausea", "Sounds like: \"NAW-zhuh\"", "The uncomfortable feeling of needing to vomit.", "Ginger tea helps calm morning nausea."),
        SpellRightEntry("Pharaoh", "Sounds like: \"FAIR-oh\" (silent 'h' at end)", "A ruler of ancient Egypt.", "Tourists visited the tombs of ancient pharaohs."),
        SpellRightEntry("Pseudonym", "Sounds like: \"SOO-duh-nim\" (silent 'p')", "A fake pen name used by an author.", "Mark Twain was the famous pseudonym of Samuel Clemens."),
        SpellRightEntry("Rendezvous", "Sounds like: \"RON-day-voo\" (silent 'z' & 's')", "A planned meeting at a specific time and place.", "Let's rendezvous at the café at six."),
        SpellRightEntry("Sovereign", "Sounds like: \"SOV-rin\" (silent 'g')", "A supreme ruler, or completely independent nation.", "Every sovereign nation sets its own laws."),
        SpellRightEntry("Tsunami", "Sounds like: \"soo-NAH-mee\" (silent 't')", "A giant ocean wave caused by an underwater earthquake.", "Coastal sirens warn residents early before a tsunami."),
        SpellRightEntry("Yacht", "Sounds like: \"YOT\" (silent 'ch')", "A sleek, luxurious sailing or motor boat.", "White yachts anchored peacefully in the bay."),
        SpellRightEntry("Zucchini", "Sounds like: \"zoo-KEE-nee\" ('cch' = k)", "A dark green summer squash vegetable.", "Grill sliced zucchini with olive oil and garlic."),
        SpellRightEntry("Gourmet", "Sounds like: \"GOR-may\" (silent 't')", "High-quality, expertly prepared food.", "The corner bistro serves gourmet burgers."),
        SpellRightEntry("Ballet", "Sounds like: \"ba-LAY\" (silent 't')", "A graceful classical form of stage dance.", "She practiced ballet leaps for three hours daily."),
        SpellRightEntry("Buffet", "Sounds like: \"buh-FAY\" (silent 't')", "A meal where guests serve themselves from many dishes.", "The hotel breakfast buffet had fresh fruit and waffles."),
        SpellRightEntry("Muscle", "Sounds like: \"MUS-ul\" (silent 'c')", "Body tissue that contracts to create movement and strength.", "Stretching keeps every leg muscle flexible."),
        SpellRightEntry("Scissors", "Sounds like: \"SIZ-erz\" (silent 'c')", "A hand tool with two blades for cutting paper or cloth.", "Use sharp fabric scissors only for cloth.")
    )
}
