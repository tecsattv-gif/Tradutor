# Tradutor

App Android de **tradução em tempo real** por voz entre seis idiomas:
🇧🇷 Português · 🇬🇧 Inglês · 🇪🇸 Espanhol · 🇫🇷 Francês · 🇩🇪 Alemão · 🇮🇹 Italiano

Criado por Luiz Alberto Cardoso — tecsattv@gmail.com

## Baixar

Cada mudança enviada para `main` compila o APK automaticamente (GitHub Actions).
O APK fica em **Releases** (`Tradutor-vX.Y.Z.apk`).

## Como funciona

No topo escolha **o seu idioma** e **o idioma da outra pessoa** (o botão ⇄ troca os dois).

### Conversa
O celular fica no meio, entre as duas pessoas.
- A parte de **baixo** é sua: toque no 🎤, fale no seu idioma; a tradução aparece na parte de cima e o celular **fala em voz alta** no idioma da outra pessoa.
- A parte de **cima** é da outra pessoa (fica **virada** para ela ler de frente; dá para desvirar). O botão dela vem escrito no idioma dela.
- **Mãos livres**: depois de cada tradução falada, o app já começa a escutar a outra pessoa sozinho — a conversa segue sem tocar na tela.

### Tempo real
Escuta **sem parar** e vai mostrando a tradução enquanto a pessoa fala (em cinza enquanto ainda fala, em branco quando a frase termina).
- Por padrão traduz do idioma da outra pessoa para o seu; **⇅ Inverter** troca a direção.
- **Falar tradução**: lê cada frase em voz alta (enquanto fala, o app pausa a escuta).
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
- **Tradução**: Google ML Kit Translate — baixa cada idioma uma vez (~30 MB) e traduz no próprio celular.
- **Voz**: `TextToSpeech` do Android.
- APK assinado com chave fixa (`app/tradutor.keystore`) para as atualizações instalarem por cima.

## Observações

- Precisa do app **Google** instalado (é ele que faz o reconhecimento de voz).
- Se aparecer "reconhecimento em X não disponível", instale o idioma em app Google › Configurações › Voz.

## Versões

- **1.0.0** — primeira versão: Conversa (com mãos livres e tela virada), Tempo real, Texto, Histórico e configurações.
