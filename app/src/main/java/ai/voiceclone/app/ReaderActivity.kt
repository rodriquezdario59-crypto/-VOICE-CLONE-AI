package ai.voiceclone.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Lector neuronal: motor Android TTS local (Kokoro si está seleccionado como motor
 * predeterminado) y generación remota opcional mediante TaskAGI HyperVoice V5.
 * La clave API solo vive en memoria y nunca se escribe en preferencias ni logs.
 */
class ReaderActivity : Activity(), TextToSpeech.OnInitListener {
    private val io = Executors.newSingleThreadExecutor()
    private var localTts: TextToSpeech? = null
    private var remotePlayer: MediaPlayer? = null
    private lateinit var status: TextView
    private lateinit var textInput: EditText
    private lateinit var apiKeyInput: EditText
    private lateinit var voiceInput: EditText
    private lateinit var speedBar: SeekBar
    private lateinit var emotionSpinner: Spinner
    private var ttsReady = false
    private val maxChars = 3000

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        localTts = TextToSpeech(this, this)
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 20)
            setBackgroundColor(Color.rgb(8, 15, 28))
        }
        val scroll = ScrollView(this)
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun label(s: String, size: Float = 14f, color: Int = 0xFFEAF2FF.toInt()) =
            TextView(this).apply { text = s; textSize = size; setTextColor(color) }
        fun button(s: String, action: () -> Unit) = Button(this).apply {
            text = s; isAllCaps = false; setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(0xFF174D78.toInt()); cornerRadius = 18f
            }
            minHeight = 50
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 9 }
        }
        panel.addView(label("NATURAL READER NEURAL", 25f, 0xFF67C9FF.toInt()))
        panel.addView(label("LECTOR NEURONAL • KOKORO LOCAL + TASKAGI", 11f, 0xFF9EACC0.toInt()))
        panel.addView(label("Elige lectura sin conexión o generación neuronal en línea.", 13f))
        panel.addView(label("TEXTO", 12f, 0xFF9EACC0.toInt()))
        textInput = EditText(this).apply {
            hint = "Pega o escribe el texto (máximo 3.000 caracteres)"
            setTextColor(Color.WHITE); setHintTextColor(0xFF8292A8.toInt())
            setBackgroundColor(0xFF17263A.toInt()); setPadding(14, 14, 14, 14)
            minLines = 6; maxLines = 12; gravity = Gravity.TOP
            filters = arrayOf(android.text.InputFilter.LengthFilter(maxChars))
        }
        panel.addView(textInput, LinearLayout.LayoutParams(-1, -2))
        panel.addView(label("DIRECCIÓN EMOCIONAL POR FRASE", 12f, 0xFF9EACC0.toInt()))
        emotionSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@ReaderActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Automática", "Alegre", "Triste / emotiva", "Susurro", "Enfadada", "Asombro", "Narrador sereno"))
        }
        panel.addView(emotionSpinner)
        panel.addView(label("La dirección se convierte en etiquetas compatibles; las etiquetas no se leen en voz alta.", 11f, 0xFF9EACC0.toInt()))
        panel.addView(button("LEER CON MOTOR LOCAL (KOKORO)") { speakLocal() })
        panel.addView(button("Configurar motor y voces Android") {
            runCatching { startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
                .onFailure { toast("Abre Ajustes > Administración general > Texto a voz y selecciona Kokoro.") }
        })
        panel.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, 14) })
        panel.addView(label("TASKAGI HYPERVOICE • API OPCIONAL", 15f, 0xFF67C9FF.toInt()))
        panel.addView(label("La clave API se usa solo durante esta sesión y no se guarda en la aplicación.", 11f, 0xFF9EACC0.toInt()))
        apiKeyInput = EditText(this).apply {
            hint = "TaskAGI API Key"; inputType = 129
            setTextColor(Color.WHITE); setHintTextColor(0xFF8292A8.toInt())
            setBackgroundColor(0xFF17263A.toInt()); setPadding(14, 12, 14, 12)
        }
        panel.addView(apiKeyInput)
        voiceInput = EditText(this).apply {
            setText("Jason"); hint = "Nombre de voz de HyperVoice"
            setTextColor(Color.WHITE); setHintTextColor(0xFF8292A8.toInt())
            setBackgroundColor(0xFF17263A.toInt()); setPadding(14, 12, 14, 12)
        }
        panel.addView(voiceInput)
        panel.addView(label("Velocidad TaskAGI: 0,5× a 2×", 12f, 0xFF9EACC0.toInt()))
        speedBar = SeekBar(this).apply { max = 150; progress = 50 }
        panel.addView(speedBar)
        panel.addView(button("GENERAR AUDIO CON TASKAGI") { generateRemote() })
        panel.addView(button("Detener audio") { stopAudio() })
        panel.addView(button("Abrir biblioteca de voces") {
            startActivity(Intent(this, VoiceLibraryActivity::class.java))
        })
        panel.addView(button("Herramientas de voz anteriores") {
            startActivity(Intent(this, MainActivity::class.java))
        })
        status = label("Preparando motor local…", 12f, 0xFF7DDDB7.toInt())
        panel.addView(status)
        panel.addView(label("Privacidad: el texto solo se envía a TaskAGI cuando pulsas Generar con TaskAGI. Kokoro se ejecuta localmente.", 11f, 0xFF9EACC0.toInt()))
        scroll.addView(panel)
        root.addView(scroll)
        setContentView(root)
    }

    override fun onInit(result: Int) {
        ttsReady = result == TextToSpeech.SUCCESS
        if (ttsReady) {
            val language = localTts?.setLanguage(Locale("es", "ES"))
            status.text = if (language == TextToSpeech.LANG_MISSING_DATA || language == TextToSpeech.LANG_NOT_SUPPORTED)
                "Motor local listo; selecciona/instala una voz española en Ajustes > Texto a voz."
            else "Motor local listo. Si Kokoro está seleccionado en Android, se utilizará Kokoro."
            localTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) { runOnUiThread { status.text = "Leyendo con motor local…" } }
                override fun onDone(id: String) { runOnUiThread { status.text = "Lectura local terminada." } }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String) { runOnUiThread { status.text = "Error del motor local." } }
            })
        } else status.text = "No se pudo iniciar Android Text-to-Speech."
    }

    private fun speakLocal() {
        val text = textInput.text.toString().trim()
        if (text.isEmpty()) return toast("Escribe o pega un texto primero.")
        if (!ttsReady) return toast("El motor local todavía no está listo.")
        remotePlayer?.stopSafely()
        localTts?.stop()
        val sentences = splitSentences(text)
        sentences.forEachIndexed { index, sentence ->
            // Kokoro/Android TTS recibe texto limpio; las etiquetas inline solo se envían a HyperVoice.
            // Evita que el motor local pronuncie literalmente las instrucciones emocionales.
            localTts?.speak(sentence, if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                Bundle(), "local-$index")
        }
        status.text = "Lectura local en cola: ${sentences.size} frases."
    }

    private fun generateRemote() {
        val text = textInput.text.toString().trim()
        val key = apiKeyInput.text.toString().trim()
        val voice = voiceInput.text.toString().trim().ifBlank { "Jason" }
        if (text.isEmpty()) return toast("Escribe o pega un texto primero.")
        if (key.isEmpty()) return toast("Introduce tu clave API de TaskAGI.")
        if (text.length > maxChars) return toast("Divide el texto en fragmentos de hasta $maxChars caracteres.")
        val taggedText = splitSentences(text).mapIndexed { i, sentence -> applyEmotion(sentence, i) }.joinToString(" ")
        val speed = (0.5f + speedBar.progress / 100f).coerceIn(0.5f, 2f)
        status.text = "Conectando con TaskAGI HyperVoice…"
        apiKeyInput.isEnabled = false
        io.execute {
            try {
                val body = JSONObject().apply {
                    put("text", taggedText)
                    put("voice", voice)
                    put("speed", speed.toDouble())
                    put("format", "mp3")
                }.toString()
                val connection = (URL("https://taskagi.net/api/hypervoice/v5/tts").openConnection() as HttpURLConnection)
                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 120000
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Bearer $key")
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("Accept", "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val response = (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                connection.disconnect()
                if (code !in 200..299) throw IllegalStateException("TaskAGI HTTP $code: ${response.take(350)}")
                val audioUrl = JSONObject(response).optString("audio_url")
                if (!audioUrl.startsWith("https://")) throw IllegalStateException("TaskAGI no devolvió una URL de audio HTTPS válida.")
                val audioConnection = (URL(audioUrl).openConnection() as HttpURLConnection)
                audioConnection.connectTimeout = 20000
                audioConnection.readTimeout = 120000
                val audioFile = File(cacheDir, "taskagi_${System.currentTimeMillis()}.mp3")
                audioConnection.inputStream.use { input -> audioFile.outputStream().use { output -> input.copyTo(output) } }
                audioConnection.disconnect()
                if (!audioFile.exists() || audioFile.length() < 1000L) throw IllegalStateException("El archivo de audio está vacío o incompleto.")
                runOnUiThread {
                    apiKeyInput.isEnabled = true
                    playRemote(audioFile)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    apiKeyInput.isEnabled = true
                    status.text = "No se pudo generar audio con TaskAGI."
                    toast(e.message ?: "Error de conexión con TaskAGI.")
                }
            }
        }
    }

    private fun playRemote(file: File) {
        stopAudio()
        try {
            remotePlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { it.start(); status.text = "Reproduciendo audio neuronal TaskAGI." }
                setOnCompletionListener { status.text = "Audio TaskAGI terminado."; it.release(); remotePlayer = null }
                setOnErrorListener { player, what, extra ->
                    status.text = "Error al reproducir audio ($what/$extra)."; player.release(); remotePlayer = null; true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            status.text = "No se pudo abrir el audio descargado."
            toast(e.message ?: "Error del reproductor.")
        }
    }

    private fun splitSentences(source: String): List<String> {
        val parts = source.trim().split(Regex("(?<=[.!?¿¡;:])\\s+")).filter { it.isNotBlank() }
        val output = mutableListOf<String>()
        var current = StringBuilder()
        for (part in parts) {
            if (current.isNotEmpty() && current.length + part.length + 1 > 450) {
                output.add(current.toString()); current = StringBuilder()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(part)
        }
        if (current.isNotEmpty()) output.add(current.toString())
        return output
    }

    /** Etiquetas V5 documentadas: whisper, sigh, angry, awe y laughs. */
    private fun applyEmotion(sentence: String, index: Int): String {
        val choice = emotionSpinner.selectedItem?.toString() ?: "Automática"
        val tag = when (choice) {
            "Alegre" -> "[laughs]"
            "Triste / emotiva" -> "[sigh]"
            "Susurro" -> "[whisper]"
            "Enfadada" -> "[angry]"
            "Asombro" -> "[awe]"
            "Narrador sereno" -> ""
            else -> {
                val s = sentence.lowercase(Locale.ROOT)
                when {
                    listOf("odio", "furioso", "enfadado", "terrible", "rabia").any { s.contains(it) } -> "[angry]"
                    listOf("increíble", "maravilloso", "sorprendente", "extraordinario").any { s.contains(it) } -> "[awe]"
                    listOf("triste", "perdí", "dolor", "lo siento", "lament").any { s.contains(it) } -> "[sigh]"
                    else -> ""
                }
            }
        }
        return if (tag.isBlank()) sentence else "$tag $sentence"
    }

    private fun stopAudio() {
        localTts?.stop()
        remotePlayer?.stopSafely()
        remotePlayer = null
        status.text = "Reproducción detenida."
    }

    private fun MediaPlayer.stopSafely() {
        runCatching { stop() }; runCatching { release() }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        stopAudio()
        localTts?.shutdown()
        io.shutdownNow()
        super.onDestroy()
    }
}
