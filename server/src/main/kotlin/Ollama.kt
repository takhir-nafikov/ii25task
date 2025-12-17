package com.example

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
import java.io.File


class Ollama() {
    private val projectContext: String by lazy {
        try {
            val file = File("docs/info.md")
            if (file.exists()) {
                file.readText()
            } else {
                // Fallback if file doesn't exist
                "Project: II.25 Task - Desktop chat application with AI integration using Ollama LLM. Built with Kotlin Multiplatform and Compose UI."
            }
        } catch (e: Exception) {
            println("Failed to load project context: ${e.message}")
            "Project: II.25 Task - Desktop chat application with AI integration using Ollama LLM."
        }
    }

    private val personalContext: String by lazy {
        try {
            val file = File("docs/me.json")
            if (file.exists()) {
                file.readText()
            } else {
                // Fallback if file doesn't exist
                "{}"
            }
        } catch (e: Exception) {
            println("Failed to load personal context: ${e.message}")
            "{}"
        }
    }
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
        install(HttpTimeout) {
            requestTimeoutMillis = 300_000L
            connectTimeoutMillis = 60_000L
            socketTimeoutMillis = 300_000L
        }
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun callLlama31(
        prompt: String,
        systemPrompt: String? = null,
        temperature: Double = 0.2,
        maxTokens: Int = 512,
        contextWindow: Int = 4096,
        topK: Int = 40,
        topP: Double = 0.9,
        useQuantization: Boolean = true,
        includeProjectContext: Boolean = false
    ): String {
        val modelName = if (useQuantization) "llama3.1:8b" else "llama3.1:8b"

        // Add project context if requested
        val enhancedPrompt = if (includeProjectContext) {
            """
            PROJECT CONTEXT:
            $projectContext

            USER REQUEST:
            $prompt
            """.trimIndent()
        } else {
            prompt
        }

        val requestBody = OllamaGenerateRequest(
            model = modelName,
            prompt = enhancedPrompt,
            system = systemPrompt,
            stream = false,
            options = OllamaOptions(
                temperature = temperature,
                numCtx = contextWindow,
                numPredict = maxTokens,
                topK = topK,
                topP = topP,
                repeatPenalty = 1.1,
                seed = 42
            )
        )

        val response: OllamaGenerateResponse = httpClient.post("http://localhost:11434/api/generate") {
            contentType(ContentType.Application.Json)
            setBody(requestBody)
        }.body()

        return response.response.orEmpty()
    }

    // Метод для точных и аналитических ответов
    suspend fun callLlama31Precise(prompt: String, systemPrompt: String? = null, includeProjectContext: Boolean = false): String {
        return callLlama31(
            prompt = prompt,
            systemPrompt = systemPrompt ?: "You are a precise, analytical assistant. Provide accurate, well-structured answers with clear reasoning.",
            temperature = 0.1,
            maxTokens = 1024,
            contextWindow = 8192,
            topK = 20,
            topP = 0.8,
            useQuantization = false, // Для максимальной точности отключаем квантование
            includeProjectContext = includeProjectContext
        )
    }

    // Метод для творческих ответов
    suspend fun callLlama31Creative(prompt: String, systemPrompt: String? = null, includeProjectContext: Boolean = false): String {
        return callLlama31(
            prompt = prompt,
            systemPrompt = systemPrompt ?: "You are a creative assistant. Generate imaginative, diverse, and engaging content.",
            temperature = 0.8,
            maxTokens = 2048,
            contextWindow = 4096,
            topK = 50,
            topP = 0.95,
            useQuantization = true,
            includeProjectContext = includeProjectContext
        )
    }

    // Метод для кода и технических задач
    suspend fun callLlama31Code(prompt: String, systemPrompt: String? = null, includeProjectContext: Boolean = false): String {
        return callLlama31(
            prompt = prompt,
            systemPrompt = systemPrompt ?: "You are an expert software developer. Provide clean, efficient, and well-documented code solutions.",
            temperature = 0.2,
            maxTokens = 1536,
            contextWindow = 16384, // Большее окно для контекста кода
            topK = 30,
            topP = 0.85,
            useQuantization = false, // Для точности в коде
            includeProjectContext = includeProjectContext
        )
    }

    // Метод для быстрых ответов (с квантованием)
    suspend fun callLlama31Fast(prompt: String, systemPrompt: String? = null, includeProjectContext: Boolean = false): String {
        return callLlama31(
            prompt = prompt,
            systemPrompt = systemPrompt ?: "You are a helpful assistant. Provide concise and accurate responses.",
            temperature = 0.3,
            maxTokens = 256,
            contextWindow = 2048,
            topK = 40,
            topP = 0.9,
            useQuantization = true, // Включаем квантование для скорости
            includeProjectContext = includeProjectContext
        )
    }

    // Метод с кастомным prompt-шаблоном
    suspend fun callLlama31WithTemplate(
        prompt: String,
        taskType: String = "general",
        customTemplate: String? = null,
        includeProjectContext: Boolean = false
    ): String {
        val systemPrompt = when (taskType) {
            "analysis" -> """
                You are an expert analyst. Follow this structure:
                1. Main points summary
                2. Detailed analysis
                3. Key insights
                4. Recommendations

                Be thorough but concise.
            """.trimIndent()

            "qa" -> """
                You are a precise Q&A assistant.
                - Answer questions directly and accurately
                - Provide evidence when possible
                - Acknowledge uncertainty
                - Use clear, structured format
            """.trimIndent()

            "creative" -> """
                You are a creative assistant.
                - Generate original and engaging content
                - Use vivid descriptions
                - Think outside the box
                - Maintain coherence and flow
            """.trimIndent()

            "technical" -> """
                You are a technical expert.
                - Provide accurate technical information
                - Use appropriate terminology
                - Include practical examples
                - Suggest best practices
            """.trimIndent()

            else -> customTemplate ?: "You are a helpful assistant. Provide accurate and well-structured responses."
        }

        return callLlama31(
            prompt = prompt,
            systemPrompt = systemPrompt,
            temperature = when (taskType) {
                "creative" -> 0.8
                "analysis" -> 0.3
                "technical" -> 0.2
                "qa" -> 0.1
                else -> 0.4
            },
            maxTokens = when (taskType) {
                "creative" -> 2048
                "analysis" -> 1024
                "technical" -> 1536
                "qa" -> 512
                else -> 768
            },
            contextWindow = when (taskType) {
                "analysis" -> 8192
                "technical" -> 16384
                "creative" -> 4096
                else -> 4096
            },
            topK = when (taskType) {
                "creative" -> 50
                "analysis" -> 30
                "technical" -> 20
                else -> 40
            },
            topP = when (taskType) {
                "creative" -> 0.95
                "analysis" -> 0.8
                "technical" -> 0.85
                else -> 0.9
            },
            useQuantization = taskType != "technical" && taskType != "qa",
            includeProjectContext = includeProjectContext
        )
    }

    // Метод для персонализированных ответов с использованием контекста из me.json
    suspend fun callLlama31Personal(prompt: String, systemPrompt: String? = null): String {
        val personalSystemPrompt = """
            Ты - персонализированный AI-ассистент. Используй следующую информацию о пользователе для формирования более релевантных и персонализированных ответов:

            ПЕРСОНАЛЬНАЯ ИНФОРМАЦИЯ:
            $personalContext

            Отвечай с учетом этой информации, адаптируй свой стиль общения под личность пользователя, учитывай его привычки, предпочтения и особенности.
            Будь естественным и дружелюбным, но уважительным к личным данным пользователя.
        """.trimIndent()

        return callLlama31(
            prompt = prompt,
            systemPrompt = systemPrompt ?: personalSystemPrompt,
            temperature = 0.6,
            maxTokens = 1024,
            contextWindow = 4096,
            topK = 35,
            topP = 0.9,
            useQuantization = true
        )
    }

    // Метод для перевода аудио в текст с использованием модели /dimavz/whisper-tiny
    suspend fun transcribeAudio(audioData: String): String {
        val modelName = "/dimavz/whisper-tiny"

        try {
            // Пытаемся декодировать base64 и проверить, что это действительно аудио
            val audioBytes = java.util.Base64.getDecoder().decode(audioData)
            println("Received audio data size: ${audioBytes.size} bytes")

            if (audioBytes.isEmpty()) {
                return "Error: Empty audio data"
            }

            // Для Whisper моделей обычно нужно использовать специальный эндпоинт
            // Но если в Ollama используется /api/generate, то prompt должен содержать инструкции
            val prompt = """
                Transcribe the following audio data to text. The audio is encoded in base64 format:
                $audioData

                Please return only the transcribed text without any additional comments.
            """.trimIndent()

            val requestBody = OllamaGenerateRequest(
                model = modelName,
                prompt = prompt,
                stream = false,
                options = OllamaOptions(
                    temperature = 0.0,
                    topP = 0.1,
                    topK = 20
                )
            )

            println("Sending request to model: $modelName")
            val response: OllamaGenerateResponse = httpClient.post("http://localhost:11434/api/generate") {
                contentType(ContentType.Application.Json)
                setBody(requestBody)
            }.body()

            val result = response.response.orEmpty()
            println("Transcription result: '$result'")

            return if (result.isBlank() || result.lowercase().contains("error") || result.lowercase().contains("cannot")) {
                "Error: Model could not transcribe audio. Response: $result"
            } else {
                result.trim()
            }

        } catch (e: Exception) {
            println("Error during transcription: ${e.message}")
            e.printStackTrace()
            return "Error: Failed to transcribe audio - ${e.message}"
        }
    }

    // Function to split text into chunks with overlap
    private fun splitTextIntoChunks(text: String, chunkSize: Int = 100, overlapSize: Int = 15): List<String> {
        if (text.length <= chunkSize) {
            return listOf(text)
        }

        val chunks = mutableListOf<String>()
        var currentIndex = 0

        while (currentIndex < text.length) {
            val endIndex = minOf(currentIndex + chunkSize, text.length)
            val chunk = text.substring(currentIndex, endIndex)
            chunks.add(chunk)

            // Calculate next start position with overlap
            currentIndex = if (endIndex >= text.length) {
                endIndex
            } else {
                currentIndex + (chunkSize - overlapSize)
            }
        }

        return chunks
    }

    // Function to generate embedding for a single text chunk
    private suspend fun generateEmbedding(text: String): List<Double> {
        val requestBody = OllamaEmbedRequest(
            model = "nomic-embed-text",
            prompt = text
        )

        try {
            val response: OllamaEmbedResponse = httpClient.post("http://localhost:11434/api/embeddings") {
                contentType(ContentType.Application.Json)
                setBody(requestBody)
            }.body()

            return response.embedding
        } catch (e: Exception) {
            println("Error generating embedding for text chunk: ${e.message}")
            throw e
        }
    }

    // Main function to process facts.json and generate embeddings
    suspend fun processFactsAndGenerateEmbeddings(): String {
        return try {
            // Read facts.json file
            val factsFile = File("docs/facts.json")
            if (!factsFile.exists()) {
                return "Error: facts.json file not found in docs folder"
            }

            val factsContent = factsFile.readText()
            println("Successfully read facts.json file, size: ${factsContent.length} characters")

            // Split text into chunks with overlap
            val chunks = splitTextIntoChunks(factsContent, chunkSize = 500, overlapSize = 50)
            println("Created ${chunks.size} chunks with 100 characters each and 15 character overlap")

            // Generate embeddings for each chunk
            val embeddingChunks = mutableListOf<EmbeddingChunk>()
            var currentIndex = 0

            for ((index, chunk) in chunks.withIndex()) {
                try {
                    println("Processing chunk ${index + 1}/${chunks.size}...")
                    val embedding = generateEmbedding(chunk)

                    val chunkInfo = EmbeddingChunk(
                        text = chunk,
                        embedding = embedding,
                        chunkIndex = index,
                        startIndex = currentIndex,
                        endIndex = currentIndex + chunk.length
                    )

                    embeddingChunks.add(chunkInfo)
                    currentIndex = if (index < chunks.size - 1) {
                        currentIndex + (100 - 15) // Move to next chunk with overlap
                    } else {
                        currentIndex + chunk.length
                    }

                    println("Generated embedding for chunk ${index + 1}, embedding size: ${embedding.size}")
                } catch (e: Exception) {
                    println("Failed to process chunk ${index + 1}: ${e.message}")
                    throw e
                }
            }

            // Create result object
            val result = EmbeddingsResult(
                chunks = embeddingChunks,
                totalChunks = embeddingChunks.size,
                modelName = "nomic-embed-text",
                chunkSize = 100,
                overlapSize = 15,
                timestamp = java.time.Instant.now().toString()
            )

            // Save embeddings to file
            val outputFile = File("docs/facts_embeddings.json")
            val resultJson = json.encodeToString(EmbeddingsResult.serializer(), result)
            outputFile.writeText(resultJson)

            val successMessage = "Successfully processed ${embeddingChunks.size} chunks and saved embeddings to docs/facts_embeddings.json"
            println(successMessage)
            return successMessage

        } catch (e: Exception) {
            val errorMessage = "Error processing facts.json and generating embeddings: ${e.message}"
            println(errorMessage)
            e.printStackTrace()
            return errorMessage
        }
    }

    // Функция для вычисления косинусного сходства между эмбеддингами
    private fun calculateCosineSimilarity(embedding1: List<Double>, embedding2: List<Double>): Double {
        if (embedding1.size != embedding2.size) {
            throw IllegalArgumentException("Эмбеддинги должны иметь одинаковый размер")
        }

        var dotProduct = 0.0
        var norm1 = 0.0
        var norm2 = 0.0

        for (i in embedding1.indices) {
            dotProduct += embedding1[i] * embedding2[i]
            norm1 += embedding1[i] * embedding1[i]
            norm2 += embedding2[i] * embedding2[i]
        }

        if (norm1 == 0.0 || norm2 == 0.0) {
            return 0.0
        }

        return dotProduct / (kotlin.math.sqrt(norm1) * kotlin.math.sqrt(norm2))
    }

    // Функция для загрузки эмбеддингов из facts_embeddings.json
    private fun loadEmbeddings(): EmbeddingsResult? {
        return try {
            val embeddingsFile = File("docs/facts_embeddings.json")
            if (!embeddingsFile.exists()) {
                println("Файл facts_embeddings.json не найден")
                return null
            }

            val content = embeddingsFile.readText()
            json.decodeFromString(EmbeddingsResult.serializer(), content)
        } catch (e: Exception) {
            println("Ошибка загрузки эмбеддингов: ${e.message}")
            null
        }
    }

    // Функция для поиска наиболее похожих чанков с использованием косинусного сходства
    private suspend fun findMostSimilarChunks(queryEmbedding: List<Double>, embeddingsResult: EmbeddingsResult, topK: Int = 5): List<EmbeddingChunk> {
        val similarities = mutableListOf<Pair<EmbeddingChunk, Double>>()

        for (chunk in embeddingsResult.chunks) {
            val similarity = calculateCosineSimilarity(queryEmbedding, chunk.embedding)
            similarities.add(Pair(chunk, similarity))
        }

        // Сортируем по схожести в убывающем порядке и берем топ K
        return similarities
            .sortedByDescending { it.second }
            .take(topK)
            .map { it.first }
    }

    // Функция для режима warhammer с извлечением контекста через эмбеддинги
    suspend fun callLlama31Warhammer(prompt: String): String {
        return try {
            println("Обработка запроса в режиме warhammer: $prompt")

            // Шаг 1: Генерируем эмбеддинг для запроса
            val queryEmbedding = generateEmbedding(prompt)
            println("Сгенерирован эмбеддинг запроса размером: ${queryEmbedding.size}")

            // Шаг 2: Загружаем сохраненные эмбеддинги
            val embeddingsResult = loadEmbeddings()
            if (embeddingsResult == null) {
                println("Эмбеддинги не найдены, используем обычный вызов Llama")
                return callLlama31(prompt, systemPrompt = "Ты - эксперт по вселенной Warhammer. Предоставляй точную информацию о лоре Warhammer.")
            }

            println("Загружено ${embeddingsResult.totalChunks} эмбеддингов из facts_embeddings.json")

            // Шаг 3: Находим наиболее похожие чанки
            val similarChunks = findMostSimilarChunks(queryEmbedding, embeddingsResult, topK = 5)
            println("Найдено ${similarChunks.size} похожих чанков")

            // Шаг 4: Создаем контекст из похожих чанков
            val contextText = similarChunks.joinToString("\n\n") { chunk ->
                "Фрагмент контекста: ${chunk.text}"
            }

            // Шаг 5: Создаем улучшенный промпт с контекстом
            val enhancedPrompt = """
                КОНТЕКСТ ИЗ ЛОРА WARHAMMER:
                $contextText

                ВОПРОС ПОЛЬЗОВАТЕЛЯ:
                $prompt

                На основе предоставленного контекста о Warhammer, пожалуйста, ответь на вопрос пользователя. Если контекст не содержит релевантной информации, ты можешь дополнить ответ своими общими знаниями о вселенной Warhammer.
            """.trimIndent()

            val systemPrompt = """
                Ты - эксперт по вселенной Warhammer (как Fantasy, так и 40K). Используй предоставленные фрагменты контекста для точных ответов на вопросы.
                - Всегда приоритизируй информацию из предоставленного контекста
                - Если контекст противоречит твоим знаниям, упомяни это расхождение
                - Будь полным, но лаконичным в ответах
                - Ссылайся на конкретные аспекты из контекста, когда это релевантно
                - Поддерживай увлекательный и авторитетный тон, подходящий для фанатов Warhammer
                - Отвечай на русском языке
            """.trimIndent()

            println("Вызываем Llama с улучшенным контекстом для режима warhammer")

            // Шаг 6: Вызываем Llama с улучшенным промптом
            callLlama31(
                prompt = enhancedPrompt,
                systemPrompt = systemPrompt,
                temperature = 0.3,
                maxTokens = 1024,
                contextWindow = 8192,
                topK = 30,
                topP = 0.85,
                useQuantization = false
            )

        } catch (e: Exception) {
            println("Ошибка в режиме warhammer: ${e.message}")
            e.printStackTrace()
            // Запасной вариант - обычный вызов без контекста эмбеддингов
            callLlama31(
                prompt = prompt,
                systemPrompt = "Ты - эксперт по вселенной Warhammer. Предоставляй точную информацию о лоре Warhammer на русском языке.",
                temperature = 0.3,
                maxTokens = 1024
            )
        }
    }
}

@Serializable
data class OllamaGenerateRequest(
    val model: String,
    val prompt: String,
    val stream: Boolean = false,
    val system: String? = null,
    val template: String? = null,
    val context: List<Int>? = null,
    val options: OllamaOptions? = null,
    val format: String? = null
)

@Serializable
data class OllamaOptions(
    val temperature: Double? = null,
    @SerialName("num_ctx")
    val numCtx: Int? = null,
    @SerialName("num_predict")
    val numPredict: Int? = null,
    @SerialName("num_batch")
    val numBatch: Int? = null,
    @SerialName("top_k")
    val topK: Int? = null,
    @SerialName("top_p")
    val topP: Double? = null,
    @SerialName("repeat_penalty")
    val repeatPenalty: Double? = null,
    @SerialName("repeat_last_n")
    val repeatLastN: Int? = null,
    @SerialName("tfs_z")
    val tfsZ: Double? = null,
    @SerialName("mirostat")
    val mirostat: Int? = null,
    @SerialName("mirostat_tau")
    val mirostatTau: Double? = null,
    @SerialName("mirostat_eta")
    val mirostatEta: Double? = null,
    @SerialName("seed")
    val seed: Int? = null
)

@Serializable
data class OllamaGenerateResponse(
    val response: String? = null
)

@Serializable
data class OllamaEmbedRequest(
    val model: String,
    val prompt: String
)

@Serializable
data class OllamaEmbedResponse(
    val embedding: List<Double>
)

@Serializable
data class EmbeddingChunk(
    val text: String,
    val embedding: List<Double>,
    val chunkIndex: Int,
    val startIndex: Int,
    val endIndex: Int
)

@Serializable
data class EmbeddingsResult(
    val chunks: List<EmbeddingChunk>,
    val totalChunks: Int,
    val modelName: String,
    val chunkSize: Int,
    val overlapSize: Int,
    val timestamp: String
)