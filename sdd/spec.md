# تېخنىكىلىق لايىھە ئۆلچىمى (Technical Specification) — رەسىم ئامبىرى

## 1. سىستېما قۇرۇلمىسى (Architecture)
بۇ ئەپ **Clean Architecture + MVVM** ئەندىزىسى بويىچە لايىھەلەنگەن:
- **UI قاتلىمى (Jetpack Compose + Material 3):**
  - `MainActivity`: Edge-to-edge كۆرۈنۈش، RTL يۆنىلىشى (`LayoutDirection.Rtl`)، كۈندۈزلۈك/كېچىلىك تېما.
  - `VaultApp`: يول باشلاش (ئامبار، ئەخلەت ساندۇقى، تەڭشەك)، رەسىم تەھرىرلىگۈچ ۋە تولۇق ئېكران كۆرگۈچ.
  - `VaultViewModel`: `StateFlow<VaultUiState>` ئارقىلىق رېئاكتىپ ھالەت باشقۇرۇش.
- **تورىز سانلىق مەلۇمات قاتلىمى (Data & Storage Layer):**
  - **Room (SQLite):** `VaultDatabase` ئىچىدە `CategoryEntity` ۋە `VaultImageEntity` جەدۋەللىرى.
  - **يەرلىك ھۆججەت ساقلىغۇچ:** `context.filesDir/vault/images/` (ئەسلى/تەھرىرلەنگەن رەسىملەر) ۋە `context.filesDir/vault/thumbs/` (قىسقارتىلما رەسىملەر).
  - **DataStore Preferences:** كۆرۈنۈش تېمىسى (Light/Dark/System) ۋە تەرتىپلەش تەڭشىكى.
- **يادرولۇق ماتورلار:**
  - `ImageProcessor`: `ColorMatrix` ۋە `Matrix` ئىشلىتىپ يورۇقلۇق، سېلىشتۇرما، تويۇنۇش، ئىللىقلىق، سۈزگۈچ ۋە ئايلاندۇرۇشنى ئىجرا قىلىدۇ.
  - `VaultBackupManager`: `ZipOutputStream`/`ZipInputStream` ۋە `org.json` ئىشلىتىپ زاپاسلاش/ئەسلىگە كەلتۈرۈشنى بىخەتەر ئىجرا قىلىدۇ.
  - `VaultLogger`: PII سۈزۈلگەن يەرلىك خاتىرە (`filesDir/logs/vault.log`).

## 2. ھۆججەت قۇرۇلمىسى
- `com.example.data.local`: Room Entities, DAOs, `VaultDatabase`, `UserPreferencesRepository`
- `com.example.data.model`: Domain models, `VaultResult`, `ImageFilterPreset`, `ImageAdjustments`
- `com.example.data.repository`: `VaultRepository` (ھۆججەت بىخەتەرلىكى، Thumbnail، زاپاسلاش، ئەسلىگە قايتۇرۇش)
- `com.example.util`: `ImageProcessor`, `VaultBackupManager`, `VaultLogger`, `PathSecurity`
- `com.example.ui.theme`: `Color.kt`, `Type.kt`, `Theme.kt`, `UyghurPattern.kt`
- `com.example.ui.screens`: `SplashScreen.kt`, `VaultScreen.kt`, `TrashScreen.kt`, `ImageEditorScreen.kt`, `ImageDetailDialog.kt`, `SettingsScreen.kt`, `AboutDialog.kt`

## 3. سانلىق مەلۇمات ئېقىمى ۋە يەرلىك ساقلاش
- **كىرگۈزۈش:** Photo Picker URI -> `ContentResolver.openInputStream` -> چوڭلۇق/فورمات تەكشۈرۈش -> `filesDir/vault/images/<uuid>.jpg` + `thumbs/<uuid>.jpg` -> Room قا يېزىش.
- **ئۆچۈرۈش ۋە ئەسلىگە قايتۇرۇش:** `softDelete(id)` (`isDeleted = true`, `deletedAt = now`) -> ئەخلەت ساندۇقىدا كۆرسىتىش -> `restore(id)` (`isDeleted = false`, `deletedAt = null`) ياكى `permanentDelete(id)` (DB + فىزىكىلىق ھۆججەت ئۆچۈرۈش).
- **تەھرىرلەش:** `ImageAdjustments` ئۆزگەرتىلىپ ئالدىن كۆرۈش (Compose `ColorFilter.colorMatrix`) -> ساقلىغاندا `Bitmap` قا ئىجرا قىلىپ يېڭى ھۆججەت ياكى ئۈستىگە يېزىش + Thumbnail يېڭىلاش.

## 4. بىخەتەرلىك مودېلى (Threat Model)
- **T1 سىرتقا ئۇچۇر ئېقىپ كېتىش (Exfiltration):** `INTERNET` رۇخسىتى پۈتۈنلەي چىقىرىۋېتىلدى، `allowBackup="false"` بەلگىلەندى، تور كۇتۇپخانىلىرى (OkHttp/Retrofit/Firebase) چىقىرىۋېتىلدى.
- **T2 Zip Slip / Path Traversal ھۇجۇمى:** زاپاسلاش ھۆججىتىنى يېشىش جەريانىدا ھەر بىر ھۆججەتنىڭ `canonicalPath` ئى نىشانلىق مۇندەرىجە بىلەن سېلىشتۇرۇلىدۇ (`PathSecurity.resolveSafeChild`).
- **T3 چوڭ ھۆججەت سەۋەبىدىن ئىچكى ساقلىغۇچ تولۇپ كېتىش (OOM):** رەسىم ئوقۇشتا `inJustDecodeBounds` ۋە `inSampleSize` ئارقىلىق چوڭلۇق تەڭشىلىدۇ، LRU Cache ئىشلىتىلىدۇ.
- **T4 خىتاي تەمىنلەش زەنجىرى خەۋپى:** پەقەت AndroidX، Kotlin، Room، Material 3 ۋە يەرلىك Google Fonts (`Noto Sans Arabic`, `Amiri`) ئىشلىتىلىدۇ.
