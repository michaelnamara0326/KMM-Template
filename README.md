# KMMTemplate

Kotlin Multiplatform（Android + iOS）的新專案模板，以輕量 App 為主：單一 `shared` 模組，用 package 分層。
技術棧：Compose Multiplatform、Navigation 3、Koin、Ktor、multiplatform-settings、Kermit、Coil。

## 開新專案

```bash
./scripts/new-project.sh
```

腳本會逐項詢問 App 名稱、位置、package、iOS bundle id、`TEAM_ID`、`BASE_URL`、`API_KEY`，確認後把模板複製到新資料夾並改好設定。模板本身不會被修改，也不會 commit。

- 位置可以是新資料夾，或剛 clone 下來、只有 `.git` 的空 repo。
- 複製的是模板最新的 commit，不含未 commit 的修改。
- `TEAM_ID` 會從鑰匙圈的簽章憑證列出來選；只跑模擬器可以先跳過。

之後要改設定：iOS 的 `TEAM_ID`、bundle id 在 `iosApp/Configuration/Config.xcconfig`；`BASE_URL`、`API_KEY` 在 `secrets.properties`。

## 結構

```
AGENTS.md            給 AI 助手的規則與文件索引（CLAUDE.md 會引用它）
ai-docs/             AI 助手依主題讀取的細節（feature、network、resources、testing、build）
androidApp/          Android 進入點（MainApplication 啟動 Koin、MainActivity）
iosApp/              iOS 進入點（iOSApp.init 啟動 Koin，SwiftUI 包 Compose）
shared/src/commonMain/kotlin/<package>/
  App.kt             根 Composable
  di/                Koin 組裝（appModules）
  navigation/        導航組裝（AppNavigation：NavKey 註冊、entryProvider、底部 tab 列；TopLevelDestination：tab 清單）
  core/
    common/          AppResult / DataError、AppDispatchers、Platform、AppBuildConfig（BuildKonfig 產生）
    network/
      client/        通用網路層：NetworkService、HttpClientFactory、ResponseDecoder（換專案不用改）
      auth/          token 自動帶入與 401 刷新的機制（AuthTokenProvider），刷新 API 由 AuthRepository 提供
      di/            HttpClient / NetworkService 的註冊
    storage/         本機儲存：TokenStore（KSafe 加密）、Settings
    repository/<業務>/  後端 API：XxxRepository + request/（path、query、body）+ response/，feature 唯一的資料入口
    designsystem/    AppTheme、Spacing、AppTopBar
    ui/              Loading/Error 畫面、ObserveAsEvents、DataError 訊息
    navigation/      NavigationState（每個 tab 各一條 back stack）、NavKey 序列化、HideTabBar
  feature/
    home/            範例：列表畫面
    detail/          範例：帶參數的畫面（NavKey 參數 → ViewModel）
    settings/        範例：第二個 tab，含會隱藏 tab 列的 About 頁
shared/src/commonMain/composeResources/
  values/strings.xml       英文（預設語系）
  values-zh/strings.xml    繁中
  drawable/                圖片
  font/                    字型
  files/                   其他檔案（JSON 等）
shared/src/commonTest/kotlin/<package>/
  core/testing/      MainDispatcherTest、TestAppDispatchers、Fake Repository / TokenStore、MockHttp（MockEngine）
```

### Package 邊界

單一模組沒有編譯期隔離，所以由 `./gradlew :shared:checkPackageBoundaries`（已掛在 `check` 底下）檢查：

| Package | 只能 import |
|---|---|
| `core.*` | `core.*` |
| `feature.<x>` | `core.*` 和 `feature.<x>` 自己；但**不能**用 `core.network`、`core.storage`（資料一律經由 `core.repository`） |
| `core.network`、`core.storage` | `core.*`，但不能用 `core.repository`（資料來源不依賴使用它的人） |
| `App.kt`、`di`、`navigation` | 全部（組裝層） |

守住這個規則後，日後拆多模組只是把 package 資料夾搬成 Gradle 模組，程式碼不用改。

## Feature 的寫法

每個 feature 包含：

- `XxxKey`：`@Serializable` 的 `NavKey`，參數就是欄位
- `XxxUiState` / `XxxAction` / `XxxViewModel`：單向資料流，ViewModel 只依賴 repository 介面
- `XxxRoute`（取得 ViewModel）與 `XxxScreen`（純 UI，可 Preview）
- `xxxNavKeys()` / `xxxEntry(callbacks)`：導航註冊；要跳去哪裡由 `navigation/AppNavigation.kt` 透過 callback 決定
- `xxxModule`：Koin 模組

新增 feature：

```bash
./scripts/new-feature.sh profile
```

腳本會以 `feature/home` 為範本產生程式碼與測試，並在每個 `strings.xml` 加上 `profile_` 開頭的字串（先填 `Profile`，記得翻譯）。接著依照輸出的指示在 `AppNavigation.kt`、`Koin.kt` 和兩支測試中完成註冊。

> NavKey 沒註冊時 iOS 會在儲存 back stack 時 crash，`AppNavKeyConfigurationTest` 就是用來擋這件事的。

## 網路層

分兩層：

| 層 | 位置 | 職責 |
|---|---|---|
| 網路層 | `core/network` | 送請求、參數轉換、token 刷新、錯誤 → `AppResult<T, DataError.Network>` |
| Repository | `core/repository/<業務>` | 後端有什麼 API：一支方法對應一支 API，直接回傳 Response。介面與實作同檔，`request/`、`response/` 放在旁邊，一個 class 一個檔 |

業務邏輯寫在 ViewModel，畫面直接使用 Response，不另外轉成 domain model。

```kotlin
// Repository 只描述請求：path / query 參數由 @Serializable class 自動轉換
override suspend fun getItem(id: String): AppResult<ItemResponse, DataError> =
    network.get(path = "{id}", pathParams = ItemPathParameters(id))
```

- **參數**：`{name}` 由 pathParams 的欄位替換並做 URL encoding，沒替換到會直接拋例外；queryParams 的 null 欄位省略、List 展開成重複參數；名稱不同用 `@SerialName`
- **錯誤**：`DataError.Network` 是 sealed（`NoInternet`、`Timeout`、`Unauthorized`、`Http(code)`、`Business(code, message)`、`Serialization`、`Unknown`）。取消會照常往外拋
- **Response 格式**：預設 body 就是資料。後端有 envelope（`{success, data, error}` 之類）時，實作一個 `ResponseDecoder` 傳給 `NetworkService`，Repository 不用改。寫法見 `ResponseDecoder` 的 KDoc 與 `ResponseDecoderTest`
- **重試**：只重試 GET / PUT / DELETE 等可安全重送的請求（5xx 或連線失敗，指數退避），POST 永遠不重試
- **備份**：Android 的備份規則（`androidApp/src/main/res/xml`）排除 KSafe 的檔案，因為解密金鑰無法隨備份還原。一般設定（multiplatform-settings）照常備份
- **示範模式**：目前綁定 `DemoItemRepository`，不需要後端就能執行。接上後端時，到 `RepositoryModule` 換成 `DefaultItemRepository`（註解裡有寫法）

新增一支 API：在 `core/repository/<業務>/request|response/` 新增 model → 在 `XxxRepository` 介面加方法 → 在 `DefaultXxxRepository` 描述請求 → 用 MockEngine 寫測試（參考 `DefaultItemRepositoryTest`）。新業務就開一個資料夾，並在 `RepositoryModule` 註冊；一般 API 傳入 `get(AuthenticatedApi)`，不該帶 token 的傳入 `get(PublicApi)`。

## Token 與登入

模板沒有登入畫面，App 開啟後直接進主畫面；但 token 的保存、帶入與刷新已經做好，也有測試（`AuthTokenProviderTest`）：

- `TokenStore` 以 [KSafe](https://github.com/ioannisa/KSafe) 加密保存（Android Keystore / iOS Keychain）
- 一般 API 走 `AuthenticatedApi` client：有 token 就自動帶上，401 時由 Ktor 的 bearer 驗證觸發刷新並重送原請求；沒有 token 時就是一般請求，所以不需要登入的 App 不用改任何東西
- login / refresh 走不帶 token 的 `PublicApi` client，避免刷新時又觸發刷新
- `AuthTokenProvider` 告訴 Ktor token 存在哪裡，以及刷新後要保存還是清掉
- 同時多個請求 401 只會刷新一次；後端沒有換發新的 refresh token 時沿用舊的
- refresh token 被拒（400 / 401 / 403）時清掉 token，等同登出；斷線、限流（429）、後端故障（5xx）則保留

### 加上登入

1. 依後端文件調整 `core/repository/auth` 的登入與刷新 API（`DefaultAuthRepository` 的路徑、`request/`、`response/`）；刷新機制在 `core/network/auth`，不用改
2. 新增 `feature/auth`，ViewModel 呼叫 `AuthRepository.login(...)`；登出則呼叫 `logout()`
3. 在 `App.kt` 依登入狀態切換畫面，登入、登出、token 失效都不需要自己導航：

```kotlin
val authRepository = koinInject<AuthRepository>()
val isLoggedIn by authRepository.isLoggedIn.collectAsStateWithLifecycle(initialValue = null)
when (isLoggedIn) {
    null -> Surface(Modifier.fillMaxSize()) {}   // 正在讀取儲存的 token，避免閃過登入頁
    true -> AppNavigation()
    // 登入頁在 NavDisplay 之外，要給它自己的 ViewModel 範圍，
    // 否則 ViewModel 會跟著 Activity 存活，登出後帳號密碼仍留在輸入框
    false -> CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
        LoginRoute()
    }
}
```

確定不會用到登入時，可以刪除 `core/network/auth`、`core/repository/auth`、`TokenStore` 與 KSafe，並移除 `NetworkModule` 的 `AuthenticatedApi`。

## 導航（Navigation 3 + 底部 tab）

每個 tab 各有一條獨立的 back stack，切換 tab 不會清掉其他 tab 的頁面、捲動位置與 ViewModel，
並在設定變更與 process death 後還原。

| 操作 | Android | iOS |
|---|---|---|
| 在 tab 內按返回 | 退一頁 | 退一頁（滑動返回） |
| 在 tab 第一頁按返回 | 回到起始 tab；在起始 tab 再按則離開 App | 沒有返回（iOS 慣例） |
| 再點一次目前的 tab | 回到該 tab 第一頁 | 同左 |
| 切換 tab 的動畫 | Nav3 預設（淡入淡出） | 直接切換（Nav3 的 iOS 預設是推頁滑動，不適合切 tab） |

平台差異集中在 `core/navigation/PlatformNavigation`。其餘轉場都使用 Nav3 預設。

- 推進目前 tab：`navigationState.navigate(key)`
- 跨 tab 跳轉：`navigationState.navigateInTab(tab, key)`
- 隱藏 tab 列：`entry<XxxKey>(metadata = metadata { put(HideTabBar, true) }) { … }`
- 新增 tab：在 `TopLevelDestination` 加一項，並在 `AppNavigation` 的 entryProvider 接上它的 entry

## 多語系

文字放在 `shared/src/commonMain/composeResources/`，Android 與 iOS 共用：

| 資料夾 | 語系 |
|---|---|
| `values/strings.xml` | 英文，也是找不到對應語系時的預設（例如日文系統會看到英文） |
| `values-zh/strings.xml` | 繁中（簡中、港澳的使用者也會看到繁中） |

App 跟著系統語言；Android 13 以上與 iOS 也可以在系統設定裡單獨替這個 App 選語言，不用另外寫切換畫面。

**新增一段文字**：每個 `strings.xml` 都加同一個 key，key 用 feature 名稱當前綴（`home_title`、`settings_about`），共用的用 `common_`、錯誤訊息用 `error_`。

```xml
<string name="detail_id">ID: %1$s</string>   <!-- 有參數時用 %1$s、%2$d -->
```

**在畫面上使用**：

```kotlin
AppTopBar(title = stringResource(Res.string.home_title))
Text(stringResource(Res.string.detail_id, item.id))
```

`Res` 在 `<package>.core.resources`，會在編譯時自動產生。

**ViewModel 不碰文字**：`UiState` 放型別（例如 `DataError`、enum），由畫面轉成文字，這樣切換語言時畫面會自動更新，ViewModel 測試也不用處理資源。錯誤訊息用 `DataError.toMessage()`（Composable 裡）或 `DataError.message()`（suspend，例如在 `LaunchedEffect` 裡顯示 Snackbar）。後端回傳的錯誤訊息會原樣顯示，不翻譯。

**漏翻檢查**：`./gradlew :shared:checkStringResources`（已掛在 `check` 底下）會比對每個語系的 key 是否跟 `values/` 一致。漏翻不會編譯失敗，只會悄悄顯示英文，所以靠這個檢查來擋。

**新增語系**（例如日文）：

1. 加 `values-ja/strings.xml`，翻譯所有 key
2. `androidApp/src/main/res/xml/locales_config.xml` 加 `<locale android:name="ja" />`
3. `iosApp/iosApp/Info.plist` 的 `CFBundleLocalizations` 加 `ja`

第 2、3 步是讓系統設定的「App 語言」選單出現這個語言。

**Compose 以外的文字**要放在各平台：Android 的 App 名稱在 `androidApp/src/main/res/values*/strings.xml`；iOS 的 App 名稱與權限說明（`NSCameraUsageDescription` 等）要在 Xcode 新增 `InfoPlist.xcstrings` 翻譯。

## 圖片、字型與其他檔案

和文字一樣放在 `shared/src/commonMain/composeResources/`，Android 與 iOS 共用，編譯時會產生 `Res.drawable.xxx`、`Res.font.xxx`：

| 資料夾 | 放什麼 | 使用方式 |
|---|---|---|
| `drawable/` | PNG、JPG、WebP、Android Vector Drawable（XML） | `Image(painterResource(Res.drawable.logo), contentDescription = …)` |
| `font/` | TTF、OTF | `FontFamily(Font(Res.font.brand_regular), Font(Res.font.brand_bold, FontWeight.Bold))`。`Font()` 是 Composable，所以 `Typography` 要在 `AppTheme` 裡建立 |
| `files/` | 任意檔案 | `Res.readBytes("files/sample.json")`（suspend，路徑要寫完整） |

- 檔名只能用小寫英文、數字和底線（`ic_logo.xml`），檔名就是程式裡的名稱。
- **SVG 不能直接放**：先用 Android Studio 的 Vector Asset 轉成 XML。
- 中文字型一套就好幾 MB，沒有特別需求就用系統字型。

需要時再建立的資料夾（檔名要和 `drawable/` 裡的一樣，系統會自動挑選）：

| 資料夾 | 什麼時候用 |
|---|---|
| `drawable-dark/` | 深色模式要換一張圖 |
| `drawable-zh/` | 圖上有文字，要分語系（例如活動 banner） |
| `drawable-xxhdpi/` 等 | 點陣圖想依螢幕密度提供不同尺寸；不建的話放一張高解析度的就好 |

**顏色不放這裡**：Compose Multiplatform 的資源不支援顏色。顏色寫在 `core/designsystem/theme/Color.kt`，深色與淺色由 `AppTheme` 的 `ColorScheme` 切換，畫面上用 `MaterialTheme.colorScheme.primary` 取色。Material 沒有的品牌色（例如「成功」的綠色）也加在 `designsystem/theme`。

**留在各平台的**：系統在 Compose 啟動前就要讀的東西，不能放在 `composeResources`。

| 項目 | Android | iOS |
|---|---|---|
| App icon | `androidApp/src/main/res/mipmap-*` | `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset` |
| 啟動畫面 | `androidApp/src/main/res` + theme | Launch Screen |
| 推播小圖示 | `androidApp/src/main/res/drawable` | 不需要 |
| 系統元件強調色 | 不需要 | `Assets.xcassets/AccentColor.colorset` |

## 環境設定

`AppBuildConfig` 提供 `ENVIRONMENT`、`IS_DEBUG`、`BASE_URL`、`API_KEY`。

```bash
./gradlew :androidApp:assembleRelease -Pbuildkonfig.flavor=prod   # dev（預設）| staging | prod
```

Xcode 建置無法帶 `-P`，可在 `local.properties` 加上 `buildkonfig.flavor=prod`。機密值放在 `secrets.properties`（不進版控），可加上 flavor 前綴覆寫，例如 `prod.BASE_URL=...`。

## 測試

```bash
./gradlew :shared:testAndroidHostTest     # JVM
./gradlew :shared:iosSimulatorArm64Test   # iOS 模擬器
./gradlew :shared:check                   # 測試 + package 邊界檢查 + 多語系 key 檢查
```

## 什麼時候該拆多模組

出現以下情況時再考慮：

- 增量編譯明顯變慢（改一行要等很久）
- 多人同時開發，常改到同一區塊而衝突
- 需要真正的編譯期隔離，或想讓 feature 可以單獨 build 和測試

拆的時候，`core/*`、`feature/*` 各自對應一個 Gradle 模組，再用 convention plugins（`build-logic`）共用設定即可。
