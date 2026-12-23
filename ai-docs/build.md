# 建置、依賴、平台設定、腳本

## Gradle

- 版本一律寫在 `gradle/libs.versions.toml`。**新增或升級套件前先問使用者**，並確認它支援 `iosArm64` 和 `iosSimulatorArm64`。
- Gradle daemon 用 JDK 21（`gradle/gradle-daemon-jvm.properties`），編譯輸出的目標是 **JVM 17**（`shared` 和 `androidApp` 的 `jvmTarget`、`compileOptions`）。
- 自訂的檢查任務都寫在 `shared/build.gradle.kts`，掛在 `check` 底下：
  - `checkPackageBoundaries`：package 邊界
  - `checkStringResources`：多語系 key 一致
- 不要修改 `build/` 底下產生的檔案（例如 `Res`、BuildKonfig）。

## 環境設定（BuildKonfig）

- 程式裡用 `AppBuildConfig.ENVIRONMENT`、`IS_DEBUG`、`BASE_URL`、`API_KEY`。
- 切換環境：`-Pbuildkonfig.flavor=dev|staging|prod`，預設是 dev。
- Xcode 建置不能帶 `-P` 參數，改在 `local.properties` 寫 `buildkonfig.flavor=prod`。
- 機密值放在 `secrets.properties`（不進版控），格式見 `secrets.properties.example`。可以加 flavor 前綴覆寫，例如 `prod.BASE_URL`。
- **不要把機密值寫進程式碼或 commit。**

## Android（`androidApp/`）

- 只負責啟動：`MainApplication` 啟動 Koin，`MainActivity` 顯示 `App()`。
- `res/xml/locales_config.xml`：App 支援的語系。新增語系時要更新。
- `res/xml/backup_rules.xml`、`data_extraction_rules.xml`：排除 KSafe 的檔案，因為解密金鑰無法隨備份還原。
- App 名稱：`res/values/strings.xml` 的 `app_name`。

## iOS（`iosApp/`）

- Swift 只呼叫兩個函式：`MainViewControllerKt.doInitKoinIos()` 和 `MainViewController()`。畫面全部在 Compose。
- 沒有使用 SKIE，所以在 Swift 裡不方便使用 Kotlin 的 `Flow`、sealed class。真的需要在 Swift 裡處理這些時，先問使用者要不要加回 SKIE。
- Xcode 透過 build phase 執行 `./gradlew :shared:embedAndSignAppleFrameworkForXcode`，產生 static framework `Shared`。
- `Configuration/Config.xcconfig`：`TEAM_ID`、`PRODUCT_NAME`、bundle id。
- `iosApp/Info.plist`：`CFBundleLocalizations`，新增語系時要更新。
- Xcode 專案使用資料夾同步，在 `iosApp/iosApp/` 裡新增的檔案會自動加入 target，不用改 `project.pbxproj`。

在命令列驗證 iOS app 能不能編譯（不需要簽章）：

```bash
cd iosApp && xcodebuild -project iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' -derivedDataPath /tmp/kmm-dd CODE_SIGNING_ALLOWED=NO build
```

## 腳本（`scripts/`）

- `new-project.sh`：問答式開新專案。把模板最新的 commit 複製到另一個資料夾，呼叫 `rename-project.sh`，再寫入 `Config.xcconfig`、`secrets.properties`、`local.properties`。新增開專案時要填的設定，就在這裡加一題。
- `rename-project.sh <package> <AppName>`：就地替換所有文字檔裡的 package 和 App 名稱，包含 `.md`，並搬移 source 資料夾。由 `new-project.sh` 呼叫；AI 助手或 CI 不方便問答時也可以直接用。
- `new-feature.sh <name>`：以 `feature/home` 為範本建立 feature。說明見 `ai-docs/feature.md`。
- **修改腳本後，要在複製出來的專案上實際跑一次**，不要在原本的專案上試：

```bash
rsync -a --exclude build --exclude .gradle --exclude .kotlin --exclude .git ./ /tmp/kmm-copy/
cd /tmp/kmm-copy && git init -q && ./scripts/new-feature.sh profile && ./gradlew :shared:check
```

- 測 `new-project.sh` 時，複製出來的專案要先 commit 一次，因為它只複製已 commit 的內容。
- 腳本開頭的檢查要在修改任何檔案之前完成，避免失敗時只改了一半。
