# TidyTV PT-BR — Liquid Glass, Vidro & Busca por Voz SmartTube

Customização em **Português (PT-BR)** do aplicativo oficial de código aberto [**TidyTV**](https://github.com/jolan94/tidytv) (`v0.13.0`, licença MIT), mantendo todas as funcionalidades reais — conexão ADB sem fio com pareamento, mais de 500 listas testadas de limpeza, controle remoto com touchpad e captura de tela, envio de arquivos, bloqueio de anúncios via DNS privado, diagnóstico e restauração segura.

## Download direto (v2.0.0)

- **[Baixar TidyTV-PTBR-LiquidGlass-v2.0.0.apk](https://github.com/lukas109a-sys/TidyTV-LiquidGlass/releases/download/v2.0.0/TidyTV-PTBR-LiquidGlass-v2.0.0.apk)**
- Página da Release: [v2.0.0](https://github.com/lukas109a-sys/TidyTV-LiquidGlass/releases/tag/v2.0.0)

> **Nota para quem instalou a v1.0.0:** esta versão `v2.0.0` substitui completamente o protótipo anterior e utiliza o identificador de pacote `com.tidytv.liquidglass`. Você pode desinstalar o app antigo (`com.tidytv.clone`) antes ou depois de instalar o novo.

## O que foi adicionado nesta edição

1. **Base oficial real do TidyTV (`jolan94/tidytv` v0.13.0)**
   - Interface original completa com mascotes, fonte Nunito, Kadb com pareamento wireless, Conscrypt e backup automático reversível.
   - Mais de **500 listas de debloat** embarcadas (offline) a partir do submódulo [`Gathin23/cleanyourtv`](https://github.com/Gathin23/cleanyourtv).
   - Duas launchers reais embarcadas no próprio APK (`cleanyourtv-home.apk` e `tvhome.apk`), além de integração opcional com o Projectivy pela Play Store da TV.

2. **Interface 100% em Português (PT-BR)**
   - Todas as telas, guias, avisos de segurança, diagnósticos, envio de arquivos, controle remoto, bloqueador de anúncios e cartão de compartilhamento traduzidos para PT-BR.

3. **Launchers em Liquid Glass e Vidro**
   - **Liquid Glass** *(recomendado)*: dock translúcido em vidro líquido, brilho especular, halo na cor do aplicativo e 3 papéis de parede luminosos rotativos (Safira Líquida, Aurora Cristal e Cristal Luminoso), com `locale: pt-BR`.
   - **Vidro**: dock em vidro fosco com iluminação suave e halo por aplicativo.
   - Outros visuais incluídos: **Galeria de Vidro**, **Vidro Noturno**, **Aurora**, **Cenas**, **Clássico**, **Simples** (54 KB), **Projectivy** e opção de enviar **sua própria foto em 1080p ou 4K**.

4. **Busca por voz priorizando SmartTube (fallback YouTube)**
   - Botão de microfone em destaque na tela **Minha TV** e no **Controle Remoto** (com fallback de digitação caso o celular não tenha reconhecimento de voz do Android).
   - Detecta automaticamente se há algum pacote **SmartTube** ativo na TV (`org.smarttube.stable`, `org.smarttube.beta`, `com.teamsmart.videomanager.tv`, `com.liskovsoft.smarttubetv.*`, `app.smarttube`, `org.smarttube.fdroid` e variantes) e envia a pesquisa direto para ele.
   - Só recorre ao **YouTube oficial** se nenhum SmartTube estiver instalado/ativado na TV.

## Como instalar e conectar na Smart TV (sem PC)

1. Baixe e instale `TidyTV-PTBR-LiquidGlass-v2.0.0.apk` no seu celular Android (Android 8.0 ou superior).
2. Na Smart TV Android TV / Google TV, ative as **Opções do desenvolvedor**:
   - **Configurações → Sistema → Sobre** → toque 7 vezes em **Número da versão / Build**.
3. Em **Opções do desenvolvedor**, ative a **Depuração USB** e a **Depuração de rede** (ou **Depuração sem fio**).
4. Com o celular e a TV na mesma rede Wi-Fi, abra o **TidyTV**, toque em conectar, aceite a permissão na tela da TV (ou informe o código de pareamento).
5. Use a **Limpeza**, escolha **Liquid Glass** ou **Vidro** em **Tela inicial**, e toque em **Busca por voz** para pesquisar músicas e vídeos direto no **SmartTube**.
6. Ao terminar de configurar, o próprio app guia você a desativar a depuração se desejar.

## Como compilar localmente

```bash
git clone --recurse-submodules https://github.com/lukas109a-sys/TidyTV-LiquidGlass.git
cd TidyTV-LiquidGlass
./gradlew :core:test :adb:test
./gradlew :app:assembleRelease
```

O APK gerado fica em `app/build/outputs/apk/release/app-release.apk`.

## Créditos e Licença (MIT)

Este projeto mantém a licença **MIT** ([LICENSE](LICENSE)) e os devidos créditos ([NOTICE](NOTICE)) aos projetos originais de código aberto:

- [**jolan94/tidytv**](https://github.com/jolan94/tidytv) — aplicativo base TidyTV (MIT)
- [**Gathin23/cleanyourtv**](https://github.com/Gathin23/cleanyourtv) — listas de debloat, temas de vidro e launcher estilo Apple TV (`cleanyourtv-home.apk`, MIT)
- [**Ansub/tv-detox**](https://github.com/Ansub/tv-detox) — launcher minimalista (`tvhome.apk`, MIT)
- [**yuliskov/SmartTube**](https://github.com/yuliskov/SmartTube) — app de vídeo suportado pela busca por voz (não embutido; deve estar instalado na TV)
