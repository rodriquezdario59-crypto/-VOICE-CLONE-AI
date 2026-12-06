# Natural Reader Neural (base Android)

Aplicación Android nativa en Kotlin. Objetivo de compatibilidad: Android 8+ (minSdk 26), con pruebas prioritarias en Android 12 / Samsung Galaxy S10+.

## Funciones de esta edición 0.5.0

- Pantalla principal de lectura neuronal.
- Motor local Android Text-to-Speech. Si Kokoro está instalado y seleccionado como motor TTS predeterminado en Ajustes de Android, la aplicación lo utiliza sin enviar el texto a Internet.
- Acceso a los ajustes de Texto a voz para elegir motor y voz instalada.
- Integración opcional con TaskAGI HyperVoice V5 mediante HTTPS: POST `https://taskagi.net/api/hypervoice/v5/tts`.
- Campo de API Key de sesión: la clave no se guarda en preferencias, archivos ni registros de la aplicación.
- Dirección emocional por frase: modo automático o selección Alegre, Triste/Emotiva, Susurro, Enfadada, Asombro y Narrador sereno. Se convierten en etiquetas de interpretación compatibles documentadas por HyperVoice V5; no se leen como palabras.
- Reproductor de audio remoto, detención de lectura y acceso a la biblioteca anterior de muestras.
- Límite inicial de 3.000 caracteres por solicitud para evitar solicitudes excesivas y fallos de memoria.

## TaskAGI

La integración requiere una clave API propia de TaskAGI. El usuario la introduce en la pantalla cuando desea usar el motor remoto. No se incluye ninguna clave en el código ni en el APK. El uso está sujeto a las cuotas y límites de la cuenta TaskAGI; no se presenta como ilimitado ni necesariamente gratuito.

Endpoint V5 utilizado:
- `POST /api/hypervoice/v5/tts`
- Bearer token en `Authorization`
- JSON: `text`, `voice`, `speed`, `format=mp3`
- Respuesta esperada: `audio_url` HTTPS.

Las etiquetas inline documentadas incluyen `[whisper]`, `[sigh]`, `[angry]`, `[awe]` y `[laughs]`. El modo automático usa reglas locales sencillas; no es un análisis semántico profundo. Para estilos no soportados por una etiqueta documentada se mantiene la voz neutral.

## Kokoro local

La app no redistribuye ni instala modelos Kokoro. Android debe tener instalado el motor Kokoro y configurarlo como motor preferido en Ajustes > Administración general > Texto a voz (la ruta exacta puede variar). La aplicación llama al motor TTS seleccionado por Android. Si otro motor está seleccionado, se utilizará ese motor.

## Seguridad y privacidad

- TaskAGI solo se invoca cuando el usuario pulsa el botón de generación remota.
- El texto enviado a TaskAGI sale del dispositivo; el modo local no lo envía.
- La API Key se mantiene solo en memoria durante la sesión y se descarta al cerrar la pantalla.
- No se registra el contenido del texto ni la clave API.
- Se utiliza HTTPS y se rechazan URLs de audio que no sean HTTPS.

## Compilación

GitHub Actions compila el proyecto real de este repositorio y publica una APK debug como artefacto temporal. La APK de depuración utiliza el sufijo de paquete `.debug`; para instalarla junto a la edición previa no habrá conflicto de paquete, pero no sustituye una APK release firmada.

## Limitaciones conocidas antes de publicar

- El nombre de voz de TaskAGI se puede editar; debe corresponder a un nombre válido en el catálogo de la cuenta.
- La cuota y disponibilidad de TaskAGI dependen del plan y del saldo/minutos de la cuenta.
- La integración remota genera un MP3 por solicitud; exportación/concatenación de audiolibros largos y selección del catálogo completo de voces requieren una fase posterior.
- La integración Kokoro depende de que Android exponga el motor instalado como TTS del sistema. No se afirma que el modelo Kokoro esté empaquetado dentro de esta APK.
- La compilación CI no sustituye las pruebas de reproducción en un Galaxy S10+ físico.

## Privacidad de audio

Usa solo voces y grabaciones para las que tengas autorización. No presentes audio sintético como una grabación auténtica de otra persona.
