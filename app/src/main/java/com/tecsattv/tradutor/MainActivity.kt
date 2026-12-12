package com.tecsattv.tradutor

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.SpeechRecognizer
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), Ouvinte.Eventos {

    // ---------- cores e medidas ----------
    private val dp by lazy { resources.displayMetrics.density }
    private val azul = Color.parseColor("#3D9BFF")
    private val vermelho = Color.parseColor("#E5484D")
    private val verde = Color.parseColor("#2ECC71")
    private val texto = Color.parseColor("#ECEFF1")
    private val fraco = Color.parseColor("#8A949E")
    private val cartao = Color.parseColor("#1E2329")
    private val cartao2 = Color.parseColor("#262C33")
    private fun px(v: Int) = (v * dp).toInt()

    // ---------- motores ----------
    private lateinit var prefs: SharedPreferences
    private lateinit var ouvinte: Ouvinte
    private lateinit var voz: Voz
    private val motor = MotorTraducao()
    private lateinit var historico: Historico
    private val h = Handler(Looper.getMainLooper())

    // ---------- idiomas ----------
    private var meu = Idiomas.por("pt")
    private var outro = Idiomas.por("es")
    private lateinit var btMeu: TextView
    private lateinit var btOutro: TextView

    // ---------- estado ----------
    private enum class Origem { EU, OUTRO, AUTO_CONV, TEMPO_REAL, DITADO }
    private var origem: Origem? = null
    private var aba = 0
    private val botoesAba = mutableListOf<TextView>()
    private val telas = mutableListOf<View>()

    // ======================================================================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("config", MODE_PRIVATE)
        meu = Idiomas.por(prefs.getString("meu", "pt"))
        outro = Idiomas.por(prefs.getString("outro", "es"))
        aba = prefs.getInt("aba", 0).coerceIn(0, 3)
        autoConv = prefs.getBoolean("autoConv", true)
        virarCima = prefs.getBoolean("virar", true)
        falarTR = prefs.getBoolean("falarTR", true)
        autoTR = prefs.getBoolean("autoTR", true)
        tamanhoTR = prefs.getFloat("tamanhoTR", 24f)
        inverterTR = prefs.getBoolean("inverterTR", false)

        ouvinte = Ouvinte(this, this)
        voz = Voz(this)
        voz.velocidade = prefs.getFloat("velocidade", 1.0f)
        historico = Historico(this)

        val raizTela = FrameLayout(this)
        raizTela.addView(montar())
        if (savedInstanceState == null) raizTela.addView(montarAbertura())
        setContentView(raizTela)
        trocarAba(aba)
        pedirMicrofone()
    }

    override fun onPause() {
        super.onPause()
        pararTudo()
    }

    override fun onDestroy() {
        super.onDestroy()
        ouvinte.destruir()
        voz.fechar()
        motor.fechar()
        detector.fechar()
    }

    private fun pedirMicrofone(): Boolean {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return false
        }
        return true
    }

    private fun aviso(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    private fun telaLigada(sim: Boolean) {
        if (sim) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // ======================================================================
    // Montagem da tela
    // ======================================================================

    private fun fundo(cor: Int, raio: Int = 14): GradientDrawable =
        GradientDrawable().apply { setColor(cor); cornerRadius = raio * dp }

    private fun tv(t: String, tam: Float, cor: Int = texto, negrito: Boolean = false): TextView =
        TextView(this).apply {
            text = t; textSize = tam; setTextColor(cor)
            if (negrito) typeface = Typeface.DEFAULT_BOLD
        }

    private fun botao(t: String, cor: Int = cartao2, tam: Float = 15f, acao: () -> Unit): TextView =
        tv(t, tam, texto, true).apply {
            gravity = Gravity.CENTER
            background = fundo(cor, 12)
            setPadding(px(12), px(10), px(12), px(10))
            setOnClickListener { acao() }
        }

    private fun lp(w: Int, hgt: Int, peso: Float = 0f) = LinearLayout.LayoutParams(w, hgt, peso)
    private val MP = LinearLayout.LayoutParams.MATCH_PARENT
    private val WC = LinearLayout.LayoutParams.WRAP_CONTENT

    private fun montar(): View {
        val raiz = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // abas
        val barra = LinearLayout(this).apply { setPadding(px(6), px(10), px(6), 0) }
        listOf("Conversa", "Automático", "Texto", "Histórico").forEachIndexed { i, nome ->
            val b = tv(nome, 13f, texto, true).apply {
                gravity = Gravity.CENTER; maxLines = 1
                setPadding(px(2), 0, px(2), 0)
                if (Build.VERSION.SDK_INT >= 26)
                    setAutoSizeTextTypeUniformWithConfiguration(9, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
                setOnClickListener { trocarAba(i) }
            }
            botoesAba.add(b)
            barra.addView(b, lp(0, px(42), 1f).apply { setMargins(px(3), 0, px(3), 0) })
        }
        val engrenagem = tv("⚙", 20f, texto).apply {
            gravity = Gravity.CENTER
            setOnClickListener { abrirMenu() }
        }
        barra.addView(engrenagem, lp(px(40), px(42)))
        raiz.addView(barra)

        // idiomas
        val linhaIdiomas = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(10), px(8), px(10), px(4))
        }
        btMeu = botao("") { escolherIdioma(true) }
        btOutro = botao("") { escolherIdioma(false) }
        val troca = tv("⇄", 24f, azul, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener { inverterIdiomas() }
        }
        linhaIdiomas.addView(btMeu, lp(0, WC, 1f))
        linhaIdiomas.addView(troca, lp(px(48), px(44)))
        linhaIdiomas.addView(btOutro, lp(0, WC, 1f))
        raiz.addView(linhaIdiomas)
        atualizarIdiomas()

        val conteudo = FrameLayout(this)
        telas.add(montarConversa())
        telas.add(montarTempoReal())
        telas.add(montarTexto())
        telas.add(montarHistorico())
        telas.forEach { conteudo.addView(it) }
        raiz.addView(conteudo, lp(MP, 0, 1f))
        return raiz
    }

    /**
     * Tela de abertura: globo com dois balões de fala ("Olá!" e um balão que vai
     * mudando de idioma), nome, bandeiras, versão e autor. Some sozinha (~2,4 s) ou ao tocar.
     */
    private fun montarAbertura(): View {
        val abertura = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0E2A4D"), Color.parseColor("#121417"), Color.parseColor("#121417"))
            )
            isClickable = true
        }

        // arte: globo + balões
        val arte = FrameLayout(this)
        val globo = android.widget.ImageView(this).apply { setImageResource(R.drawable.arte_globo) }
        arte.addView(globo, FrameLayout.LayoutParams(px(190), px(190), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        fun balao(fundoRes: Int, cor: Int, gravidade: Int) = tv("", 22f, cor, true).apply {
            setBackgroundResource(fundoRes)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, px(16))
            maxLines = 1
        }.also { arte.addView(it, FrameLayout.LayoutParams(px(130), px(100), gravidade)) }
        val balaoAzul = balao(R.drawable.balao_azul, Color.WHITE, Gravity.TOP or Gravity.START)
        val balaoBranco = balao(R.drawable.balao_branco, Color.parseColor("#1B1F24"), Gravity.TOP or Gravity.END)
        balaoAzul.text = "Olá!"
        abertura.addView(arte, lp(px(300), px(270)))

        abertura.addView(tv("Tradutor", 36f, texto, true).apply {
            gravity = Gravity.CENTER; setPadding(0, px(14), 0, 0); letterSpacing = 0.04f
        })
        abertura.addView(tv("Tradução em tempo real por voz", 15f, fraco).apply { gravity = Gravity.CENTER; setPadding(0, px(4), 0, 0) })
        val bandeiras = tv(Idiomas.todos.joinToString("   ") { it.bandeira }, 24f).apply { gravity = Gravity.CENTER; setPadding(0, px(22), 0, 0) }
        abertura.addView(bandeiras)
        abertura.addView(tv("Versão ${BuildConfig.VERSION_NAME}", 14f, azul, true).apply { gravity = Gravity.CENTER; setPadding(0, px(36), 0, 0) })
        abertura.addView(tv("Luiz Alberto Cardoso", 13f, fraco).apply { gravity = Gravity.CENTER; setPadding(0, px(4), 0, 0) })

        // animações
        globo.alpha = 0f; globo.scaleX = 0.5f; globo.scaleY = 0.5f; globo.rotation = -25f
        globo.animate().alpha(1f).scaleX(1f).scaleY(1f).rotation(0f).setDuration(700)
            .setInterpolator(android.view.animation.OvershootInterpolator(1.2f)).start()
        for ((v, atraso) in listOf(balaoAzul to 350L, balaoBranco to 650L)) {
            v.alpha = 0f; v.scaleX = 0.3f; v.scaleY = 0.3f
            v.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(atraso).setDuration(380)
                .setInterpolator(android.view.animation.OvershootInterpolator(2f)).start()
        }
        bandeiras.alpha = 0f
        bandeiras.animate().alpha(1f).setStartDelay(800).setDuration(500).start()

        // balão branco passa pelos idiomas
        val saudacoes = listOf("Hello!", "¡Hola!", "Bonjour!", "Hallo!", "Ciao!")
        var k = 0
        var fechada = false
        val trocar = object : Runnable {
            override fun run() {
                if (fechada) return
                balaoBranco.text = saudacoes[k % saudacoes.size]; k++
                balaoBranco.postDelayed(this, 360)
            }
        }
        balaoBranco.post(trocar)

        val fechar = {
            if (!fechada) {
                fechada = true
                abertura.animate().alpha(0f).setDuration(350).withEndAction {
                    (abertura.parent as? android.view.ViewGroup)?.removeView(abertura)
                }.start()
            }
        }
        abertura.setOnClickListener { fechar() }
        abertura.postDelayed({ fechar() }, 2400)
        return abertura
    }

    private fun trocarAba(i: Int) {
        pararTudo()
        aba = i
        prefs.edit().putInt("aba", i).apply()
        botoesAba.forEachIndexed { k, b ->
            b.background = if (k == i) fundo(azul, 10) else fundo(cartao, 10)
        }
        telas.forEachIndexed { k, t -> t.visibility = if (k == i) View.VISIBLE else View.GONE }
        if (i == 3) recarregarHistorico()
        esconderTeclado()
    }

    private fun atualizarIdiomas() {
        btMeu.text = "${meu.bandeira}  ${meu.nome}"
        btOutro.text = "${outro.bandeira}  ${outro.nome}"
        prefs.edit().putString("meu", meu.codigo).putString("outro", outro.codigo).apply()
        if (::convCimaBotao.isInitialized) { limparDicasConversa(); atualizarConversa() }
        motor.preparar(meu, outro) // baixa e carrega o par já, para a 1ª frase sair rápida
        if (::trBotao.isInitialized) { atualizarDirecaoTR(); atualizarBotaoTR() }
        if (::txtEntrada.isInitialized) txtEntrada.hint = "Escreva em ${meu.nome}…"
    }

    private fun escolherIdioma(doMeu: Boolean) {
        pararTudo()
        val nomes = Idiomas.todos.map { "${it.bandeira}  ${it.nome}" }.toTypedArray()
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle(if (doMeu) "Meu idioma" else "Idioma da outra pessoa")
            .setItems(nomes) { _, k ->
                val esc = Idiomas.todos[k]
                if (doMeu) {
                    if (esc.codigo == outro.codigo) outro = meu
                    meu = esc
                } else {
                    if (esc.codigo == meu.codigo) meu = outro
                    outro = esc
                }
                atualizarIdiomas()
            }
            .show()
    }

    private fun inverterIdiomas() {
        pararTudo()
        val t = meu; meu = outro; outro = t
        atualizarIdiomas()
    }

    private fun pararTudo() {
        trAtivo = false
        parcialEmVoo = false
        convAutoAtivo = false
        parcialConvEmVoo = false
        tentativas = 0
        h.removeCallbacksAndMessages(null)
        ouvinte.parar()
        voz.calar()
        origem = null
        telaLigada(false)
        if (::convCimaBotao.isInitialized) atualizarConversa()
        if (::trBotao.isInitialized) atualizarBotaoTR()
        if (::txtMic.isInitialized) txtMic.background = fundo(cartao2, 12)
    }

    // ======================================================================
    // Aba CONVERSA: celular no meio, cada um fala no seu idioma
    // ======================================================================

    private var autoConv = true
    private var convAutoAtivo = false
    private var ultimoConv: Idioma? = null
    private var parcialConv = ""
    private var parcialConvEmVoo = false
    private var virarCima = true
    private var tentativas = 0

    private lateinit var convCima: LinearLayout
    private lateinit var convCimaTexto: TextView
    private lateinit var convCimaOriginal: TextView
    private lateinit var convCimaBotao: TextView
    private lateinit var convBaixoTexto: TextView
    private lateinit var convBaixoOriginal: TextView
    private lateinit var convBaixoBotao: TextView
    private lateinit var convMaos: TextView
    private lateinit var convVirar: TextView
    private lateinit var convStatus: TextView

    private fun metade(): Triple<LinearLayout, TextView, Pair<TextView, TextView>> {
        val caixa = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = fundo(cartao, 18)
            setPadding(px(14), px(12), px(14), px(12))
        }
        val original = tv("", 15f, fraco)
        val principal = tv("", 24f, texto, true)
        val rolagem = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(original, lp(MP, WC))
        col.addView(principal, lp(MP, WC).apply { topMargin = px(6) })
        rolagem.addView(col)
        caixa.addView(rolagem, lp(MP, 0, 1f))
        val mic = tv("🎤", 30f, texto, true).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(azul) }
        }
        val linha = LinearLayout(this).apply { gravity = Gravity.CENTER }
        linha.addView(mic, lp(px(76), px(76)))
        caixa.addView(linha, lp(MP, WC).apply { topMargin = px(8) })
        return Triple(caixa, mic, original to principal)
    }

    private fun montarConversa(): View {
        val tela = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(10), px(4), px(10), px(10))
        }
        val (cima, micCima, txCima) = metade()
        convCima = cima; convCimaBotao = micCima
        convCimaOriginal = txCima.first; convCimaTexto = txCima.second
        micCima.setOnClickListener { tocarConversa(Origem.OUTRO) }

        val (baixo, micBaixo, txBaixo) = metade()
        convBaixoBotao = micBaixo
        convBaixoOriginal = txBaixo.first; convBaixoTexto = txBaixo.second
        micBaixo.setOnClickListener { tocarConversa(Origem.EU) }

        val meio = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(6), 0, px(6))
        }
        convMaos = botao("", tam = 13f) {
            pararTudo()
            autoConv = !autoConv
            prefs.edit().putBoolean("autoConv", autoConv).apply()
            convStatus.text = ""
            atualizarConversa()
        }
        convVirar = botao("", tam = 13f) {
            virarCima = !virarCima
            prefs.edit().putBoolean("virar", virarCima).apply()
            atualizarConversa()
        }
        convStatus = tv("", 12f, fraco).apply { gravity = Gravity.CENTER }
        meio.addView(convMaos, lp(0, WC, 1f).apply { rightMargin = px(4) })
        meio.addView(convVirar, lp(0, WC, 1f).apply { leftMargin = px(4) })

        tela.addView(cima, lp(MP, 0, 1f))
        tela.addView(meio, lp(MP, WC))
        tela.addView(convStatus, lp(MP, WC).apply { bottomMargin = px(4) })
        tela.addView(baixo, lp(MP, 0, 1f))
        atualizarConversa()
        return tela
    }

    private fun atualizarConversa() {
        convCima.rotation = if (virarCima) 180f else 0f
        convMaos.text = if (autoConv) "🔀 Automático: LIGADO" else "🔀 Automático: desligado"
        convMaos.background = fundo(if (autoConv) verde else cartao2, 12)
        convVirar.text = if (virarCima) "🔄 Parte de cima virada" else "🔄 Parte de cima normal"
        pintarMic(convCimaBotao, origem == Origem.OUTRO || convAutoAtivo)
        pintarMic(convBaixoBotao, origem == Origem.EU || convAutoAtivo)
        if (convCimaTexto.text.isEmpty() && convCimaOriginal.text.isEmpty()) convCimaOriginal.text = "${outro.bandeira} ${outro.toque}"
        if (convBaixoTexto.text.isEmpty() && convBaixoOriginal.text.isEmpty()) convBaixoOriginal.text = "${meu.bandeira} ${meu.toque}"
        if (!convAutoAtivo && origem == null && convStatus.text.isEmpty())
            convStatus.text = if (autoConv) "Toque num microfone uma vez: depois é só conversar" else ""
    }

    private fun limparDicasConversa() {
        // ao trocar de idioma as dicas antigas ficam erradas: recomeça
        convCimaOriginal.text = ""; convCimaTexto.text = ""
        convBaixoOriginal.text = ""; convBaixoTexto.text = ""
    }

    private fun pintarMic(b: TextView, ativo: Boolean) {
        (b.background as? GradientDrawable)?.setColor(if (ativo) vermelho else azul)
        if (!ativo) { b.scaleX = 1f; b.scaleY = 1f }
    }

    private fun tocarConversa(lado: Origem) {
        if (!pedirMicrofone()) return
        if (origem == lado || convAutoAtivo) { pararTudo(); convStatus.text = "Parado"; return }
        if (!ouvinte.disponivel()) { aviso("Reconhecimento de voz do Google não encontrado neste celular"); return }
        voz.calar()
        tentativas = 0
        if (autoConv) {
            convAutoAtivo = true
            ultimoConv = null
            ouvirAutoConv()
        } else ouvirConversa(lado)
    }

    /** Modo manual: ouve só o idioma do lado tocado. */
    private fun ouvirConversa(lado: Origem) {
        origem = lado
        telaLigada(true)
        val idioma = if (lado == Origem.EU) meu else outro
        if (lado == Origem.EU) { convBaixoOriginal.text = idioma.ouvindo; convBaixoTexto.text = "" }
        else { convCimaOriginal.text = idioma.ouvindo; convCimaTexto.text = "" }
        convStatus.text = "Ouvindo em ${idioma.nome}…"
        atualizarConversa()
        ouvinte.ouvir(idioma, false)
    }

    /** Modo automático: ouve os dois idiomas e descobre quem falou. Não apaga a última tradução. */
    private fun ouvirAutoConv() {
        if (!convAutoAtivo || aba != 0) return
        origem = Origem.AUTO_CONV
        parcialConv = ""
        telaLigada(true)
        val principal = when (ultimoConv?.codigo) { meu.codigo -> outro; outro.codigo -> meu; else -> meu }
        val segundo = if (principal.codigo == meu.codigo) outro else meu
        convStatus.text = "🎤 Ouvindo ${meu.nome} e ${outro.nome}…"
        atualizarConversa()
        ouvinte.ouvir(principal, true, segundo)
    }

    private fun palpiteConv(): Idioma = when (ultimoConv?.codigo) { meu.codigo -> outro; outro.codigo -> meu; else -> meu }

    /** Enquanto a pessoa fala: mostra o que está ouvindo e já vai traduzindo por trás (resposta mais rápida). */
    private fun parcialAutoConv(frase: String) {
        parcialConv = frase
        convStatus.text = "🎤 $frase"
        if (parcialConvEmVoo) return
        parcialConvEmVoo = true
        detector.escolher(frase, meu, outro, null, palpiteConv()) { de ->
            val para = if (de.codigo == meu.codigo) outro else meu
            motor.traduzir(de, para, frase, ok = { parcialConvEmVoo = false }, erro = { parcialConvEmVoo = false })
        }
    }

    private fun finalAutoConv(frase: String, detectado: String?) {
        origem = null
        parcialConv = ""
        convStatus.text = "Traduzindo…"
        detector.escolher(frase, meu, outro, detectado, palpiteConv()) { de ->
            ultimoConv = de
            finalConversa(if (de.codigo == meu.codigo) Origem.EU else Origem.OUTRO, frase)
        }
    }

    private fun finalConversa(lado: Origem, frase: String) {
        val de = if (lado == Origem.EU) meu else outro
        val para = if (lado == Origem.EU) outro else meu
        val (txOrigem, txOrigemPrincipal) = if (lado == Origem.EU) convBaixoOriginal to convBaixoTexto else convCimaOriginal to convCimaTexto
        val (txDestinoOriginal, txDestino) = if (lado == Origem.EU) convCimaOriginal to convCimaTexto else convBaixoOriginal to convBaixoTexto
        txOrigem.text = "${de.bandeira} ${de.nome}"
        txOrigemPrincipal.text = frase
        txDestinoOriginal.text = "${para.bandeira} …"
        txDestino.text = ""
        origem = null
        atualizarConversa()
        convStatus.text = "Traduzindo…"
        motor.traduzir(de, para, frase,
            aoBaixar = { convStatus.text = "Baixando ${para.nome} pela primeira vez (só uma vez)…" },
            ok = { trad ->
                txDestinoOriginal.text = "${para.bandeira} ${para.nome}"
                txDestino.text = trad
                convStatus.text = "🔊 Falando em ${para.nome}…"
                historico.adicionar(de, para, frase, trad)
                val falou = voz.falar(trad, para) { depoisDeFalarConversa() }
                if (!falou) convStatus.text = "Voz em ${para.nome} não instalada (⚙ › Voz do celular)"
            },
            erro = { msg ->
                convStatus.text = msg
                txDestinoOriginal.text = ""
                if (convAutoAtivo) h.postDelayed({ ouvirAutoConv() }, 800) else telaLigada(false)
            })
    }

    private fun depoisDeFalarConversa() {
        if (convAutoAtivo && aba == 0) ouvirAutoConv()
        else { telaLigada(false); if (convStatus.text.startsWith("🔊")) convStatus.text = "" }
    }

    // ======================================================================
    // Aba TEMPO REAL: escuta sem parar e vai traduzindo.
    // No modo AUTOMÁTICO ouve os dois idiomas, descobre qual foi falado
    // e traduz para o outro — conversa inteira sem tocar na tela.
    // ======================================================================

    private var trAtivo = false
    private var falarTR = true
    private var autoTR = true
    private var inverterTR = false
    private var tamanhoTR = 24f
    private lateinit var trBotao: TextView
    private lateinit var trDirecao: TextView
    private lateinit var trAuto: TextView
    private lateinit var trInverter: TextView
    private lateinit var trFalar: TextView
    private lateinit var trLista: LinearLayout
    private lateinit var trRolagem: ScrollView
    private lateinit var trStatus: TextView
    private val detector = Detector()
    private var ultimoFalante: Idioma? = null

    // item ao vivo (a frase que está sendo falada agora)
    private var vivoOriginal: TextView? = null
    private var vivoTraducao: TextView? = null
    private var parcialAtual = ""
    private var parcialEmVoo = false
    private var parcialPendente = false

    private val trDe get() = if (inverterTR) meu else outro
    private val trPara get() = if (inverterTR) outro else meu

    /** Palpite quando não dá para saber o idioma: quem não falou por último. */
    private fun palpiteTR(): Idioma = when (ultimoFalante?.codigo) {
        meu.codigo -> outro
        outro.codigo -> meu
        else -> meu
    }

    private fun montarTempoReal(): View {
        val tela = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(10), px(4), px(10), px(10))
        }
        trDirecao = tv("", 16f, texto, true).apply {
            gravity = Gravity.CENTER; maxLines = 1
            setPadding(0, px(2), 0, px(6))
            if (Build.VERSION.SDK_INT >= 26)
                setAutoSizeTextTypeUniformWithConfiguration(11, 16, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        }
        tela.addView(trDirecao, lp(MP, WC))

        val linha1 = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        trAuto = botao("", tam = 13f) {
            val estava = trAtivo
            pararTudo()
            autoTR = !autoTR
            prefs.edit().putBoolean("autoTR", autoTR).apply()
            atualizarDirecaoTR(); atualizarBotaoTR()
            if (estava) iniciarTR()
        }
        trInverter = botao("⇅ Inverter", tam = 13f) {
            val estava = trAtivo
            pararTudo()
            inverterTR = !inverterTR
            prefs.edit().putBoolean("inverterTR", inverterTR).apply()
            atualizarDirecaoTR(); atualizarBotaoTR()
            if (estava) iniciarTR()
        }
        linha1.addView(trAuto, lp(0, WC, 1f))
        linha1.addView(trInverter, lp(WC, WC).apply { leftMargin = px(6) })
        tela.addView(linha1, lp(MP, WC))

        val linha2 = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, px(8), 0, px(8)) }
        trFalar = botao("", tam = 13f) {
            falarTR = !falarTR
            prefs.edit().putBoolean("falarTR", falarTR).apply()
            atualizarBotaoTR()
        }
        val menos = botao("A−", tam = 14f) { mudarTamanhoTR(-2f) }
        val mais = botao("A+", tam = 14f) { mudarTamanhoTR(2f) }
        val limpar = botao("🗑", tam = 14f) { trLista.removeAllViews(); vivoOriginal = null; vivoTraducao = null }
        linha2.addView(trFalar, lp(0, WC, 1f))
        linha2.addView(menos, lp(WC, WC).apply { leftMargin = px(6) })
        linha2.addView(mais, lp(WC, WC).apply { leftMargin = px(6) })
        linha2.addView(limpar, lp(WC, WC).apply { leftMargin = px(6) })
        tela.addView(linha2, lp(MP, WC))

        trRolagem = ScrollView(this).apply { background = fundo(cartao, 18) }
        trLista = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(14), px(12), px(14), px(12))
        }
        trRolagem.addView(trLista)
        tela.addView(trRolagem, lp(MP, 0, 1f))

        trStatus = tv("", 12f, fraco).apply { gravity = Gravity.CENTER; setPadding(0, px(6), 0, px(6)) }
        tela.addView(trStatus, lp(MP, WC))
        trBotao = botao("", azul, 18f) { if (trAtivo) pararTudo() else iniciarTR() }
        trBotao.setPadding(px(12), px(16), px(12), px(16))
        tela.addView(trBotao, lp(MP, WC))
        atualizarDirecaoTR()
        atualizarBotaoTR()
        return tela
    }

    private fun atualizarDirecaoTR() {
        trDirecao.text = if (autoTR) "${meu.bandeira} ${meu.nome}  ⇄  ${outro.bandeira} ${outro.nome}"
                         else "${trDe.bandeira} ${trDe.nome}  →  ${trPara.bandeira} ${trPara.nome}"
    }

    private fun atualizarBotaoTR() {
        trBotao.text = if (trAtivo) "⏹  Parar" else "🎤  Começar a traduzir"
        trBotao.background = fundo(if (trAtivo) vermelho else azul, 14)
        trFalar.text = if (falarTR) "🔊 Falar tradução: SIM" else "🔇 Falar tradução: não"
        trFalar.background = fundo(if (falarTR) verde else cartao2, 12)
        trAuto.text = if (autoTR) "🔀 Detecção automática: LIGADA" else "🔀 Detecção automática: desligada"
        trAuto.background = fundo(if (autoTR) verde else cartao2, 12)
        trInverter.visibility = if (autoTR) View.GONE else View.VISIBLE
        if (!trAtivo) trStatus.text =
            if (autoTR) "Fale em ${meu.nome} ou ${outro.nome}: o app descobre e traduz para o outro"
            else "Deixe o celular perto de quem está falando em ${trDe.nome}"
    }

    private fun mudarTamanhoTR(d: Float) {
        tamanhoTR = (tamanhoTR + d).coerceIn(14f, 44f)
        prefs.edit().putFloat("tamanhoTR", tamanhoTR).apply()
        for (k in 0 until trLista.childCount) {
            val bloco = trLista.getChildAt(k) as? LinearLayout ?: continue
            (bloco.getChildAt(0) as? TextView)?.textSize = tamanhoTR * 0.6f
            (bloco.getChildAt(1) as? TextView)?.textSize = tamanhoTR
        }
    }

    private fun iniciarTR() {
        if (!pedirMicrofone()) return
        if (!ouvinte.disponivel()) { aviso("Reconhecimento de voz do Google não encontrado neste celular"); return }
        trAtivo = true
        ultimoFalante = null
        telaLigada(true)
        atualizarBotaoTR()
        ouvirTR()
    }

    private fun ouvirTR() {
        if (!trAtivo || aba != 1) return
        origem = Origem.TEMPO_REAL
        if (autoTR) {
            // ouve com o idioma do palpite como principal e o outro como adicional
            val principal = palpiteTR()
            val segundo = if (principal.codigo == meu.codigo) outro else meu
            trStatus.text = "Ouvindo ${meu.nome} e ${outro.nome}…"
            ouvinte.ouvir(principal, true, segundo)
        } else {
            trStatus.text = "Ouvindo ${trDe.nome}…"
            ouvinte.ouvir(trDe, true)
        }
    }

    private fun novoBlocoTR(): Pair<TextView, TextView> {
        val bloco = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, px(6), 0, px(10))
        }
        val o = tv("", tamanhoTR * 0.6f, fraco)
        val t = tv("", tamanhoTR, texto, true)
        bloco.addView(o, lp(MP, WC))
        bloco.addView(t, lp(MP, WC))
        trLista.addView(bloco, lp(MP, WC))
        // mantém só as últimas 80 frases na tela
        while (trLista.childCount > 80) trLista.removeViewAt(0)
        return o to t
    }

    private fun rolarFimTR() = trRolagem.post { trRolagem.fullScroll(View.FOCUS_DOWN) }

    private fun parcialTR(frase: String) {
        if (vivoOriginal == null) {
            val (o, t) = novoBlocoTR(); vivoOriginal = o; vivoTraducao = t
        }
        vivoOriginal?.text = frase
        parcialAtual = frase
        traduzirParcialTR()
        rolarFimTR()
    }

    /** Descobre o par de idiomas da frase (automático) ou usa a direção fixa. */
    private fun parTR(frase: String, detectado: String?, fim: (Idioma, Idioma) -> Unit) {
        if (!autoTR) { fim(trDe, trPara); return }
        detector.escolher(frase, meu, outro, detectado, palpiteTR()) { de ->
            fim(de, if (de.codigo == meu.codigo) outro else meu)
        }
    }

    /** Traduz a frase enquanto a pessoa ainda fala (sem acumular pedidos). */
    private fun traduzirParcialTR() {
        if (parcialEmVoo) { parcialPendente = true; return }
        val alvo = vivoTraducao ?: return
        val frase = parcialAtual
        parcialEmVoo = true
        parcialPendente = false
        parTR(frase, null) { de, para ->
            motor.traduzir(de, para, frase,
                aoBaixar = { trStatus.text = "Baixando ${para.nome} pela primeira vez (só uma vez)…" },
                ok = { trad ->
                    parcialEmVoo = false
                    if (vivoTraducao === alvo) {
                        alvo.text = trad
                        alvo.setTextColor(fraco)
                        rolarFimTR()
                    }
                    if (parcialPendente && vivoTraducao != null) traduzirParcialTR()
                },
                erro = { msg -> parcialEmVoo = false; trStatus.text = msg })
        }
    }

    private fun finalTR(frase: String, detectado: String? = null) {
        val o = vivoOriginal ?: novoBlocoTR().also { vivoTraducao = it.second }.first
        val t = vivoTraducao!!
        vivoOriginal = null; vivoTraducao = null
        parcialAtual = ""; parcialPendente = false
        o.text = frase
        if (!falarTR) h.post { ouvirTR() } // volta a escutar na hora para não perder a próxima frase
        else { origem = null; trStatus.text = "Traduzindo…" }
        parTR(frase, detectado) { de, para ->
            ultimoFalante = de
            o.text = "${de.bandeira} $frase"
            motor.traduzir(de, para, frase,
                ok = { trad ->
                    t.text = "${para.bandeira} $trad"
                    t.setTextColor(texto)
                    rolarFimTR()
                    historico.adicionar(de, para, frase, trad)
                    if (falarTR && trAtivo) {
                        trStatus.text = "Falando em ${para.nome}…"
                        voz.falar(trad, para) { ouvirTR() }
                    }
                },
                erro = { msg ->
                    trStatus.text = msg
                    if (falarTR) h.postDelayed({ ouvirTR() }, 500)
                })
        }
    }

    // ======================================================================
    // Aba TEXTO
    // ======================================================================

    private lateinit var txtEntrada: EditText
    private lateinit var txtSaida: TextView
    private lateinit var txtMic: TextView
    private var ultimaTraducao = ""

    private fun montarTexto(): View {
        val rol = ScrollView(this)
        val tela = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(10), px(4), px(10), px(10))
        }
        txtEntrada = EditText(this).apply {
            textSize = 18f; setTextColor(texto); setHintTextColor(fraco)
            hint = "Escreva em ${meu.nome}…"
            background = fundo(cartao, 14)
            setPadding(px(14), px(12), px(14), px(12))
            minLines = 4; gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        tela.addView(txtEntrada, lp(MP, WC))

        val linha = LinearLayout(this).apply { setPadding(0, px(8), 0, px(8)) }
        txtMic = botao("🎤 Ditar") {
            if (origem == Origem.DITADO) { pararTudo(); return@botao }
            if (!pedirMicrofone()) return@botao
            origem = Origem.DITADO
            txtMic.background = fundo(vermelho, 12)
            ouvinte.ouvir(meu, false)
        }
        val limpar = botao("Limpar") { txtEntrada.setText(""); txtSaida.text = ""; ultimaTraducao = "" }
        val traduzir = botao("Traduzir", azul) { traduzirTexto() }
        linha.addView(txtMic, lp(0, WC, 1f).apply { rightMargin = px(4) })
        linha.addView(limpar, lp(0, WC, 1f).apply { leftMargin = px(4); rightMargin = px(4) })
        linha.addView(traduzir, lp(0, WC, 1.3f).apply { leftMargin = px(4) })
        tela.addView(linha, lp(MP, WC))

        txtSaida = tv("", 22f, texto, true).apply {
            background = fundo(cartao, 14)
            setPadding(px(14), px(14), px(14), px(14))
            minHeight = px(110)
            setTextIsSelectable(true)
        }
        tela.addView(txtSaida, lp(MP, WC))

        val linha2 = LinearLayout(this).apply { setPadding(0, px(8), 0, 0) }
        linha2.addView(botao("🔊 Ouvir") {
            if (ultimaTraducao.isNotBlank() && !voz.falar(ultimaTraducao, outro))
                aviso("Voz em ${outro.nome} não instalada (⚙ › Voz do celular)")
        }, lp(0, WC, 1f).apply { rightMargin = px(4) })
        linha2.addView(botao("Copiar") { copiar(ultimaTraducao) }, lp(0, WC, 1f).apply { leftMargin = px(4); rightMargin = px(4) })
        linha2.addView(botao("Enviar") { compartilhar(ultimaTraducao) }, lp(0, WC, 1f).apply { leftMargin = px(4) })
        tela.addView(linha2, lp(MP, WC))
        rol.addView(tela)
        return rol
    }

    private fun traduzirTexto() {
        val frase = txtEntrada.text.toString().trim()
        if (frase.isEmpty()) return
        esconderTeclado()
        txtSaida.text = "Traduzindo…"
        val de = meu; val para = outro
        motor.traduzir(de, para, frase,
            aoBaixar = { txtSaida.text = "Baixando ${para.nome} pela primeira vez (só uma vez)…" },
            ok = { trad ->
                ultimaTraducao = trad
                txtSaida.text = trad
                historico.adicionar(de, para, frase, trad)
            },
            erro = { msg -> txtSaida.text = msg })
    }

    private fun esconderTeclado() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }
    }

    private fun copiar(t: String) {
        if (t.isBlank()) return
        val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("Tradução", t))
        aviso("Copiado")
    }

    private fun compartilhar(t: String) {
        if (t.isBlank()) return
        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, t) }
        startActivity(Intent.createChooser(i, "Enviar"))
    }

    // ======================================================================
    // Aba HISTÓRICO
    // ======================================================================

    private lateinit var histLista: LinearLayout

    private fun montarHistorico(): View {
        val tela = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(10), px(4), px(10), px(10))
        }
        val linha = LinearLayout(this).apply { setPadding(0, 0, 0, px(8)) }
        linha.addView(botao("Enviar tudo") {
            val fmt = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
            val txt = historico.lista().joinToString("\n\n") {
                "${fmt.format(Date(it.hora))}  ${Idiomas.por(it.de).nome} → ${Idiomas.por(it.para).nome}\n${it.original}\n${it.traducao}"
            }
            compartilhar(txt)
        }, lp(0, WC, 1f).apply { rightMargin = px(4) })
        linha.addView(botao("Apagar tudo") {
            AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setMessage("Apagar todo o histórico?")
                .setPositiveButton("Apagar") { _, _ -> historico.limpar(); recarregarHistorico() }
                .setNegativeButton("Cancelar", null)
                .show()
        }, lp(0, WC, 1f).apply { leftMargin = px(4) })
        tela.addView(linha, lp(MP, WC))
        val rol = ScrollView(this)
        histLista = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        rol.addView(histLista)
        tela.addView(rol, lp(MP, 0, 1f))
        return tela
    }

    private fun recarregarHistorico() {
        histLista.removeAllViews()
        val itens = historico.lista().asReversed()
        if (itens.isEmpty()) {
            histLista.addView(tv("Nenhuma tradução ainda.", 15f, fraco).apply { setPadding(px(6), px(20), px(6), 0) })
            return
        }
        val fmt = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
        for (it in itens) {
            val de = Idiomas.por(it.de); val para = Idiomas.por(it.para)
            val bloco = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = fundo(cartao, 14)
                setPadding(px(12), px(10), px(12), px(10))
            }
            bloco.addView(tv("${fmt.format(Date(it.hora))}   ${de.bandeira} → ${para.bandeira}", 12f, fraco))
            bloco.addView(tv(it.original, 15f, fraco).apply { setPadding(0, px(4), 0, 0) })
            bloco.addView(tv(it.traducao, 18f, texto, true).apply { setPadding(0, px(2), 0, 0) })
            val item = it
            bloco.setOnClickListener { voz.falar(item.traducao, para) }
            bloco.setOnLongClickListener { copiar(item.traducao); true }
            histLista.addView(bloco, lp(MP, WC).apply { bottomMargin = px(8) })
        }
        histLista.addView(tv("Toque para ouvir • segure para copiar", 12f, fraco).apply {
            gravity = Gravity.CENTER; setPadding(0, px(6), 0, px(6))
        })
    }

    // ======================================================================
    // Menu ⚙
    // ======================================================================

    private fun abrirMenu() {
        pararTudo()
        val vel = when { voz.velocidade < 0.9f -> "Lenta"; voz.velocidade > 1.1f -> "Rápida"; else -> "Normal" }
        val opcoes = arrayOf(
            "Baixar todos os idiomas agora",
            "Velocidade da voz: $vel",
            "Voz do celular (instalar vozes)",
            "Sobre"
        )
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Configurações")
            .setItems(opcoes) { _, k ->
                when (k) {
                    0 -> baixarTodos()
                    1 -> escolherVelocidade()
                    2 -> abrirConfigVoz()
                    3 -> sobre()
                }
            }
            .show()
    }

    private fun baixarTodos() {
        val d = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Baixando idiomas")
            .setMessage("Começando… (cerca de 30 MB por idioma)")
            .setCancelable(false)
            .show()
        motor.baixarTodos(
            progresso = { feito, total -> d.setMessage("$feito de $total idiomas…") },
            fim = { falhas ->
                d.dismiss()
                aviso(if (falhas == 0) "Todos os idiomas baixados. A tradução agora funciona até sem internet."
                      else "Faltaram $falhas idioma(s). Verifique a internet e tente de novo.")
            })
    }

    private fun escolherVelocidade() {
        val nomes = arrayOf("Lenta", "Normal", "Rápida")
        val valores = floatArrayOf(0.8f, 1.0f, 1.25f)
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Velocidade da voz")
            .setItems(nomes) { _, k ->
                voz.velocidade = valores[k]
                prefs.edit().putFloat("velocidade", valores[k]).apply()
                voz.falar("Olá, esta é a velocidade da voz.", Idiomas.por("pt"))
            }
            .show()
    }

    private fun abrirConfigVoz() {
        val tentativas = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent("android.speech.tts.engine.INSTALL_TTS_DATA")
        )
        for (i in tentativas) {
            try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: Exception) {}
        }
        aviso("Abra Configurações › Idioma › Saída de texto para voz")
    }

    private fun sobre() {
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Tradutor ${BuildConfig.VERSION_NAME}")
            .setMessage(
                "Tradução em tempo real entre Português, Inglês, Espanhol, Francês, Alemão e Italiano.\n\n" +
                "• Conversa: cada um fala no seu idioma e o celular traduz e fala.\n" +
                "• Automático: escuta sem parar, descobre qual dos dois idiomas foi falado e traduz para o outro, sem tocar na tela.\n" +
                "• Texto: escreva ou dite e traduza.\n\n" +
                "O reconhecimento de voz usa a internet. A tradução baixa cada idioma uma vez e depois funciona no celular.\n\n" +
                "Criado por Luiz Alberto Cardoso\ntecsattv@gmail.com"
            )
            .setPositiveButton("OK", null)
            .show()
    }

    // ======================================================================
    // Eventos do reconhecimento de voz
    // ======================================================================

    override fun aoComecar() {}

    override fun aoNivel(rms: Float) {
        val b = when (origem) {
            Origem.EU -> convBaixoBotao
            Origem.OUTRO -> convCimaBotao
            Origem.AUTO_CONV -> {
                val s = 1f + ((rms + 2f) / 12f).coerceIn(0f, 1f) * 0.18f
                convCimaBotao.scaleX = s; convCimaBotao.scaleY = s
                convBaixoBotao.scaleX = s; convBaixoBotao.scaleY = s
                return
            }
            else -> return
        }
        val s = 1f + ((rms + 2f) / 12f).coerceIn(0f, 1f) * 0.18f
        b.scaleX = s; b.scaleY = s
    }

    override fun aoParcial(texto: String) {
        when (origem) {
            Origem.EU -> convBaixoTexto.text = texto
            Origem.OUTRO -> convCimaTexto.text = texto
            Origem.AUTO_CONV -> parcialAutoConv(texto)
            Origem.TEMPO_REAL -> parcialTR(texto)
            Origem.DITADO -> {}
            null -> {}
        }
    }

    override fun aoFinal(texto: String, idiomaDetectado: String?) {
        when (origem) {
            Origem.EU -> finalConversa(Origem.EU, texto)
            Origem.OUTRO -> finalConversa(Origem.OUTRO, texto)
            Origem.AUTO_CONV -> finalAutoConv(texto, idiomaDetectado)
            Origem.TEMPO_REAL -> finalTR(texto, idiomaDetectado)
            Origem.DITADO -> {
                origem = null
                txtMic.background = fundo(cartao2, 12)
                val atual = txtEntrada.text.toString()
                txtEntrada.setText(if (atual.isBlank()) texto else "$atual $texto")
                txtEntrada.setSelection(txtEntrada.text.length)
                traduzirTexto()
            }
            null -> {}
        }
    }

    override fun aoErro(codigo: Int) {
        val o = origem ?: return
        val semFala = codigo == SpeechRecognizer.ERROR_NO_MATCH || codigo == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
        val ocupado = codigo == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || codigo == SpeechRecognizer.ERROR_CLIENT
        val semRede = codigo == SpeechRecognizer.ERROR_NETWORK || codigo == SpeechRecognizer.ERROR_NETWORK_TIMEOUT || codigo == SpeechRecognizer.ERROR_SERVER || codigo == 11
        val idiomaFalta = codigo == 12 || codigo == 13
        if (codigo == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
            pararTudo(); pedirMicrofone(); return
        }
        if (ocupado) ouvinte.reiniciar()

        when (o) {
            Origem.TEMPO_REAL -> {
                // se a frase ficou só no parcial, aproveita como final
                if (parcialAtual.isNotBlank() && vivoOriginal != null) { finalTR(parcialAtual); return }
                when {
                    idiomaFalta -> { pararTudo(); trStatus.text = msgIdioma(trDe) }
                    semRede -> { trStatus.text = "Sem internet para o reconhecimento de voz… tentando de novo"; h.postDelayed({ ouvirTR() }, 2000) }
                    ocupado -> h.postDelayed({ ouvirTR() }, 400)
                    else -> h.postDelayed({ ouvirTR() }, if (semFala) 60L else 300L)
                }
            }
            Origem.AUTO_CONV -> {
                if (parcialConv.isNotBlank() && !idiomaFalta && !semRede) { finalAutoConv(parcialConv, null); return }
                when {
                    idiomaFalta -> { pararTudo(); convStatus.text = msgIdioma(palpiteConv()) }
                    semRede -> { convStatus.text = "Sem internet para o reconhecimento de voz… tentando de novo"; h.postDelayed({ ouvirAutoConv() }, 2000) }
                    ocupado -> h.postDelayed({ ouvirAutoConv() }, 400)
                    else -> h.postDelayed({ ouvirAutoConv() }, if (semFala) 60L else 300L)
                }
            }
            Origem.EU, Origem.OUTRO -> {
                val idioma = if (o == Origem.EU) meu else outro
                val (orig, princ) = if (o == Origem.EU) convBaixoOriginal to convBaixoTexto else convCimaOriginal to convCimaTexto
                // se ouviu algo parcial, usa
                val parcial = princ.text.toString()
                if (parcial.isNotBlank() && !idiomaFalta && !semRede) { finalConversa(o, parcial); return }
                if (ocupado && tentativas < 3) {
                    tentativas++
                    h.postDelayed({ ouvirConversa(o) }, 400)
                    return
                }
                origem = null
                telaLigada(false)
                orig.text = "${idioma.bandeira} ${idioma.toque}"
                convStatus.text = when {
                    idiomaFalta -> msgIdioma(idioma)
                    semRede -> "Sem internet para o reconhecimento de voz"
                    semFala -> "Não entendi. Toque no microfone e fale de novo."
                    else -> "Erro no reconhecimento de voz ($codigo). Tente de novo."
                }
                atualizarConversa()
            }
            Origem.DITADO -> {
                origem = null
                txtMic.background = fundo(cartao2, 12)
                if (idiomaFalta) aviso(msgIdioma(meu)) else if (semRede) aviso("Sem internet para o reconhecimento de voz")
            }
        }
    }

    private fun msgIdioma(i: Idioma) =
        "O reconhecimento de voz em ${i.nome} não está disponível. Instale o idioma no app Google › Voz."

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] != PackageManager.PERMISSION_GRANTED)
            aviso("Sem o microfone o app só traduz texto")
    }
}
