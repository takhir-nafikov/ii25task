package com.example

import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
data class MessageRequest(
    val message: String,
    val mode: String = "default",
    val systemPrompt: String? = null,
    val temperature: Double? = null,
    val maxTokens: Int? = null,
    val contextWindow: Int? = null,
    val useQuantization: Boolean? = null,
    val taskType: String? = null
)

@Serializable
data class AudioRequest(
    val audioData: String
)

@Serializable
data class MessageResponse(
    val response: String
)

fun Application.configureRouting() {
    val ollama = Ollama()

    routing {
        get("/") {
            call.respondText("Hello World!")
        }

        post("/message") {
            try {
                val request = call.receive<MessageRequest>()

                val response = when (request.mode) {
                    "precise" -> ollama.callLlama31Precise(request.message, request.systemPrompt)
                    "creative" -> ollama.callLlama31Creative(request.message, request.systemPrompt)
                    "code" -> ollama.callLlama31Code(request.message, request.systemPrompt, true)
                    "fast" -> ollama.callLlama31Fast(request.message, request.systemPrompt)
                    "personal" -> ollama.callLlama31Personal(request.message, request.systemPrompt)
                    "warhammer" -> ollama.callLlama31Warhammer(request.message)
                    "template" -> ollama.callLlama31WithTemplate(
                        prompt = request.message,
                        taskType = request.taskType ?: "general"
                    )
                    "custom" -> ollama.callLlama31(
                        prompt = request.message,
                        systemPrompt = request.systemPrompt,
                        temperature = request.temperature ?: 0.2,
                        maxTokens = request.maxTokens ?: 512,
                        contextWindow = request.contextWindow ?: 4096,
                        useQuantization = request.useQuantization ?: true
                    )
                    else -> ollama.callLlama31(request.message)
                }

                call.respond(MessageResponse(response))
            } catch (e: Exception) {
                call.respond(
                    status = io.ktor.http.HttpStatusCode.InternalServerError,
                    message = MessageResponse("Failed to process message: ${e.message}")
                )
            }
        }

        post("/transcribe") {
            try {
                val request = call.receive<AudioRequest>()
                val response = ollama.transcribeAudio(request.audioData)
                call.respond(MessageResponse(response))
            } catch (e: Exception) {
                call.respond(
                    status = io.ktor.http.HttpStatusCode.InternalServerError,
                    message = MessageResponse("Failed to transcribe audio: ${e.message}")
                )
            }
        }
    }
}
