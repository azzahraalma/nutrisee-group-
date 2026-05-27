package com.example.nutriSee.data.repository

import android.graphics.Bitmap
import android.util.Base64
import com.example.nutriSee.data.model.ParsedNutrition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

class GeminiRepository {

    companion object {
        private const val API_KEY = "AIzaSyBuL-8QY7JC_NBrQZgaGKNzXazkEz-JaR0"
        private const val ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/" +
                    "gemini-1.5-flash:generateContent?key=$API_KEY"
    }

    suspend fun analyzeFood(bitmap: Bitmap): Result<ParsedNutrition> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

                val prompt = """
                    Analyze this food image. Respond ONLY with a valid JSON object,
                    no markdown, no explanation. Format:
                    {
                      "foodName": "nama makanan dalam Bahasa Indonesia",
                      "calories": <number per 1 porsi>,
                      "carbs":    <grams>,
                      "protein":  <grams>,
                      "fat":      <grams>,
                      "fiber":    <grams>
                    }
                    If not food, return {"error": "bukan makanan"}.
                """.trimIndent()

                val requestBody = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("text", prompt)
                                })
                                put(JSONObject().apply {
                                    put("inline_data", JSONObject().apply {
                                        put("mime_type", "image/jpeg")
                                        put("data", b64)
                                    })
                                })
                            })
                        })
                    })
                }

                val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout    = 15_000
                    outputStream.use { it.write(requestBody.toString().toByteArray()) }
                }

                val responseStr = conn.inputStream.bufferedReader().readText()

                val geminiJson = JSONObject(responseStr)
                val text = geminiJson
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()

                val foodJson = JSONObject(text)
                if (foodJson.has("error")) error(foodJson.getString("error"))

                ParsedNutrition(
                    foodId   = 0,
                    foodName = foodJson.getString("foodName"),
                    calories = foodJson.getDouble("calories").toFloat(),
                    carbs    = foodJson.getDouble("carbs").toFloat(),
                    protein  = foodJson.getDouble("protein").toFloat(),
                    fat      = foodJson.getDouble("fat").toFloat(),
                    fiber    = foodJson.getDouble("fiber").toFloat()
                )
            }
        }
}