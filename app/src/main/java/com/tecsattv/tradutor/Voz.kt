package com.tecsattv.tradutor

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener

/** Lê a tradução em voz alta. Avisa quando terminou de falar. */
class Voz(ctx: Context) : TextToSpeech.OnInitListener {

    private val principal = Handler(Looper.getMainLooper())
    private val tts = TextToSpeech(ctx.applicationContext, this)
    private var pronta = false
    private var aoTerminar: (() -> Unit)? = null
    var velocidade = 1.0f

    override fun onInit(status: Int) {
        pronta = status == TextToSpeech.SUCCESS
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { terminou() }
            @Deprecated("obrigatório na API antiga")
            override fun onError(utteranceId: String?) { terminou() }
            override fun onError(utteranceId: String?, errorCode: Int) { terminou() }
        })
    }

    private fun terminou() {
        principal.post {
            val f = aoTerminar
            aoTerminar = null
            f?.invoke()
        }
    }

    /**
     * Fala o texto no idioma indicado. Retorna false se não deu para falar
     * (voz não instalada); nesse caso [depois] é chamado na hora.
     */
    fun falar(texto: String, idioma: Idioma, depois: (() -> Unit)? = null): Boolean {
        if (!pronta || texto.isBlank()) { depois?.invoke(); return false }
        val r = tts.setLanguage(idioma.locale)
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            depois?.invoke(); return false
        }
        tts.setSpeechRate(velocidade)
        aoTerminar = depois
        val ok = tts.speak(texto, TextToSpeech.QUEUE_FLUSH, Bundle(), "u" + System.nanoTime())
        if (ok != TextToSpeech.SUCCESS) {
            aoTerminar = null; depois?.invoke(); return false
        }
        return true
    }

    fun calar() {
        aoTerminar = null
        try { tts.stop() } catch (_: Exception) {}
    }

    fun fechar() {
        aoTerminar = null
        try { tts.stop(); tts.shutdown() } catch (_: Exception) {}
    }
}
