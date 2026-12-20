package com.west.nexocontroles

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NexoControlsScreen() }
    }
}

@Composable
private fun NexoControlsScreen() {
    var heardText by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("Estoy listo. Todavía no hay módulos vinculados a este hogar.") }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            heardText = spoken
            response = explainIntent(VoiceIntentParser.parse(spoken))
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-AR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Hablá con NEXO")
            }
            voiceLauncher.launch(speechIntent)
        } else {
            response = "Necesito permiso de micrófono para escuchar tu pedido. Podés habilitarlo en los permisos de la aplicación."
        }
    }

    val background = Color(0xFF07111D)
    val panel = Color(0xFF102235)
    val cyan = Color(0xFF35E6FF)
    val muted = Color(0xFF9AB8C8)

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
                    Text("HABLÁ CON NEXO", color = cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Decime qué necesitás hacer en tu hogar.", color = Color.White, fontSize = 17.sp)
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cyan, contentColor = background)
                    ) {
                        Text("🎙  HABLAR", fontWeight = FontWeight.Black)
                    }
                    if (heardText.isNotBlank()) {
                        Text("TE ESCUCHÉ", color = muted, fontSize = 10.sp, letterSpacing = 1.sp)
                        Text("“$heardText”", color = Color.White, fontSize = 15.sp)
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
    if (intent.action == DeviceAction.UNKNOWN) return "Te escuché, pero necesito que me lo digas de otra manera para identificar la acción."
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
