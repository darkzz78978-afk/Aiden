package com.darkai.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AIScreen() {
    var prompt by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf("DARK AI is ready.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "DARK AI",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = reply,
            style = MaterialTheme.typography.bodyLarge
        )
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Ask anything...") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                if (prompt.isNotBlank()) {
                    reply = "You asked: $prompt"
                    prompt = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Send")
        }
    }
}
