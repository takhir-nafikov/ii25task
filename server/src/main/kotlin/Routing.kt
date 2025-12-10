package com.example

import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
data class MessageRequest(
    val message: String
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
                val response = ollama.callLlama31(request.message)
                call.respond(MessageResponse(response))
            } catch (e: Exception) {
                call.respond(
                    status = io.ktor.http.HttpStatusCode.InternalServerError,
                    message = MessageResponse("Failed to process message: ${e.message}")
                )
            }
        }
    }
}
