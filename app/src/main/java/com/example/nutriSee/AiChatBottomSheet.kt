package com.example.nutriSee.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.example.nutriSee.R
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import com.example.nutriSee.BuildConfig

class AiChatBottomSheet : BottomSheetDialogFragment() {

    private lateinit var chatContainer: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var etMessage: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var progressBar: ProgressBar

    private val apiKey = BuildConfig.GEMINI_API_KEY
    private val apiUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey"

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

    private val chatHistory = mutableListOf<Pair<String, String>>() // role, text

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val dp = requireContext().resources.displayMetrics.density

        // Root
        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundColor(android.graphics.Color.parseColor("#F5FAF7"))
        }

        // Header
        val header = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding((16*dp).toInt(), (16*dp).toInt(), (16*dp).toInt(), (12*dp).toInt())
            setBackgroundColor(android.graphics.Color.parseColor("#0D7A45"))
        }
        val tvTitle = TextView(requireContext()).apply {
            text = "🥗 NutriBot"
            textSize = 17f
            setTextColor(android.graphics.Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tvSubtitle = TextView(requireContext()).apply {
            text = "Asisten Nutrisi & Kesehatan"
            textSize = 11f
            setTextColor(android.graphics.Color.parseColor("#DDF5E7"))
        }
        val headerText = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerText.addView(tvTitle.apply { layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) })
        headerText.addView(tvSubtitle)
        header.addView(headerText)

        // Scroll + chat container
        scrollView = ScrollView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (400*dp).toInt()
            )
            clipToPadding = false
            setPadding(0, (8*dp).toInt(), 0, (8*dp).toInt())
        }
        chatContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((12*dp).toInt(), 0, (12*dp).toInt(), 0)
        }
        scrollView.addView(chatContainer)

        // Input area
        val inputArea = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding((12*dp).toInt(), (8*dp).toInt(), (12*dp).toInt(), (16*dp).toInt())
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
                setStroke((1*dp).toInt(), android.graphics.Color.parseColor("#C8E6C9"))
            }
            setPadding((16*dp).toInt(), (12*dp).toInt(), (16*dp).toInt(), (12*dp).toInt())
            maxLines = 3
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        btnSend = ImageButton(requireContext()).apply {
            setImageResource(R.drawable.ic_add) // ganti dengan ic_send kalau ada
            setColorFilter(android.graphics.Color.WHITE)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.parseColor("#0D7A45"))
                shape = android.graphics.drawable.GradientDrawable.OVAL
            }
            layoutParams = LinearLayout.LayoutParams(
                (48*dp).toInt(), (48*dp).toInt()
            ).apply { marginStart = (8*dp).toInt() }
            setPadding((12*dp).toInt(), (12*dp).toInt(), (12*dp).toInt(), (12*dp).toInt())
        }
        progressBar = ProgressBar(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                (36*dp).toInt(), (36*dp).toInt()
            ).apply { marginStart = (8*dp).toInt() }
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

        // Welcome bubble
        addBubble("Halo! 👋 Saya NutriBot, asisten nutrisi dan kesehatan kamu. Ada yang bisa saya bantu seputar makanan, diet, atau olahraga?", isUser = false)

        btnSend.setOnClickListener { sendMessage() }

        return root
    }

    override fun onStart() {
        super.onStart()
        val bs = (dialog as? com.google.android.material.bottomsheet.BottomSheetDialog)
            ?.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bs?.let {
            BottomSheetBehavior.from(it).state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    private fun sendMessage() {
        val text = etMessage.text.toString().trim()
        if (text.isEmpty()) return

        addBubble(text, isUser = true)
        chatHistory.add("user" to text)
        etMessage.setText("")
        btnSend.visibility = View.GONE
        progressBar.visibility = View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reply = callGemini(text)
                withContext(Dispatchers.Main) {
                    chatHistory.add("model" to reply)
                    addBubble(reply, isUser = false)
                    btnSend.visibility = View.VISIBLE
                    progressBar.visibility = View.GONE
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    addBubble("Maaf, gagal terhubung. Cek koneksi internet kamu ya.", isUser = false)
                    btnSend.visibility = View.VISIBLE
                    progressBar.visibility = View.GONE
                }
            }
        }
    }

    private fun callGemini(userMessage: String): String {
        val url = URL(apiUrl)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.connectTimeout = 15000
        conn.readTimeout = 15000

        // Build contents array dengan history
        val contentsArray = JSONArray()

        // System instruction sebagai first user turn
        val systemTurn = JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().apply {
                put(JSONObject().apply { put("text", systemPrompt) })
            })
        }
        val systemReply = JSONObject().apply {
            put("role", "model")
            put("parts", JSONArray().apply {
                put(JSONObject().apply { put("text", "Baik, saya mengerti. Saya siap membantu seputar nutrisi dan kesehatan.") })
            })
        }
        contentsArray.put(systemTurn)
        contentsArray.put(systemReply)

        // History sebelumnya
        chatHistory.dropLast(1).forEach { (role, msg) ->
            contentsArray.put(JSONObject().apply {
                put("role", role)
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", msg) })
                })
            })
        }

        // Pesan terbaru
        contentsArray.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().apply {
                put(JSONObject().apply { put("text", userMessage) })
            })
        })

        val body = JSONObject().apply {
            put("contents", contentsArray)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.7)
                put("maxOutputTokens", 512)
            })
        }

        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

        val response = conn.inputStream.bufferedReader().readText()
        val json = JSONObject(response)
        return json
            .getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
            .trim()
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
            ).apply { setMargins(0, (4*dp).toInt(), 0, (4*dp).toInt()) }
        }

        val bubble = TextView(requireContext()).apply {
            this.text = text
            textSize = 13f
            setTextColor(android.graphics.Color.parseColor(textColor))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.parseColor(bubbleColor))
                cornerRadius = 18f * dp
            }
            setPadding((14*dp).toInt(), (10*dp).toInt(), (14*dp).toInt(), (10*dp).toInt())
            layoutParams = LinearLayout.LayoutParams(
                (260*dp).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                if (isUser) marginStart = (60*dp).toInt()
                else marginEnd = (60*dp).toInt()
            }
            if (!isUser) {
                elevation = 2f * dp
            }
        }

        wrapper.addView(bubble)
        chatContainer.addView(wrapper)
        scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
    }
}