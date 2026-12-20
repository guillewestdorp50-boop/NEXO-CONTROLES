package com.west.nexocontroles

import java.text.Normalizer

enum class DeviceAction { TURN_ON, TURN_OFF, SET_BRIGHTNESS, QUERY_STATUS, TURN_OFF_ALL, ADD_DEVICE, UNKNOWN }

data class VoiceIntent(
    val action: DeviceAction,
    val room: String? = null,
    val deviceType: String? = null,
    val brightnessPercent: Int? = null,
    val originalText: String,
    val includesGreeting: Boolean = false,
    val greetingOnly: Boolean = false
)

object VoiceIntentParser {
    private val roomAliases = linkedMapOf(
        "dormitorio" to listOf("dormitorio", "habitacion", "cuarto", "pieza"),
        "comedor" to listOf("comedor"),
        "cocina" to listOf("cocina"),
        "living" to listOf("living", "sala", "estar"),
        "bano" to listOf("bano", "sanitario"),
        "pasillo" to listOf("pasillo", "hall", "corredor"),
        "patio" to listOf("patio", "jardin", "terraza", "balcon")
    )

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^\\p{L}\\p{N}% ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun parse(raw: String): VoiceIntent {
        val text = normalize(raw)
        val greeting = Regex("\\b(hola|buen dia|buenos dias|buenas tardes|buenas noches|que tal|como estas|como andas)\\b").containsMatchIn(text)
        val withoutWakeWord = text.replace(Regex("\\bnexo\\b"), " ")
        val intentText = withoutWakeWord
            .replace(Regex("\\b(por favor|porfa|si podes|si puedes|cuando puedas|gracias|che)\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val room = roomAliases.entries.firstNotNullOfOrNull { (canonical, aliases) ->
            if (aliases.any { Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(intentText) }) canonical else null
        }

        val device = when {
            Regex("\\b(luz|luces|lampara|lamparas|iluminacion|foco|focos|bombilla|bombillas)\\b").containsMatchIn(intentText) -> "light"
            Regex("\\b(enchufe|enchufes|toma|tomacorriente)\\b").containsMatchIn(intentText) -> "plug"
            Regex("\\b(persiana|persianas|cortina|cortinas)\\b").containsMatchIn(intentText) -> "blind"
            else -> null
        }

        val action = when {
            Regex("\\b(apaga todo|apagar todo|apaga todas|apagar todas|desconecta todo|desconectar todo)\\b").containsMatchIn(intentText) ->
                DeviceAction.TURN_OFF_ALL
            Regex("\\b(agrega|agregar|anade|anadir|incorpora|incorporar|vincula|vincular|sum(a|ar))\\b").containsMatchIn(intentText) ->
                DeviceAction.ADD_DEVICE
            Regex("\\b(que|cual|cuales|como)\\b.*\\b(estado|prendida|prendido|encendida|encendido|funciona|conectada|conectado)\\b|\\b(esta|estan)\\b.*\\b(prendida|prendido|encendida|encendido)\\b").containsMatchIn(intentText) ->
                DeviceAction.QUERY_STATUS
            Regex("\\b(brillo|intensidad|mas luz|menos luz|un poco mas|un poco menos|al maximo|a media luz)\\b").containsMatchIn(intentText) ->
                DeviceAction.SET_BRIGHTNESS
            Regex("\\b(encende|encender|prende|prender|ilumina|iluminar|activa|activar|conecta|conectar|enciende|enciendan|prendan)\\b").containsMatchIn(intentText) ||
                (device == "light" && Regex("\\b(quiero|necesito|dame|da|pone|pon|dejame)\\b").containsMatchIn(intentText)) ->
                DeviceAction.TURN_ON
            Regex("\\b(apaga|apagar|desactiva|desactivar|desconecta|desconectar|corta|cortar|quita|quitar)\\b").containsMatchIn(intentText) ||
                (device != null && Regex("\\b(no quiero|saca|sacar)\\b").containsMatchIn(intentText)) ->
                DeviceAction.TURN_OFF
            else -> DeviceAction.UNKNOWN
        }

        val percent = Regex("\\b(\\d{1,3})\\s*%?").find(intentText)?.groupValues?.get(1)?.toIntOrNull()
            ?.coerceIn(0, 100)

        return VoiceIntent(
            action = action,
            room = room,
            deviceType = device,
            brightnessPercent = percent,
            originalText = raw,
            includesGreeting = greeting,
            greetingOnly = greeting && action == DeviceAction.UNKNOWN && device == null
        )
    }
}
