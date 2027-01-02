# TidyTV PT-BR — Liquid Glass, Vidro & Busca por Voz SmartTube

Customização em **Português (PT-BR)** do aplicativo oficial de código aberto [**TidyTV**](https://github.com/jolan94/tidytv) (`v0.13.0`, licença MIT), mantendo todas as funcionalidades reais — conexão ADB sem fio com pareamento, mais de 500 listas testadas de limpeza, controle remoto com touchpad e captura de tela, envio de arquivos, bloqueio de anúncios via DNS privado, diagnóstico e restauração segura.

## Download direto (v2.5.0)

- **[Baixar TidyTV-PTBR-LiquidGlass-v2.5.0.apk](https://github.com/lukas109a-sys/TidyTV-LiquidGlass/releases/download/v2.5.0/TidyTV-PTBR-LiquidGlass-v2.5.0.apk)**
- Página da Release: [v2.5.0](https://github.com/lukas109a-sys/TidyTV-LiquidGlass/releases/tag/v2.5.0)

> **Atualizando da v2.2.0:** instale por cima, abra **Linux Desktop** e toque em **Ativar Modo Ultra-Leve (Openbox + 720p, ~20s)** — não precisa reinstalar o Termux!

## O que foi adicionado nesta edição

1. **Modo Escuro + Modo Claro selecionável no app (v2.5.0)**
   - Visual limpo e discreto com botão **Claro / Escuro** no topo da tela inicial e na central **Minha TV** — escolha o modo que preferir a qualquer hora (salvo automaticamente).
   - Ícone e cores originais do TidyTV restaurados.
2. **Launchers "Nova 1" e "Nova 2" (v2.4.0+)**
   - **Nova 1 — Minimalista Claro:** fundo claro alabastro, dock em cápsula branca, textos escuros e nomes sempre visíveis.
   - **Nova 2 — Curvas de Luz:** ondas neon roxo/azul, blocos uniformes com borda lavanda e dock em vidro violeta.
   - Escolha no app (etapa **Tela inicial**) ou na TV em *Configurações do launcher → Estilo visual*.

3. **Linux Desktop Ultra-Leve + Modo Foco Total na TV Box (v2.3.0)**
   - **Modo Foco Total (trava/congela o resto da TV enquanto usa o PC):** fecha apps pesados em segundo plano (YouTube, Netflix, Play Store, Assistente, Chromecast, launcher), pausa animações do Android e dedica a RAM livre ao PC.
   - **Modo Ultra-Leve (Openbox + barra Tint2 + PCManFM):** consome apenas **~60 MB de RAM** (contra ~300 MB do XFCE), em **1280×720 HD** esticado em tela cheia (2× a 9× menos pixels para a TV Box desenhar).
   - **Dieta automática de RAM no Firefox** + **navegador super leve Falkon** + compositor/sombras do XFCE desativados.
   - Botão **Sair do Modo PC e liberar TV** para encerrar tudo e devolver 100% da RAM para a TV na hora.

4. **Launcher Liquid Glass estilo iPhone (iOS 26 / tvOS 26) — compilada no módulo `:tvhome`**
   - Blocos de aplicativos em **vidro cristalino translúcido**, bordas especulares diagonais, dock flutuante em vidro líquido e seletor nativo **`Liquid Glass | Nova 1 | Nova 2 | Vidro | Padrão`** nas configurações da TV.

5. **Botão de voz do controle físico da TV → SmartTube (fallback YouTube) — módulo `:tvvoice`**
   - Novo card **Botão de voz** na central **Minha TV**: ativa em 1 toque o redirecionamento do botão de voz do controle remoto direto para o **SmartTube** (fallback YouTube).

6. **Base oficial real do TidyTV (`jolan94/tidytv` v0.13.0) 100% em Português (PT-BR)**
   - Interface original completa com mascotes, fonte Nunito, Kadb com pareamento wireless, Conscrypt, mais de **500 listas de debloat** e backup automático reversível.

## Como instalar e conectar na Smart TV (sem PC)

1. Baixe e instale `TidyTV-PTBR-LiquidGlass-v2.5.0.apk` no seu celular Android (Android 8.0 ou superior).
2. Na Smart TV Android TV / Google TV, ative as **Opções do desenvolvedor**:
   - **Configurações → Sistema → Sobre** → toque 7 vezes em **Número da versão / Build**.
3. Em **Opções do desenvolvedor**, ative a **Depuração USB** e a **Depuração de rede** (ou **Depuração sem fio**).
4. Com o celular e a TV na mesma rede Wi-Fi, abra o **TidyTV**, toque em conectar, aceite a permissão na tela da TV (ou informe o código de pareamento).
5. Em **Tela inicial**, escolha **Liquid Glass** para instalar a launcher atualizada (estilo iPhone iOS 26); em **Botão de voz**, ative o direcionamento do controle remoto físico para o **SmartTube**.
6. Ao terminar de configurar, o próprio app guia você a desativar a depuração se desejar.

## Como compilar localmente

```bash
git clone --recurse-submodules https://github.com/lukas109a-sys/TidyTV-LiquidGlass.git
cd TidyTV-LiquidGlass
./gradlew :core:test :adb:test :tvhome:testDebugUnitTest
./gradlew :app:assembleRelease
```

O APK gerado fica em `app/build/outputs/apk/release/app-release.apk`.

## Créditos e Licença (MIT)

Este projeto mantém a licença **MIT** ([LICENSE](LICENSE)) e os devidos créditos ([NOTICE](NOTICE)) aos projetos originais de código aberto:

- [**jolan94/tidytv**](https://github.com/jolan94/tidytv) — aplicativo base TidyTV (MIT)
- [**Gathin23/cleanyourtv**](https://github.com/Gathin23/cleanyourtv) — listas de debloat, temas de vidro e launcher estilo Apple TV (`cleanyourtv-home.apk`, MIT)
- [**Ansub/tv-detox**](https://github.com/Ansub/tv-detox) — launcher minimalista (`tvhome.apk`, MIT)
- [**yuliskov/SmartTube**](https://github.com/yuliskov/SmartTube) — app de vídeo suportado pela busca por voz (não embutido; deve estar instalado na TV)
