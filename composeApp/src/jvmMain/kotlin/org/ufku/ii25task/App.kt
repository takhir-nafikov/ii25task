package org.ufku.ii25task

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
@Preview
fun App() {
    MaterialTheme {
        val ollama = remember { Ollama() }

        var text by remember { mutableStateOf("Жду ответ") }

        LaunchedEffect(Unit) {
            text = ollama.callLlama31("Какая погода в Токио обычно зимой")
        }
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            Text(
                text = text,
                modifier = Modifier.align(Alignment.Center),
                fontSize = 34.sp
            )
        }
    }
}