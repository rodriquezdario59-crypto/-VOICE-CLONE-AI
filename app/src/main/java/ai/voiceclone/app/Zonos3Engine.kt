package ai.voiceclone.app

import java.io.File
import java.security.MessageDigest

/**
 * Contrato estable entre la interfaz Android y el motor nativo ZONOS3.
 *
 * IMPORTANTE: esta clase no contiene el runtime JNI. Zonos3NativeEngine solo
 * debe habilitarse cuando libzonos3_android.so exista y supere las pruebas
 * de carga/inferencia en un dispositivo ARM64 real.
 */
interface SpeechSynthesisEngine {
    val engineName: String
    fun isReady(): Boolean
    fun synthesize(
        text: String,
        speakerEmbedding: File,
        outputWav: File,
        speed: Float,
        pitch: Float
    ): Result<File>
}

/** Archivos mínimos documentados por upstream para clonación por speaker embedding. */
object Zonos3ModelAssets {
    val requiredFiles = listOf(
        "backbone-ptq.gguf",
        "zac-keep2.gguf",
        "spk-encoder.gguf"
    )

    data class Check(
        val ready: Boolean,
        val missing: List<String>,
        val invalid: List<String>
    )

    fun inspect(modelDirectory: File): Check {
        val missing = mutableListOf<String>()
        val invalid = mutableListOf<String>()
        requiredFiles.forEach { name ->
            val file = File(modelDirectory, name)
            when {
                !file.exists() -> missing += name
                !file.isFile || file.length() <= 0L -> invalid += name
            }
        }
        return Check(missing.isEmpty() && invalid.isEmpty(), missing, invalid)
    }

    /**
     * Verifica un SHA-256 esperado cuando la aplicación tenga un manifiesto
     * oficial fijado. No se aceptan hashes inventados ni vacíos.
     */
    fun sha256Matches(file: File, expectedHex: String): Boolean {
        if (!file.isFile || expectedHex.length != 64 ||
            !expectedHex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
        ) return false

        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        return actual.equals(expectedHex, ignoreCase = true)
    }
}

/**
 * Adaptador deshabilitado hasta que el port Android NDK/JNI esté implementado.
 * Devuelve un error explícito: jamás simula clonación con Android TTS.
 */
class Zonos3NativeEngine : SpeechSynthesisEngine {
    override val engineName: String = "ZONOS3 Mini (nativo)"

    override fun isReady(): Boolean = false

    override fun synthesize(
        text: String,
        speakerEmbedding: File,
        outputWav: File,
        speed: Float,
        pitch: Float
    ): Result<File> = Result.failure(
        UnsupportedOperationException(
            "El runtime nativo ZONOS3 para Android aún no está integrado."
        )
    )
}
