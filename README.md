# BG Audio Recorder (Android MVP)

Lightweight Android MVP (API 29–35, Kotlin) for recording internal playback audio, microphone audio, or both mixed together in the background as `.m4a` (AAC).

## Build & Test Without Android Studio (GitHub Actions)

1. Push this repository to GitHub (`main` or `master` branch).
2. Open the **Actions** tab in your GitHub repository.
3. Wait for the **Build Android Debug APK** workflow to finish (~2–3 minutes).
4. Download the **bg-audio-recorder-debug-apk** artifact (`app-debug.apk`) and install it on your Android 10+ phone.

## Google Sign-In, Radio, and Podcasts

The RECDIO account button uses Google Credential Manager and Firebase Authentication. To enable it locally, place the Firebase `google-services.json` for Android package `com.bgaudio.recorder` at `app/google-services.json` and enable Google under Firebase Authentication sign-in providers. That file is ignored by Git; without it the app still builds, but account sign-in is disabled. WebHub sends Google website sign-ins to the browser because its cookies are separate from the in-app WebView.

Open a Radio Garden station in WebHub and tap **▶ BG** to hand its stream to the foreground media service; playback controls remain in the Android media notification while the screen is off. Podcast Station reads publisher RSS feeds and links to each publisher. The directory uses varied sources and does not claim any outlet is bias-free. The main-menu Day/Night switch changes the app-wide theme.

## Bible Reading

The separate Bible Reading menu includes the full Bible and tickable 365-day and 30-day New Testament plans. KJV, World English Bible, Bible in Basic English, and Yoruba text are bundled for offline reading. The app validates its extracted database on launch and replaces an incomplete or outdated copy from the bundled asset. It accepts both the compressed source asset and Android's packaged, decompressed asset name. Translation sources and license notices are included in `app/src/main/assets/bible_translations_license.txt`.

The Warfare Prayer Manual expands its scripture references into complete offline KJV passages. PDF Reader's **Text Fit** mode extracts selectable PDF text and reflows it to the screen width for vertical reading; scanned/image-only PDFs remain available in page view, where zoom can pan across the enlarged page. Discovery & Theory contains 85 discoveries and 79 theories and laws.

The Spell Right menu is a broad British-English spelling and pronunciation trainer. It combines the existing detailed entries with silent-letter words, commonly misspelt words, borrowed words, British spellings, surprising pronunciations, and commonly confused word pairs. Existing entries are retained and duplicate spellings are removed.

## English–Yoruba Advanced Vocabulary

The main menu places the offline English-to-Yoruba dictionary beside PDF Reader. It contains 504 unique entries in `advanced_english_yoruba_vocabulary_batch_01.json`, merged from the supplied batches without duplicate words. Search includes Yoruba text without requiring tone marks, and results are paged to keep the screen responsive. Some supplied entries include only the definition, translation, and examples available in their source; optional pronunciation and explanation fields are shown when present.

## World Geo

The offline World Geo menu contains the 197 unique country records supplied in `GITHUB APP\World GEO.zip`. Search covers country details, and each record displays an offline flag emoji derived from its ISO alpha-2 code. Tap a country to view the capital, continent, languages, peoples, foods, animals, administrative divisions, and leaders included in that record. Some records do not include administrative divisions or every detail, and some leader lists are explicitly partial in the supplied data. The country-code mapping is from `mledoze/countries`; its ODbL license is bundled as `world_geo_iso_codes_license.txt`.

## Fun Zone and Education

Fun Zone contains the four arcade games. Naija Driver uses continuous drag steering on a city road, with traffic and roadside passenger stops that pay fares. The former Neon Snake slot now opens Sam Wario, an original, lightweight native platform game with coins, stompable enemies, checkpoints, lives, and touch controls. Education sits beside World Geo on the home menu and opens Word Builder, Trivia Quiz, Riddles, and Do You Know.
