# Prumo — nível de bolha, inclinômetro e régua

App Android (Kotlin + Jetpack Compose + Material 3), código 100% original.

## Recursos
- **Deitado ou de pé**: a tela gira junto com o aparelho (retrato, paisagem e invertido) e os eixos são recalculados. Deitado, a bolha corre nos dois eixos; de pé, mostra o giro lateral e a inclinação da parede (prumo)
- **Nível**: tubo de vidro em barra ou circular, com troca automática
- **Ângulo**: graus, %, mm/m e inclinação de telhado (x:12), com ângulo alvo
- **Câmera**: linha de referência sobre a imagem para conferir quadros, muros e cercas
- **Régua** em cm e polegadas, com calibração por cartão de banco
- Calibração em 2 passos (corrige o desvio de fábrica do sensor): ícone de ajustes na tela Nível
- Zerar, travar leitura, som e vibração ao nivelar, tela sempre ligada
- Histórico com nome da medida e compartilhamento
- Tema claro e escuro automático

## Build pelo GitHub
1. Crie um repositório e envie esta pasta (`git init`, `git add .`, `git commit`, `git push`).
2. Abra a aba **Actions**. O workflow **Build APK** roda a cada push em `main`.
3. Ao terminar, baixe o APK em **Artifacts → prumo-debug-apk**.

## APK/AAB assinado para a Play Store
Gere um keystore e cadastre em *Settings → Secrets and variables → Actions*:

| Secret | Conteúdo |
|---|---|
| `KEYSTORE_BASE64` | `base64 -w0 release.keystore` |
| `KEYSTORE_PASSWORD` | senha do keystore |
| `KEY_ALIAS` | alias da chave |
| `KEY_PASSWORD` | senha da chave |

Com os secrets, o workflow também publica **prumo-release** (APK + AAB assinados).

## Para ajustar
- Nome/ID do app: `app/build.gradle.kts` (`applicationId`) e `res/values/strings.xml`
- Cores: `Theme.kt`
- Ícone: `res/drawable/ic_launcher_foreground.xml`
