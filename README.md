# TidyTV PT-BR — Liquid Glass, Vidro & Busca por Voz SmartTube

Customização em **Português (PT-BR)** do aplicativo oficial de código aberto [**TidyTV**](https://github.com/jolan94/tidytv) (`v0.13.0`, licença MIT), mantendo todas as funcionalidades reais — conexão ADB sem fio com pareamento, mais de 500 listas testadas de limpeza, controle remoto com touchpad e captura de tela, envio de arquivos, bloqueio de anúncios via DNS privado, diagnóstico e restauração segura.

## Download direto (v2.1.0)

- **[Baixar TidyTV-PTBR-LiquidGlass-v2.1.0.apk](https://github.com/lukas109a-sys/TidyTV-LiquidGlass/releases/download/v2.1.0/TidyTV-PTBR-LiquidGlass-v2.1.0.apk)**
- Página da Release: [v2.1.0](https://github.com/lukas109a-sys/TidyTV-LiquidGlass/releases/tag/v2.1.0)

> **Atualizando da v2.0.0:** basta instalar o APK por cima (`com.tidytv.liquidglass`). Na TV, entre em **Tela inicial → Liquid Glass** (se aparecer aviso de assinatura da launcher anterior, toque em **Substituir**) e ative **Botão de voz** na central **Minha TV**.

## O que foi adicionado nesta edição

1. **Launcher Liquid Glass estilo iPhone (iOS 26 / tvOS 26) — compilada no módulo `:tvhome`**
   - Blocos de aplicativos em **vidro cristalino translúcido** deixando o papel de parede atravessar cada card, com **bordas especulares diagonais**, brilho superior de lente e **dock flutuante em vidro líquido**.
   - **Opção nativa `Liquid Glass` direto na TV**: segure OK em **Configurações → Configurações do launcher → Estilo visual** para alternar entre **`Liquid Glass`**, **`Vidro`** e **`Padrão`** a qualquer momento.
   - Outros visuais incluídos: **Vidro**, **Galeria de Vidro**, **Vidro Noturno**, **Aurora**, **Cenas**, **Clássico**, **Simples** (54 KB), **Projectivy** e opção de enviar **sua própria foto em 1080p ou 4K**.

2. **Botão de voz do controle físico da TV → SmartTube (fallback YouTube) — módulo `:tvvoice`**
   - Novo card **Botão de voz** no menu principal (**Minha TV**): em 1 toque instala e ativa o módulo leve `TidyTV Voz` (`com.tidytv.voice`) na TV via Wi-Fi.
   - Mantém o reconhecimento de voz em português do Google intacto (para o microfone Bluetooth do controle remoto continuar funcionando) e redireciona o botão de voz / Google Assistente (4 bolinhas) direto para o **SmartTube** (ou **YouTube** caso o SmartTube não esteja instalado).
   - **100% reversível** pelo próprio menu **Botão de voz** ou por **Restaurar**.
   - Também inclui busca por voz direto do **celular** (na tela **Minha TV** e no **Controle Remoto**).

3. **Base oficial real do TidyTV (`jolan94/tidytv` v0.13.0) 100% em Português (PT-BR)**
   - Interface original completa com mascotes, fonte Nunito, Kadb com pareamento wireless, Conscrypt e backup automático reversível.
   - Mais de **500 listas de debloat** embarcadas (offline) a partir do submódulo [`Gathin23/cleanyourtv`](https://github.com/Gathin23/cleanyourtv).

## Como instalar e conectar na Smart TV (sem PC)

1. Baixe e instale `TidyTV-PTBR-LiquidGlass-v2.1.0.apk` no seu celular Android (Android 8.0 ou superior).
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
