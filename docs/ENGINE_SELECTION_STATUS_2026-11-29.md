# Estado de selección del motor — CLON AI PRO

Fecha: 2026-11-29
Rama de trabajo: feature/zonos3-android-integration

## Decisión actual

Qwen3-TTS queda descartado para este proyecto: el usuario confirma que ya se probó y no funcionó. No volver a recomendarlo ni tratarlo como motor pendiente.

No declarar todavía un motor definitivo. La selección debe basarse en clonación real desde audio de referencia, español, ARM64/Android 12 y pruebas en el Galaxy S10+ objetivo.

## Evaluación de alternativas revisadas

### 1. Pocket TTS Android Engine — candidato para una prueba controlada

Repositorio: https://github.com/The-unknown-Shadowman/PocketTTS-Android-Engine

Evidencia documental revisada:
- Aplicación Android nativa con Kotlin, JNI y runtime ONNX.
- APK ARM64; requisito mínimo Android 8/API 26.
- Importación de WAV de referencia para clonación de voz.
- Paquetes de modelo publicados para español, además de inglés, alemán, italiano y portugués.
- Controles separados de velocidad y tono.
- Síntesis local/offline una vez importados APK y paquete de modelo.
- Exportación/uso de audio WAV en su runtime.

Limitaciones y puertas de validación:
- El informe público de validación cubre Android 16 físico y Android 14 emulado; declara que Android 8–13 en teléfonos físicos no ha sido validado. Por tanto, Android 12 en el Galaxy S10+ es una prueba obligatoria, no una compatibilidad garantizada.
- La documentación demuestra la ruta de referencia WAV, pero todavía no demuestra la calidad de clonación española en el Galaxy S10+.
- El proyecto está planteado como motor TTS del sistema; habrá que adaptar su runtime a la arquitectura y biblioteca de CLON AI PRO, no copiar toda su aplicación.
- Revisar licencias y condiciones de pesos/modelos antes de redistribuir cualquier paquete.

Decisión: candidato principal para una prueba técnica aislada, no aprobado como motor final.

### 2. GSV Mobile / GPT-SoVITS Android — no seleccionar para el objetivo actual

Repositorio: https://github.com/tuxKOH/GPT-SoViTs-android

La documentación actual exige al menos 8 GB de RAM física para V2 Pro Plus y alrededor de 8–12 GB de memoria libre de proceso para cargas V4 grandes. Además, la documentación upstream consultada enumera chino, inglés, japonés, coreano y cantonés para la función multilingüe, sin confirmar español. La medición publicada en móvil corresponde a un Snapdragon 8 Elite, no al Galaxy S10+.

Decisión: no invertir en esta ruta para el objetivo de español y hardware S10+ sin evidencia nueva que resuelva ambas limitaciones.

### 3. CloneTTS — no seleccionar como motor español offline

Repositorio: https://github.com/sipeter/CloneTTS

La aplicación anuncia clonación local desde audio breve y se basa en ZipVoice. Sin embargo, la documentación oficial del modelo ZipVoice consultada describe el modelo publicado como bilingüe chino/inglés. Las funciones de servidor de PC para idiomas europeos no cumplen el requisito de clonación completamente local en el teléfono.

Decisión: no usar como motor principal de clonación en español.

### 4. ZONOS3-Mini — mantener como alternativa de investigación

Repositorio: https://github.com/Zyphra/ZONOS3-Mini

El plan Android del proyecto describe un runtime C++/ggml, pero no existe todavía una integración Android NDK/JNI probada para este producto. Requiere un spike ARM64 CPU, prueba de memoria y validación de español en el dispositivo. No hay que confundir el contrato Kotlin actual con inferencia funcional.

Decisión: conservar como alternativa técnica secundaria si Pocket TTS no supera las pruebas.

## Siguiente secuencia de ingeniería

1. Mantener intacta la aplicación actual y su APK base.
2. Fijar una versión/commit del Pocket TTS Android Engine y revisar licencia del runtime, modelos y dependencias.
3. Preparar un spike ARM64 separado que cargue el paquete español FP32 y ejecute una síntesis corta desde una referencia WAV autorizada.
4. Verificar compilación, carga del modelo, no-silencio, duración, memoria y errores; no considerar un build Gradle como prueba de clonación.
5. La prueba decisiva requiere el Galaxy S10+ físico con Android 12: importar referencia y transcripción si la API lo requiere, sintetizar español, escuchar similitud y comprobar modo avión después de provisionar el modelo.
6. Solo después adaptar el runtime aprobado a CLON AI PRO y conectar biblioteca, selección, previsualización, velocidad, tono y exportación WAV.

## Criterio de honestidad del proyecto

Hasta que exista una prueba física satisfactoria en el teléfono objetivo, Pocket TTS, ZONOS3 y cualquier otra opción se etiquetarán como candidatos. No llamar a la aplicación «clonación offline funcional» basándose únicamente en una compilación APK o en pruebas de emulador.


## Hallazgo crítico adicional — acceso a los pesos de clonación

La ficha oficial de Kyutai en Hugging Face confirma que el modelo completo `kyutai/pocket-tts` está bajo CC-BY-4.0, pero es un repositorio gated: antes de descargar sus archivos hay que iniciar sesión y aceptar las condiciones de uso. Las condiciones prohíben clonar voces sin consentimiento explícito y legal, así como usos engañosos. Esto no es un pago ni una suscripción, pero sí requiere aceptación individual de los términos y acceso autorizado a los pesos.

La variante `kyutai/pocket-tts-without-voice-cloning` no sirve para nuestra función principal: aunque permite TTS con voces predefinidas, no incluye los componentes necesarios para clonar una referencia WAV. No debemos construir CLON AI PRO con esa variante creyendo que soporta clonación.

Fuentes oficiales:
- https://huggingface.co/kyutai/pocket-tts
- https://huggingface.co/kyutai/pocket-tts-without-voice-cloning

Implicación para el prototipo:
- El paquete español de prueba debe generarse/importarse usando el checkpoint completo autorizado con encoder de voz, no el checkpoint sin clonación.
- No redistribuir pesos gated dentro del APK ni en un ZIP público. La app debe permitir que el usuario importe el paquete que obtuvo legalmente, o estudiar una descarga autenticada que respete las condiciones de Kyutai.
- El repositorio Android comunitario declara que exporta paquetes FP32/INT8 y que rechaza la ruta de fallback sin pesos de clonación; esto se debe verificar con un paquete español real antes de integrar.
- La aceptación de términos y el acceso a pesos no deben confundirse con una garantía de rendimiento en el Galaxy S10+.

## Estado tras esta revisión

Pocket TTS sigue siendo el candidato mejor documentado para el siguiente spike, pero hay dos riesgos duros sin resolver: Android 12 físico no está en la matriz pública de pruebas y el checkpoint con clonación requiere acceso gated. La siguiente fase técnica debe comprobar primero que podemos obtener un paquete español completo autorizado y cargarlo en el runtime ARM64. Si falla cualquiera de esos dos puntos, detener la integración y volver a evaluar ZONOS3 u otro motor.