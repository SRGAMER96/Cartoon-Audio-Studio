package com.srx.cartoonstudio

import android.content.Intent
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var audioUri: Uri? = null
    private var imageUri: Uri? = null
    private var player: MediaPlayer? = null
    private var durationMs = 0
    private lateinit var audioInfo: TextView
    private lateinit var imageInfo: TextView
    private lateinit var durationInfo: TextView
    private lateinit var status: TextView
    private lateinit var saveButton: Button
    private lateinit var mode: Spinner
    private lateinit var title: EditText
    private lateinit var notes: EditText
    private lateinit var style: Spinner
    private lateinit var ratio: Spinner
    private lateinit var playButton: Button

    private val audioPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            audioUri = uri
            readAudio(uri)
        }
    }
    private val imagePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            imageUri = uri
            imageInfo.text = "Character reference selected"
            refreshSave()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 24)
            setBackgroundColor(Color.rgb(245, 247, 255))
        }
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        body.addView(label("🎬 CARTOON AUDIO STUDIO", 22, Color.WHITE).apply {
            setPadding(16, 20, 16, 20)
            setBackgroundColor(Color.rgb(30, 39, 86))
        }, params())
        gap(body, 14)
        body.addView(label("2D Professional Cartoon Studio", 21, Color.rgb(30, 35, 70)))
        body.addView(label("Prepare your voiceover and character references.", 14, Color.DKGRAY))
        gap(body, 18)

        heading(body, "1. VOICEOVER")
        body.addView(button("Select MP3 / WAV", true) { audioPicker.launch(arrayOf("audio/*")) }, params())
        audioInfo = label("No audio selected", 14, Color.GRAY); body.addView(audioInfo)
        durationInfo = label("Duration: —", 13, Color.GRAY); body.addView(durationInfo)
        playButton = button("Preview Voiceover", false) { playAudio() }
        playButton.isEnabled = false
        body.addView(playButton, params())
        gap(body, 18)

        heading(body, "2. ANIMATION STYLE")
        style = spinner(listOf("2D Professional Cartoon", "2D Cinematic Cartoon", "2D Storybook Illustration", "2D Bold Outline Cartoon"))
        body.addView(style, params())
        gap(body, 18)

        heading(body, "3. CHARACTER GENERATION")
        mode = spinner(listOf("Both — AI + Uploaded Character", "AI Automatic Character Only", "Uploaded Character Only"))
        body.addView(mode, params())
        body.addView(button("Upload Character Reference Image", false) { imagePicker.launch(arrayOf("image/*")) }, params())
        imageInfo = label("No character image selected", 13, Color.GRAY); body.addView(imageInfo)
        body.addView(label("Both mode requires an uploaded reference image. AI-created character generation will be connected through the backend in a later stage.", 12, Color.DKGRAY))
        mode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) { refreshSave() }
        }
        gap(body, 18)

        heading(body, "4. VIDEO SETTINGS")
        title = EditText(this).apply { hint = "Project title"; setSingleLine(true); setBackgroundColor(Color.WHITE) }
        body.addView(title, params())
        ratio = spinner(listOf("9:16 — Shorts / Reels", "16:9 — YouTube", "1:1 — Square"))
        body.addView(ratio, params())
        notes = EditText(this).apply { hint = "Story / scene instructions (optional)"; minLines = 3; setBackgroundColor(Color.WHITE) }
        body.addView(notes, params())
        gap(body, 18)

        heading(body, "5. SAVE PROJECT")
        body.addView(label("This MVP saves project settings locally. AI scene planning, character generation, animation, lip sync and MP4 export are not active until the secure AI backend is connected.", 13, Color.rgb(100, 70, 25)))
        saveButton = button("Save Animation Project", true) { saveProject() }
        saveButton.isEnabled = false
        body.addView(saveButton, params())
        status = label("Select a voiceover to begin.", 13, Color.GRAY); body.addView(status)
        body.addView(label("Version 1.1.0 • Android MVP", 12, Color.GRAY))
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun readAudio(uri: Uri) {
        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(this, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.toInt() ?: 0
            retriever.release()
            audioInfo.text = "Voiceover selected: " + (uri.lastPathSegment ?: "Audio file")
            durationInfo.text = "Duration: " + String.format(Locale.US, "%02d:%02d", durationMs / 60000, (durationMs / 1000) % 60)
            playButton.isEnabled = durationMs > 0
            status.text = "Voiceover loaded."
        } catch (_: Exception) {
            durationMs = 0
            audioInfo.text = "Unable to read this audio file."
            durationInfo.text = "Duration: —"
            playButton.isEnabled = false
        }
        refreshSave()
    }

    private fun playAudio() {
        try {
            if (player?.isPlaying == true) {
                player?.pause()
                playButton.text = "Resume Voiceover"
            } else if (player != null) {
                player?.start()
                playButton.text = "Pause Voiceover"
            } else {
                val source = audioUri ?: return
                player = MediaPlayer().apply {
                    setDataSource(this@MainActivity, source)
                    setOnCompletionListener {
                        playButton.text = "Preview Voiceover"
                        it.release()
                        player = null
                    }
                    prepare()
                    start()
                }
                playButton.text = "Pause Voiceover"
            }
        } catch (_: Exception) {
            status.text = "Audio preview failed. Please select the file again."
        }
    }

    private fun refreshSave() {
        if (!::saveButton.isInitialized || !::mode.isInitialized) return
        val imageRequired = mode.selectedItemPosition != 1
        saveButton.isEnabled = audioUri != null && durationMs > 0 && (!imageRequired || imageUri != null)
        imageInfo.visibility = if (imageRequired) View.VISIBLE else View.GONE
    }

    private fun saveProject() {
        val audio = audioUri ?: return
        val id = System.currentTimeMillis().toString()
        getSharedPreferences("projects", MODE_PRIVATE).edit()
            .putString("project_${id}_title", title.text.toString().ifBlank { "My Cartoon Story" })
            .putString("project_${id}_audio_uri", audio.toString())
            .putInt("project_${id}_duration", durationMs)
            .putString("project_${id}_style", style.selectedItem.toString())
            .putString("project_${id}_mode", mode.selectedItem.toString())
            .putString("project_${id}_image_uri", imageUri?.toString() ?: "")
            .putString("project_${id}_ratio", ratio.selectedItem.toString())
            .putString("project_${id}_notes", notes.text.toString())
            .putString("last_project", id)
            .apply()
        status.text = "Project saved on this device. AI rendering is not enabled yet."
        Toast.makeText(this, "Project saved", Toast.LENGTH_SHORT).show()
    }

    override fun onStop() {
        player?.release()
        player = null
        super.onStop()
    }

    private fun spinner(items: List<String>) = Spinner(this).apply {
        adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, items)
        setBackgroundColor(Color.WHITE)
    }
    private fun label(text: String, size: Int, color: Int) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color); setPadding(2, 7, 2, 7)
    }
    private fun heading(parent: LinearLayout, text: String) {
        parent.addView(label(text, 14, Color.rgb(95, 72, 205)).apply { setTypeface(null, android.graphics.Typeface.BOLD) })
    }
    private fun button(text: String, primary: Boolean, action: () -> Unit) = Button(this).apply {
        this.text = text; isAllCaps = false; minimumHeight = 52
        setTextColor(if (primary) Color.WHITE else Color.rgb(49, 43, 94))
        setBackgroundColor(if (primary) Color.rgb(104, 76, 232) else Color.rgb(226, 222, 255))
        setOnClickListener { action() }
    }
    private fun params() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 6 }
    private fun gap(parent: LinearLayout, height: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, (height * resources.displayMetrics.density).toInt()))
    }
}
