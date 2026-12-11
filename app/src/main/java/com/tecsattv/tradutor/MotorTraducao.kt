package com.tecsattv.tradutor

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

/**
 * Tradução com o Google ML Kit.
 * Cada idioma é baixado uma vez (~30 MB, precisa de internet) e depois a tradução
 * acontece no próprio celular, rápida e mesmo sem sinal.
 */
class MotorTraducao {

    private val tradutores = HashMap<String, Translator>()
    private val prontos = HashSet<String>()

    fun traduzir(
        de: Idioma, para: Idioma, texto: String,
        aoBaixar: () -> Unit = {},
        ok: (String) -> Unit,
        erro: (String) -> Unit
    ) {
        if (texto.isBlank()) { ok(""); return }
        if (de.codigo == para.codigo) { ok(texto); return }
        val chave = de.codigo + ">" + para.codigo
        val t = tradutores.getOrPut(chave) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(de.mlkit)
                    .setTargetLanguage(para.mlkit)
                    .build()
            )
        }
        if (chave in prontos) {
            t.translate(texto)
                .addOnSuccessListener { ok(it) }
                .addOnFailureListener { erro("Falha na tradução") }
            return
        }
        aoBaixar()
        t.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                prontos.add(chave)
                t.translate(texto)
                    .addOnSuccessListener { ok(it) }
                    .addOnFailureListener { erro("Falha na tradução") }
            }
            .addOnFailureListener {
                erro("Não consegui baixar o idioma. Verifique a internet.")
            }
    }

    /** Baixa todos os idiomas de uma vez (para depois funcionar sem internet). */
    fun baixarTodos(progresso: (Int, Int) -> Unit, fim: (Int) -> Unit) {
        val gerente = RemoteModelManager.getInstance()
        val lista = Idiomas.todos
        var feitos = 0
        var falhas = 0
        for (i in lista) {
            val modelo = TranslateRemoteModel.Builder(i.mlkit).build()
            gerente.download(modelo, DownloadConditions.Builder().build())
                .addOnSuccessListener {
                    feitos++
                    progresso(feitos + falhas, lista.size)
                    if (feitos + falhas == lista.size) fim(falhas)
                }
                .addOnFailureListener {
                    falhas++
                    progresso(feitos + falhas, lista.size)
                    if (feitos + falhas == lista.size) fim(falhas)
                }
        }
    }

    fun fechar() {
        tradutores.values.forEach { try { it.close() } catch (_: Exception) {} }
        tradutores.clear()
    }
}
