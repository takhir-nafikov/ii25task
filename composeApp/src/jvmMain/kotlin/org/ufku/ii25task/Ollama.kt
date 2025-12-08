package org.ufku.ii25task

import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


class Ollama() {
    val httpClient = HttpClient(CIO) {
        defaultRequest {
            headers {
                append("Accept", "application/json")
            }
            contentType(ContentType.Application.Json)
        }
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    prettyPrint = true
                    encodeDefaults = true
                },
            )
        }
        install(Logging) {
            logger = Logger.DEFAULT
            level = LogLevel.HEADERS
        }
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun callLlama31(prompt: String): String {
        val requestBody = OllamaGenerateRequest(
            model = "llama3.1:8b",   // или точное имя модели из `ollama list`
            prompt = prompt,
            stream = false,
            temperature = 0.2,
            numPredict = 512
        )

        val response: OllamaGenerateResponse = httpClient.post("http://localhost:11434/api/generate") {
            contentType(ContentType.Application.Json)
            setBody(requestBody)
        }.body()

        return response.response.orEmpty()
    }
}

@Serializable
data class OllamaGenerateRequest(
    val model: String,
    val prompt: String,
    val stream: Boolean = false,
    val system: String? = null,
    val temperature: Double? = null,
    @SerialName("num_predict")
    val numPredict: Int? = null
)

@Serializable
data class OllamaGenerateResponse(
    val response: String? = null
)