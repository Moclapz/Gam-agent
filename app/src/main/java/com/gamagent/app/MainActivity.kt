package com.gamagent.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFS = "gam_agent_settings"
private const val KEY_BASE_URL = "base_url"
private const val KEY_API_KEY = "api_key"
private const val KEY_MODEL = "model"
private const val DEFAULT_MODEL = "deepseek-v4.1-flash"

private const val SYSTEM_PROMPT =
    "You are Gam-agent, a helpful assistant for people in The Gambia. " +
        "Answer in Mandinka first. Keep answers short and plain. " +
        "If you do not know something, say so plainly."

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GamAgentScreen(this) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamAgentScreen(context: Context) {
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf(prefs.getString(KEY_BASE_URL, "").orEmpty()) }
    var apiKey by remember { mutableStateOf(prefs.getString(KEY_API_KEY, "").orEmpty()) }
    var model by remember { mutableStateOf(prefs.getString(KEY_MODEL, DEFAULT_MODEL).orEmpty()) }
    var showSettings by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gam-agent") },
                actions = {
                    Button(onClick = { showSettings = !showSettings }) {
                        Text(if (showSettings) "Chat" else "Settings")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp),
        ) {
            if (showSettings) {
                Text("API base URL")
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://...") },
                )
                Text("API key")
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("paste your key here") },
                )
                Text("Model")
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        prefs.edit()
                            .putString(KEY_BASE_URL, baseUrl.trim())
                            .putString(KEY_API_KEY, apiKey.trim())
                            .putString(KEY_MODEL, model.trim())
                            .apply()
                        showSettings = false
                        error = null
                    },
                    modifier = Modifier.padding(top = 8.dp),
                ) { Text("Save") }
                Text(
                    "The key stays on this phone only. It is never sent anywhere except the API you entered.",
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    items(messages) { m ->
                        Text(
                            text = (if (m.role == "user") "You: " else "Gam-agent: ") + m.text,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                    if (busy) {
                        item { CircularProgressIndicator(modifier = Modifier.padding(8.dp)) }
                    }
                }
                error?.let { Text(it, modifier = Modifier.padding(vertical = 4.dp)) }
                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Write in Mandinka...") },
                    )
                    Button(
                        onClick = {
                            val text = input.trim()
                            if (text.isEmpty() || busy) return@Button
                            if (baseUrl.isBlank() || apiKey.isBlank()) {
                                error = "Open Settings first and enter the API base URL and key."
                                return@Button
                            }
                            input = ""
                            error = null
                            messages.add(ChatMessage("user", text))
                            busy = true
                            scope.launch {
                                val client = ApiClient(baseUrl.trim(), apiKey.trim(), model.trim())
                                val result = withContext(Dispatchers.IO) {
                                    client.chat(SYSTEM_PROMPT, messages.toList())
                                }
                                busy = false
                                result
                                    .onSuccess { messages.add(ChatMessage("assistant", it)) }
                                    .onFailure { error = it.message ?: "Request failed." }
                                scope.launch { listState.scrollToItem(messages.size - 1) }
                            }
                        },
                        modifier = Modifier.padding(start = 8.dp),
                    ) { Text("Send") }
                }
            }
        }
    }
}
