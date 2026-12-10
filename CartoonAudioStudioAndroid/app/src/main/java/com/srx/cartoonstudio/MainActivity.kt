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
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import kotlin.concurrent.thread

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
    private lateinit var scenePlanInfo: TextView
    private lateinit var planButton: Button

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
        try {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 28)
            setBackgroundColor(Color.rgb(244, 246, 252))
        }
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 22, 20, 22)
            background = roundedGradient(intArrayOf(Color.rgb(35, 47, 112), Color.rgb(103, 68, 214)), 24)
        }
        hero.addView(label("CREATOR WORKSPACE", 12, Color.rgb(218, 224, 255)).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
            letterSpacing = 0.12f
        })
        hero.addView(label("Cartoon Audio Studio", 25, Color.WHITE).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 8, 0, 4)
        })
        hero.addView(label("Turn your voiceover into a 2D animated story.", 14, Color.rgb(235, 237, 255)))
        hero.addView(label("PROJECT SETUP  •  2D CARTOON  •  VERTICAL VIDEO", 10, Color.rgb(218, 224, 255)).apply {
            setPadding(0, 16, 0, 0)
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        body.addView(hero, params())
        gap(body, 18)
        body.addView(label("Create a new project", 22, Color.rgb(28, 35, 73)).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        body.addView(label("Set up your audio, character and scene plan in a few steps.", 14, Color.rgb(103, 110, 133)))
        gap(body, 16)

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
        notes = EditText(this).apply { hint = "Write your complete story here (required for AI scene planning)"; minLines = 4; setBackgroundColor(Color.WHITE) }
        body.addView(notes, params())
        planButton = button("Create AI Scene Plan", true) { planScenes() }
        body.addView(planButton, params())
        scenePlanInfo = label("AI scene plan will appear here.", 13, Color.DKGRAY)
        scenePlanInfo.setPadding(14, 14, 14, 14)
        scenePlanInfo.background = roundedBackground(Color.WHITE, 16, Color.rgb(226, 230, 242))
        body.addView(scenePlanInfo, params())
        gap(body, 18)

        heading(body, "5. SAVE PROJECT")
        body.addView(label("Project settings are saved locally. AI scene planning connects to the secure cloud backend. Character generation, animation, lip sync and MP4 export are separate stages and are not active yet.", 13, Color.rgb(100, 70, 25)))
        saveButton = button("Save Animation Project", true) { saveProject() }
        saveButton.isEnabled = false
        body.addView(saveButton, params())
        status = label("Select a voiceover to begin.", 13, Color.GRAY); body.addView(status)
        body.addView(label("CARTOON AUDIO STUDIO  •  ANDROID", 11, Color.rgb(130, 137, 158)).apply {
            gravity = android.view.Gravity.CENTER
            setPadding(0, 18, 0, 8)
        })
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        } catch (error: Throwable) {
            val details = android.util.Log.getStackTraceString(error)
            android.util.Log.e("CartoonAudioStudio", "STARTUP_CRASH", error)
            val crashView = TextView(this).apply {
                text = "Cartoon Audio Studio startup error\\n\\n" + error.javaClass.name + ": " + (error.message ?: "No message") + "\\n\\n" + details
                textSize = 13f
                setTextColor(Color.BLACK)
                setPadding(24, 24, 24, 24)
                setBackgroundColor(Color.WHITE)
            }
            setContentView(ScrollView(this).apply { addView(crashView) })
        }
    }


    private fun planScenes() {
        val story = notes.text.toString().trim()
        if (story.length < 3) {
            notes.error = "Enter your story first."
            return
        }
        planButton.isEnabled = false
        planButton.text = "Creating Scene Plan..."
        scenePlanInfo.text = "Connecting securely to Cartoon Audio Studio AI..."
        val ratioValue = when (ratio.selectedItemPosition) {
            1 -> "16:9"
            2 -> "1:1"
            else -> "9:16"
        }
        val durationSeconds = (if (durationMs > 0) durationMs / 1000 else 60).coerceIn(5, 1800)
        val payload = JSONObject().apply {
            put("story", story)
            put("voiceover_transcript", "")
            put("target_duration_seconds", durationSeconds)
            put("aspect_ratio", ratioValue)
            put("animation_style", style.selectedItem.toString())
            put("character_description", "Keep the selected character design consistent throughout every scene.")
        }
        thread {
            var resultText = ""
            var success = false
            try {
                val connection = URL("https://cartoon-audio-studio-api.onrender.com/api/v1/scenes/plan").openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 100000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Accept", "application/json")
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
                if (code in 200..299) {
                    val json = JSONObject(response)
                    resultText = "SCENE PLAN CREATED\\n\\n" + (json.optJSONObject("plan")?.toString(2) ?: response)
                    success = true
                } else {
                    val error = JSONObject(response).optString("detail", "Server error")
                    resultText = if (error.contains("credits", true) || error.contains("funds", true) || error.contains("balance", true)) {
                        "AI PROVIDER CREDIT REQUIRED\\n\\nThe backend is online, but the AI provider account has no available credits. Add provider credits, then try again."
                    } else {
                        "SCENE PLAN FAILED ($code)\\n\\n$error"
                    }
                }
                connection.disconnect()
            } catch (e: Exception) {
                resultText = "CONNECTION ERROR\\n\\n" + (e.message ?: "Please try again.")
            }
            runOnUiThread {
                scenePlanInfo.text = resultText
                planButton.isEnabled = true
                planButton.text = "Create AI Scene Plan"
                status.text = if (success) "AI scene plan created." else "Scene planning needs attention."
            }
        }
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
        background = roundedBackground(Color.WHITE, 14, Color.rgb(225, 229, 241))
        setPadding(12, 8, 12, 8)
    }
    private fun label(text: String, size: Int, color: Int) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color); setPadding(2, 7, 2, 7)
    }
    private fun heading(parent: LinearLayout, text: String) {
        parent.addView(label(text.uppercase(Locale.US), 13, Color.rgb(77, 70, 164)).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(12, 11, 12, 11)
            background = roundedBackground(Color.rgb(235, 235, 255), 12, Color.TRANSPARENT)
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
    }
    private fun button(text: String, primary: Boolean, action: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 15f
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        minimumHeight = 54
        setPadding(16, 12, 16, 12)
        setTextColor(if (primary) Color.WHITE else Color.rgb(65, 59, 125))
        background = if (primary) roundedGradient(intArrayOf(Color.rgb(104, 75, 231), Color.rgb(75, 95, 224)), 16)
                    else roundedBackground(Color.rgb(232, 230, 255), 16, Color.TRANSPARENT)
        elevation = if (primary) 3f else 0f
        setOnClickListener { action() }
    }
    private fun roundedBackground(color: Int, radius: Int, stroke: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius * resources.displayMetrics.density
            if (stroke != Color.TRANSPARENT) setStroke((1 * resources.displayMetrics.density).toInt(), stroke)
        }
    private fun roundedGradient(colors: IntArray, radius: Int) =
        android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, colors
        ).apply { cornerRadius = radius * resources.displayMetrics.density }
    private fun params() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 6 }
    private fun gap(parent: LinearLayout, height: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, (height * resources.displayMetrics.density).toInt()))
    }
}
