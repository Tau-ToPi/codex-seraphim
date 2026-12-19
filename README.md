# Codex Seraphim — Det 65-Korts Ærketypiske Orakel

En privat, offline-først Android-app (`com.codexseraphim.oracle`), der samler tre integrerede kontemplative værktøjer i én samlet brugerflade:

1. **Orakel** — 65 ærketypiske kort, 4 oplægstyper, 1-kliks overførsel til de øvrige faner, rituel logbog, `.txt`-eksport og lokal `.json`-sikkerhedskopi/gendannelse.
2. **Katalysator** — Alkymistisk hexagram-geometri og elementmotor med 50-punkts balance, klangsyntese og fase-aktivering.
3. **Seksstjerne** — Seksstjernens Syntese med Det 7. Øjes klangnøgle og gemte konstellationer.

## Privatliv & Sikkerhed

- **Ingen sporing, ingen reklamer, ingen brugerkonti.**
- **Indbygget WebView Privacy Firewall:** Alle udgående netværkskald uden for appens interne `WebViewAssetLoader` (`https://appassets.androidplatform.net/`) blokeres med `403`, og cookies, geolokation samt eksterne skrifttyper er fuldstændigt deaktiveret.
- **Global auto-oversættelse uden datalæk:** 19+ sprog (inkl. RTL-understøttelse) og 5 indbyggede offline-ordbøger (`en`, `de`, `es`, `fr`, `sv`). Personlige noter, tidsstempler og konstellationsnavne er mærket `data-no-translate="true"` og sendes aldrig ud af enheden.
- **Privatlivspolitik (GitHub Pages):** https://tau-topi.github.io/codex-seraphim/privacy-policy.html

## Arkitektur

- **Native Android-skal (Kotlin):** `MainActivity`, `CodexBridge`, `CodexTranslator`, `OracleStateStore` (AndroidX `WebViewAssetLoader`, SAF `CreateDocument`/`OpenDocument`, haptik, App Shortcuts, `FLAG_KEEP_SCREEN_ON` under lydafspilning, Predictive Back).
- **Web-moduler (`app/src/main/assets/www/`):** `index.html`, `katalysator.html`, `seksstjerne.html`, `codex-core.js`, `codex-data.js`, `android-bridge.js`, `auto-translate.js`, `codex-tokens.css`.
- **Offline oversættelses-seeds (`app/src/main/assets/translations/`):** `da_to_en.json`, `da_to_de.json`, `da_to_es.json`, `da_to_fr.json`, `da_to_sv.json`.

## Byg & Test

```bash
# Kør alle unit- og stresstests
./gradlew :app:testDebugUnitTest

# Kør release lint
./gradlew :app:lintRelease

# Byg debug APK
./gradlew :app:assembleDebug
```

For signerede release-builds oprettes en lokal `keystore.properties` baseret på [`keystore.properties.example`](keystore.properties.example) (begge `.jks` og `keystore.properties` er ignoreret i `.gitignore`).
