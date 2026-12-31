# TidyTV Liquid Glass

Aplicativo Android nativo multi-módulo em **Kotlin + Jetpack Compose** para otimizar, controlar e personalizar sua **Android TV / Google TV** via Wi-Fi (ADB), sem precisar de PC ou root.

---

## Baixar e Instalar (APK Pronto)

1. Acesse a aba **[Releases](../../releases/latest)** deste repositório e baixe:
   - **`TidyTV-LiquidGlass-v1.0.0.apk`** — Aplicativo principal para o **celular** (já contém o módulo de launchers da Smart TV embutido em `assets/tvlauncher.apk`).
   - **`TidyTV-Launcher-TV-v1.0.0.apk`** *(opcional)* — APK avulso da launcher para instalação manual direta na TV, se desejar.
2. No celular Android, abra o APK baixado e autorize **Instalar apps desconhecidos** quando solicitado.
3. Na aba **Actions** você também encontra o artefato mais recente **`TidyTV-LiquidGlass-APK`** compilado automaticamente pelo GitHub Actions.

---

## Recursos Principais

### Módulo do Celular (`:app` — `com.tidytv.clone`)
- **Conexão ADB real via Wi-Fi (`dadb` na porta 5555)** com par de chaves RSA persistente, varredura automática da sub-rede local, conexão manual por IP e guia passo a passo do Modo Desenvolvedor.
- **Visual Liquid Glass** com fundo luminoso translúcido, cards de vidro coloridos e status em tempo real de armazenamento livre e RAM livre:
  - **Tidy up**: backup local automático e desativação reversível (`pm disable-user --user 0`) de anúncios, telemetria, bloatware pré-instalado, assistente de voz, OTA e apps de streaming selecionados.
  - **Remote**: D-Pad circular + Touchpad por gestos, envio de texto/teclado, Power, Back/Home/Menu, volume/mudo, mídia e atalhos rápidos de streaming.
  - **Send files**: envio de fotos, vídeos, músicas, documentos ou APKs direto para `/sdcard/Download/` da TV (`dadb.push`).
  - **Home screen**: instalação e ativação automática das 4 launchers embutidas via ADB, com backup e restauração da tela original, além de atalho opcional para o **Projectivy Launcher** na Play Store da TV.
  - **Apps**: listagem e gerenciamento de apps instalados e pré-instalados (ativar, desativar ou desinstalar apps de usuário).
  - **Check my TV**: diagnóstico de modelo, fabricante, versão do Android TV, IP, armazenamento, RAM, total de pacotes e status do bloqueio DNS.
  - **Free up**: limpeza segura de cache de todos os apps (`pm trim-caches 999G`).
  - **Block ads**: ativação/desativação de DNS privado bloqueador (`dns.adguard-dns.com`).
  - **Restore**: restauração individual ou completa de pacotes desativados, launcher original e DNS padrão.

### Módulo da Smart TV (`:tvlauncher` — `com.tidytv.launcher`) — 4 Launchers Embutidas
Compilado e embutido automaticamente no APK do celular (`:app:bundleTvLauncher`):
1. **Simple (Clean)** — grade minimalista sem anúncios.
2. **Apple TV Style** — banner em foco no topo e dock de vidro embaixo.
3. **Liquid Glass TV** — fundo luminoso, relógio/cápsula flutuante translúcida e blocos de apps com destaque no foco.
4. **Minimal Compact** — grade ultraleve de 4 colunas para TVs com pouca RAM.

---

## Como ativar a Depuração USB na Smart TV
1. Na TV, abra **Configurações → Sistema → Sobre**.
2. Role até **Build do SO do Android TV** e pressione **OK** várias vezes até ativar o modo desenvolvedor.
3. Volte em **Sistema → Opções do desenvolvedor** e ative **Depuração USB**.
4. Confira o endereço IP da TV em **Configurações → Rede e Internet**.
5. Conecte pelo app no celular (na mesma rede Wi-Fi), marque **Sempre permitir** e toque em **Permitir** na tela da TV.

---

## Compilar Localmente ou na Nuvem
- **Requisitos locais**: JDK 17+, Android SDK 34.
- **Comando**:
  ```bash
  ./gradlew :app:bundleTvLauncher :app:assembleDebug
  ```
- **Saídas**:
  - `app/build/outputs/apk/debug/app-debug.apk` (app do celular com `assets/tvlauncher.apk` embutido)
  - `tvlauncher/build/outputs/apk/debug/tvlauncher-debug.apk` (launcher da TV avulsa)
- **GitHub Actions**: o workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) compila automaticamente a cada push na `main`, PR ou disparo manual, e cria Releases automaticamente ao enviar tags `v*`.
