package org.ufku.ii25task

import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class MessageRequest(
    val message: String,
    val mode: String = "creative"
)

@Serializable
data class MessageResponse(
    val response: String
)

class ServerClient {
    private val httpClient = HttpClient(CIO) {
        defaultRequest {
            url("https://floatiest-unsupervised-emery.ngrok-free.dev/")
        }
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    prettyPrint = true
                    encodeDefaults = true
                }
            )
        }
    }

    suspend fun sendMessage(message: String, mode: String = "creative"): String {
        val request = MessageRequest(message = message, mode = mode)

        val response: MessageResponse = httpClient.post("/message") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

        return response.response
    }

    fun close() {
        httpClient.close()
    }
}