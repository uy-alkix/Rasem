# 4-باسقۇچ: سۈپەت تەكشۈرۈش دوكلاتى (Test Report) — رەسىم ئامبىرى (v1.0.0)

## 1. ئومۇمىي خۇلاسە
- **ئەپ نامى:** رەسىم ئامبىرى («زېرەك يۇمشاق دېتاللىرى» گۇرۇپپىسى)
- **نەشرى:** v1.0.0
- **ئىجرا قىلىنغان بۇيرۇق:** `./gradlew :app:testDebugUnitTest` ۋە `./gradlew :app:assembleDebug`
- **ئومۇمىي نەتىجە:** **%100 PASS (15/15 تېست مۇۋەپپەقىيەتلىك ئۆتتى، 0 مەغلۇبىيەت)**
- **جەمئىي ئىجرا ۋاقتى:** 19.269 سېكۇنت

## 2. تېست تۈرلىرى بويىچە نەتىجە

| تېست يۈرۈشلۈكى | تۈرى | سانى | ئۆتكىنى | مەغلۇبىيەت | ۋاقتى |
|---|---|---|---|---|---|
| `ImageProcessorUnitTest` | Unit / Security | 4 | 4 | 0 | 0.175s |
| `VaultRepositoryIntegrationTest` | Integration / Reliability | 4 | 4 | 0 | 0.586s |
| `SecurityAndSbomAuditTest` | Security / SBOM / RTL Assets | 3 | 3 | 0 | 0.052s |
| `VaultUiRobolectricE2ETest` | E2E / UI / Usability / RTL | 2 | 2 | 0 | 18.407s |
| `ExampleRobolectricTest` | System / Resources | 1 | 1 | 0 | 0.047s |
| `ExampleUnitTest` | Regression / Baseline | 1 | 1 | 0 | 0.002s |
| **جەمئىي** | **بارلىق تۈرلەر** | **15** | **15** | **0** | **19.269s** |

## 3. بىخەتەرلىك ۋە SBOM تەكشۈرۈش ئىسپاتى
- **تور رۇخسىتى (Network Permissions):** `AndroidManifest.xml` دا `INTERNET` ياكى `ACCESS_NETWORK_STATE` رۇخسىتى **نۆل**.
- **بۇلۇت زاپاسلاش:** `android:allowBackup="false"` بەلگىلەندى.
- **ساقلىغۇچ رۇخسىتى:** `READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES` ئىشلىتىلمىدى (نۆل رۇخسەتلىك Android Photo Picker ئىشلىتىلدى).
- **چەكلەنگەن مۇلازىمەتلەر:** خىتاي API، CDN، AI مودېللىرى، Firebase Telemetry، OkHttp/Retrofit كود ئامبىرىدا **نۆل** (`SecurityAndSbomAuditTest` ئارقىلىق دەلىللەندى).
- **تەھدىت مۇداپىئەسى:** `PathSecurity` ئارقىلىق Path Traversal / Zip Slip توسۇلدى؛ Image Magic Bytes تەكشۈرۈلدى؛ `VaultLogger` ئارقىلىق PII سۈزۈلدى.

## 4. ئۈنۈمدارلىق (Performance) كۆرسەتكۈچلىرى
- **ئىچكى ساقلىغۇچ (RAM):** `LocalBitmapCache` (`LruCache`) ئەڭ يۇقىرى سىغىمى 8–28 MB ئارىلىقىدا چەكلەنگەن؛ `inSampleSize` بىلەن چوڭ رەسىملەر OOM سىز ئوقۇلىدۇ.
- **يەرلىك فونت ۋە سىنبەلگە:** `noto_sans_arabic.ttf` ۋە `amiri.ttf` يەرلىك قاچىلانغان، قوزغىلىش تېز ۋە تورغا تايانمايدۇ.

## 5. تېپىلىپ تۈزىتىلگەن خاتالىقلار
1. **`strings.xml` فورمات بەلگىسى:** `%100 تورسىز` قۇرىغا `formatted="false"` قوشۇلۇپ AAPT2 فورمات ئاگاھلاندۇرۇشى تۈزىتىلدى.
2. **E2E `LazyRow` سىيرىلىش ۋە Async Room كۈتۈش:** `VaultScreen` دىكى تۈرلەر قاتارىغا `testTag("category_chips_row")` قوشۇلۇپ، `performScrollToNode` ۋە `waitUntil` ئارقىلىق ئىشەنچلىك سىناق ئورۇندالدى.

## 6. ئورالمىلاش ۋە SHA-256 پۈتۈنلۈك قىممىتى
- `dist/resim-ambiri-v1.0.0.apk` — Debug APK
- `dist/resim-ambiri-v1.0.0.zip` — تولۇق مەنبە كودى، SDD ۋە تېست ئارخىپى
- بارلىق SHA-256 قىممەتلىرى `dist/SHA256SUMS.txt` ھۆججىتىدە ساقلاندى.
