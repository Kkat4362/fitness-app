package com.austun.fitness.net

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal object Http {
    private const val UA = "AustunFitnessApp/1.0 (Android; personal use)"

    fun get(url: String, headers: Map<String, String> = emptyMap()): String =
        request("GET", url, null, headers)

    fun postJson(url: String, body: String, headers: Map<String, String> = emptyMap()): String =
        request("POST", url, body, headers + ("content-type" to "application/json"))

    private fun request(method: String, url: String, body: String?, headers: Map<String, String>): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = 60_000
            conn.setRequestProperty("User-Agent", UA)
            conn.setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (body != null) {
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw HttpException(code, text)
            return text
        } finally {
            conn.disconnect()
        }
    }
}

class HttpException(val code: Int, val body: String) : IOException("HTTP $code")
