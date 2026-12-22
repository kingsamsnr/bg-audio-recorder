package com.bgaudio.recorder

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Xml
import android.view.View
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.HtmlCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bgaudio.recorder.databinding.ActivityPodcastStationBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private data class PodcastShow(
    val title: String,
    val description: String,
    val publisherUrl: String,
    val feedUrl: String
)

private data class PodcastEpisode(
    val title: String,
    val publishedAt: String,
    val description: String,
    val audioUrl: String
)

class PodcastStationActivity : AppCompatActivity() {

    private val shows = listOf(
        PodcastShow(
            title = "Up First — NPR",
            description = "A short daily news briefing from NPR. The publisher page identifies the show and its reporting team.",
            publisherUrl = "https://www.npr.org/podcasts/510318/up-first",
            feedUrl = "https://feeds.npr.org/510318/podcast.xml"
        ),
        PodcastShow(
            title = "The Indicator — NPR",
            description = "Short explanations of economic news and ideas from NPR's Planet Money team.",
            publisherUrl = "https://www.npr.org/podcasts/510325/the-indicator-from-planet-money",
            feedUrl = "https://feeds.npr.org/510325/podcast.xml"
        ),
        PodcastShow(
            title = "The Conversation Weekly",
            description = "A weekly discussion with academic experts about current issues, published by The Conversation.",
            publisherUrl = "https://theconversation.com/uk/podcasts",
            feedUrl = "https://feeds.captivate.fm/the-conversation-weekly/"
        )
    )

    private lateinit var binding: ActivityPodcastStationBinding
    private var selectedShowIndex = 0
    private var episodes: List<PodcastEpisode> = emptyList()
    private var feedLoadJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPodcastStationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.podcastRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft + bars.left,
                view.paddingTop + bars.top,
                view.paddingRight + bars.right,
                view.paddingBottom + bars.bottom
            )
            insets
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Podcast Station"

        binding.spinnerPodcastShows.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            shows.map(PodcastShow::title)
        )
        binding.spinnerPodcastShows.setSelection(selectedShowIndex)
        binding.spinnerPodcastShows.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position != selectedShowIndex) {
                        selectedShowIndex = position
                        loadSelectedShow()
                    }
                }

                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            }

        binding.btnPodcastPublisher.setOnClickListener {
            openPublisherPage(shows[selectedShowIndex].publisherUrl)
        }
        binding.btnPodcastRefresh.setOnClickListener { loadSelectedShow() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AudioPlaybackService.state.collect { state ->
                    val playingEpisode = episodes.firstOrNull { it.audioUrl == state.currentUri }
                    if (playingEpisode != null) {
                        binding.tvPodcastStatus.text = if (state.errorMessage.isNullOrBlank()) {
                            "Now playing: ${playingEpisode.title}. Playback continues in the background."
                        } else {
                            "Playback issue: ${state.errorMessage}"
                        }
                    }
                }
            }
        }

        loadSelectedShow()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun loadSelectedShow() {
        val show = shows[selectedShowIndex]
        binding.tvPodcastShowDescription.text = show.description
        binding.tvPodcastStatus.text = "Loading recent episodes…"
        binding.podcastEpisodeList.removeAllViews()
        episodes = emptyList()
        feedLoadJob?.cancel()
        feedLoadJob = lifecycleScope.launch {
            try {
                val loadedEpisodes = withContext(Dispatchers.IO) {
                    fetchEpisodes(show.feedUrl)
                }
                episodes = loadedEpisodes
                if (loadedEpisodes.isEmpty()) {
                    binding.tvPodcastStatus.text = "This feed has no playable recent episodes."
                } else {
                    binding.tvPodcastStatus.text =
                        "Latest episodes. Tap Play; audio controls remain available from the notification."
                    loadedEpisodes.forEach(::addEpisodeCard)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                binding.tvPodcastStatus.text =
                    "Could not load this podcast feed: ${error.message ?: "network or feed error"}"
            }
        }
    }

    private fun fetchEpisodes(feedUrl: String): List<PodcastEpisode> {
        val connection = URL(feedUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 20_000
        connection.setRequestProperty("User-Agent", "RECDIO-APP/1.0 podcast reader")
        try {
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("Feed returned HTTP $responseCode")
            }
            connection.inputStream.use { input ->
                return parseFeed(input)
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseFeed(input: java.io.InputStream): List<PodcastEpisode> {
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(input, null)
        }
        val result = mutableListOf<PodcastEpisode>()
        var insideItem = false
        var title = ""
        var publishedAt = ""
        var description = ""
        var audioUrl = ""
        var eventType = parser.eventType

        while (eventType != XmlPullParser.END_DOCUMENT && result.size < MAX_EPISODES) {
            when (eventType) {
                XmlPullParser.START_TAG -> when {
                    parser.name == "item" -> {
                        insideItem = true
                        title = ""
                        publishedAt = ""
                        description = ""
                        audioUrl = ""
                    }
                    insideItem && parser.name == "title" -> title = parser.nextText()
                    insideItem && parser.name == "pubDate" -> publishedAt = parser.nextText()
                    insideItem && parser.name == "description" -> description = parser.nextText()
                    insideItem && parser.name == "enclosure" ->
                        audioUrl = parser.getAttributeValue(null, "url").orEmpty()
                }
                XmlPullParser.END_TAG -> if (parser.name == "item" && insideItem) {
                    if (title.isNotBlank() && audioUrl.startsWith("https://")) {
                        result.add(
                            PodcastEpisode(
                                title = title.trim(),
                                publishedAt = publishedAt.trim(),
                                description = description.trim(),
                                audioUrl = audioUrl
                            )
                        )
                    }
                    insideItem = false
                }
            }
            eventType = parser.next()
        }
        return result
    }

    private fun addEpisodeCard(episode: PodcastEpisode) {
        val density = resources.displayMetrics.density
        val card = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (10 * density).toInt()
            }
            radius = 12 * density
            cardElevation = 2 * density
            setCardBackgroundColor(
                MaterialColors.getColor(
                    binding.root,
                    com.google.android.material.R.attr.colorSurface
                )
            )
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * density).toInt(), (12 * density).toInt(), (14 * density).toInt(), (10 * density).toInt())
        }
        val textColor = MaterialColors.getColor(
            binding.root,
            com.google.android.material.R.attr.colorOnSurface
        )
        val titleView = TextView(this).apply {
            text = episode.title
            setTextColor(textColor)
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        content.addView(titleView)

        if (episode.publishedAt.isNotBlank()) {
            content.addView(TextView(this).apply {
                text = episode.publishedAt
                setTextColor(textColor)
                textSize = 12f
            })
        }

        val summary = HtmlCompat.fromHtml(
            episode.description,
            HtmlCompat.FROM_HTML_MODE_COMPACT
        ).toString().replace(Regex("\\s+"), " ").trim().take(320)
        if (summary.isNotBlank()) {
            content.addView(TextView(this).apply {
                text = summary
                setTextColor(textColor)
                textSize = 14f
                setPadding(0, (6 * density).toInt(), 0, (6 * density).toInt())
            })
        }

        content.addView(MaterialButton(this).apply {
            text = "▶ Play episode"
            isAllCaps = false
            setOnClickListener {
                AudioPlaybackService.playQueue(
                    this@PodcastStationActivity,
                    listOf(episode.audioUrl),
                    listOf(episode.title),
                    0
                )
                binding.tvPodcastStatus.text =
                    "Starting ${episode.title}. Use the media notification for lock-screen controls."
            }
        })
        card.addView(content)
        binding.podcastEpisodeList.addView(card)
    }

    private fun openPublisherPage(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (error: android.content.ActivityNotFoundException) {
            Toast.makeText(this, "No browser is available to open this publisher.", Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        const val MAX_EPISODES = 15
    }
}
