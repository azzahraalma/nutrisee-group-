package com.example.nutriSee

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.util.Log
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class AiChatBottomSheet : BottomSheetDialogFragment() {

    private lateinit var chatContainer: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var etMessage: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var progressBar: ProgressBar

    private val apiKey by lazy { BuildConfig.GEMINI_API_KEY }
    private val apiUrl by lazy {
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-lite:generateContent?key=$apiKey"
    }

    private val systemPrompt = """
        Kamu adalah asisten kesehatan NutriSee yang ramah dan helpful. 
        Kamu HANYA boleh menjawab pertanyaan seputar:
        - Nutrisi dan gizi makanan
        - Aktivitas fisik dan olahraga
        - Kesehatan umum dan kebugaran
        - Diet dan pola makan
        - Kalori dan kandungan makanan
        - Tips hidup sehat
        
        Jika user bertanya di luar topik tersebut, tolak dengan sopan dan arahkan kembali ke topik kesehatan/nutrisi.
        Jawab dalam Bahasa Indonesia yang santai dan mudah dipahami.
        Jawaban maksimal 3-4 kalimat, padat dan jelas.
    """.trimIndent()

    private val chatHistory = mutableListOf<Pair<String, String>>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val dp = requireContext().resources.displayMetrics.density

        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundColor(android.graphics.Color.parseColor("#F5FAF7"))
        }

        val header = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt(), (12 * dp).toInt())
            setBackgroundColor(android.graphics.Color.parseColor("#0D7A45"))
        }
        val headerRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        val headerTexts = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tvTitle = TextView(requireContext()).apply {
            text = "🥗 NutriBot"
            textSize = 17f
            setTextColor(android.graphics.Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val tvSubtitle = TextView(requireContext()).apply {
            text = "Asisten Nutrisi & Kesehatan"
            textSize = 11f
            setTextColor(android.graphics.Color.parseColor("#DDF5E7"))
            setPadding(0, (2 * dp).toInt(), 0, 0)
        }
        headerTexts.addView(tvTitle)
        headerTexts.addView(tvSubtitle)
        headerRow.addView(headerTexts)
        header.addView(headerRow)

        scrollView = ScrollView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (420 * dp).toInt()
            )
            clipToPadding = false
            setPadding(0, (8 * dp).toInt(), 0, (8 * dp).toInt())
        }
        chatContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((12 * dp).toInt(), 0, (12 * dp).toInt(), 0)
        }
        scrollView.addView(chatContainer)

        val inputArea = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding((12 * dp).toInt(), (8 * dp).toInt(), (12 * dp).toInt(), (16 * dp).toInt())
            setBackgroundColor(android.graphics.Color.WHITE)
        }
        etMessage = EditText(requireContext()).apply {
            hint = "Tanya soal nutrisi, makanan, olahraga..."
            textSize = 14f
            setTextColor(android.graphics.Color.parseColor("#1A1A1A"))
            setHintTextColor(android.graphics.Color.parseColor("#AAAAAA"))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.parseColor("#F0F7F3"))
                cornerRadius = 24f * dp
                setStroke((1 * dp).toInt(), android.graphics.Color.parseColor("#C8E6C9"))
            }
            setPadding((16 * dp).toInt(), (12 * dp).toInt(), (16 * dp).toInt(), (12 * dp).toInt())
            maxLines = 3
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        btnSend = ImageButton(requireContext()).apply {
            setImageResource(R.drawable.ic_add)
            setColorFilter(android.graphics.Color.WHITE)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.parseColor("#0D7A45"))
                shape = android.graphics.drawable.GradientDrawable.OVAL
            }
            layoutParams = LinearLayout.LayoutParams(
                (48 * dp).toInt(), (48 * dp).toInt()
            ).apply { marginStart = (8 * dp).toInt() }
            setPadding((12 * dp).toInt(), (12 * dp).toInt(), (12 * dp).toInt(), (12 * dp).toInt())
        }
        progressBar = ProgressBar(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                (36 * dp).toInt(), (36 * dp).toInt()
            ).apply { marginStart = (8 * dp).toInt() }
            indeterminateTintList = android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#0D7A45")
            )
            visibility = View.GONE
        }
        inputArea.addView(etMessage)
        inputArea.addView(btnSend)
        inputArea.addView(progressBar)

        root.addView(header)
        root.addView(scrollView)
        root.addView(inputArea)

        addBubble(
            "Halo! 👋 Saya NutriBot, asisten nutrisi dan kesehatan kamu. Ada yang bisa saya bantu seputar makanan, diet, atau olahraga?",
            isUser = false
        )

        btnSend.setOnClickListener { sendMessage() }

        return root
    }

    override fun onStart() {
        super.onStart()
        val bs = (dialog as? com.google.android.material.bottomsheet.BottomSheetDialog)
            ?.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bs?.let { BottomSheetBehavior.from(it).state = BottomSheetBehavior.STATE_EXPANDED }
    }

    private fun sendMessage() {
        val text = etMessage.text.toString().trim()
        if (text.isEmpty()) return

        if (apiKey.isBlank()) {
            addBubble("⚠️ API key belum dikonfigurasi. Cek local.properties kamu.", isUser = false)
            return
        }

        addBubble(text, isUser = true)
        chatHistory.add("user" to text)
        etMessage.setText("")
        setInputEnabled(false)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reply = callGeminiWithRetry(text)
                withContext(Dispatchers.Main) {
                    chatHistory.add("model" to reply)
                    addBubble(reply, isUser = false)
                }
            } catch (e: Exception) {
                Log.e("NutriBot", "Error: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    addBubble(e.message ?: "Terjadi kesalahan tak dikenal.", isUser = false)
                }
            } finally {
                withContext(Dispatchers.Main) { setInputEnabled(true) }
            }
        }
    }

    private fun setInputEnabled(enabled: Boolean) {
        btnSend.visibility = if (enabled) View.VISIBLE else View.GONE
        progressBar.visibility = if (enabled) View.GONE else View.VISIBLE
        etMessage.isEnabled = enabled
    }

    private suspend fun callGeminiWithRetry(userMessage: String): String {
        var lastException: Exception = Exception("Unknown error")
        repeat(3) { attempt ->
            try {
                return callGemini(userMessage)
            } catch (e: Exception) {
                lastException = e
                val isRateLimit = e.message?.contains("429") == true
                        || e.message?.contains("rate limit", ignoreCase = true) == true
                        || e.message?.contains("quota", ignoreCase = true) == true

                if (isRateLimit && attempt < 2) {
                    val waitSec = 15L * (attempt + 1)
                    Log.w("NutriBot", "Rate limit hit (attempt ${attempt + 1}), retrying in ${waitSec}s…")

                    withContext(Dispatchers.Main) {
                        addBubble(
                            "⏳ Sedang ramai, mencoba lagi dalam ${waitSec} detik… (${attempt + 1}/3)",
                            isUser = false
                        )
                    }
                    delay(waitSec * 1000L)
                } else {
                    throw e
                }
            }
        }
        throw lastException
    }

    private fun callGemini(userMessage: String): String {
        Log.d("NutriBot", "Calling Gemini, key length=${apiKey.length}, history size=${chatHistory.size}")

        val url = URL(apiUrl)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.doInput = true
        conn.connectTimeout = 20000
        conn.readTimeout = 20000

        val contentsArray = buildContentsArray(userMessage)

        val body = JSONObject().apply {
            put("contents", contentsArray)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.7)
                put("maxOutputTokens", 512)
            })
        }

        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }

        val responseCode = conn.responseCode
        Log.d("NutriBot", "Response code: $responseCode")

        if (responseCode != 200) {
            val errorBody = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "no error body"
            Log.e("NutriBot", "Error ($responseCode): $errorBody")
            val friendlyMsg = when (responseCode) {
                429  -> "⚠️ Terlalu banyak permintaan (rate limit). Tunggu sebentar ya!"
                401  -> "⚠️ API key tidak valid. Cek konfigurasi kamu."
                403  -> "⚠️ API key tidak punya akses ke model ini."
                500, 503 -> "⚠️ Server Gemini sedang bermasalah. Coba lagi nanti."
                else -> "⚠️ HTTP $responseCode: $errorBody"
            }
            throw Exception(friendlyMsg)
        }

        val responseText = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
        Log.d("NutriBot", "Response OK, length=${responseText.length}")

        return JSONObject(responseText)
            .getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
            .trim()
    }

    private fun buildContentsArray(userMessage: String): JSONArray {
        val contentsArray = JSONArray()

        contentsArray.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
        })
        contentsArray.put(JSONObject().apply {
            put("role", "model")
            put("parts", JSONArray().put(
                JSONObject().put("text", "Baik, saya mengerti. Saya siap membantu seputar nutrisi dan kesehatan.")
            ))
        })

        val recentHistory = chatHistory.dropLast(1).takeLast(6)
        recentHistory.forEach { (role, msg) ->
            contentsArray.put(JSONObject().apply {
                put("role", role)
                put("parts", JSONArray().put(JSONObject().put("text", msg)))
            })
        }

        contentsArray.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
        })

        return contentsArray
    }

    private fun addBubble(text: String, isUser: Boolean) {
        val dp = requireContext().resources.displayMetrics.density
        val bubbleColor = if (isUser) "#0D7A45" else "#FFFFFF"
        val textColor   = if (isUser) "#FFFFFF" else "#1A1A1A"
        val gravity     = if (isUser) android.view.Gravity.END else android.view.Gravity.START

        val wrapper = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            this.gravity = gravity
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, (4 * dp).toInt(), 0, (4 * dp).toInt()) }
        }

        val bubble = TextView(requireContext()).apply {
            this.text = text
            textSize = 13f
            setTextColor(android.graphics.Color.parseColor(textColor))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.parseColor(bubbleColor))
                cornerRadius = 18f * dp
            }
            setPadding((14 * dp).toInt(), (10 * dp).toInt(), (14 * dp).toInt(), (10 * dp).toInt())
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                if (isUser) marginStart = (60 * dp).toInt()
                else marginEnd = (60 * dp).toInt()
            }
            if (!isUser) elevation = 2f * dp
        }

        wrapper.addView(bubble)
        chatContainer.addView(wrapper)
        scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
    }
}