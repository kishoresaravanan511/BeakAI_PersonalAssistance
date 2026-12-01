package com.example.taskschedulerapp.data

import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * Reads API key and model name from providers on every call.
 * Retired model ids such as gemini-2.0-flash are mapped to a current free-tier model.
 */
class GeminiService(
    private val apiKeyProvider: () -> String = { "" },
    private val modelNameProvider: () -> String = { "" }
) {

    private fun readCredentials(): Pair<String, String>? {
        val apiKey = apiKeyProvider().trim()
        val requested = modelNameProvider().trim()
        if (apiKey.isBlank() || requested.isBlank()) return null
        return apiKey to resolveModel(requested)
    }

    private fun createModel(apiKey: String, modelName: String): GenerativeModel {
        val config = generationConfig {
            temperature = 0.7f
            topK = 40
            topP = 0.95f
            maxOutputTokens = 2048
        }
        return GenerativeModel(
            modelName = modelName,
            apiKey = apiKey,
            generationConfig = config,
            systemInstruction = content {
                text(
                    "You are BeakAI, a placement-prep technical mentor. Teach and quiz the user on " +
                        "Java, Spring Boot, React, MySQL, DSA, System Design, and Microservices. " +
                        "Give clear, interview-ready answers with examples and code when useful."
                )
            }
        )
    }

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
            ?: return@withContext "BeakAI needs your Gemini API key and model name to generate this answer. Open chatbot settings and save both."
        val (apiKey, modelName) = credentials
        generateWithFallback(apiKey, modelName) {
            "The user entered this interview question. Write only the correct, concise interview answer " +
                "(with a short example or code if it helps). Do not repeat the question.\n\nQuestion: $trimmed"
        } ?: "BeakAI could not generate an answer. Check your API key and try again."
    }

    suspend fun getTechChatResponse(userPrompt: String): String = withContext(Dispatchers.IO) {
        val credentials = readCredentials()
            ?: return@withContext "BeakAI needs your Gemini API key and model name. Open chatbot settings and save both. Free-tier model: $CURRENT_FREE_MODEL"
        val (apiKey, modelName) = credentials
        generateWithFallback(apiKey, modelName) {
            "Placement-prep query (Java, Spring Boot, React, MySQL, DSA, System Design, Microservices):\n$userPrompt"
        } ?: "BeakAI is analyzing. Please refine your technical question."
    }

    private suspend fun generateWithFallback(apiKey: String, preferred: String, prompt: () -> String): String? {
        val candidates = linkedSetOf(preferred).apply { addAll(FALLBACK_MODELS) }
        var lastError: String? = null
        for (model in candidates) {
            try {
                val response = createModel(apiKey, model).generateContent(prompt())
                val text = response.text
                if (!text.isNullOrBlank()) return text
            } catch (e: Exception) {
                lastError = e.localizedMessage
                Log.e("GeminiService", "Model $model failed: ${e.message}", e)
                if (!isUnavailableModel(e)) {
                    return "BeakAI connection error: ${e.localizedMessage}. Check your API key and internet."
                }
            }
        }
        return "BeakAI connection error: ${lastError ?: "model unavailable"}. Use free-tier model $CURRENT_FREE_MODEL (gemini-2.0-flash is retired)."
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
        const val CURRENT_FREE_MODEL = "gemini-3.5-flash-lite"

        private val FALLBACK_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.6-flash",
            "gemini-3.1-flash-lite",
            "gemini-flash-latest"
        )

        fun resolveModel(name: String): String {
            return when (name.trim().lowercase()) {
                "gemini-2.0-flash",
                "gemini-2.0-flash-001",
                "gemini-2.0-flash-lite",
                "gemini-2.0-flash-lite-001",
                "gemini-2.5-flash" -> CURRENT_FREE_MODEL
                else -> name.trim()
            }
        }

        private fun isUnavailableModel(e: Exception): Boolean {
            val msg = (e.message ?: "").lowercase()
            return msg.contains("not found") ||
                msg.contains("not supported") ||
                msg.contains("no longer") ||
                msg.contains("unavailable") ||
                msg.contains("404") ||
                msg.contains("deprecated")
        }
    }
}
