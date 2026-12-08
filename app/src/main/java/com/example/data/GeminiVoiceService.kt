package com.example.data

import android.util.Base64
import com.example.BuildConfig
import com.example.audio.WavAudioUtils
import com.example.model.CartoonMood
import com.example.model.CharacterConfig
import com.example.model.CharacterRole
import com.example.model.DialogueLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiVoiceService {
  private val client =
    OkHttpClient.Builder()
      .connectTimeout(30, TimeUnit.SECONDS)
      .readTimeout(90, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
  private val ttsModel = "gemini-3.8-flash-tts"
  private val textModel = "gemini-4-hydrogen"

  private fun requireApiKey(): String {
    val key = BuildConfig.GEMINI_API_KEY
    if (key.isBlank() || key == "MY_GEMINI_API_KEY") {
      throw IllegalStateException(
        "Gemini API key not configured. Please add GEMINI_API_KEY in Settings > Secrets."
      )
    }
    return key
  }

  suspend fun generateSingleVoice(
    text: String,
    character: CharacterConfig,
    mood: CartoonMood,
  ): ByteArray =
    withContext(Dispatchers.IO) {
      val apiKey = requireApiKey()
      val stylePrompt =
        if (character.role == CharacterRole.MAIN) mood.mainStylePrompt else mood.sideStylePrompt

      val partObj =
        JSONObject().apply {
          put("text", text.trim())
          put("speechMetadata", JSONObject().apply { put("style", stylePrompt) })
        }

      val payload =
        JSONObject().apply {
          put(
            "contents",
            JSONArray().apply {
              put(
                JSONObject().apply {
                  put("role", "user")
                  put("parts", JSONArray().apply { put(partObj) })
                }
              )
            },
          )
          put(
            "generationConfig",
            JSONObject().apply {
              put("responseModalities", JSONArray().apply { put("AUDIO") })
              put(
                "speechConfig",
                JSONObject().apply {
                  put(
                    "voiceConfig",
                    JSONObject().apply {
                      put(
                        "prebuiltVoiceConfig",
                        JSONObject().apply { put("voiceName", character.voiceName) },
                      )
                    },
                  )
                },
              )
            },
          )
        }

      val responseJson = executePost(ttsModel, apiKey, payload)
      val base64Audio = extractAudioBase64(responseJson)
      val decoded = Base64.decode(base64Audio, Base64.DEFAULT)
      WavAudioUtils.ensureWavBytes(decoded)
    }

  suspend fun generateDialogueVoice(
    lines: List<DialogueLine>,
    mainConfig: CharacterConfig,
    sideConfig: CharacterConfig,
  ): ByteArray =
    withContext(Dispatchers.IO) {
      val apiKey = requireApiKey()
      val nonEmptyLines = lines.filter { it.text.isNotBlank() }
      if (nonEmptyLines.isEmpty()) {
        throw IllegalArgumentException("Please add at least one dialogue line.")
      }

      val mainName = mainConfig.displayName.ifBlank { "Aarav" }
      val sideName =
        sideConfig.displayName.ifBlank { "Chintu" }.let {
          if (it.equals(mainName, ignoreCase = true)) "$it Jr" else it
        }

      val partsArray = JSONArray()
      for (line in nonEmptyLines) {
        val speakerName = if (line.speaker == CharacterRole.MAIN) mainName else sideName
        val stylePrompt =
          if (line.speaker == CharacterRole.MAIN) {
            line.mood.mainStylePrompt
          } else {
            line.mood.sideStylePrompt
          }
        partsArray.put(
          JSONObject().apply {
            put("text", "$speakerName: ${line.text.trim()}")
            put(
              "speechMetadata",
              JSONObject().apply {
                put("speaker", speakerName)
                put("style", stylePrompt)
              },
            )
          }
        )
      }

      val speakerConfigs =
        JSONArray().apply {
          put(
            JSONObject().apply {
              put("speaker", mainName)
              put(
                "voiceConfig",
                JSONObject().apply {
                  put(
                    "prebuiltVoiceConfig",
                    JSONObject().apply { put("voiceName", mainConfig.voiceName) },
                  )
                },
              )
            }
          )
          put(
            JSONObject().apply {
              put("speaker", sideName)
              put(
                "voiceConfig",
                JSONObject().apply {
                  put(
                    "prebuiltVoiceConfig",
                    JSONObject().apply { put("voiceName", sideConfig.voiceName) },
                  )
                },
              )
            }
          )
        }

      val payload =
        JSONObject().apply {
          put(
            "contents",
            JSONArray().apply {
              put(
                JSONObject().apply {
                  put("role", "user")
                  put("parts", partsArray)
                }
              )
            },
          )
          put(
            "generationConfig",
            JSONObject().apply {
              put("responseModalities", JSONArray().apply { put("AUDIO") })
              put(
                "speechConfig",
                JSONObject().apply {
                  put(
                    "multiSpeakerVoiceConfig",
                    JSONObject().apply { put("speakerVoiceConfigs", speakerConfigs) },
                  )
                },
              )
            },
          )
        }

      val responseJson = executePost(ttsModel, apiKey, payload)
      val base64Audio = extractAudioBase64(responseJson)
      val decoded = Base64.decode(base64Audio, Base64.DEFAULT)
      WavAudioUtils.ensureWavBytes(decoded)
    }

  suspend fun enhanceTextWithLehja(
    rawText: String,
    role: CharacterRole,
    mood: CartoonMood,
  ): String =
    withContext(Dispatchers.IO) {
      val apiKey = requireApiKey()
      val roleInstruction =
        if (role == CharacterRole.MAIN) {
          "Main Character (energetic, relatable, witty Indian animated YouTube storyteller)"
        } else {
          "Sidekick Character (goofy, hyper-dramatic, funny Indian cartoon friend)"
        }

      val systemPrompt =
        """
        You rewrite short user lines into punchy, hilarious Hinglish (Hindi written in Roman script mixed with everyday English) in the style of popular Indian animated storytime YouTube channels.
        Keep the user's original meaning intact, make the cadence snappy and spoken-word natural.
        Target speaker: $roleInstruction.
        Target mood: ${mood.label}.
        You may include at most 1 or 2 expressive audio tags from [<laugh>, <gasp>, <breath>, |arey|, |bhai|, |haan|] where natural.
        Return ONLY the rewritten spoken line as plain text without quotes or explanations.
        """.trimIndent()

      val payload =
        JSONObject().apply {
          put(
            "systemInstruction",
            JSONObject().apply {
              put("parts", JSONArray().apply { put(JSONObject().apply { put("text", systemPrompt) }) })
            },
          )
          put(
            "contents",
            JSONArray().apply {
              put(
                JSONObject().apply {
                  put("role", "user")
                  put(
                    "parts",
                    JSONArray().apply {
                      put(JSONObject().apply { put("text", rawText.trim()) })
                    },
                  )
                }
              )
            },
          )
        }

      val responseJson = executePost(textModel, apiKey, payload)
      extractText(responseJson).trim().removeSurrounding("\"")
    }

  suspend fun generateFunnyScene(topic: String, mood: CartoonMood): List<DialogueLine> =
    withContext(Dispatchers.IO) {
      val apiKey = requireApiKey()
      val systemPrompt =
        """
        You write hilarious, punchy 4-to-5 line cartoon banter scripts in natural Hinglish (Romanized Hindi + everyday English) inspired by Indian animated YouTube storytime channels.
        Characters:
        - "MAIN": Expressive, dramatic, fast-talking main hero storyteller.
        - "SIDE": Goofy, hyper-reactive, funny sidekick friend.
        Mood focus: ${mood.label}.
        Sprinkle subtle natural vocal bursts like <laugh>, <gasp>, <breath>, |arey|, |bhai|, |haan| sparingly.
        Return strictly a JSON array of objects with fields: "speaker" ("MAIN" or "SIDE"), "mood" (one of STORYTIME_ROAST, FULL_DRAMA, SARCASTIC_DEADPAN, HYPER_COMEDY, EMOTIONAL_FLASHBACK), and "text".
        """.trimIndent()

      val payload =
        JSONObject().apply {
          put(
            "systemInstruction",
            JSONObject().apply {
              put("parts", JSONArray().apply { put(JSONObject().apply { put("text", systemPrompt) }) })
            },
          )
          put(
            "contents",
            JSONArray().apply {
              put(
                JSONObject().apply {
                  put("role", "user")
                  put(
                    "parts",
                    JSONArray().apply {
                      put(
                        JSONObject().apply {
                          put("text", "Topic: ${topic.trim().ifBlank { "Dost ke saath exam ki tayyari" }}")
                        }
                      )
                    },
                  )
                }
              )
            },
          )
          put(
            "generationConfig",
            JSONObject().apply {
              put("responseMimeType", "application/json")
              put(
                "responseSchema",
                JSONObject().apply {
                  put("type", "ARRAY")
                  put(
                    "items",
                    JSONObject().apply {
                      put("type", "OBJECT")
                      put(
                        "properties",
                        JSONObject().apply {
                          put("speaker", JSONObject().apply { put("type", "STRING") })
                          put("mood", JSONObject().apply { put("type", "STRING") })
                          put("text", JSONObject().apply { put("type", "STRING") })
                        },
                      )
                      put("required", JSONArray().apply { put("speaker"); put("mood"); put("text") })
                    },
                  )
                },
              )
            },
          )
        }

      val responseJson = executePost(textModel, apiKey, payload)
      val jsonText = extractText(responseJson).trim()
      val arr = JSONArray(jsonText)
      val result = mutableListOf<DialogueLine>()
      for (i in 0 until arr.length()) {
        val item = arr.getJSONObject(i)
        val speakerStr = item.optString("speaker", "MAIN").uppercase()
        val speaker = if (speakerStr.contains("SIDE")) CharacterRole.SIDE else CharacterRole.MAIN
        val moodStr = item.optString("mood", mood.name).uppercase()
        val parsedMood =
          CartoonMood.entries.firstOrNull { it.name == moodStr } ?: mood
        val lineText = item.optString("text", "").trim()
        if (lineText.isNotEmpty()) {
          result.add(DialogueLine(speaker = speaker, mood = parsedMood, text = lineText))
        }
      }
      if (result.isEmpty()) {
        throw IllegalStateException("Could not generate scene lines. Please try another topic.")
      }
      result
    }

  private fun executePost(model: String, apiKey: String, payload: JSONObject): JSONObject {
    val url =
      "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
    val request =
      Request.Builder()
        .url(url)
        .addHeader("User-Agent", "aistudio-build")
        .addHeader("Content-Type", "application/json")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .build()

    client.newCall(request).execute().use { response ->
      val bodyStr = response.body?.string().orEmpty()
      if (!response.isSuccessful) {
        val errorMsg =
          try {
            JSONObject(bodyStr).optJSONObject("error")?.optString("message")
              ?: "Request failed (${response.code})"
          } catch (_: Exception) {
            "Request failed (${response.code})"
          }
        throw IllegalStateException(
          when (response.code) {
            400, 403 -> "API access error (${response.code}): $errorMsg"
            429 -> "Rate limit / quota reached: $errorMsg"
            404 -> "Model unavailable ($model): $errorMsg"
            else -> errorMsg
          }
        )
      }
      return JSONObject(bodyStr)
    }
  }

  private fun extractAudioBase64(responseJson: JSONObject): String {
    val candidates = responseJson.optJSONArray("candidates")
    val firstCandidate = candidates?.optJSONObject(0)
    val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
    if (parts != null) {
      for (i in 0 until parts.length()) {
        val inlineData = parts.optJSONObject(i)?.optJSONObject("inlineData")
        val data = inlineData?.optString("data")
        if (!data.isNullOrBlank()) {
          return data
        }
      }
    }
    throw IllegalStateException("No audio returned from voice engine. Please try again.")
  }

  private fun extractText(responseJson: JSONObject): String {
    val candidates = responseJson.optJSONArray("candidates")
    val firstCandidate = candidates?.optJSONObject(0)
    val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
    if (parts != null) {
      val sb = StringBuilder()
      for (i in 0 until parts.length()) {
        val text = parts.optJSONObject(i)?.optString("text")
        if (!text.isNullOrBlank()) {
          sb.append(text)
        }
      }
      if (sb.isNotEmpty()) return sb.toString()
    }
    throw IllegalStateException("No text returned from script assistant.")
  }
}
