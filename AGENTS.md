# AGENTS.md

給 AI 助手的專案規則。使用說明在 `README.md`，各主題的細節在 `ai-docs/`：**只讀這次工作用得到的那份**，不用全部讀。

## 專案

Kotlin Multiplatform（Android + iOS）的輕量 App 模板。UI 用 Compose Multiplatform，兩個平台共用畫面；Swift 端只負責啟動。
技術棧：Navigation 3、Koin、Ktor、KSafe、multiplatform-settings、Kermit、BuildKonfig。

```
shared/src/commonMain/kotlin/<package>/
  core/      common、network、storage、repository、designsystem、ui、navigation
  feature/   每個畫面一個 package
  di/、navigation/、App.kt   組裝層
shared/src/commonMain/composeResources/   文字、圖片、字型、檔案
```

## 文件索引

| 要做的事 | 先讀 |
|---|---|
| 新增或修改畫面、ViewModel、導航 | `ai-docs/feature.md` |
| 串 API、改網路層、token | `ai-docs/network.md` |
| 文字、多語系、圖片、字型、顏色 | `ai-docs/resources.md` |
| 寫或改測試 | `ai-docs/testing.md` |
| Gradle、依賴、環境、Android / iOS 原生設定、腳本 | `ai-docs/build.md` |

## 一定要遵守

### 架構：保持輕量
- 只有一個 `shared` 模組，**不要拆多模組**。
- **不要加抽象層**：不加 UseCase、ApiService、Mapper、domain model。Repository 直接呼叫 API 並回傳 Response，業務邏輯寫在 ViewModel，畫面直接使用 Response。
- Package 邊界由 `checkPackageBoundaries` 檢查：
  - `core` 只能用 `core`。
  - `feature.<x>` 只能用 `core` 和自己，且不能用 `core.network`、`core.storage`。
  - 檢查失敗時改程式，**不要改檢查規則**。
- 不確定要不要多一層時，選比較少的那個，並先問使用者。

### 程式
- 使用者看得到的文字**不能寫死**，每個語系的 `strings.xml` 都要加。
- `UiState` 放型別（`DataError`、enum），不放字串，由畫面轉成文字。
- 錯誤用 `AppResult` / `DataError` 往上傳，不要丟 exception 給 UI；`CancellationException` 要照常往外拋。
- 新增 `NavKey` 一定要註冊。沒註冊的話 iOS 儲存 back stack 時會 crash。
- 畫面用 `designsystem` 的 `AppTopBar`、`Spacing`、`MaterialTheme.colorScheme`，不要直接寫 dp 或色碼。

### 依賴
- **新增或升級套件前先問使用者**。
- 版本一律寫在 `gradle/libs.versions.toml`。
- 新套件要支援 `iosArm64` 和 `iosSimulatorArm64`。

### 語言
- 註解、README、`ai-docs/`：繁體中文（台灣用語）。
- 程式識別字：英文。
- Commit message：**英文**，結尾照工具要求附上 attribution。

### Git
- 使用者要求才 commit 或 push。
- 不直接 commit 到 `main`：先開 `feature/<主題>` 分支，完成後用 `git merge --no-ff` 合併回 `main`。
- 不 commit `secrets.properties`、`local.properties`、`build/`。

## 驗證

改完要跑對應的檢查，回報時說清楚跑了什麼、沒跑什麼。

| 改了什麼 | 要跑 |
|---|---|
| 任何 Kotlin 或 `composeResources` | `./gradlew :shared:check`（兩個平台的測試、package 邊界、多語系 key） |
| Android 設定、Manifest、`androidApp/` | `./gradlew :androidApp:assembleDebug` |
| iOS 設定、Swift、`Info.plist`、Xcode 專案 | `ai-docs/build.md` 裡的 `xcodebuild` 指令 |
| 腳本（`scripts/`） | 在複製出來的專案上實際跑一次，見 `ai-docs/build.md` |

測試沒過時，不要為了通過而刪測試或放寬斷言，先找原因。

## 專案特有規則

<!-- 用模板開新專案後，把這個專案自己的規則寫在這裡（後端格式、命名、特殊流程等）。 -->
