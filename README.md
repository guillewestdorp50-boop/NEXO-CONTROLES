# NEXO CONTROLES

Aplicación Android independiente para controlar los dispositivos inteligentes de cada hogar.

## Principios del proyecto

- Independiente del proyecto NEXO original: no reutiliza su núcleo, servidores, memoria ni servicios.
- Cada hogar mantiene sus propios dispositivos, credenciales, habitaciones y estados.
- Conectividad prevista: Wi-Fi y Zigbee mediante gateways/coordinadores compatibles.
- Control previsto: voz en español y controles visuales.
- Estado real: la interfaz nunca declara ejecutada una acción si un dispositivo no confirmó el cambio.
- Seguridad: integración local prioritaria, credenciales aisladas por hogar y sin exponer puertos de control a Internet.

## Estado actual — versión 2.1.0

La app incorpora interpretación más flexible de expresiones cotidianas en español, reconocimiento de saludos combinados con pedidos y una identidad visual propia en el ícono de Android. La interpretación sigue siendo local y basada en patrones; no equivale a comprensión ilimitada ni a un modelo conversacional conectado. No controla hardware hasta integrar y verificar los módulos físicos.

## Estado inicial

Esta primera base implementa la aplicación Android nativa y el reconocimiento de intenciones por voz. Todavía no controla hardware: no se deben mostrar dispositivos ficticios ni confirmar acciones físicas. Las integraciones Wi-Fi/Zigbee se incorporarán mediante adaptadores compatibles y verificables.

## Requisitos de desarrollo

- Android Studio
- JDK 17
- Android SDK 35

## Compilación

Abrir el proyecto en Android Studio o ejecutar:

```bash
gradle assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Seguridad del repositorio público

No subir claves, tokens, contraseñas Wi-Fi, direcciones privadas, datos personales ni credenciales de dispositivos. Usar secretos de GitHub Actions para cualquier credencial de CI.


## Automatización

Cada push a `main` ejecuta una compilación Android de depuración mediante GitHub Actions y publica el APK como artefacto descargable cuando la compilación termina correctamente.
