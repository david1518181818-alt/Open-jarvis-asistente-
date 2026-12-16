# OpenJarvis Android

Aplicación Android nativa en Kotlin para construir el asistente personal OpenJarvis.

## Primera versión
- Interfaz oscura con esfera holográfica animada.
- Conversación básica por texto.
- Dictado al tocar el micrófono (requiere permiso de audio y servicios de reconocimiento disponibles en Android).
- Respuestas habladas mediante TextToSpeech en español, usando la voz instalada en el dispositivo.
- Base preparada para ampliar memoria, conexión con IA y acciones Android seguras.

## Compilar APK
Cada push a `main` ejecuta GitHub Actions. Cuando termine correctamente, abre **Actions**, entra en la ejecución y descarga el artifact `OpenJarvis-debug-apk`.

## Limitaciones actuales
Esta primera compilación no incluye escucha permanente ni activación automática por la palabra "Jarvis". Android restringe el uso del micrófono en segundo plano; primero construiremos una app estable con activación manual. Las respuestas actuales son locales de demostración, no una IA conectada. No introduzcas claves API privadas dentro de la aplicación.

## Requisitos de compilación
JDK 17, Android SDK 35 y Gradle 8.9.
