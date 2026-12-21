# BG Audio Recorder (Android MVP)

Lightweight Android MVP (API 29–35, Kotlin) for recording internal playback audio, microphone audio, or both mixed together in the background as `.m4a` (AAC).

## Build & Test Without Android Studio (GitHub Actions)

1. Push this repository to GitHub (`main` or `master` branch).
2. Open the **Actions** tab in your GitHub repository.
3. Wait for the **Build Android Debug APK** workflow to finish (~2–3 minutes).
4. Download the **bg-audio-recorder-debug-apk** artifact (`app-debug.apk`) and install it on your Android 10+ phone.

## Bible Reading

The separate Bible Reading menu includes the full Bible and tickable 365-day and 30-day New Testament plans. KJV, World English Bible, Bible in Basic English, and Yoruba text are bundled for offline reading. The app validates its extracted database on launch and replaces an incomplete or outdated copy from the bundled asset. It accepts both the compressed source asset and Android's packaged, decompressed asset name. Translation sources and license notices are included in `app/src/main/assets/bible_translations_license.txt`.

The Warfare Prayer Manual expands its scripture references into complete offline KJV passages. PDF Reader's **Text Fit** mode extracts selectable PDF text and reflows it to the screen width for vertical reading; scanned/image-only PDFs remain available in page view, where zoom can pan across the enlarged page. Discovery & Theory contains 85 discoveries and 79 theories and laws.

## English–Yoruba Advanced Vocabulary

The main menu places the offline English-to-Yoruba dictionary beside PDF Reader. It includes all entries from `advanced_english_yoruba_vocabulary_batch_01.json`, alphabetically arranged with pronunciations, parts of speech, definitions, Yoruba translations and explanations, and examples. Search works across English and Yoruba text, including Yoruba terms entered without tone marks.
