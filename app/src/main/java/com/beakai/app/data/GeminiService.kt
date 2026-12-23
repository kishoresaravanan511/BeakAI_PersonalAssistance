package com.beakai.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

/**
 * Calls the Groq Chat Completions API (OpenAI-compatible) with the saved key.
 * Retired / unavailable model ids fall back to the current free primary model.
 *
 * Public method signatures and behaviour are identical to the previous
 * Gemini-backed implementation so no changes are required in TaskViewModel
 * or any UI layer.
 */
class GeminiService(
    private val apiKeyProvider: () -> String = { "" },
    private val modelNameProvider: () -> String = { "" }
) {

    private fun readCredentials(): Pair<String, String>? {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isBlank()) return null
        val requested = modelNameProvider().trim().ifBlank { CURRENT_FREE_MODEL }
        return apiKey to resolveModel(requested)
    }

    // ── Public API (identical signatures to the previous Gemini implementation) ──

    suspend fun getDailyInterviewQuestion(): String {
        val credentials = readCredentials()
        if (credentials != null) {
            val (apiKey, modelName) = credentials
            val text = generateWithFallback(apiKey, modelName) {
                val topic = dailyTopic()
                "Provide one $topic interview question for a Java backend / full-stack fresher, " +
                    "with a concise correct answer. Format exactly as Question: [Q] Answer: [A]"
            }
            if (!text.isNullOrBlank() && !text.startsWith("BeakAI connection error")) return text
        }
        return localDailyQuestion()
    }

    suspend fun getInterviewAnswer(question: String): String = withContext(Dispatchers.IO) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return@withContext ""
        val credentials = readCredentials()
            ?: return@withContext "BeakAI needs your Groq API key. Open chatbot settings and save it. Free model: $CURRENT_FREE_MODEL"
        val (apiKey, modelName) = credentials
        generateWithFallback(apiKey, modelName) {
            "The user entered this interview question. Write only the correct, concise interview answer " +
                "(with a short example or code if it helps). Do not repeat the question.\n\nQuestion: $trimmed"
        } ?: "BeakAI could not generate an answer. Check your API key and try again."
    }

    suspend fun getTechChatResponse(userPrompt: String): String = withContext(Dispatchers.IO) {
        val credentials = readCredentials()
            ?: return@withContext "BeakAI needs your Groq API key. Open chatbot settings and save it. Free model: $CURRENT_FREE_MODEL"
        val (apiKey, modelName) = credentials
        generateWithFallback(apiKey, modelName) {
            "Placement-prep query (Java, Spring Boot, React, MySQL, DSA, System Design, Microservices):\n$userPrompt"
        } ?: "BeakAI is analyzing. Please refine your technical question."
    }

    // ── Internal helpers ─────────────────────────────────────────────────────────

    private suspend fun generateWithFallback(
        apiKey: String,
        preferred: String,
        prompt: () -> String
    ): String? = withContext(Dispatchers.IO) {
        val candidates = linkedSetOf(preferred).apply { addAll(FALLBACK_MODELS) }
        var lastError: String? = null
        var answer: String? = null
        val text = prompt()
        for (model in candidates) {
            val result = request(apiKey, model, text)
            if (result.isSuccess) {
                answer = result.getOrNull()
                break
            }
            val error = result.exceptionOrNull()
            val message = error?.message.orEmpty()
            if (error != null && !isUnavailableModel(error)) {
                answer = "BeakAI connection error: $message. Check your API key and internet."
                break
            } else {
                lastError = message
                Log.e("GeminiService", "Model $model failed: $message")
            }
        }
        answer ?: "BeakAI connection error: ${lastError ?: "model unavailable"}. Free model in use: $CURRENT_FREE_MODEL."
    }

    /**
     * Sends a single POST to the Groq Chat Completions endpoint.
     * Groq is fully OpenAI-compatible:
     *   POST https://api.groq.com/openai/v1/chat/completions
     *   Authorization: Bearer <apiKey>
     *   Content-Type: application/json
     *
     * Request body:
     *   {
     *     "model": "<model>",
     *     "messages": [
     *       { "role": "system", "content": "<system prompt>" },
     *       { "role": "user",   "content": "<user prompt>"   }
     *     ],
     *     "temperature": 0.7,
     *     "max_tokens": 2048
     *   }
     *
     * Response: choices[0].message.content
     */
    private fun request(
        apiKey: String,
        model: String,
        userPrompt: String
    ): Result<String> {
        val endpoint = "https://api.groq.com/openai/v1/chat/completions"
        val body = JSONObject()
            .put("model", model)
            .put(
                "messages",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("role", "system")
                            .put(
                                "content",
                                "You are BeakAI, a placement-prep technical mentor. Teach and quiz the user on " +
                                    "Java, Spring Boot, React, MySQL, DSA, System Design, and Microservices. " +
                                    "Give clear, interview-ready answers with examples and code when useful."
                            )
                    )
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", userPrompt)
                    )
            )
            .put("temperature", 0.7)
            .put("max_tokens", 2048)

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        return try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val apiMessage = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty().ifBlank { raw.ifBlank { "HTTP $code" } }
                Result.failure(Exception(apiMessage))
            } else {
                val text = extractText(raw)
                if (text.isBlank()) Result.failure(Exception("empty response"))
                else Result.success(text)
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection.disconnect()
        }
    }

    /** Parses choices[0].message.content from the OpenAI-compatible response. */
    private fun extractText(raw: String): String {
        val root = JSONObject(raw)
        val choices = root.optJSONArray("choices") ?: return ""
        if (choices.length() == 0) return ""
        val content = choices.getJSONObject(0)
            .optJSONObject("message")
            ?.optString("content")
            .orEmpty()
            .trim()
        return formatResponse(content)
    }

    /**
     * Cleans up raw markdown/formatting symbols from AI responses so the text
     * renders as clean, readable plain text in the chat bubble.
     *
     * Rules applied (in order):
     *  1. Strip raw HTML tags (e.g. <br>, <b>, <p>, etc.).
     *  2. Convert bold markers (**text** or __text__) → keep the inner text, strip the markers.
     *  3. Convert inline code (`text`) → keep inner text.
     *  4. Strip fenced code block delimiters (``` lines) but keep the code content.
     *  5. Remove markdown heading markers (# at line start) but keep the heading text.
     *  6. Convert bullet lines starting with * or - to a clean "• " prefix.
     *  7. Strip leftover isolated asterisks / underscores used as emphasis.
     *  8. Remove horizontal rules (---, ***, ___) on their own line.
     *  9. Remove lines that are only dashes or underscores (e.g. "--", "---", "──").
     * 10. Collapse 3+ consecutive blank lines into a single blank line.
     * 11. Trim leading/trailing whitespace from the whole response.
     */
    private fun formatResponse(text: String): String {
        if (text.isBlank()) return text

        // 1. Strip all HTML tags
        var result = text.replace(Regex("""<[^>]+>"""), "")

        // 2. Remove bold/strong markers — **text** or __text__
        result = result
            .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
            .replace(Regex("""__(.+?)__"""), "$1")

        // 3. Remove inline code backtick markers — `text`
        result = result.replace(Regex("""`([^`]+)`"""), "$1")

        // 4. Strip fenced code block delimiters (``` or ~~~ lines)
        result = result.replace(Regex("""(?m)^[ \t]*(`{3,}|~{3,}).*$"""), "")

        // 5. Remove markdown heading markers (# at start of line) but keep heading text
        result = result.replace(Regex("""(?m)^#{1,6}\s+"""), "")

        // 6. Normalise bullet lines (* item or - item → • item)
        result = result.replace(Regex("""(?m)^[ \t]*[*\-]\s+"""), "• ")

        // 7. Strip any remaining isolated * (not already converted)
        result = result.replace(Regex("""\*+"""), "")

        // 8. Remove horizontal rules on their own line (---, ***, ___, ===)
        result = result.replace(Regex("""(?m)^[ \t]*[-*_=]{3,}[ \t]*$"""), "")

        // 9. Remove lines that are only dashes, em-dashes, or box-drawing chars
        result = result.replace(Regex("""(?m)^[ \t]*[-–—─═]{2,}[ \t]*$"""), "")

        // 10. Collapse 3+ blank lines → 1 blank line
        result = result.replace(Regex("""\n{3,}"""), "\n\n")

        return result.trim()
    }

    private fun dailyTopic(): String {
        val topics = listOf("Java", "Spring Boot", "React", "MySQL", "DSA", "System Design", "Microservices")
        val index = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % topics.size
        return topics[index]
    }

    private fun localDailyQuestion(): String {
        val bank = listOf(
            "Question: What is the difference between == and equals() in Java?\nAnswer: == compares references for objects (and values for primitives). equals() compares object equality as defined by the class.",
            "Question: What is dependency injection in Spring Boot?\nAnswer: Spring creates and injects beans (constructor/setter/field) so classes depend on abstractions, not concrete construction.",
            "Question: What is the virtual DOM in React?\nAnswer: A lightweight JS copy of the UI. React diffs it and applies the minimal real-DOM updates.",
            "Question: What is an index in MySQL?\nAnswer: A data structure (often B-Tree) that speeds lookups on columns at the cost of extra write/storage work.",
            "Question: Explain time complexity of binary search.\nAnswer: O(log n) comparisons on a sorted array because the search space is halved each step.",
            "Question: What does a load balancer do?\nAnswer: It distributes incoming traffic across instances for availability and scale.",
            "Question: What is a circuit breaker in microservices?\nAnswer: It stops calling a failing dependency after a threshold, then probes recovery to avoid cascading failures."
        )
        val index = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % bank.size
        return bank[index]
    }

    companion object {
        /**
         * Primary free-tier Groq model: llama-3.1-8b-instant.
         * High daily quota (14 400 req / 500 K tokens per day on the free tier),
         * low latency, and well-suited for placement-prep Q&A.
         */
        const val CURRENT_FREE_MODEL = "llama-3.1-8b-instant"

        /**
         * Fallback chain tried in order when the primary model is unavailable.
         * All are free-tier Groq models.
         */
        private val FALLBACK_MODELS = listOf(
            "llama-3.1-8b-instant",
            "llama3-8b-8192",
            "llama-3.3-70b-versatile",
            "llama3-70b-8192",
            "gemma2-9b-it"
        )

        fun resolveModel(name: String): String {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return CURRENT_FREE_MODEL
            return trimmed   // Groq does not retire models as frequently; pass through as-is
        }

        private fun isUnavailableModel(e: Throwable): Boolean {
            val msg = (e.message ?: "").lowercase()
            return msg.contains("not found") ||
                msg.contains("not supported") ||
                msg.contains("no longer") ||
                msg.contains("unavailable") ||
                msg.contains("404") ||
                msg.contains("deprecated") ||
                msg.contains("does not exist") ||
                msg.contains("invalid model")
        }
    }
}
