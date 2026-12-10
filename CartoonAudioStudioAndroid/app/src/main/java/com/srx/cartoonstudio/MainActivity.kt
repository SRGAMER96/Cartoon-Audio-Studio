package com.srx.cartoonstudio

import android.content.Intent
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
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
    private lateinit var animationType: Spinner
    private lateinit var texture: Spinner
    private lateinit var renderQuality: Spinner
    private lateinit var lighting: Spinner
    private lateinit var cameraMotion: Spinner
    private lateinit var frameRate: Spinner
    private var currentProjectId: String = java.util.UUID.randomUUID().toString()
    private lateinit var ratio: Spinner
    private lateinit var playButton: Button
    private lateinit var scenePlanInfo: TextView
    private lateinit var planButton: Button
    private lateinit var transcribeButton: Button
    private lateinit var languageChoice: Spinner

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
        showHome()
    }

    private fun makePage(): Pair<LinearLayout, LinearLayout> {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 24)
            setBackgroundColor(Color.rgb(244, 246, 252))
        }
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return Pair(root, body)
    }

    private fun addHero(body: LinearLayout, eyebrow: String, titleText: String, subtitle: String) {
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 22, 20, 22)
            background = roundedGradient(intArrayOf(Color.rgb(31, 43, 105), Color.rgb(105, 68, 220)), 24)
        }
        hero.addView(label(eyebrow, 12, Color.rgb(220, 224, 255)).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
            letterSpacing = 0.1f
        })
        hero.addView(label(titleText, 25, Color.WHITE).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 8, 0, 4)
        })
        hero.addView(label(subtitle, 14, Color.rgb(238, 239, 255)))
        body.addView(hero, params())
        gap(body, 18)
    }

    private fun showHome() {
        val (root, body) = makePage()
        addHero(body, "AI CREATOR WORKSPACE", "CARTOON AUDIO STUDIO", "Turn your own voiceover into a structured cartoon video project.")
        body.addView(label("CHOOSE A WORKSPACE", 13, Color.rgb(91, 83, 164)).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(4, 8, 4, 12)
        })
        body.addView(button("🎙  VOICE ANALYSIS", true) { showVoiceAnalysis() }, LinearLayout.LayoutParams(-1, 76).apply { bottomMargin = 14 })
        body.addView(label("Choose a voice file from your phone or any connected file app, transcribe it, edit the words, and prepare your video scenes.", 13, Color.rgb(98, 105, 128)))
        gap(body, 22)
        body.addView(button("🎬  GENERATE AI VIDEO", true) { showGenerateVideo() }, LinearLayout.LayoutParams(-1, 76).apply { bottomMargin = 14 })
        body.addView(label("Set your story, character reference, animation style and video format. Generate an AI storyboard from your project.", 13, Color.rgb(98, 105, 128)))
        gap(body, 24)
        body.addView(label("2D PROFESSIONAL CARTOON  •  CLOUD AI WORKFLOW", 11, Color.rgb(135, 140, 158)).apply {
            gravity = android.view.Gravity.CENTER
        })
        setContentView(root)
    }

    private fun addBack(body: LinearLayout) {
        body.addView(button("←  BACK TO HOME", false) { showHome() }, params())
        gap(body, 14)
    }

    private fun showVoiceAnalysis() {
        val (root, body) = makePage()
        addBack(body)
        addHero(body, "STEP 01  •  VOICE TO VIDEO", "YOUR VOICEOVER", "Select an audio or video file, transcribe its spoken words into editable text, then create your video scene plan.")
        heading(body, "1. SELECT YOUR VOICE FILE")
        body.addView(button("📂  BROWSE AUDIO & VIDEO FILES", true) { audioPicker.launch(arrayOf("audio/*", "video/*")) }, params())
        body.addView(label("Choose audio or video from your phone, Downloads, Telegram, WhatsApp, Google Drive or any connected file provider.", 12, Color.rgb(105, 110, 132)), params())
        audioInfo = label("No audio or video selected yet", 14, Color.GRAY); body.addView(audioInfo)
        durationInfo = label("Duration: —", 13, Color.GRAY); body.addView(durationInfo)
        playButton = button("▶  PREVIEW SELECTED VOICE", false) { playAudio() }
        playButton.isEnabled = audioUri != null && durationMs > 0
        body.addView(playButton, params())
        gap(body, 12)
        heading(body, "2. TRANSCRIPTION LANGUAGE")
        languageChoice = spinner(listOf("Auto Detect", "Bengali (India)", "Hindi", "English (India)"))
        body.addView(languageChoice, params())
        gap(body, 10)
        transcribeButton = button("✨  CONVERT VOICE TO TEXT", true) { transcribeAudio() }
        body.addView(transcribeButton, params())
        gap(body, 18)
        heading(body, "3. REVIEW & EDIT YOUR TRANSCRIPT")
        notes = EditText(this).apply {
            hint = "Your voice transcript will appear here. Review and edit the complete spoken words before generating your video scene plan."
            minLines = 6
            setPadding(14, 14, 14, 14)
            background = roundedBackground(Color.WHITE, 16, Color.rgb(225, 229, 241))
        }
        body.addView(notes, params())
        style = spinner(listOf("2D Professional Cartoon", "2D Cinematic Cartoon", "2D Storybook Illustration", "2D Bold Outline Cartoon"))
        ratio = spinner(listOf("9:16 — Shorts / Reels", "16:9 — YouTube", "1:1 — Square"))
        title = EditText(this).apply { setText("Voice Analysis Project"); visibility = View.GONE }
        mode = spinner(listOf("AI Automatic Character Only"))
        status = label("Select a voiceover and add its transcript.", 13, Color.GRAY)
        gap(body, 14)
        heading(body, "4. GENERATE YOUR VIDEO SCENE PLAN")
        planButton = button("🎬  GENERATE VIDEO SCENE PLAN", true) { planScenes() }
        body.addView(planButton, params())
        scenePlanInfo = label("Your scene-by-scene video plan will appear here after generation. Actual MP4 video rendering is not connected yet.", 13, Color.DKGRAY).apply {
            setPadding(14, 14, 14, 14)
            background = roundedBackground(Color.WHITE, 16, Color.rgb(226, 230, 242))
        }
        body.addView(scenePlanInfo, params())
        body.addView(status, params())
        setContentView(root)
    }

    private fun showGenerateVideo() {
        val (root, body) = makePage()
        addBack(body)
        addHero(body, "WORKSPACE 02", "GENERATE AI VIDEO", "Build your 2D cartoon project and create its AI storyboard.")
        heading(body, "PROJECT DETAILS")
        title = EditText(this).apply {
            hint = "Project title"
            setSingleLine(true)
            setPadding(14, 12, 14, 12)
            background = roundedBackground(Color.WHITE, 14, Color.rgb(225, 229, 241))
        }
        body.addView(title, params())
        notes = EditText(this).apply {
            hint = "Write your complete story or video prompt..."
            minLines = 5
            setPadding(14, 14, 14, 14)
            background = roundedBackground(Color.WHITE, 16, Color.rgb(225, 229, 241))
        }
        body.addView(notes, params())
        gap(body, 14)
        heading(body, "ANIMATION STYLE")
        style = spinner(listOf("2D Professional Cartoon", "2D Cinematic Cartoon", "2D Storybook Illustration", "2D Bold Outline Cartoon"))
        body.addView(style, params())
        gap(body, 14)
        heading(body, "ANIMATION TYPE")
        animationType = spinner(listOf("2D Professional Animation", "3D Pixar-Style Animation", "3D Cinematic Animation", "2D Anime Animation"))
        body.addView(animationType, params())
        gap(body, 14)
        heading(body, "TEXTURE QUALITY")
        texture = spinner(listOf("Smooth", "Standard", "Detailed", "Ultra Detailed"))
        body.addView(texture, params())
        gap(body, 14)
        heading(body, "RENDER QUALITY")
        renderQuality = spinner(listOf("HD 720p", "Full HD 1080p", "2K", "4K"))
        body.addView(renderQuality, params())
        gap(body, 14)
        heading(body, "LIGHTING STYLE")
        lighting = spinner(listOf("Cinematic", "Soft Studio", "Natural Daylight", "Dramatic", "Fantasy Glow"))
        body.addView(lighting, params())
        gap(body, 14)
        heading(body, "CAMERA MOVEMENT")
        cameraMotion = spinner(listOf("Professional Dynamic", "Static Shots", "Smooth Tracking", "Dolly & Zoom", "Action Camera"))
        body.addView(cameraMotion, params())
        gap(body, 14)
        heading(body, "FRAME RATE")
        frameRate = spinner(listOf("24 FPS", "30 FPS", "60 FPS"))
        body.addView(frameRate, params())
        gap(body, 14)
        heading(body, "CHARACTER MODE")
        mode = spinner(listOf("Both — AI + Uploaded Character", "AI Automatic Character Only", "Uploaded Character Only"))
        body.addView(mode, params())
        body.addView(button("Upload Character Reference Image", false) { imagePicker.launch(arrayOf("image/*")) }, params())
        imageInfo = label(if (imageUri == null) "No character image selected" else "Character reference selected", 13, Color.GRAY)
        body.addView(imageInfo, params())
        gap(body, 14)
        heading(body, "VIDEO FORMAT")
        ratio = spinner(listOf("9:16 — Shorts / Reels", "16:9 — YouTube", "1:1 — Square"))
        body.addView(ratio, params())
        gap(body, 14)
        heading(body, "VOICEOVER (OPTIONAL)")
        body.addView(button("📂  BROWSE AUDIO & VIDEO FILES", false) { audioPicker.launch(arrayOf("audio/*", "video/*")) }, params())
        audioInfo = label(if (audioUri == null) "No audio selected" else "Voiceover selected", 13, Color.GRAY)
        body.addView(audioInfo, params())
        durationInfo = label(if (durationMs > 0) "Duration: " + String.format(Locale.US, "%02d:%02d", durationMs / 60000, (durationMs / 1000) % 60) else "Duration: —", 13, Color.GRAY)
        body.addView(durationInfo, params())
        gap(body, 14)
        planButton = button("GENERATE AI VIDEO STORYBOARD", true) { planScenes() }
        body.addView(planButton, params())
        scenePlanInfo = label("AI storyboard output will appear here. Video rendering and MP4 export are not connected yet.", 13, Color.DKGRAY).apply {
            setPadding(14, 14, 14, 14)
            background = roundedBackground(Color.WHITE, 16, Color.rgb(226, 230, 242))
        }
        body.addView(scenePlanInfo, params())
        status = label("Ready to create your project.", 13, Color.GRAY)
        body.addView(status, params())
        gap(body, 12)
        saveButton = button("SAVE PROJECT ON THIS DEVICE", false) { saveProject() }
        body.addView(saveButton, params())
        saveButton.isEnabled = true
        mode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                imageInfo.visibility = if (position == 1) View.GONE else View.VISIBLE
            }
        }
        setContentView(root)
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
            put("voiceover_transcript", story)
            put("target_duration_seconds", durationSeconds)
            put("aspect_ratio", ratioValue)
            put("animation_style", style.selectedItem.toString())
            put("character_description", "Keep the selected character design consistent throughout every scene.")
            put("animation_type", if (::animationType.isInitialized) animationType.selectedItem.toString() else "2D")
            put("texture_quality", if (::texture.isInitialized) texture.selectedItem.toString() else "Detailed")
            put("render_quality", if (::renderQuality.isInitialized) renderQuality.selectedItem.toString() else "Full HD 1080p")
            put("lighting_style", if (::lighting.isInitialized) lighting.selectedItem.toString() else "Cinematic")
            put("camera_motion", if (::cameraMotion.isInitialized) cameraMotion.selectedItem.toString() else "Professional Dynamic")
            put("frame_rate", if (::frameRate.isInitialized) frameRate.selectedItem.toString().substringBefore(" ").toInt() else 30)
            val prefs = getSharedPreferences("projects", MODE_PRIVATE)
            val userId = prefs.getString("cloud_user_id", null) ?: java.util.UUID.randomUUID().toString().also {
                prefs.edit().putString("cloud_user_id", it).apply()
            }
            put("project_id", currentProjectId)
            put("user_id", userId)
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
                planButton.text = "🎬  GENERATE VIDEO SCENE PLAN"
                status.text = if (success) "AI scene plan created." else "Scene planning needs attention."
            }
        }
    }


    private fun transcribeAudio() {
        val source = audioUri
        if (source == null) {
            status.text = "Select an audio file first."
            return
        }
        status.text = "Uploading voice securely for transcription..."
        transcribeButton.isEnabled = false
        transcribeButton.text = "TRANSCRIBING VOICE..."
        thread {
            var message = ""
            var transcript = ""
            try {
                val boundary = "----CartoonAudioStudio" + java.util.UUID.randomUUID().toString().replace("-", "")
                val connection = URL("https://cartoon-audio-studio-api.onrender.com/api/v1/audio/transcribe").openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = 30000
                connection.readTimeout = 200000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                connection.setRequestProperty("Accept", "application/json")
                val originalName = getDisplayName(source).ifBlank { "voiceover.wav" }
                val fileName = originalName.replace("\\", "_").replace("/", "_")

                connection.outputStream.use { output ->
                    val writer = output.bufferedWriter(Charsets.UTF_8)
                    writer.write("--$boundary\r\n")
                    writer.write("Content-Disposition: form-data; name=\"file\"; filename=\"$fileName\"\r\n")
                    writer.write("Content-Type: ${contentResolver.getType(source) ?: "application/octet-stream"}\r\n\r\n")
                    writer.flush()
                    contentResolver.openInputStream(source)?.use { input -> input.copyTo(output) }
                        ?: throw IllegalStateException("Cannot read the selected audio file.")
                    output.write("\r\n--$boundary\r\n".toByteArray(Charsets.UTF_8))
                    output.write("Content-Disposition: form-data; name=\"language\"\r\n\r\n".toByteArray(Charsets.UTF_8))
                    val languageCode = when (languageChoice.selectedItemPosition) {
                        1 -> "bn-IN"
                        2 -> "hi-IN"
                        3 -> "en-IN"
                        else -> ""
                    }
                    output.write(languageCode.toByteArray(Charsets.UTF_8))
                    output.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
                    output.flush()
                }
                val code = connection.responseCode
                val response = (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: "{}"
                val json = JSONObject(response)
                if (code in 200..299) {
                    transcript = json.optString("text", "")
                    message = "Transcription completed."
                } else {
                    message = json.optString("detail", "Transcription failed ($code).")
                }
                connection.disconnect()
            } catch (e: Exception) {
                message = e.message ?: "Could not transcribe this audio."
            }
            runOnUiThread {
                transcribeButton.isEnabled = true
                transcribeButton.text = "✨  CONVERT VOICE TO TEXT"
                if (transcript.isNotBlank()) {
                    notes.setText(transcript)
                    notes.setSelection(notes.text.length)
                    status.text = "Speech-to-Text completed. Review the transcript before creating the scene plan."
                } else {
                    status.text = "Speech-to-Text failed: $message"
                }
            }
        }
    }

    private fun getDisplayName(uri: Uri): String {
        var name = ""
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = cursor.getString(index) ?: ""
            }
        }
        return name
    }

    private fun readAudio(uri: Uri) {
        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(this, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.toInt() ?: 0
            retriever.release()
            audioInfo.text = "Media selected: " + getDisplayName(uri).ifBlank { "Audio file" }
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
        val prefs = getSharedPreferences("projects", MODE_PRIVATE)
        val userId = prefs.getString("cloud_user_id", null) ?: java.util.UUID.randomUUID().toString().also {
            prefs.edit().putString("cloud_user_id", it).apply()
        }
        val projectPayload = JSONObject().apply {
            put("id", currentProjectId)
            put("user_id", userId)
            put("title", title.text.toString().ifBlank { "My Cartoon Story" })
            put("story", notes.text.toString())
            put("animation_style", style.selectedItem.toString())
            put("character_mode", mode.selectedItem.toString())
            put("aspect_ratio", ratio.selectedItem.toString())
            put("texture_quality", if (::texture.isInitialized) texture.selectedItem.toString() else "Detailed")
            put("render_quality", if (::renderQuality.isInitialized) renderQuality.selectedItem.toString() else "Full HD 1080p")
            put("lighting_style", if (::lighting.isInitialized) lighting.selectedItem.toString() else "Cinematic")
            put("camera_motion", if (::cameraMotion.isInitialized) cameraMotion.selectedItem.toString() else "Professional Dynamic")
            put("frame_rate", if (::frameRate.isInitialized) frameRate.selectedItem.toString().substringBefore(" ").toInt() else 30)
        }
        thread {
            try {
                val connection = URL("https://cartoon-audio-studio-api.onrender.com/api/v1/projects").openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = 15000
                connection.readTimeout = 20000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(projectPayload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                connection.disconnect()
                runOnUiThread {
                    status.text = if (code in 200..299) "Project saved to Cloudflare database." else "Saved locally. Cloud sync needs setup."
                }
            } catch (_: Exception) {
                runOnUiThread { status.text = "Saved locally. Cloud sync is currently unavailable." }
            }
        }
        prefs.edit()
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
        currentProjectId = java.util.UUID.randomUUID().toString()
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
