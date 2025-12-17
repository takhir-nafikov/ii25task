package org.ufku.ii25task

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.ufku.ii25task.model.Message
import java.io.*
import javax.sound.sampled.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.runBlocking

// Audio recording class using coroutines
class AudioRecorder {
    private var recordingJob: kotlinx.coroutines.Job? = null
    private var targetDataLine: TargetDataLine? = null
    private val audioData = ByteArrayOutputStream()
    private val recordingScope = kotlinx.coroutines.CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob())

    suspend fun startRecording(): Boolean = withContext(Dispatchers.IO) {
        try {
            val format = AudioFormat(
                16000f, // Sample rate (Whisper expects 16kHz)
                16, // Sample size in bits
                1, // Mono
                true, // Signed
                false // Little endian
            )

            println("Starting recording with format: $format")

            val info = DataLine.Info(TargetDataLine::class.java, format)
            targetDataLine = AudioSystem.getLine(info) as TargetDataLine
            targetDataLine?.open(format)
            targetDataLine?.start()

            audioData.reset()

            recordingJob = recordingScope.launch {
                try {
                    val buffer = ByteArray(1024)
                    while (isActive) {
                        val bytesRead = targetDataLine?.read(buffer, 0, buffer.size) ?: -1
                        if (bytesRead > 0) {
                            audioData.write(buffer, 0, bytesRead)
                        }
                    }
                } catch (e: Exception) {
                    println("Error during recording: ${e.message}")
                }
            }

            true
        } catch (e: Exception) {
            println("Error starting recording: ${e.message}")
            false
        }
    }

    suspend fun stopRecording(): String? = withContext(Dispatchers.IO) {
        try {
            recordingJob?.cancel()
            recordingJob?.join()

            targetDataLine?.stop()
            targetDataLine?.close()

            val recordedData = audioData.toByteArray()
            audioData.reset()

            println("Recorded audio data size: ${recordedData.size} bytes")

            if (recordedData.isNotEmpty()) {
                // Convert to base64 for sending to server
                val base64Audio = java.util.Base64.getEncoder().encodeToString(recordedData)
                println("Base64 audio length: ${base64Audio.length} characters")
                println("Base64 audio preview: ${base64Audio.take(100)}...")
                base64Audio
            } else {
                println("No audio data recorded!")
                null
            }
        } catch (e: Exception) {
            println("Error stopping recording: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    suspend fun cleanup() = withContext(Dispatchers.IO) {
        try {
            recordingScope.cancel() // Отменяем все задачи в scope
            targetDataLine?.close()
            audioData.close()
        } catch (e: Exception) {
            println("Error cleaning up recorder: ${e.message}")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview
fun App() {
    MaterialTheme {
        val serverClient = remember { ServerClient() }
        val audioRecorder = remember { AudioRecorder() }
        val coroutineScope = rememberCoroutineScope()

        var messages by remember { mutableStateOf(listOf<Message>()) }
        var inputText by remember { mutableStateOf("") }
        var isLoading by remember { mutableStateOf(false) }
        var selectedMode by remember { mutableStateOf("creative") }
        var isRecording by remember { mutableStateOf(false) }
        var recordingTime by remember { mutableStateOf(0) }
        val listState = rememberLazyListState()

        // Cleanup audio recorder when the composable is disposed
        DisposableEffect(Unit) {
            onDispose {
                coroutineScope.launch {
                    audioRecorder.cleanup()
                }
            }
        }

        LaunchedEffect(messages.size) {
            if (messages.isNotEmpty()) {
                listState.animateScrollToItem(messages.size - 1)
            }
        }

        // Recording timer
        LaunchedEffect(isRecording) {
            if (isRecording) {
                while (isRecording) {
                    delay(1000)
                    recordingTime++
                }
            } else {
                recordingTime = 0
            }
        }

        // Voice recording and transcribing functions
        suspend fun startRecording() {
            val success = audioRecorder.startRecording()
            if (success) {
                isRecording = true
            } else {
                val errorMessage = Message(
                    id = System.currentTimeMillis().toString(),
                    content = "Не удалось начать запись. Проверьте доступ к микрофону.",
                    isUser = false
                )
                messages = messages + errorMessage
            }
        }

        suspend fun stopRecordingAndTranscribe() {
            try {
                isRecording = false
                isLoading = true

                println("Stopping recording and starting transcription...")

                // Останавливаем запись и получаем аудиоданные в base64
                val audioDataBase64 = audioRecorder.stopRecording()

                if (audioDataBase64 != null) {
                    println("Audio recorded successfully, sending for transcription...")

                    // Отправка на транскрибацию
                    val transcribedText = serverClient.transcribeAudio(audioDataBase64)
                    println("Transcription result: '$transcribedText'")

                    if (transcribedText.isNotBlank() &&
                        !transcribedText.lowercase().contains("error") &&
                        !transcribedText.lowercase().contains("failed") &&
                        transcribedText.length > 1) {

                        val userMessage = Message(
                            id = System.currentTimeMillis().toString(),
                            content = "🎤 $transcribedText",
                            isUser = true
                        )
                        messages = messages + userMessage

                        // Отправка транскрибированного текста в модель
                        println("Sending transcribed text to LLM model...")
                        val response = serverClient.sendMessage(transcribedText, selectedMode)
                        val botMessage = Message(
                            id = (System.currentTimeMillis() + 1).toString(),
                            content = response,
                            isUser = false
                        )
                        messages = messages + botMessage
                    } else {
                        val errorMessage = Message(
                            id = (System.currentTimeMillis() + 1).toString(),
                            content = "Не удалось распознать речь. Попробуйте говорить более четко и громко.\nОтвет от модели: $transcribedText",
                            isUser = false
                        )
                        messages = messages + errorMessage
                    }
                } else {
                    val errorMessage = Message(
                        id = (System.currentTimeMillis() + 1).toString(),
                        content = "Ошибка при записи аудио. Убедитесь, что микрофон работает и есть разрешение на доступ.",
                        isUser = false
                    )
                    messages = messages + errorMessage
                }
            } catch (e: Exception) {
                println("Error in stopRecordingAndTranscribe: ${e.message}")
                e.printStackTrace()
                val errorMessage = Message(
                    id = (System.currentTimeMillis() + 1).toString(),
                    content = "Ошибка при распознавании речи: ${e.message}\nПроверьте, что Ollama сервер запущен и модель /dimavz/whisper-tiny доступна.",
                    isUser = false
                )
                messages = messages + errorMessage
            } finally {
                isLoading = false
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp)
        ) {
            // Messages list
            LazyColumn(
                modifier = Modifier.weight(1f),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { message ->
                    MessageBubble(
                        message = message,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isLoading) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                        }
                    }
                }

                if (isRecording) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.error,
                                    strokeWidth = 3.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Идет запись... ${recordingTime}s",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mode selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Режим:", modifier = Modifier.padding(end = 8.dp))
                var expanded by remember { mutableStateOf(false) }

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = when (selectedMode) {
                            "creative" -> "Творческий"
                            "precise" -> "Точный"
                            "code" -> "Код"
                            "fast" -> "Быстрый"
                            "analysis" -> "Анализ"
                            "qa" -> "Q&A"
                            "personal" -> "Личный"
                            "warhammer" -> "Ваха"
                            else -> "Творческий"
                        },
                        onValueChange = { },
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        listOf(
                            "creative" to "Творческий",
                            "precise" to "Точный",
                            "code" to "Код",
                            "fast" to "Быстрый",
                            "analysis" to "Анализ",
                            "qa" to "Q&A",
                            "personal" to "Личный",
                            "warhammer" to "Ваха"
                        ).forEach { (mode, name) ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    selectedMode = mode
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Input field and send button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Введите сообщение...") },
                    enabled = !isLoading && !isRecording,
                    maxLines = 3
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Microphone button
                IconButton(
                    onClick = {
                        if (!isRecording && !isLoading) {
                            coroutineScope.launch {
                                startRecording()
                            }
                        } else if (isRecording) {
                            coroutineScope.launch {
                                stopRecordingAndTranscribe()
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                ) {
                    Text(
                        text = if (isRecording) "S" else "R",
                        color = if (isRecording) Color.Red else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Button(
                    onClick = {
                        if (inputText.isNotBlank() && !isLoading) {
                            val userMessage = Message(
                                id = System.currentTimeMillis().toString(),
                                content = inputText.trim(),
                                isUser = true
                            )

                            messages = messages + userMessage
                            val messageToSend = inputText.trim()
                            inputText = ""
                            isLoading = true

                            coroutineScope.launch {
                                try {
                                    val response = serverClient.sendMessage(messageToSend, selectedMode)
                                    val botMessage = Message(
                                        id = (System.currentTimeMillis() + 1).toString(),
                                        content = response,
                                        isUser = false
                                    )
                                    messages = messages + botMessage
                                } catch (e: Exception) {
                                    val errorMessage = Message(
                                        id = (System.currentTimeMillis() + 1).toString(),
                                        content = "Ошибка подключения к серверу: ${e.message}",
                                        isUser = false
                                    )
                                    messages = messages + errorMessage
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    },
                    enabled = inputText.isNotBlank() && !isLoading && !isRecording,
                    modifier = Modifier.height(IntrinsicSize.Max)
                ) {
                    Text("Отправить")
                }
            }
        }
    }
}

@Composable
fun MessageBubble(
    message: Message,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier.widthIn(max = 300.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (message.isUser)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(
                text = message.content,
                modifier = Modifier.padding(12.dp),
                fontSize = 16.sp
            )
        }
    }
}