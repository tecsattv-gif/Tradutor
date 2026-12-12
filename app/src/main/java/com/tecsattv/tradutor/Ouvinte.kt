package com.tecsattv.tradutor

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Reconhecimento de voz (Google) com resultados parciais enquanto a pessoa fala. */
class Ouvinte(private val ctx: Context, private val eventos: Eventos) {

    interface Eventos {
        fun aoComecar()
        fun aoParcial(texto: String)
        fun aoFinal(texto: String, idiomaDetectado: String?)
        fun aoErro(codigo: Int)
        fun aoNivel(rms: Float)
    }

    private var sr: SpeechRecognizer? = null
    var ouvindo = false
        private set

    fun disponivel() = SpeechRecognizer.isRecognitionAvailable(ctx)

    private fun criar(): SpeechRecognizer {
        sr?.let { return it }
        val novo = SpeechRecognizer.createSpeechRecognizer(ctx)
        novo.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { eventos.aoComecar() }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) { eventos.aoNivel(rmsdB) }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                ouvindo = false
                eventos.aoErro(error)
            }
            override fun onResults(results: Bundle?) {
                ouvindo = false
                val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                val det = results?.getString("detected_language")
                if (t.isBlank()) eventos.aoErro(SpeechRecognizer.ERROR_NO_MATCH) else eventos.aoFinal(t, det)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (t.isNotBlank()) eventos.aoParcial(t)
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        sr = novo
        return novo
    }

    /**
     * Ouve no [idioma]. Se [segundo] for dado, aceita os dois idiomas ao mesmo tempo
     * (detecção automática: o Google transcreve no idioma em que a pessoa falar).
     */
    fun ouvir(idioma: Idioma, continuo: Boolean, segundo: Idioma? = null) {
        val r = criar()
        try { r.cancel() } catch (_: Exception) {}
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma.fala)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, idioma.fala)
            if (segundo == null) {
                putExtra("android.speech.extra.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE", idioma.fala)
            } else {
                val ambos = arrayListOf(idioma.fala, segundo.fala)
                // app Google: idiomas adicionais (como no teclado com vários idiomas)
                putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayOf(segundo.fala))
                // Android 14+: detecção e troca automática de idioma
                putExtra("android.speech.extra.ENABLE_LANGUAGE_DETECTION", true)
                putStringArrayListExtra("android.speech.extra.LANGUAGE_DETECTION_ALLOWED_LANGUAGES", ambos)
                putExtra("android.speech.extra.ENABLE_LANGUAGE_SWITCH", "balanced")
                putStringArrayListExtra("android.speech.extra.LANGUAGE_SWITCH_ALLOWED_LANGUAGES", ambos)
            }
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
            // espera um pouco mais de silêncio antes de encerrar a frase
            // silêncio curto = resposta mais rápida ao terminar a frase
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, if (continuo) 700L else 900L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, if (continuo) 600L else 800L)
        }
        ouvindo = true
        try {
            r.startListening(i)
        } catch (e: Exception) {
            ouvindo = false
            eventos.aoErro(SpeechRecognizer.ERROR_CLIENT)
        }
    }

    fun parar() {
        ouvindo = false
        try { sr?.cancel() } catch (_: Exception) {}
    }

    /** Recria o reconhecedor (usado quando ele trava com "ocupado"). */
    fun reiniciar() {
        ouvindo = false
        try { sr?.destroy() } catch (_: Exception) {}
        sr = null
    }

    fun destruir() = reiniciar()
}
