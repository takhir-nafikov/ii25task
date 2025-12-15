package org.ufku.ii25task

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.ufku.ii25task.model.Message

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview
fun App() {
    MaterialTheme {
        val serverClient = remember { ServerClient() }
        val coroutineScope = rememberCoroutineScope()

        var messages by remember { mutableStateOf(listOf<Message>()) }
        var inputText by remember { mutableStateOf("") }
        var isLoading by remember { mutableStateOf(false) }
        var selectedMode by remember { mutableStateOf("creative") }
        val listState = rememberLazyListState()

        LaunchedEffect(messages.size) {
            if (messages.isNotEmpty()) {
                listState.animateScrollToItem(messages.size - 1)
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
                            "personal" to "Личный"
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
                    enabled = !isLoading,
                    maxLines = 3
                )

                Spacer(modifier = Modifier.width(8.dp))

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
                    enabled = inputText.isNotBlank() && !isLoading,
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