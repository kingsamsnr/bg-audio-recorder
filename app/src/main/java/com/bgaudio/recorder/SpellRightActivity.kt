package com.bgaudio.recorder

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivitySpellRightBinding

class SpellRightActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySpellRightBinding
    private var idx = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySpellRightBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePad = (12 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.spellRightRoot) { view, insets ->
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
        supportActionBar?.title = "Spell Right"

        binding.btnSpellPrev.setOnClickListener {
            idx = if (idx <= 0) SpellRightBank.words.lastIndex else idx - 1
            renderWord()
        }
        binding.btnSpellNext.setOnClickListener {
            idx = (idx + 1) % SpellRightBank.words.size
            renderWord()
        }
        binding.btnSpellPickWord.setOnClickListener {
            val names = SpellRightBank.words.map { item ->
                val detail = item.category.ifBlank { item.sound.substringAfter(": ") }
                if (detail.isBlank()) item.word else "${item.word} — $detail"
            }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("Select Tricky Word (${names.size})")
                .setItems(names) { _, which ->
                    idx = which
                    renderWord()
                }
                .show()
        }

        renderWord()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun renderWord() {
        val item = SpellRightBank.words[idx % SpellRightBank.words.size]
        binding.tvSpellCount.text = "Word ${idx + 1} of ${SpellRightBank.words.size}"
        binding.tvSpellWord.text = item.word
        binding.tvSpellCategory.apply {
            text = item.category
            visibility = if (item.category.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        }
        binding.tvSpellSound.text = item.sound
        binding.tvSpellSound.visibility =
            if (item.sound.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        binding.tvSpellTip.apply {
            text = item.learningTip
            visibility =
                if (item.learningTip.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        }
        binding.tvSpellMeaning.text = item.meaning
        binding.tvSpellMeaning.visibility =
            if (item.meaning.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
        binding.tvSpellExample.text = if (item.example.isBlank()) "" else "Example: ${item.example}"
        binding.tvSpellExample.visibility =
            if (item.example.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
    }
}
