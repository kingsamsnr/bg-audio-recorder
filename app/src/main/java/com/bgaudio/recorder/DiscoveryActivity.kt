package com.bgaudio.recorder

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityDiscoveryBinding

class DiscoveryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDiscoveryBinding
    private var showTheories = false
    private var itemIdx = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiscoveryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePad = (12 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.discoveryRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                basePad + bars.left,
                basePad + bars.top,
                basePad + bars.right,
                basePad + bars.bottom
            )
            insets
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Discovery & Theory"

        binding.btnTabDiscoveries.setOnClickListener {
            showTheories = false
            itemIdx = 0
            renderItem()
        }
        binding.btnTabTheories.setOnClickListener {
            showTheories = true
            itemIdx = 0
            renderItem()
        }
        binding.btnDiscoveryPrev.setOnClickListener {
            val list = currentList()
            itemIdx = if (itemIdx <= 0) list.lastIndex else itemIdx - 1
            renderItem()
        }
        binding.btnDiscoveryNext.setOnClickListener {
            val list = currentList()
            itemIdx = (itemIdx + 1) % list.size
            renderItem()
        }
        binding.btnDiscoveryShare.setOnClickListener {
            val item = currentList()[itemIdx]
            val text = "${item.title} (${item.field})\n\n${item.summary}\n\nImpact: ${item.impact}"
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }, "Share"))
        }

        renderItem()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun currentList(): List<DiscoveryItem> =
        if (showTheories) DiscoveryBank.theoriesAndLaws else DiscoveryBank.discoveries

    private fun renderItem() {
        val list = currentList()
        val item = list[itemIdx % list.size]
        val label = if (showTheories) "Theories & Laws" else "Discoveries"
        binding.tvDiscoveryCount.text = "$label • ${itemIdx + 1} of ${list.size}"
        binding.tvDiscoveryTitle.text = item.title
        binding.tvDiscoveryField.text = item.field
        binding.tvDiscoverySummary.text = item.summary
        binding.tvDiscoveryImpact.text = "Why It Matters: ${item.impact}"
    }
}
