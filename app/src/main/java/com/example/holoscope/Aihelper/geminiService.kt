package com.example.holoscope.Aihelper

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.holoscope.Aihelper.Taskcompletionprompts.buildCalendarPrompt
import com.example.holoscope.modals.Task
import com.example.holoscope.modals.TypesEnum
import com.example.holoscope.usedconstants
import com.google.gson.Gson
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class TaskCompletionDto(
    val title: String?,
    val content: String?,
    val importance: String?,
    val category: String?,
    val date: String?,
    val deadline: String?
)

class geminiService {
    private val TAG = "GeminiService"
    private val apiKey = "AIzaSyCqkX3GQWT54nlINtceYz8uzVcFPriWQI0"
    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    @RequiresApi(Build.VERSION_CODES.O)
    private val formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm")

    private lateinit var jsonBody: String

    @RequiresApi(Build.VERSION_CODES.O)
    fun extractTasksFromText(
        task: Task,
        onResult: (Task) -> Unit,
        onError: (String) -> Unit
    ) {
        Log.d(TAG, "=== Starting AI Task Extraction ===")
        Log.d(TAG, "Input task: $task")

        when (task.type) {
            TypesEnum.CALENDER.name -> {
                val prompt = buildCalendarPrompt(task)
                Log.d(TAG, "Generated prompt: $prompt")

                jsonBody = """
{
  "contents": [
    {
      "parts": [
        { "text": ${gson.toJson(prompt)} }
      ]
    }
  ]
}
""".trimIndent()

                Log.d(TAG, "Request body: $jsonBody")
            }
        }

        val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent")
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", apiKey)
            .build()

        Log.d(TAG, "Sending request to Gemini API...")

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                val errorMsg = "Network error: ${e.message}"
                Log.e(TAG, errorMsg, e)
                onError(errorMsg)
            }

            @RequiresApi(Build.VERSION_CODES.O)
            override fun onResponse(call: Call, response: Response) {
                Log.d(TAG, "Received response with code: ${response.code}")

                response.use {
                    if (!response.isSuccessful) {
                        val body = response.body?.string()
                        val errorMsg = "HTTP error ${response.code}: ${response.message}\nBody: $body"
                        Log.e(TAG, errorMsg)
                        onError(errorMsg)
                        return
                    }

                    val body = response.body?.string()
                    Log.d(TAG, "Response body: $body")

                    if (body.isNullOrEmpty()) {
                        val errorMsg = "Empty response from API"
                        Log.e(TAG, errorMsg)
                        onError(errorMsg)
                        return
                    }

                    try {
                        val jsonText = extractJsonFromGemini(body)
                        Log.d(TAG, "Extracted JSON text: $jsonText")

                        // Clean up potential markdown code blocks
                        val cleanJson = jsonText
                            .replace("```json", "")
                            .replace("```", "")
                            .trim()

                        Log.d(TAG, "Cleaned JSON: $cleanJson")

                        val aiResponse: TaskCompletionDto = gson.fromJson(cleanJson, TaskCompletionDto::class.java)
                        Log.d(TAG, "Parsed AI response: $aiResponse")

                        // Update ONLY the empty/null fields, keep original task values for the rest
                        val updatedTask = task.copy(
                            // Update title only if it was null/empty AND AI provided a value
                            title = if (task.title.isNullOrBlank()) {
                                aiResponse.title?.takeIf { it.isNotBlank() } ?: task.title
                            } else {
                                task.title
                            },

                            // Update content only if it was empty AND AI provided a value
                            content = if (task.content.isBlank()) {
                                aiResponse.content?.takeIf { it.isNotBlank() } ?: task.content
                            } else {
                                task.content
                            },

                            // Update importance only if it was null/empty AND AI provided a value
                            importance = if (task.importance.isNullOrBlank()) {
                                aiResponse.importance?.takeIf { it.isNotBlank() } ?: task.importance
                            } else {
                                task.importance
                            },

                            // Update category only if it was null/empty AND AI provided a value
                            category = if (task.category.isNullOrBlank()) {
                                aiResponse.category?.takeIf { it.isNotBlank() } ?: task.category
                            } else {
                                task.category
                            },

                            // Update date only if it was 0 (empty) AND AI provided a value
                            date = if (task.date == 0L) {
                                aiResponse.date?.let { parseToTimestamp(it) } ?: task.date
                            } else {
                                task.date
                            },

                            // Update deadline only if it was 0 (empty) AND AI provided a value
                            deadline = if (task.deadline == 0L) {
                                aiResponse.deadline?.let { parseToTimestamp(it) } ?: task.deadline
                            } else {
                                task.deadline
                            }
                        )

                        Log.d(TAG, "Updated task: $updatedTask")
                        Log.d(TAG, "=== AI Task Extraction Complete ===")
                        onResult(updatedTask)

                    } catch (e: Exception) {
                        val errorMsg = "Parsing error: ${e.message}\nResponse: $body"
                        Log.e(TAG, errorMsg, e)
                        e.printStackTrace()
                        onError(errorMsg)
                    }
                }
            }
        })
    }


    @RequiresApi(Build.VERSION_CODES.O)
    private fun parseToTimestamp(dateString: String): Long {
        return try {
            Log.d(TAG, "Parsing date string: $dateString")
            val localDateTime = LocalDateTime.parse(dateString, formatter)
            val timestamp = localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            Log.d(TAG, "Parsed timestamp: $timestamp")
            timestamp
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse date: $dateString", e)
            // If parsing fails, return 0 to indicate no date
            0L
        }
    }

    private fun extractJsonFromGemini(response: String): String {
        return try {
            Log.d(TAG, "Extracting JSON from Gemini response...")
            val jsonObject = gson.fromJson(response, Map::class.java)
            val candidates = jsonObject["candidates"] as? List<*>
                ?: throw IllegalStateException("No candidates in response")

            if (candidates.isEmpty()) {
                throw IllegalStateException("Empty candidates list")
            }

            val candidate = candidates[0] as? Map<*, *>
                ?: throw IllegalStateException("Invalid candidate format")
            val content = candidate["content"] as? Map<*, *>
                ?: throw IllegalStateException("No content in candidate")
            val parts = content["parts"] as? List<*>
                ?: throw IllegalStateException("No parts in content")

            if (parts.isEmpty()) {
                throw IllegalStateException("Empty parts list")
            }

            val textPart = parts[0] as? Map<*, *>
                ?: throw IllegalStateException("Invalid part format")

            val extractedText = textPart["text"]?.toString()
                ?: throw IllegalStateException("No text in part")

            Log.d(TAG, "Successfully extracted text from response")
            extractedText

        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract JSON", e)
            throw IllegalStateException("Failed to extract JSON from Gemini response: ${e.message}", e)
        }
    }
}