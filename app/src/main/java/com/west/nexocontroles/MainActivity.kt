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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    var response by remember { mutableStateOf("Estoy listo. Todavía no hay módulos vinculados a este hogar.") }
    var listening by remember { mutableStateOf(false) }
    var speechError by remember { mutableStateOf<String?>(null) }

    val recognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(recognizer) {
        if (recognizer != null) {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    listening = true
                    speechError = null
                }
                override fun onBeginningOfSpeech() { listening = true }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { listening = false }
                override fun onError(error: Int) {
                    listening = false
                    speechError = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No llegué a escucharte. Probá otra vez."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta permiso para usar el micrófono."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "El servicio de reconocimiento no está disponible. Revisá la conexión."
                        else -> "No pude procesar el audio. Intentá nuevamente."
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
        }
        onDispose {
            recognizer?.cancel()
            recognizer?.destroy()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (recognizer == null) {
                speechError = "Este dispositivo no tiene un servicio de reconocimiento de voz disponible."
            } else {
                val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-AR")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-AR")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }
                speechError = null
                heardText = ""
                try {
                    recognizer.startListening(speechIntent)
                } catch (_: Exception) {
                    listening = false
                    speechError = "No pude iniciar el micrófono. Intentá nuevamente."
                }
            }
        } else {
            speechError = "Necesito permiso de micrófono para escuchar tu pedido."
        }
    }

    val background = Color(0xFF07111D)
    val panel = Color(0xFF102235)
    val cyan = Color(0xFF35E6FF)
    val muted = Color(0xFF9AB8C8)

    fun submitTextCommand() {
        val typed = commandText.trim()
        if (typed.isNotEmpty()) {
            heardText = typed
            response = explainIntent(VoiceIntentParser.parse(typed))
            speechError = null
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("NEXO", color = cyan, fontSize = 30.sp, fontWeight = FontWeight.Black)
                        Text("CONTROLES  /  SMART HOME", color = muted, fontSize = 11.sp, letterSpacing = 2.sp)
                    }
                    Text("LOCAL", color = Color(0xFF55FFB0), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Column(
                    modifier = Modifier.fillMaxWidth().background(panel, RoundedCornerShape(20.dp)).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("CENTRO DE CONTROL", color = muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    Text("Mi hogar", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("0 módulos vinculados", color = cyan, fontSize = 14.sp)
                    Text("Cuando agregues dispositivos compatibles, aparecerán aquí con su estado real.", color = muted, fontSize = 13.sp)
                }

                Column(
                    modifier = Modifier.fillMaxWidth().background(panel, RoundedCornerShape(20.dp)).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("COMANDOS PARA NEXO", color = cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Podés escribir o hablar. NEXO interpreta ambas formas.", color = Color.White, fontSize = 16.sp)

                    OutlinedTextField(
                        value = commandText,
                        onValueChange = { commandText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Ej.: Encendé la luz del comedor", color = muted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitTextCommand() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = cyan,
                            unfocusedBorderColor = muted,
                            cursorColor = cyan
                        )
                    )
                    Button(
                        onClick = { submitTextCommand() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7890), contentColor = Color.White)
                    ) {
                        Text("ENVIAR COMANDO", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (listening) Color(0xFF55FFB0) else cyan,
                            contentColor = background
                        )
                    ) {
                        Text(if (listening) "●  ESCUCHANDO..." else "🎙  HABLAR CON NEXO", fontWeight = FontWeight.Black)
                    }
                    if (heardText.isNotBlank()) {
                        Text("COMANDO RECIBIDO", color = muted, fontSize = 10.sp, letterSpacing = 1.sp)
                        Text("“$heardText”", color = Color.White, fontSize = 15.sp)
                    }
                    if (speechError != null) {
                        Text(speechError.orEmpty(), color = Color(0xFFFFB36B), fontSize = 13.sp)
                    }
                    Text(response, color = muted, fontSize = 14.sp)
                }

                Spacer(modifier = Modifier.weight(1f))
                Text("CADA HOGAR, SU PROPIO SISTEMA", color = muted, fontSize = 10.sp, letterSpacing = 1.4.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

private fun explainIntent(intent: VoiceIntent): String {
    if (intent.originalText.isBlank()) return "No llegué a escuchar el pedido. Probá otra vez."
    if (intent.action == DeviceAction.UNKNOWN) return "Te recibí: todavía necesito identificar esa acción. Probá con encender, apagar, consultar o agregar."
    if (intent.action == DeviceAction.ADD_DEVICE) return "Entendido. El asistente de vinculación de módulos estará disponible cuando incorporemos los adaptadores compatibles."
    if (intent.action == DeviceAction.QUERY_STATUS) return "Todavía no hay luces ni dispositivos vinculados para consultar."
    if (intent.action == DeviceAction.TURN_OFF_ALL) return "Entendido. No hay dispositivos vinculados; no se envió ninguna orden."
    val room = intent.room?.let { " del $it" }.orEmpty()
    val device = when (intent.deviceType) {
        "light" -> "luz"
        "plug" -> "enchufe"
        "blind" -> "persiana"
        else -> "dispositivo"
    }
    return when (intent.action) {
        DeviceAction.TURN_ON -> "Entendido: querés encender la $device$room. Todavía no hay un módulo vinculado, así que no se ejecutó ninguna acción."
        DeviceAction.TURN_OFF -> "Entendido: querés apagar la $device$room. Todavía no hay un módulo vinculado, así que no se ejecutó ninguna acción."
        DeviceAction.SET_BRIGHTNESS -> "Entendido: querés ajustar la intensidad. Para hacerlo necesitaremos una luz y un módulo regulable compatibles."
        else -> "Pedido recibido. Todavía no hay dispositivos vinculados."
    }
}
