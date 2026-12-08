package com.austun.fitness.net

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import com.austun.fitness.data.Macros
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

data class MealGuess(val name: String, val grams: Double?, val macros: Macros)
data class MealAnalysis(val items: List<MealGuess>, val notes: String)

/** Sends a meal photo to Claude and asks for an itemized nutrition estimate. */
object ClaudeApi {

    private const val PROMPT = """You are a nutrition estimator. Look at this photo of a meal and identify each distinct food.
Estimate the portion in grams and the calories, protein, carbs and fat (grams) for each item as served.
Reply with ONLY a JSON object, no other text, in exactly this shape:
{"items":[{"name":"grilled chicken breast","grams":150,"kcal":248,"protein":46,"carbs":0,"fat":5}],"notes":"one short sentence on assumptions, e.g. cooking oil"}
If there is no food in the photo, reply {"items":[],"notes":"No food found."}"""

    suspend fun analyzeMeal(context: Context, uri: Uri, apiKey: String, model: String, hint: String): MealAnalysis =
        withContext(Dispatchers.IO) {
            val b64 = encodeImage(context, uri)
            val content = JSONArray()
                .put(JSONObject().put("type", "image").put("source",
                    JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", b64)))
                .put(JSONObject().put("type", "text").put("text",
                    if (hint.isBlank()) PROMPT else "$PROMPT\nExtra context from the user: $hint"))
            val body = JSONObject()
                .put("model", model.ifBlank { "claude-sonnet-5-5" })
                .put("max_tokens", 1024)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", content)))

            val resp = try {
                Http.postJson(
                    "https://api.anthropic.com/v1/messages", body.toString(),
                    mapOf("x-api-key" to apiKey.trim(), "anthropic-version" to "2023-06-01"),
                )
            } catch (e: HttpException) {
                val msg = runCatching { JSONObject(e.body).getJSONObject("error").getString("message") }.getOrNull()
                throw IllegalStateException(when (e.code) {
                    401 -> "Claude API key was rejected. Check it in Settings."
                    else -> "Claude API error ${e.code}${msg?.let { ": $it" } ?: ""}"
                })
            }

            val blocks = JSONObject(resp).getJSONArray("content")
            val text = buildString {
                for (i in 0 until blocks.length()) {
                    val b = blocks.getJSONObject(i)
                    if (b.optString("type") == "text") append(b.optString("text"))
                }
            }
            val start = text.indexOf('{'); val end = text.lastIndexOf('}')
            if (start < 0 || end <= start) throw IllegalStateException("Couldn't read the estimate. Try another photo.")
            val obj = JSONObject(text.substring(start, end + 1))
            val arr = obj.optJSONArray("items") ?: JSONArray()
            val items = (0 until arr.length()).map { i ->
                val it = arr.getJSONObject(i)
                MealGuess(
                    name = it.optString("name", "Food").replaceFirstChar { c -> c.uppercase() },
                    grams = it.optDouble("grams").takeIf { g -> !g.isNaN() },
                    macros = Macros(it.optDouble("kcal", 0.0), it.optDouble("protein", 0.0),
                        it.optDouble("carbs", 0.0), it.optDouble("fat", 0.0)),
                )
            }
            MealAnalysis(items, obj.optString("notes"))
        }

    /** Downscales to 1024 px on the long edge, fixes EXIF rotation, returns base64 JPEG. */
    private fun encodeImage(context: Context, uri: Uri): String {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1024) sample *= 2
        val decoded = resolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: throw IllegalStateException("Couldn't read the photo.")

        val rotation = runCatching {
            resolver.openInputStream(uri)!!.use { ExifInterface(it).rotationDegrees }
        }.getOrDefault(0)

        val scale = 1024f / maxOf(decoded.width, decoded.height)
        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            if (rotation != 0) postRotate(rotation.toFloat())
        }
        val bmp: Bitmap = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
