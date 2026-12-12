# Tradutor

App Android de **tradução em tempo real** por voz entre seis idiomas:
🇧🇷 Português · 🇬🇧 Inglês · 🇪🇸 Espanhol · 🇫🇷 Francês · 🇩🇪 Alemão · 🇮🇹 Italiano

Criado por Luiz Alberto Cardoso — tecsattv@gmail.com

## Baixar

Cada mudança enviada para `main` compila o APK automaticamente (GitHub Actions).
O APK fica em **Releases** (`Tradutor-vX.Y.Z.apk`).

## Como funciona

Ao abrir aparece a **tela de abertura** animada: um globo com dois balões de fala ("Olá!" e outro que vai trocando: Hello, ¡Hola!, Bonjour, Hallo, Ciao), o nome, as bandeiras dos idiomas, a versão e o autor, por cerca de 2,5 segundos — toque para pular.

No topo escolha **o seu idioma** e **o idioma da outra pessoa** (o botão ⇄ troca os dois).

### Conversa
O celular fica no meio, entre as duas pessoas. A parte de **baixo** é sua, a de **cima** é da outra pessoa (fica **virada** para ela ler de frente; dá para desvirar).
- **🔀 Automático** (ligado por padrão): toque **uma vez** em qualquer microfone e pronto — o app ouve os dois idiomas, descobre quem falou, mostra a frase no lado de quem falou, a tradução no lado do outro e **fala em voz alta**. Depois volta a ouvir sozinho. A última tradução fica na tela até a próxima frase. Toque num microfone de novo para parar.
- Com o automático desligado: cada um toca no seu 🎤 antes de falar (o botão da outra pessoa vem escrito no idioma dela).

### Automático (antes "Tempo real")
Escuta **sem parar** e vai mostrando a tradução enquanto a pessoa fala (em cinza enquanto ainda fala, em branco quando a frase termina).
- **Detecção automática** (ligada por padrão): o app ouve os **dois idiomas** escolhidos no topo, descobre qual foi falado e traduz para o outro, falando em voz alta. Fala em português → sai em francês; fala em francês → sai em português — a conversa inteira **sem tocar na tela**.
  - O reconhecimento do Google recebe os dois idiomas ao mesmo tempo; depois o idioma da frase é confirmado no celular (ML Kit Language ID). Se não der para saber, o app supõe que quem fala é a pessoa que não falou por último.
- Com a detecção desligada, traduz numa direção fixa (**⇅ Inverter** troca a direção).
- **Falar tradução**: lê cada frase em voz alta (enquanto fala, o app pausa a escuta para não ouvir a si mesmo).
- **A− / A+** muda o tamanho da letra; 🗑 limpa a tela.

### Texto
Escreva (ou dite com 🎤) no seu idioma, toque **Traduzir**; dá para ouvir, copiar ou enviar a tradução.

### Histórico
Guarda as últimas 300 traduções no celular. Toque para ouvir, segure para copiar, "Enviar tudo" compartilha a lista.

### ⚙ Configurações
- **Baixar todos os idiomas agora** — deixa a tradução pronta para funcionar sem internet.
- **Velocidade da voz** — lenta, normal ou rápida.
- **Voz do celular** — abre as configurações de texto-para-voz para instalar vozes que faltem.

## Tecnologia

- Kotlin, telas montadas em código (sem bibliotecas de interface), minSdk 23.
- **Reconhecimento de voz**: `SpeechRecognizer` do Android (Google) com resultados parciais — usa a internet.
- **Detecção do idioma**: Google ML Kit Language ID (no celular).
- **Tradução**: Google ML Kit Translate — baixa cada idioma uma vez (~30 MB) e traduz no próprio celular.
- **Voz**: `TextToSpeech` do Android.
- APK assinado com chave fixa (`app/tradutor.keystore`) para as atualizações instalarem por cima.

## Observações

- Precisa do app **Google** instalado (é ele que faz o reconhecimento de voz).
- Durante uma chamada de voz (ou outro app usando o microfone) o tradutor não consegue ouvir.
- Se aparecer "reconhecimento em X não disponível", instale o idioma em app Google › Configurações › Voz.

## Versões

- **1.3.0** — tela de abertura animada (globo, balões de fala em vários idiomas, versão e autor).
- **1.2.0** — Conversa automática (detecta o idioma e responde sozinha, sem tocar na tela; não apaga mais a tradução ao voltar a ouvir). Respostas mais rápidas: espera menos silêncio no fim da frase, vai traduzindo enquanto a pessoa fala e reaproveita essa tradução, e já deixa o par de idiomas carregado ao abrir o app.
- **1.1.0** — aba Automático com detecção automática do idioma (conversa toda por voz, sem tocar na tela); nomes das abas não ficam mais cortados.
- **1.0.0** — primeira versão: Conversa (com mãos livres e tela virada), Tempo real, Texto, Histórico e configurações.
