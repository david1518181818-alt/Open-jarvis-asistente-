package com.openjarvis.asistente

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import kotlin.math.min

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var messages: LinearLayout
    private lateinit var status: TextView
    private lateinit var orb: OrbView
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var voiceEnabled = true
    private val prefs by lazy { getSharedPreferences("openjarvis", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 11, 20)
        window.navigationBarColor = Color.rgb(5, 11, 20)
        tts = TextToSpeech(this, this)
        buildInterface()
        addMessage("Hola. Soy OpenJarvis. Puedes escribirme o tocar el micrófono para hablar.", false)
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setBackgroundColor(Color.rgb(5, 11, 20))
        }

        val header = TextView(this).apply {
            text = "✧  OPENJARVIS"
            textSize = 19f
            setTextColor(Color.rgb(115, 225, 255))
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(4))
        }
        root.addView(header, matchWrap())

        val subtitle = TextView(this).apply {
            text = "TU ASISTENTE PERSONAL"
            textSize = 10f
            letterSpacing = 0.2f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(125, 158, 184))
        }
        root.addView(subtitle, matchWrap())

        orb = OrbView(this)
        root.addView(orb, LinearLayout.LayoutParams(matchWidth(), dp(174)))

        status = TextView(this).apply {
            text = "EN ESPERA"
            textSize = 12f
            gravity = Gravity.CENTER
            letterSpacing = 0.18f
            setTextColor(Color.rgb(93, 220, 255))
            setPadding(0, 0, 0, dp(12))
        }
        root.addView(status, matchWrap())

        val scroll = ScrollView(this).apply {
            background = rounded(Color.rgb(10, 24, 40), 18)
            isFillViewport = true
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }
        messages = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(messages, ScrollView.LayoutParams(matchWidth(), ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, LinearLayout.LayoutParams(matchWidth(), 0, 1f))

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(8))
        }
        val input = EditText(this).apply {
            hint = "Escribe un mensaje..."
            textSize = 15f
            singleLine = true
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(120, 147, 169))
            background = rounded(Color.rgb(13, 31, 49), 14)
            setPadding(dp(13), dp(10), dp(13), dp(10))
        }
        composer.addView(input, LinearLayout.LayoutParams(0, dp(52), 1f))

        val send = makeButton("➤")
        composer.addView(send, LinearLayout.LayoutParams(dp(52), dp(52)).apply { leftMargin = dp(7) })
        send.setOnClickListener { submit(input.text.toString()); input.setText("") }
        root.addView(composer, matchWrap())

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val mic = makeButton("🎙  HABLAR")
        controls.addView(mic, LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(5) })
        mic.setOnClickListener { startListening() }

        val voice = makeButton("VOZ: SÍ")
        controls.addView(voice, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(5) })
        voice.setOnClickListener {
            voiceEnabled = !voiceEnabled
            voice.text = if (voiceEnabled) "VOZ: SÍ" else "VOZ: NO"
            if (!voiceEnabled) tts?.stop()
        }
        root.addView(controls, matchWrap())

        val note = TextView(this).apply {
            text = "Versión inicial · La activación por voz permanente llegará en una fase posterior."
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(105, 132, 154))
            setPadding(0, dp(10), 0, dp(2))
        }
        root.addView(note, matchWrap())
        setContentView(root)
    }

    private fun submit(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        addMessage(text, true)
        status.text = "PROCESANDO"
        orb.mode = OrbView.Mode.THINKING
        val answer = localAnswer(text)
        window.decorView.postDelayed({
            addMessage(answer, false)
            status.text = "EN ESPERA"
            orb.mode = OrbView.Mode.IDLE
            speak(answer)
        }, 350)
    }

    private fun localAnswer(text: String): String {
        val q = text.lowercase(Locale.ROOT)
        return when {
            q.contains("hola") || q.contains("buenas") -> "Hola. Me alegra escucharte. ¿Qué hacemos hoy?"
            q.contains("quién eres") || q.contains("como te llamas") || q.contains("cómo te llamas") ->
                "Soy OpenJarvis, tu asistente personal."
            q.contains("qué puedes hacer") || q.contains("que puedes hacer") ->
                "En esta primera versión puedo conversar con respuestas básicas, recibir dictado por voz y responder hablando. Después conectaremos una IA real y más funciones Android."
            q.contains("recuerdas") || q.contains("memoria") ->
                prefs.getString("last_note", null)?.let { "Tengo guardada esta nota: $it" }
                    ?: "Todavía no hay recuerdos guardados. La memoria ampliada será una de las próximas funciones."
            q.contains("gracias") -> "Con gusto. Estoy aquí para ayudarte."
            else -> "Te escuché: $text. Esta versión inicial todavía usa respuestas locales. En la siguiente etapa conectaremos el motor de IA para mantener conversaciones naturales."
        }
    }

    private fun addMessage(text: String, fromUser: Boolean) {
        val bubble = TextView(this).apply {
            this.text = (if (fromUser) "TÚ\n" else "JARVIS\n") + text
            textSize = 14f
            setTextColor(if (fromUser) Color.WHITE else Color.rgb(175, 237, 255))
            setPadding(dp(13), dp(10), dp(13), dp(10))
            background = rounded(
                if (fromUser) Color.rgb(19, 59, 91) else Color.rgb(15, 43, 63), 14
            )
        }
        val params = LinearLayout.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.82f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(9)
            gravity = if (fromUser) Gravity.END else Gravity.START
        }
        messages.addView(bubble, params)
        messages.post { (messages.parent as? ScrollView)?.fullScroll(View.FOCUS_DOWN) }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "El reconocimiento de voz no está disponible en este dispositivo.", Toast.LENGTH_LONG).show()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 41)
            return
        }
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        status.text = "TE ESTOY ESCUCHANDO"
                        orb.mode = OrbView.Mode.LISTENING
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { status.text = "PROCESANDO" }
                    override fun onError(error: Int) {
                        status.text = "EN ESPERA"
                        orb.mode = OrbView.Mode.IDLE
                        Toast.makeText(this@MainActivity, "No pude reconocer la voz. Inténtalo otra vez.", Toast.LENGTH_SHORT).show()
                    }
                    override fun onResults(results: Bundle?) {
                        val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        status.text = "EN ESPERA"
                        orb.mode = OrbView.Mode.IDLE
                        if (!spoken.isNullOrBlank()) submit(spoken)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-MX")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                }
                sr.startListening(intent)
            }
        } catch (_: Exception) {
            status.text = "EN ESPERA"
            orb.mode = OrbView.Mode.IDLE
            Toast.makeText(this, "No se pudo iniciar el micrófono.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else if (requestCode == 41) {
            Toast.makeText(this, "Necesito permiso del micrófono para escucharte.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            tts?.language = Locale("es", "MX")
            tts?.setSpeechRate(0.96f)
            tts?.setPitch(0.86f)
        }
    }

    private fun speak(text: String) {
        if (voiceEnabled) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    private fun makeButton(label: String) = Button(this).apply {
        text = label
        textSize = 13f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = rounded(Color.rgb(13, 65, 91), 14)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), Color.rgb(35, 91, 119))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun matchWidth() = ViewGroup.LayoutParams.MATCH_PARENT
    private fun matchWrap() = LinearLayout.LayoutParams(matchWidth(), ViewGroup.LayoutParams.WRAP_CONTENT)

    private class OrbView(activity: Activity) : View(activity) {
        enum class Mode { IDLE, LISTENING, THINKING }
        var mode = Mode.IDLE
            set(value) { field = value; invalidate() }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var tick = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = min(width, height) * 0.30f
            tick += 0.035f
            val glow = when (mode) {
                Mode.LISTENING -> Color.rgb(65, 255, 193)
                Mode.THINKING -> Color.rgb(117, 151, 255)
                Mode.IDLE -> Color.rgb(55, 204, 255)
            }
            paint.shader = RadialGradient(
                cx - radius * 0.28f, cy - radius * 0.32f, radius * 1.55f,
                intArrayOf(Color.rgb(210, 255, 255), glow, Color.rgb(4, 27, 58), Color.TRANSPARENT),
                floatArrayOf(0f, 0.18f, 0.68f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, radius * (1f + 0.025f * kotlin.math.sin(tick * 2)), paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(1).toFloat()
            paint.color = glow
            canvas.save()
            canvas.rotate(tick * 20f, cx, cy)
            canvas.drawOval(cx - radius * 1.32f, cy - radius * 0.38f, cx + radius * 1.32f, cy + radius * 0.38f, paint)
            canvas.restore()
            canvas.save()
            canvas.rotate(-tick * 13f, cx, cy)
            paint.color = Color.argb(120, 92, 213, 255)
            canvas.drawOval(cx - radius * 1.48f, cy - radius * 0.25f, cx + radius * 1.48f, cy + radius * 0.25f, paint)
            canvas.restore()
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = radius * 0.62f
            paint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("J", cx, cy + radius * 0.22f, paint)
            postInvalidateDelayed(32)
        }
    }
}
