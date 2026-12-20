package com.west.nexocontroles

enum class DeviceAction { TURN_ON, TURN_OFF, SET_BRIGHTNESS, QUERY_STATUS, TURN_OFF_ALL, ADD_DEVICE, UNKNOWN }

data class VoiceIntent(
    val action: DeviceAction,
    val room: String? = null,
    val deviceType: String? = null,
    val brightnessPercent: Int? = null,
    val originalText: String
)

object VoiceIntentParser {
    private val roomNames = listOf(
        "comedor", "cocina", "dormitorio", "habitación", "habitacion",
        "living", "salón", "salon", "baño", "bano", "pasillo", "patio"
    )

    fun parse(raw: String): VoiceIntent {
        val text = raw.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}% ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val room = roomNames.firstOrNull { text.contains(it) }
        val device = when {
            text.contains("luz") || text.contains("luces") || text.contains("lámpara") || text.contains("lampara") -> "light"
            text.contains("enchufe") || text.contains("toma") -> "plug"
            text.contains("persiana") || text.contains("cortina") -> "blind"
            else -> null
        }

        val action = when {
            text.contains("apagá todo") || text.contains("apaga todo") || text.contains("apagá todas") || text.contains("apaga todas") ->
                DeviceAction.TURN_OFF_ALL
            text.startsWith("agregá") || text.startsWith("agrega") || text.startsWith("añadí") || text.startsWith("anadi") ->
                DeviceAction.ADD_DEVICE
            text.contains("qué") && (text.contains("prendid") || text.contains("encendid") || text.contains("estado")) ->
                DeviceAction.QUERY_STATUS
            text.contains("más luz") || text.contains("mas luz") || text.contains("brillo") -> {
                DeviceAction.SET_BRIGHTNESS
            }
            text.contains("encend") || text.contains("prend") || text.contains("activá") || text.contains("activa") ->
                DeviceAction.TURN_ON
            text.contains("apag") || text.contains("desactivá") || text.contains("desactiva") ->
                DeviceAction.TURN_OFF
            else -> DeviceAction.UNKNOWN
        }

        val percent = Regex("(\\d{1,3})\\s*%?").find(text)?.groupValues?.get(1)?.toIntOrNull()
            ?.coerceIn(0, 100)

        return VoiceIntent(
            action = action,
            room = room,
            deviceType = device,
            brightnessPercent = percent,
            originalText = raw
        )
    }
}
