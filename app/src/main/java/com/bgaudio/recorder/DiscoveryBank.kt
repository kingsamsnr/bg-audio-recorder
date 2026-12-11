package com.bgaudio.recorder

data class DiscoveryItem(
    val title: String,
    val field: String,
    val summary: String,
    val impact: String
)

object DiscoveryBank {

    val discoveries: List<DiscoveryItem> = listOf(
        DiscoveryItem("Electricity & Electromagnetism", "Physics • Michael Faraday (1831)", "Faraday discovered electromagnetic induction—moving a magnet through a coil of wire creates electric current.", "Powers every generator, power grid, and electric motor on Earth."),
        DiscoveryItem("Penicillin (First Antibiotic)", "Medicine • Alexander Fleming (1928)", "Fleming noticed mold killing bacteria on a petri dish, leading to the world's first antibiotic.", "Saved hundreds of millions of lives from once-fatal bacterial infections."),
        DiscoveryItem("DNA Double Helix Structure", "Biology • Franklin, Watson & Crick (1953)", "Revealed how genetic information is stored and copied in living cells using a twisted-ladder molecule.", "Unlocked modern genetics, forensics, and targeted medicine."),
        DiscoveryItem("Vaccination", "Medicine • Edward Jenner (1796)", "Showed that exposure to mild cowpox protected people safely from deadly smallpox.", "Eradicated smallpox and prevents millions of childhood deaths yearly."),
        DiscoveryItem("Germ Theory of Disease", "Microbiology • Louis Pasteur & Robert Koch", "Proved microscopic bacteria and viruses—not 'bad air'—cause infectious diseases.", "Transformed surgery hygiene, food pasteurization, and clean water."),
        DiscoveryItem("X-Rays", "Medical Physics • Wilhelm Röntgen (1895)", "Discovered invisible rays capable of passing through soft tissue to photograph bones.", "Allowed doctors to see inside the human body without surgery."),
        DiscoveryItem("Printing Press", "Humanity • Johannes Gutenberg (1440)", "Invented movable metal type, making books fast and affordable to print.", "Spread literacy, science, and education to everyday people."),
        DiscoveryItem("The Wheel & Axle", "Engineering • Ancient Mesopotamia (~3500 BC)", "Combined a rotating disk with a central axle to reduce friction when moving heavy loads.", "Became the foundation of transport, gears, clocks, and turbines."),
        DiscoveryItem("Fire Control", "Humanity • Early Humans", "Learning to start and control fire provided warmth, protection, and cooked food.", "Cooked food unlocked more calories, fueling human brain growth."),
        DiscoveryItem("Agriculture & Irrigation", "Humanity • Ancient River Valleys (~10,000 BC)", "Cultivating crops and channeling river water allowed permanent towns and cities.", "Ended constant wandering and sparked civilization."),
        DiscoveryItem("The Compass", "Navigation • Han Dynasty China", "A magnetized needle pointing north let sailors navigate oceans even under cloudy skies.", "Connected continents through global trade and exploration."),
        DiscoveryItem("Steam Engine", "Engineering • James Watt (1776)", "Converted heat from burning coal into continuous mechanical power.", "Launched the Industrial Revolution, trains, and factories."),
        DiscoveryItem("Radio Waves", "Physics • Heinrich Hertz & Guglielmo Marconi", "Proved invisible electromagnetic waves carry signals through air without wires.", "Created radio, TV, Wi-Fi, Bluetooth, and mobile phones."),
        DiscoveryItem("Transistor", "Electronics • Bardeen, Brattain & Shockley (1947)", "A tiny solid-state switch that replaced bulky glass vacuum tubes.", "Made microchips, laptops, and smartphones possible."),
        DiscoveryItem("The Internet (TCP/IP)", "Computing • Vint Cerf & Bob Kahn (1970s)", "Created universal rules allowing computers worldwide to share data seamlessly.", "Connected humanity's knowledge in real time."),
        DiscoveryItem("Solar Photovoltaic Effect", "Energy • Edmond Becquerel (1839)", "Discovered that certain materials turn sunlight directly into electricity.", "Powers clean solar panels, satellites, and rural microgrids."),
        DiscoveryItem("Anesthesia", "Medicine • William Morton (1846)", "Safely put patients into painless sleep during major operations.", "Made life-saving surgery humane and calm."),
        DiscoveryItem("Exoplanets", "Astronomy • Mayor & Queloz (1995)", "Confirmed planets orbiting stars beyond our own solar system.", "Revealed thousands of distant worlds across our galaxy."),
        DiscoveryItem("CRISPR Gene Editing", "Biotechnology • Doudna & Charpentier (2012)", "A precise molecular 'scissors' tool able to edit DNA sequences.", "Opens new cures for inherited genetic diseases."),
        DiscoveryItem("Telescope & Jupiter's Moons", "Astronomy • Galileo Galilei (1609)", "Used lenses to spot moons orbiting Jupiter, proving not everything orbits Earth.", "Launched modern observational astronomy.")
    )

    val theoriesAndLaws: List<DiscoveryItem> = listOf(
        DiscoveryItem("Newton's Laws of Motion", "Physics • Isaac Newton", "1) Objects stay still or moving unless pushed. 2) Force = Mass × Acceleration. 3) Every action has an equal and opposite reaction.", "Explains everything from walking and car brakes to launching rockets."),
        DiscoveryItem("Law of Universal Gravitation", "Physics • Isaac Newton", "Every mass attracts every other mass with a force proportional to their masses and inversely proportional to distance squared.", "Keeps moons orbiting planets and apples falling to Earth."),
        DiscoveryItem("Theory of General Relativity", "Physics • Albert Einstein (1915)", "Gravity isn't an invisible string—massive objects curve the fabric of space and time around them.", "Essential for accurate GPS satellite navigation on your phone!"),
        DiscoveryItem("Mass-Energy Equivalence (E = mc²)", "Physics • Albert Einstein (1905)", "Mass and energy are two forms of the same thing; a tiny amount of mass holds enormous energy.", "Explains how the Sun shines and how nuclear energy works."),
        DiscoveryItem("Laws of Thermodynamics", "Physics • Carnot, Clausius & Kelvin", "Energy cannot be created or destroyed (1st Law); heat flows naturally from hot to cold, and disorder increases (2nd Law).", "Governs engines, refrigerators, weather, and human metabolism."),
        DiscoveryItem("Law of Conservation of Mass", "Chemistry • Antoine Lavoisier", "Matter is neither created nor destroyed in ordinary chemical reactions—atoms simply rearrange.", "The foundation of all balanced chemical equations."),
        DiscoveryItem("Periodic Law", "Chemistry • Dmitri Mendeleev (1869)", "When elements are arranged by atomic number, their chemical properties repeat in predictable patterns.", "Created the Periodic Table used in every chemistry lab."),
        DiscoveryItem("Theory of Evolution by Natural Selection", "Biology • Charles Darwin (1859)", "Organisms with traits best suited to their environment survive and pass those traits to offspring.", "Explains biodiversity and how bacteria adapt to antibiotics."),
        DiscoveryItem("Cell Theory", "Biology • Schleiden, Schwann & Virchow", "All living things are made of cells, cells are the basic unit of life, and all cells come from existing cells.", "Unifies all biology from bacteria to whales."),
        DiscoveryItem("Mendel's Laws of Inheritance", "Genetics • Gregor Mendel (1865)", "Traits pass from parents to children through discrete units (genes) with dominant and recessive forms.", "Explains eye color, blood types, and crop breeding."),
        DiscoveryItem("Plate Tectonics Theory", "Earth Science • Alfred Wegener", "Earth's outer shell is broken into giant moving plates floating over hot mantle rock.", "Explains earthquakes, volcanoes, and why continents fit like puzzle pieces."),
        DiscoveryItem("Pythagorean Theorem", "Mathematics • Pythagoras", "In any right-angled triangle, a² + b² = c² (the square of the hypotenuse equals the sum of the other two squares).", "Used daily in carpentry, architecture, and navigation."),
        DiscoveryItem("Law of Supply and Demand", "Economics • Adam Smith & Alfred Marshall", "When demand rises and supply stays low, prices rise; when supply is plentiful, prices fall.", "Drives market prices worldwide."),
        DiscoveryItem("Pareto Principle (80/20 Rule)", "Economics & Productivity • Vilfredo Pareto", "Roughly 80% of results come from 20% of causes or efforts.", "Helps you focus on the top 20% habits that create 80% of success."),
        DiscoveryItem("Moore's Law", "Computing • Gordon Moore (1965)", "The number of transistors on a microchip doubles roughly every two years.", "Explains why phones today are millions of times faster than room-sized computers."),
        DiscoveryItem("Ohm's Law", "Electrical Engineering • Georg Ohm", "Voltage = Current × Resistance (V = I × R).", "Used to design every safe phone charger, circuit, and house wiring."),
        DiscoveryItem("Archimedes' Principle", "Fluid Physics • Archimedes", "The upward buoyant force on a submerged object equals the weight of the fluid it displaces.", "Explains why massive steel ships float on water."),
        DiscoveryItem("Bernoulli's Principle", "Fluid Dynamics • Daniel Bernoulli", "As the speed of a moving fluid or air increases, its pressure decreases.", "Helps explain airplane wing lift and carburetors."),
        DiscoveryItem("Maslow's Hierarchy of Needs", "Psychology • Abraham Maslow", "Humans prioritize basic needs (food, water, safety) before belonging, esteem, and self-fulfillment.", "Guides education, healthcare, and leadership."),
        DiscoveryItem("Occam's Razor", "Logic & Science • William of Ockham", "When two explanations fit the facts equally well, the simpler explanation is usually the right one.", "Helps scientists and detectives avoid overcomplicating clues.")
    )
}
