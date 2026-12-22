package com.debasish.dai

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.SearchManager
import android.provider.AlarmClock
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.BatteryManager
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
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var chat: LinearLayout
    private lateinit var status: TextView
    private lateinit var input: EditText
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val purple = Color.rgb(151, 92, 255)
    private val bg = Color.rgb(9, 10, 18)
    private val panel = Color.rgb(24, 25, 40)
    private val white = Color.rgb(245, 245, 250)
    private val muted = Color.rgb(165, 168, 190)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildInterface()
        loadConversation()
        if (chat.childCount == 0) {
            addMessage("ARES", "Namaste! Main ARES hoon. Aap type karke ya mic se baat kar sakte hain. Abhi main basic commands samajhta hoon.")
        }
        setupSpeechRecognizer()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(14))
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(16))
        }
        val title = TextView(this).apply {
            text = "A R E S"
            textSize = 30f
            setTextColor(white)
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
        }
        val subtitle = TextView(this).apply {
            text = "PERSONAL VOICE ASSISTANT"
            textSize = 10f
            setTextColor(purple)
            gravity = Gravity.CENTER
            letterSpacing = 0.16f
        }
        header.addView(title)
        header.addView(subtitle)
        root.addView(header)

        status = TextView(this).apply {
            text = "●  ARES READY"
            textSize = 12f
            setTextColor(Color.rgb(100, 220, 160))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(panel)
        }
        root.addView(status)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(0, dp(12), 0, dp(12))
        }
        chat = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(chat)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val quick = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("Time", "Date", "Battery", "Clear chat").forEach { label ->
            val b = Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 12f
                setOnClickListener {
                    if (label == "Clear chat") confirmClearHistory() else handleCommand(label)
                }
            }
            quick.addView(b, LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                marginEnd = dp(5)
            })
        }
        root.addView(quick)

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        input = EditText(this).apply {
            hint = "Ask ARES something..."
            textSize = 14f
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(muted)
            setPadding(dp(14), 0, dp(14), 0)
            setBackgroundColor(panel)
        }
        composer.addView(input, LinearLayout.LayoutParams(0, dp(52), 1f))
        val send = Button(this).apply {
            text = "Send"
            isAllCaps = false
            setOnClickListener {
                val message = input.text.toString().trim()
                if (message.isNotEmpty()) {
                    input.setText("")
                    handleCommand(message)
                }
            }
        }
        composer.addView(send, LinearLayout.LayoutParams(dp(78), dp(52)).apply {
            marginStart = dp(6)
        })
        val mic = Button(this).apply {
            text = "MIC"
            contentDescription = "Start voice input"
            setOnClickListener { startVoiceInput() }
        }
        composer.addView(mic, LinearLayout.LayoutParams(dp(62), dp(52)).apply {
            marginStart = dp(6)
        })
        root.addView(composer)
        setContentView(root)
    }

    private fun addMessage(sender: String, message: String, persist: Boolean = true) {
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(if (sender == "YOU") Color.rgb(43, 35, 66) else panel)
        }
        val name = TextView(this).apply {
            text = sender
            textSize = 10f
            setTextColor(if (sender == "YOU") Color.rgb(196, 160, 255) else purple)
        }
        val body = TextView(this).apply {
            text = message
            textSize = 15f
            setTextColor(white)
            setPadding(0, dp(4), 0, 0)
        }
        bubble.addView(name)
        bubble.addView(body)
        chat.addView(bubble, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })
        chat.post { (chat.parent as? ScrollView)?.fullScroll(View.FOCUS_DOWN) }
        if (persist) saveConversation()
    }

    private fun saveConversation() {
        val history = JSONArray()
        val first = (chat.childCount - 80).coerceAtLeast(0)
        for (i in first until chat.childCount) {
            val bubble = chat.getChildAt(i) as? LinearLayout ?: continue
            if (bubble.childCount < 2) continue
            val sender = (bubble.getChildAt(0) as? TextView)?.text?.toString() ?: continue
            val message = (bubble.getChildAt(1) as? TextView)?.text?.toString() ?: continue
            history.put(JSONObject().put("sender", sender).put("message", message))
        }
        getSharedPreferences("ares_conversation", MODE_PRIVATE).edit()
            .putString("history", history.toString()).apply()
    }

    private fun loadConversation() {
        val saved = getSharedPreferences("ares_conversation", MODE_PRIVATE)
            .getString("history", null) ?: return
        try {
            val history = JSONArray(saved)
            val start = (history.length() - 80).coerceAtLeast(0)
            for (i in start until history.length()) {
                val item = history.getJSONObject(i)
                addMessage(item.optString("sender", "ARES"), item.optString("message", ""), false)
            }
        } catch (_: Exception) {
            getSharedPreferences("ares_conversation", MODE_PRIVATE).edit().remove("history").apply()
        }
    }

    private fun confirmClearHistory() {
        AlertDialog.Builder(this)
            .setTitle("Clear conversation?")
            .setMessage("ARES ke saved chat messages is phone se delete ho jayenge. Ye action undo nahi hoga.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Clear") { _, _ ->
                getSharedPreferences("ares_conversation", MODE_PRIVATE).edit().remove("history").apply()
                chat.removeAllViews()
                status.text = "●  CHAT HISTORY CLEARED"
            }
            .show()
    }

    private fun handleCommand(raw: String) {
        val command = raw.trim()
        if (command.isEmpty()) return
        addMessage("YOU", command)
        val q = command.lowercase(Locale.ROOT)
        val answer = when {
            q.contains("time") || q.contains("samay") || q == "समय" ->
                "Abhi time " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()) + " hai."
            q.contains("date") || q.contains("tarikh") || q.contains("tareekh") || q == "तारीख" ->
                "Aaj " + SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date()) + " hai."
            q.contains("battery") || q.contains("charge") || q.contains("बैटरी") -> {
                val battery = getSystemService(BATTERY_SERVICE) as BatteryManager
                "Aapke phone ki battery " + battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "% hai."
            }
            q.startsWith("search ") || q.startsWith("google ") -> {
                val query = command.substringAfter(" ").trim()
                if (query.isBlank()) {
                    "Kya search karna hai?"
                } else {
                    launchIntent(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query), "Web par search kar raha hoon.")
                    return
                }
            }
            q.contains("youtube") -> {
                openWeb("https://www.youtube.com", "YouTube khol raha hoon.")
                return
            }
            q.contains("whatsapp") -> {
                openWeb("https://www.whatsapp.com", "WhatsApp kholne ki koshish kar raha hoon.")
                return
            }
            q.contains("browser") || q.contains("google kholo") || q.contains("internet kholo") -> {
                openWeb("https://www.google.com", "Browser khol raha hoon.")
                return
            }
            q.contains("map") || q.contains("navigate") || q.contains("direction") || q.contains("raasta") || q.contains("रास्ता") -> {
                val destination = command.replace(Regex("(?i)\\b(open|maps|map|navigate|directions|direction|to|show|route)\\b"), "").trim()
                val uri = if (destination.isBlank()) "geo:0,0?q=" else "geo:0,0?q=" + android.net.Uri.encode(destination)
                openWeb(uri, "Maps khol raha hoon.")
                return
            }
            q.contains("alarm") || q.contains("अलार्म") -> {
                launchIntent(Intent(AlarmClock.ACTION_SET_ALARM), "Clock app mein alarm set karne ka page khol raha hoon.")
                return
            }
            q.contains("timer") || q.contains("टाइमर") -> {
                launchIntent(Intent(AlarmClock.ACTION_SET_TIMER), "Clock app mein timer khol raha hoon.")
                return
            }
            q.contains("call ") || q.contains("dial ") -> {
                val number = Regex("[+]?[-0-9() ]{6,}").find(command)?.value?.trim()
                if (number.isNullOrBlank()) {
                    addMessage("ARES", "Kis number par call karna hai? Main dialer kholunga; call aap khud confirm karenge.")
                } else {
                    launchIntent(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + android.net.Uri.encode(number))), "Dialer khol raha hoon. Call aap khud confirm karein.")
                }
                return
            }
            q.contains("wifi") || q.contains("wi-fi") -> {
                openSystemScreen(command, "Wi-Fi settings khol raha hoon.", Settings.ACTION_WIFI_SETTINGS)
                return
            }
            q.contains("bluetooth") -> {
                openSystemScreen(command, "Bluetooth settings khol raha hoon.", Settings.ACTION_BLUETOOTH_SETTINGS)
                return
            }
            q == "settings" || q.contains("open settings") || q.contains("settings kholo") -> {
                openSystemScreen(command, "Phone settings khol raha hoon.", Settings.ACTION_SETTINGS)
                return
            }
            q.contains("hello") || q == "hi" || q.contains("namaste") || q.contains("hey") ->
                "Namaste! Bataiye, main aapki kya help karoon?"
            q.contains("your name") || q.contains("naam") || q.contains("who are you") ->
                "Mera naam ARES hai — aapka personal mobile assistant."
            q.contains("thank") || q.contains("shukriya") || q.contains("धन्यवाद") ->
                "Aapka swagat hai! Main yahin hoon. Aur kuch help chahiye?"
            q.contains("kaise ho") || q.contains("how are you") || q.contains("kya haal") ->
                "Main ready hoon aur aapki baat sun raha hoon. Aap kaise hain?"
            q.contains("good morning") || q.contains("suprabhat") ->
                "Good morning! Aaj ka din achha rahe. Kya plan hai aaj?"
            q.contains("good night") || q.contains("shubh ratri") ->
                "Good night! Aaram kijiye. Jab zaroorat ho, ARES yahin milega."
            q.contains("sad") || q.contains("dukhi") || q.contains("udaas") || q.contains("pareshan") || q.contains("tension") ->
                "Ye sun kar afsos hua. Agar aap batana chahein, kya hua? Main bina judge kiye sununga."
            q.contains("bored") || q.contains("boring") || q.contains("mann nahi") ->
                "Kabhi-kabhi aisa hota hai. Chhota sa break, music, ya thodi walk help kar sakti hai. Aap kis mood mein hain?"
            q.contains("joke") || q.contains("hasao") || q.contains("funny") ->
                "Ek tech joke: Wi-Fi ne router se kaha — tumhare bina mera connection hi nahi banta!"
            q.contains("who are you") || q.contains("your name") || q.contains("naam") ->
                "Main ARES hoon — aapka phone assistant. Main commands chala sakta hoon aur basic conversation kar sakta hoon."
            q.contains("help") || q.contains("kya kar") ->
                "Main time, date, battery, Wi-Fi/Bluetooth settings, Google search, YouTube, WhatsApp, Maps, alarm, timer aur dialer khol sakta hoon. Main basic Hindi/Hinglish conversation bhi kar sakta hoon. Advanced online AI abhi connect nahi hai."
            else ->
                "Main aapki baat sun raha hoon. Is version mein meri samajh abhi basic hai, isliye main har sawaal ka jawab nahi de paunga. Aap simple command, Google search, ya thoda aur context dekar pooch sakte hain."
        }
        addMessage("ARES", answer)
        speak(answer)
    }

    private fun openSystemScreen(command: String, response: String, action: String) {
        addMessage("ARES", response)
        speak(response)
        try {
            startActivity(Intent(action))
        } catch (_: Exception) {
            val fallback = "Ye settings screen is phone par open nahi ho paayi."
            addMessage("ARES", fallback)
            speak(fallback)
        }
    }

    private fun openWeb(url: String, response: String) {
        launchIntent(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)), response)
    }

    private fun launchIntent(intent: Intent, response: String) {
        addMessage("ARES", response)
        speak(response)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            val fallback = "Ye feature is phone par available nahi mila."
            addMessage("ARES", fallback)
            speak(fallback)
        }
    }

    private fun setupSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status.text = "●  LISTENING..." }
            override fun onBeginningOfSpeech() { status.text = "●  HEARING YOUR VOICE" }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status.text = "●  PROCESSING..." }
            override fun onError(error: Int) {
                status.text = "●  ARES READY"
                addMessage("ARES", "Voice samajh nahi aayi. Dobara try karein ya text type karein.")
            }
            override fun onResults(results: Bundle?) {
                status.text = "●  ARES READY"
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) handleCommand(spoken)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun startVoiceInput() {
        if (speechRecognizer == null) {
            addMessage("ARES", "Is phone par speech recognition service available nahi hai.")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)
            return
        }
        beginListening()
    }

    private fun beginListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            status.text = "●  ARES READY"
            addMessage("ARES", "Mic start nahi ho paaya. Dobara try karein.")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_AUDIO) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                beginListening()
            } else {
                addMessage("ARES", "Voice input ke liye microphone permission zaroori hai. Text chat phir bhi kaam karega.")
            }
        }
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.language = Locale("hi", "IN")
        }
    }

    private fun speak(message: String) {
        if (ttsReady) tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "ARES_REPLY")
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_AUDIO = 41
    }
}
