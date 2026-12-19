package com.bgaudio.recorder

data class Quote(val text: String, val author: String)
data class QuoteTopic(val title: String, val emoji: String, val quotes: List<Quote>)

object QuoteBank {
    val topics = listOf(
        QuoteTopic("Success & Achievement", "🏆", listOf(
            Quote("Success is not final; failure is not fatal: it is the courage to continue that counts.", "Winston Churchill"),
            Quote("The secret of success is to do the common thing uncommonly well.", "John D. Rockefeller"),
            Quote("Do not wait to strike till the iron is hot; but make it hot by striking.", "William Butler Yeats"),
            Quote("The future depends on what you do today.", "Mahatma Gandhi"),
            Quote("Great things are done by a series of small things brought together.", "Vincent van Gogh"),
            Quote("Opportunities do not happen. You create them.", "Chris Grosser"),
            Quote("Success usually comes to those who are too busy to be looking for it.", "Henry David Thoreau"),
            Quote("Don't be afraid to give up the good to go for the great.", "John D. Rockefeller"),
            Quote("Action is the foundational key to all success.", "Pablo Picasso"),
            Quote("Start where you are. Use what you have. Do what you can.", "Arthur Ashe")
        )),
        QuoteTopic("Leadership", "⭐", listOf(
            Quote("Leadership is the capacity to translate vision into reality.", "Warren Bennis"),
            Quote("A leader is one who knows the way, goes the way, and shows the way.", "John C. Maxwell"),
            Quote("The greatest leader is not necessarily the one who does the greatest things.", "Ronald Reagan"),
            Quote("Before you are a leader, success is all about growing yourself.", "Jack Welch"),
            Quote("Leadership is not about being in charge. It is about taking care of those in your charge.", "Simon Sinek"),
            Quote("The function of leadership is to produce more leaders, not more followers.", "Ralph Nader"),
            Quote("Management is doing things right; leadership is doing the right things.", "Peter Drucker"),
            Quote("A genuine leader is not a searcher for consensus but a molder of consensus.", "Martin Luther King Jr."),
            Quote("Integrity is the most valuable and respected quality of leadership.", "Brian Tracy"),
            Quote("People buy into the leader before they buy into the vision.", "John C. Maxwell")
        )),
        QuoteTopic("Courage & Fear", "🛡️", listOf(
            Quote("Courage is resistance to fear, mastery of fear—not absence of fear.", "Mark Twain"),
            Quote("You gain strength, courage, and confidence by every experience.", "Eleanor Roosevelt"),
            Quote("Do one thing every day that scares you.", "Eleanor Roosevelt"),
            Quote("He who is not courageous enough to take risks will accomplish nothing.", "Muhammad Ali"),
            Quote("Courage starts with showing up and letting ourselves be seen.", "Brené Brown"),
            Quote("Everything you want is on the other side of fear.", "Jack Canfield"),
            Quote("Life shrinks or expands in proportion to one's courage.", "Anais Nin"),
            Quote("Fear is only as deep as the mind allows.", "Japanese Proverb"),
            Quote("Bravery is being the only one who knows you're afraid.", "Franklin P. Jones"),
            Quote("Boldness has genius, power, and magic in it.", "Johann Wolfgang von Goethe")
        )),
        QuoteTopic("Wisdom", "🦉", listOf(
            Quote("Knowing yourself is the beginning of all wisdom.", "Aristotle"),
            Quote("The only true wisdom is in knowing you know nothing.", "Socrates"),
            Quote("Turn your wounds into wisdom.", "Oprah Winfrey"),
            Quote("Wisdom begins in wonder.", "Socrates"),
            Quote("The fool doth think he is wise, but the wise man knows himself to be a fool.", "William Shakespeare"),
            Quote("Knowledge speaks, but wisdom listens.", "Jimi Hendrix"),
            Quote("By three methods we may learn wisdom.", "Confucius"),
            Quote("Patience is the companion of wisdom.", "Saint Augustine"),
            Quote("It is the province of knowledge to speak, and it is the privilege of wisdom to listen.", "Oliver Wendell Holmes Sr."),
            Quote("Wisdom is not a product of schooling but of the lifelong attempt to acquire it.", "Albert Einstein")
        )),
        QuoteTopic("Hard Work", "⚒️", listOf(
            Quote("There are no secrets to success. It is the result of preparation, hard work, and learning from failure.", "Colin Powell"),
            Quote("Hard work beats talent when talent does not work hard.", "Tim Notke"),
            Quote("I am a great believer in luck, and I find the harder I work, the more I have of it.", "Thomas Jefferson"),
            Quote("The only place where success comes before work is in the dictionary.", "Vidal Sassoon"),
            Quote("Without hard work, nothing grows but weeds.", "Gordon B. Hinckley"),
            Quote("Develop success from failures. Discouragement and failure are two of the surest stepping stones to success.", "Dale Carnegie"),
            Quote("Dreams do not work unless you do.", "John C. Maxwell"),
            Quote("The only way to achieve the impossible is to believe it is possible.", "Charles Kingsleigh"),
            Quote("Energy and persistence conquer all things.", "Benjamin Franklin"),
            Quote("Well done is better than well said.", "Benjamin Franklin")
        )),
        QuoteTopic("Perseverance", "⛰️", listOf(
            Quote("It does not matter how slowly you go as long as you do not stop.", "Confucius"),
            Quote("Our greatest glory is not in never falling, but in rising every time we fall.", "Confucius"),
            Quote("When you get into a tight place and everything goes against you, never give up.", "Harriet Beecher Stowe"),
            Quote("Many of life's failures are people who did not realize how close they were to success.", "Thomas Edison"),
            Quote("Fall seven times and stand up eight.", "Japanese Proverb"),
            Quote("Perseverance is failing 19 times and succeeding the 20th.", "Julie Andrews"),
            Quote("The difference between the impossible and possible lies in determination.", "Tommy Lasorda"),
            Quote("If you are going through hell, keep going.", "Winston Churchill"),
            Quote("Permanence, perseverance and persistence in spite of all obstacles, are the essentials.", "Helen Keller"),
            Quote("Never give up on something that you can't go a day without thinking about.", "Unknown")
        )),
        QuoteTopic("Life & Purpose", "🌱", listOf(
            Quote("The purpose of life is to contribute in some way to making things better.", "Robert F. Kennedy"),
            Quote("Life is really simple, but we insist on making it complicated.", "Confucius"),
            Quote("In the end, it's not the years in your life that count. It's the life in your years.", "Abraham Lincoln"),
            Quote("The biggest adventure you can take is to live the life of your dreams.", "Oprah Winfrey"),
            Quote("Life is 10 percent what happens to you and 90 percent how you react to it.", "Charles R. Swindoll"),
            Quote("You only live once, but if you do it right, once is enough.", "Mae West"),
            Quote("The unexamined life is not worth living.", "Socrates"),
            Quote("Wherever you go, go with all your heart.", "Confucius"),
            Quote("Not how long, but how well you have lived is the main thing.", "Seneca"),
            Quote("Life is short, and if we enjoy every moment, it becomes long.", "Johannes Brahms")
        )),
        QuoteTopic("Education & Learning", "🎓", listOf(
            Quote("Live as if you were to die tomorrow. Learn as if you were to live forever.", "Mahatma Gandhi"),
            Quote("Education is the most powerful weapon which you can use to change the world.", "Nelson Mandela"),
            Quote("The beautiful thing about learning is that no one can take it away from you.", "B.B. King"),
            Quote("Education is not preparation for life; education is life itself.", "John Dewey"),
            Quote("Intellectual growth should commence at birth and cease only at death.", "Albert Einstein"),
            Quote("Anyone who stops learning is old, whether at twenty or eighty.", "Henry Ford"),
            Quote("The capacity to learn is a gift; the ability to learn is a skill; the willingness to learn is a choice.", "Brian Herbert"),
            Quote("Tell me and I forget. Teach me and I remember. Involve me and I learn.", "Benjamin Franklin"),
            Quote("Learning never exhausts the mind.", "Leonardo da Vinci"),
            Quote("The more that you read, the more things you will know.", "Dr. Seuss")
        )),
        QuoteTopic("Character & Integrity", "🤝", listOf(
            Quote("Real integrity is doing the right thing, knowing nobody's going to know.", "Charles Colson"),
            Quote("Character is how you treat those who can do nothing for you.", "Unknown"),
            Quote("Whoever is careless with truth in small matters cannot be trusted in important affairs.", "Albert Einstein"),
            Quote("A person who is trustworthy in a small matter is trustworthy in more.", "Unknown"),
            Quote("Integrity has no need of rules.", "Albert Camus"),
            Quote("The time is always right to do what is right.", "Martin Luther King Jr."),
            Quote("Character is much easier kept than recovered.", "Thomas Paine"),
            Quote("Good character is the best tombstone.", "Charles Spurgeon"),
            Quote("Honesty is the first chapter in the book of wisdom.", "Thomas Jefferson"),
            Quote("Moral excellence comes about as a result of habit.", "Aristotle")
        )),
        QuoteTopic("Love & Friendship", "❤️", listOf(
            Quote("The best and most beautiful things in the world cannot be seen or even touched.", "Helen Keller"),
            Quote("Love recognizes no barriers.", "Maya Angelou"),
            Quote("Friendship is born at that moment when one person says: What! You too?", "C.S. Lewis"),
            Quote("Where there is love there is life.", "Mahatma Gandhi"),
            Quote("A real friend is one who walks in when the rest of the world walks out.", "Walter Winchell"),
            Quote("Love is composed of a single soul inhabiting two bodies.", "Aristotle"),
            Quote("The greatest happiness of life is the conviction that we are loved.", "Victor Hugo"),
            Quote("We love the imperfect shapes in nature and in humans more than perfection.", "Unknown"),
            Quote("One loyal friend is worth ten thousand relatives.", "Aesop"),
            Quote("To be fond of dancing was a certain step towards falling in love.", "Jane Austen")
        )),
        QuoteTopic("Peace & Happiness", "🕊️", listOf(
            Quote("Happiness depends upon ourselves.", "Aristotle"),
            Quote("Peace begins with a smile.", "Mother Teresa"),
            Quote("The happiness of your life depends upon the quality of your thoughts.", "Marcus Aurelius"),
            Quote("Let us be grateful to people who make us happy.", "Marcel Proust"),
            Quote("No one is in control of your happiness but you.", "Unknown"),
            Quote("Peace cannot be kept by force; it can only be achieved by understanding.", "Albert Einstein"),
            Quote("Do not let the behavior of others destroy your inner peace.", "Dalai Lama"),
            Quote("It is not power that corrupts, but fear.", "Aung San Suu Kyi"),
            Quote("Joy does not simply happen to us. We choose it.", "Henri J.M. Nouwen"),
            Quote("Smile in the mirror. Do that every morning.", "Maya Angelou")
        )),
        QuoteTopic("Time & Discipline", "⏳", listOf(
            Quote("Lost time is never found again.", "Benjamin Franklin"),
            Quote("The key is not in spending time, but in investing it.", "Stephen R. Covey"),
            Quote("You cannot buy back a minute that has passed.", "Unknown"),
            Quote("Discipline is the bridge between goals and accomplishment.", "Jim Rohn"),
            Quote("We must use time as a tool, not as a couch.", "John F. Kennedy"),
            Quote("Don't count the days; make the days count.", "Muhammad Ali"),
            Quote("Until we can manage time, we can manage nothing else.", "Peter Drucker"),
            Quote("The successful warrior is the average person with laser-like focus.", "Bruce Lee"),
            Quote("A year from now you may wish you had started today.", "Karen Lamb"),
            Quote("Plan your work and work your plan.", "Napoleon Hill")
        ))
    )
}
