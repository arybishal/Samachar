# Samachar — Update / Release Guide

User ko standard process (DigitalRoom / ArrowManga / Multi Sidebar jasto):

1. `app/build.gradle.kts` ma `versionCode` (+1) ra `versionName` badhau.
2. Signed release APK build gara:
   ```
   ./gradlew assembleRelease
   ```
   Signing key: `keystore/samachar-release.jks` (git-ignored, kahile pani repo/zip/release asset ma narakha).
   Backup: private repo `arybishal/App-Keystores` ko `Samachar/` folder ma.
   **Uhi package + uhi key** bhaye matra update purano app mathi install hunchha, data loss hudaina.
3. Source push gara `arybishal/Samachar` (public) — push aghi scan: keystore, password, token kei chhaina bhanera confirm gara.
4. GitHub Release banau: tag `vX.Y.Z`, release notes ma **numbered feature list** (app le tyahi list "What's new" ma dekhaunchha), signed `Samachar.apk` asset attach gara.
5. Release page read-back garera verify gara: Latest chha, APK asset chha.
6. App le launch ma background check garchha + Settings → "अपडेट जाँच गर्नुहोस्"; naya version aayema feature list dekhaera app bhitrai download + install prompt aauchha (Android le install confirm magchha).
