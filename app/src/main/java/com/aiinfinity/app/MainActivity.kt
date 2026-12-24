package com.aiinfinity.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Ink = Color(0xFF090D18)
private val Panel = Color(0xFF151C2D)
private val Accent = Color(0xFF7C5CFC)
private data class ChatLine(val role: String, val text: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Ink, surface = Panel)) { InfinityApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InfinityApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("ai_infinity", 0) }
    var provider by remember { mutableStateOf(prefs.getString("provider", "OpenAI") ?: "OpenAI") }
    var openSettings by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(loadMessages(prefs)) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    if (openSettings) {
        SettingsDialog(prefs) { openSettings = false }
    }

    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF10172B), Color(0xFF080B14), Color(0xFF17102C))))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("AI INFINITY", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Seu espaço de inteligência artificial", color = Color.LightGray, fontSize = 11.sp)
            }
            TextButton(onClick = { messages = listOf(ChatLine("assistant", "Nova conversa iniciada. Como posso ajudar?")); error = "" }) { Text("Nova conversa", color = Color(0xFFC8BDFE), fontSize = 11.sp) }\n            IconButton(onClick = { openSettings = true }) { Icon(Icons.Default.Settings, "Configurações", tint = Color.White) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("OpenAI", "Claude", "Gemini").forEach { name ->
                FilterChip(selected = provider == name, onClick = { provider = name; prefs.edit().putString("provider", name).apply(); error = "" }, label = { Text(name) })
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), state = listState, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 14.dp)) {
            items(messages) { msg ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (msg.role == "user") Alignment.End else Alignment.Start) {
                    Text(if (msg.role == "user") "VOCÊ" else provider.uppercase(), color = Color(0xFFAAA5C8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Surface(color = if (msg.role == "user") Accent else Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.widthIn(max = 310.dp).animateContentSize()) {
                        Text(msg.text, color = Color.White, modifier = Modifier.padding(12.dp), fontSize = 14.sp)
                    }
                }
            }
            item { AnimatedVisibility(visible = busy, enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) { Text("✦ A IA está respondendo…", color = Color(0xFFC8BDFE), modifier = Modifier.padding(8.dp)) } }
        }
        AnimatedVisibility(visible = error.isNotBlank(), enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) { Text(error, color = Color(0xFFFF8A8A), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.weight(1f), placeholder = { Text("Pergunte qualquer coisa…") }, maxLines = 4, shape = RoundedCornerShape(18.dp))
            Button(onClick = {
                val text = prompt.trim()
                if (text.isNotEmpty() && !busy) {
                    val keyName = when(provider) { "Claude" -> "key_claude"; "Gemini" -> "key_gemini"; else -> "key_openai" }
                    val key = prefs.getString(keyName, "").orEmpty()
                    if (key.isBlank()) { error = "Adicione sua chave de API nas configurações."; openSettings = true }
                    else {
                        messages = messages + ChatLine("user", text)
                        prompt = ""; error = ""; busy = true
                        scope.launch {
                            try {
                                val answer = withContext(Dispatchers.IO) { askProvider(provider, key, messages.filter { it.role == "user" || it.role == "assistant" }) }
                                messages = messages + ChatLine("assistant", answer)
                            } catch (e: Exception) {
                                error = e.message ?: "Não foi possível conectar à IA."
                            } finally { busy = false }
                        }
                    }
                }
            }, enabled = !busy && prompt.isNotBlank(), modifier = Modifier.height(56.dp), shape = RoundedCornerShape(18.dp)) { Text("Enviar") }
        }
        Text("As chaves ficam neste aparelho. Limites e custos da API continuam valendo.", color = Color.Gray, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp))
    }
    LaunchedEffect(messages) { saveMessages(prefs, messages) }\n    LaunchedEffect(messages.size, busy) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1) }
}

@Composable
private fun SettingsDialog(prefs: android.content.SharedPreferences, close: () -> Unit) {
    var openai by remember { mutableStateOf(prefs.getString("key_openai", "").orEmpty()) }
    var claude by remember { mutableStateOf(prefs.getString("key_claude", "").orEmpty()) }
    var gemini by remember { mutableStateOf(prefs.getString("key_gemini", "").orEmpty()) }
    AlertDialog(onDismissRequest = close, title = { Text("Configurar provedores") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Cole suas próprias chaves de API. Nunca compartilhe essas chaves.", fontSize = 12.sp)
            OutlinedTextField(openai, { openai = it }, label = { Text("OpenAI API key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
            OutlinedTextField(claude, { claude = it }, label = { Text("Anthropic API key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
            OutlinedTextField(gemini, { gemini = it }, label = { Text("Gemini API key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
        }
    }, confirmButton = { TextButton(onClick = {
        prefs.edit().putString("key_openai", openai.trim()).putString("key_claude", claude.trim()).putString("key_gemini", gemini.trim()).apply()
        close()
    }) { Text("Salvar") } }, dismissButton = { TextButton(onClick = close) { Text("Fechar") } })
}


private fun loadMessages(prefs: android.content.SharedPreferences): List<ChatLine> {
    val raw = prefs.getString("chat_history", null)
        ?: return listOf(ChatLine("assistant", "Olá! Eu sou o AI INFINITY. Escolha uma IA e configure sua chave de API em ⚙."))
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            ChatLine(item.getString("role"), item.getString("text"))
        }.ifEmpty { listOf(ChatLine("assistant", "Olá! Como posso ajudar?")) }
    } catch (_: Exception) {
        listOf(ChatLine("assistant", "Olá! O histórico anterior não pôde ser lido. Vamos começar uma nova conversa."))
    }
}

private fun saveMessages(prefs: android.content.SharedPreferences, messages: List<ChatLine>) {
    val array = JSONArray()
    messages.forEach { line ->
        array.put(JSONObject().put("role", line.role).put("text", line.text))
    }
    prefs.edit().putString("chat_history", array.toString()).apply()
}

private fun askProvider(provider: String, key: String, history: List<ChatLine>): String {
    return when (provider) {
        "Claude" -> {
            val body = JSONObject().put("model", "claude-3-5-haiku-latest").put("max_tokens", 1200)
                .put("messages", JSONArray().apply { history.forEach { put(JSONObject().put("role", it.role).put("content", it.text)) } })
            val response = request("https://api.anthropic.com/v1/messages", key, body, mapOf("anthropic-version" to "2023-06-01"))
            response.getJSONArray("content").getJSONObject(0).getString("text")
        }
        "Gemini" -> {
            val body = JSONObject().put("contents", JSONArray().apply {
                history.forEach { put(JSONObject().put("role", if (it.role == "assistant") "model" else "user").put("parts", JSONArray().put(JSONObject().put("text", it.text)))) }
            })
            val response = request("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$key", "", body)
            response.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
        }
        else -> {
            val body = JSONObject().put("model", "gpt-4o-mini").put("messages", JSONArray().apply {
                history.forEach { put(JSONObject().put("role", it.role).put("content", it.text)) }
            })
            request("https://api.openai.com/v1/chat/completions", key, body).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        }
    }
}

private fun request(endpoint: String, key: String, body: JSONObject, extra: Map<String, String> = emptyMap()): JSONObject {
    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"; connectTimeout = 30000; readTimeout = 60000; doOutput = true
        setRequestProperty("Content-Type", "application/json")
        if (key.isNotBlank()) setRequestProperty("Authorization", "Bearer $key")
        extra.forEach { (k, v) -> setRequestProperty(k, v) }
    }
    return try {
        connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val raw = stream.bufferedReader().use { it.readText() }
        if (connection.responseCode !in 200..299) {
            val detail = try { JSONObject(raw).optJSONObject("error")?.optString("message") ?: raw } catch (_: Exception) { raw }
            throw IllegalStateException("Erro da API (${connection.responseCode}): $detail")
        }
        JSONObject(raw)
    } finally { connection.disconnect() }
}
