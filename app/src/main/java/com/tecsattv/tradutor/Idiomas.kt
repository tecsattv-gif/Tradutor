package com.tecsattv.tradutor

import com.google.mlkit.nl.translate.TranslateLanguage
import java.util.Locale

/**
 * Um idioma do app.
 * - mlkit: código usado na tradução (ML Kit)
 * - fala:  código usado no reconhecimento de voz (Google)
 * - locale: voz usada para ler a tradução em voz alta
 * - falar / ouvindo / toque: textos do botão no próprio idioma (para a outra pessoa entender)
 */
data class Idioma(
    val codigo: String,
    val nome: String,
    val bandeira: String,
    val mlkit: String,
    val fala: String,
    val locale: Locale,
    val falar: String,
    val ouvindo: String,
    val toque: String
)

object Idiomas {
    val todos = listOf(
        Idioma("pt", "Português", "🇧🇷", TranslateLanguage.PORTUGUESE, "pt-BR", Locale("pt", "BR"),
            "Falar", "Ouvindo…", "Toque no microfone e fale"),
        Idioma("en", "Inglês", "🇬🇧", TranslateLanguage.ENGLISH, "en-GB", Locale("en", "GB"),
            "Speak", "Listening…", "Tap the microphone and speak"),
        Idioma("es", "Espanhol", "🇪🇸", TranslateLanguage.SPANISH, "es-ES", Locale("es", "ES"),
            "Hablar", "Escuchando…", "Toque el micrófono y hable"),
        Idioma("fr", "Francês", "🇫🇷", TranslateLanguage.FRENCH, "fr-FR", Locale("fr", "FR"),
            "Parler", "J'écoute…", "Touchez le micro et parlez"),
        Idioma("de", "Alemão", "🇩🇪", TranslateLanguage.GERMAN, "de-DE", Locale("de", "DE"),
            "Sprechen", "Ich höre zu…", "Tippen Sie auf das Mikrofon und sprechen Sie"),
        Idioma("it", "Italiano", "🇮🇹", TranslateLanguage.ITALIAN, "it-IT", Locale("it", "IT"),
            "Parlare", "Ascolto…", "Tocca il microfono e parla")
    )

    fun por(codigo: String?): Idioma = todos.firstOrNull { it.codigo == codigo } ?: todos[0]
}
