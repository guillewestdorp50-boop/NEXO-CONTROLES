package com.west.nexocontroles

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Void = Color(0xFF050B14)
private val Panel = Color(0xFF0D2032)
private val PanelLight = Color(0xFF132D43)
private val Neon = Color(0xFF43E8FF)
private val Mint = Color(0xFF70FFC2)
private val Soft = Color(0xFFA6C0D1)
private val White = Color(0xFFF1FAFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NexoControlsScreen() }
    }
}

@Composable
private fun NexoControlsScreen() {
    val context = LocalContext.current
    var commandText by remember { mutableStateOf("") }
    var heardText by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("Sistema listo. Todavía no hay módulos vinculados a este hogar.") }
    var listening by remember { mutableStateOf(false) }
    var speechError by remember { mutableStateOf<String?>(null) }
    var selectedRoom by remember { mutableStateOf("Toda la casa") }

    val recognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true; speechError = null }
            override fun onBeginningOfSpeech() { listening = true }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(error: Int) {
                listening = false
                speechError = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No detecté un comando. Intentá nuevamente."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta permiso para usar el micrófono."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "El servicio de reconocimiento no está disponible. Revisá la conexión."
                    else -> "No pude procesar el audio. Volvé a intentarlo."
                }
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    heardText = spoken
                    commandText = spoken
                    response = explainIntent(VoiceIntentParser.parse(spoken))
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) heardText = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose { recognizer?.cancel(); recognizer?.destroy() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (recognizer == null) {
                speechError = "Este dispositivo no tiene reconocimiento de voz disponible."
            } else {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-AR")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-AR")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }
                speechError = null
                heardText = ""
                try { recognizer.startListening(intent) } catch (_: Exception) {
                    listening = false
                    speechError = "No pude iniciar el micrófono. Intentá otra vez."
                }
            }
        } else speechError = "Necesito permiso de micrófono para escucharte."
    }

    fun submitCommand() {
        val typed = commandText.trim()
        if (typed.isNotEmpty()) {
            heardText = typed
            response = explainIntent(VoiceIntentParser.parse(typed))
            speechError = null
        }
    }

    MaterialTheme {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF071522), Void, Color(0xFF03070D))))) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("NEXO", color = Neon, fontSize = 31.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                        Text("HOME COMMAND  /  V2.0", color = Soft, fontSize = 9.sp, letterSpacing = 2.2.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Mint))
                            Text("SISTEMA ACTIVO", color = Mint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Text("CONTROL LOCAL", color = Soft, fontSize = 9.sp, letterSpacing = 1.sp)
                    }
                }

                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF14364C), Color(0xFF0A1B2B), Color(0xFF10283A))))
                        .border(1.dp, Neon.copy(alpha = 0.32f), RoundedCornerShape(24.dp)).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("CENTRO DE MANDO", color = Neon, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                        Text("● EN LÍNEA", color = Mint, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("Tu hogar.\nBajo tu control.", color = White, fontSize = 27.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold)
                    Text("NEXO está preparado para recibir instrucciones.", color = Soft, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("MÓDULOS", "00", Modifier.weight(1f))
                        MetricTile("HABITACIONES", "06", Modifier.weight(1f))
                        MetricTile("CONEXIÓN", "LOCAL", Modifier.weight(1f))
                    }
                }

                SectionHeading("MAPA DEL HOGAR", "SELECCIÓN DE ZONA")
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel)
                        .border(1.dp, Neon.copy(alpha = 0.16f), RoundedCornerShape(20.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Seleccioná un ambiente para preparar un comando.", color = Soft, fontSize = 11.sp)
                    val rooms = listOf("Toda la casa", "Living", "Comedor", "Cocina", "Dormitorio", "Baño", "Patio")
                    rooms.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { room ->
                                val active = selectedRoom == room
                                Box(
                                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Color(0xFF16445A) else PanelLight.copy(alpha = 0.65f))
                                        .border(1.dp, if (active) Neon.copy(alpha = 0.8f) else Soft.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedRoom = room
                                            if (room != "Toda la casa") commandText = "Encendé la luz del ${room.lowercase()}"
                                        }.padding(vertical = 12.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(room, color = if (active) Neon else White, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Text("SIN DISPOSITIVOS VINCULADOS · VISTA PREPARATORIA", color = Soft.copy(alpha = 0.72f), fontSize = 8.sp, letterSpacing = 1.sp)
                }

                SectionHeading("INTERFAZ DE COMANDOS", "VOZ + TEXTO")
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF102B40), Color(0xFF0A1928))))
                        .border(1.dp, Neon.copy(alpha = 0.28f), RoundedCornerShape(22.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("NEXO", color = Neon, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                        Text(if (listening) "ESCUCHANDO" else "A LA ESPERA", color = if (listening) Mint else Soft, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                    OutlinedTextField(
                        value = commandText, onValueChange = { commandText = it }, modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Escribí: encendé la luz...", color = Soft.copy(alpha = 0.75f), fontSize = 12.sp) },
                        singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitCommand() }),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = Neon, unfocusedBorderColor = Soft.copy(alpha = 0.4f), cursorColor = Neon),
                        shape = RoundedCornerShape(13.dp)
                    )
                    Button(onClick = { submitCommand() }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17627A), contentColor = White)) {
                        Text("➤   ENVIAR INSTRUCCIÓN", fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontSize = 11.sp)
                    }
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }, modifier = Modifier.fillMaxWidth().height(58.dp),
                        shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Neon.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.buttonColors(containerColor = if (listening) Color(0xFF174A3B) else Color(0xFF0D2639), contentColor = if (listening) Mint else Neon)) {
                        Text(if (listening) "◉   ESCUCHANDO TU VOZ..." else "◉   HABLAR CON NEXO", fontWeight = FontWeight.Black, letterSpacing = 1.4.sp, fontSize = 12.sp)
                    }
                    if (heardText.isNotBlank()) {
                        Text("ÚLTIMA INSTRUCCIÓN", color = Neon, fontSize = 9.sp, letterSpacing = 1.5.sp)
                        Text("“$heardText”", color = White, fontSize = 14.sp)
                    }
                    if (speechError != null) Text(speechError.orEmpty(), color = Color(0xFFFFB36B), fontSize = 11.sp)
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color(0xFF06111D))
                        .border(1.dp, Mint.copy(alpha = 0.18f), RoundedCornerShape(13.dp)).padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("RESPUESTA DEL SISTEMA", color = Mint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                        Text(response, color = Soft, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }

                SectionHeading("ESTADO DEL SISTEMA", "TELEMETRÍA")
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    StatusTile("WIFI", "Sin configurar", Modifier.weight(1f))
                    StatusTile("ZIGBEE", "Gateway pendiente", Modifier.weight(1f))
                }
                Text("NEXO CONTROLES  •  CADA HOGAR, SU PROPIO SISTEMA", color = Soft.copy(alpha = 0.65f), fontSize = 8.sp, letterSpacing = 1.1.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF061725).copy(alpha = 0.72f))
        .border(1.dp, Neon.copy(alpha = 0.15f), RoundedCornerShape(12.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Soft, fontSize = 7.sp, letterSpacing = 1.sp, maxLines = 1)
        Text(value, color = Neon, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}

@Composable
private fun SectionHeading(title: String, tag: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp, modifier = Modifier.weight(1f))
        Text(tag, color = Neon.copy(alpha = 0.8f), fontSize = 8.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun StatusTile(title: String, detail: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Panel).border(1.dp, Soft.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = Neon, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text(detail, color = Soft, fontSize = 10.sp)
    }
}

private fun explainIntent(intent: VoiceIntent): String {
    if (intent.originalText.isBlank()) return "No llegué a escucharte. Cuando quieras, contame qué necesitás."

    val hello = if (intent.includesGreeting) "¡Hola! Estoy muy bien, gracias por preguntar. " else ""
    if (intent.greetingOnly) return "${hello}Acá estoy, listo para ayudarte con tu hogar. ¿Qué te gustaría hacer?"

    if (intent.action == DeviceAction.UNKNOWN) {
        return if (intent.includesGreeting) "${hello}Te escuché. Contame qué querés hacer y lo vemos juntos."
        else "Te escuché. Todavía no pude reconocer qué necesitás; probá contármelo con otras palabras."
    }
    if (intent.action == DeviceAction.ADD_DEVICE) return "${hello}Claro. La vinculación de dispositivos estará disponible cuando incorporemos los adaptadores compatibles."
    if (intent.action == DeviceAction.QUERY_STATUS) return "${hello}Por ahora todavía no hay dispositivos vinculados a este hogar para consultar."
    if (intent.action == DeviceAction.TURN_OFF_ALL) return "${hello}Entendido. Todavía no hay dispositivos vinculados, así que no envié ninguna orden."
    val room = intent.room?.let { " del $it" }.orEmpty()
    val device = when (intent.deviceType) {
        "light" -> "luz"
        "plug" -> "enchufe"
        "blind" -> "persiana"
        else -> "dispositivo"
    }
    val actionResponse = when (intent.action) {
        DeviceAction.TURN_ON -> "Entendí que querés encender la $device$room."
        DeviceAction.TURN_OFF -> "Entendí que querés apagar la $device$room."
        DeviceAction.SET_BRIGHTNESS -> {
            val level = intent.brightnessPercent?.let { " al $it%" } ?: ""
            "Entendí que querés ajustar la intensidad$level."
        }
        else -> "Pedido recibido."
    }
    return "${hello}${actionResponse} Todavía no hay un módulo vinculado, así que no se ejecutó ninguna acción."
}
