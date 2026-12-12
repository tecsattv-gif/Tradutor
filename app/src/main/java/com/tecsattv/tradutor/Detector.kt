package com.tecsattv.tradutor

import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions

/**
 * Descobre em qual dos dois idiomas a frase foi dita (Google ML Kit, no próprio celular).
 * Se não der para saber, usa o palpite (normalmente: quem não falou por último).
 */
class Detector {

    private val cliente = LanguageIdentification.getClient(
        LanguageIdentificationOptions.Builder().setConfidenceThreshold(0.01f).build()
    )

    fun escolher(texto: String, a: Idioma, b: Idioma, detectadoPeloGoogle: String?, palpite: Idioma, fim: (Idioma) -> Unit) {
        // 1) o próprio reconhecimento de voz às vezes já diz o idioma (Android 14+)
        detectadoPeloGoogle?.lowercase()?.let { d ->
            if (d.startsWith(a.codigo)) { fim(a); return }
            if (d.startsWith(b.codigo)) { fim(b); return }
        }
        // 2) identifica pelo texto
        cliente.identifyPossibleLanguages(texto)
            .addOnSuccessListener { lista ->
                var ca = 0f; var cb = 0f
                for (l in lista) {
                    val tag = l.languageTag.lowercase()
                    if (tag.startsWith(a.codigo)) ca = maxOf(ca, l.confidence)
                    if (tag.startsWith(b.codigo)) cb = maxOf(cb, l.confidence)
                }
                fim(when {
                    ca == 0f && cb == 0f -> palpite
                    ca >= cb -> a
                    else -> b
                })
            }
            .addOnFailureListener { fim(palpite) }
    }

    fun fechar() { try { cliente.close() } catch (_: Exception) {} }
}
