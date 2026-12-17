# Орбита (ЦШО) для iOS

Kotlin Multiplatform + Compose Multiplatform клиент электронного дневника ЦШО (Орбита) для iOS.
Android-версия сохранена в модуле `:app`, общий KMP-модуль — `:shared` (`SharedUI.framework`).

## Структура

- `shared/src/commonMain` — модели, ViewModel, экраны Compose, Ktor Client, Room KMP, DataStore KMP, темы Material You 3, парсеры оценок, ЕСИА-логика и платформенные контракты.
- `shared/src/androidMain` — Android actuals: OkHttp, Room/DataStore пути, EncryptedSharedPreferences, уведомления, биометрия, FileProvider.
- `shared/src/iosMain` — iOS actuals: Darwin HTTP, Keychain (`Security.framework`), Room (`BundledSQLiteDriver`), DataStore, `WKWebView` (`UIKitView`) для ЕСИА, `UIActivityViewController`/`UIDocumentPickerViewController`, `PHPickerViewController`, `LocalAuthentication`, `UNUserNotificationCenter`, `BGAppRefreshTask`, `MainViewController()`.
- `iosApp/` — Xcode-проект (`Bundle ID: ru.orbdiary.ios`, имя `Орбита`, iOS 16+).
- `.github/workflows/build-ios.yml` — сборка неподписанного `Orbita-iOS.ipa` на `macos-latest`, артефакты, GitHub Releases по тегам `v*-ios`, обновление `altstore-source.json`.

## Сборка

Android shared:

```bash
./gradlew :shared:compileDebugKotlinAndroid
./gradlew :app:assembleStandardDebug
```

iOS (только macOS):

```bash
./gradlew :shared:linkReleaseFrameworkIosArm64
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphoneos -configuration Release CODE_SIGNING_ALLOWED=NO
```

Неподписанный `.ipa` собирается вручную или через GitHub Actions (`workflow_dispatch` с версией или пуш тега `v30.01.05-ios`).
Для установки через AltStore / SideStore используйте `altstore-source.json` из корня репозитория.
