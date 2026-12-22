# KMMTemplate

Kotlin Multiplatform（Android + iOS）的新專案模板，以輕量 App 為主：單一 `shared` 模組，用 package 分層。
技術棧：Compose Multiplatform、Navigation 3、Koin、Ktor、multiplatform-settings、Kermit、Coil。

## 開新專案

```bash
./scripts/rename-project.sh com.acme.myapp MyApp   # 改 package / applicationId / bundle id / App 名稱
cp secrets.properties.example secrets.properties    # 填入 BASE_URL、API_KEY
./gradlew :androidApp:assembleDebug
```

iOS：在 `iosApp/Configuration/Config.xcconfig` 設定 `TEAM_ID`，用 Xcode 開啟 `iosApp/` 執行。

## 結構

```
androidApp/          Android 進入點（MainApplication 啟動 Koin、MainActivity）
iosApp/              iOS 進入點（iOSApp.init 啟動 Koin，SwiftUI 包 Compose）
shared/src/commonMain/kotlin/<package>/
  App.kt             根 Composable
  di/                Koin 組裝（appModules）
  navigation/        導航組裝（AppNavigation：NavKey 註冊、entryProvider、底部 tab 列；TopLevelDestination：tab 清單）
  core/
    common/          AppResult / DataError、AppDispatchers、Platform、AppBuildConfig（BuildKonfig 產生）
    model/           跨 feature 共用的 model
    network/
      client/        通用網路層：NetworkService、HttpClientFactory、ResponseDecoder（換專案不用改）
      api/<業務>/    XxxApiService + request/（path、query、body）+ response/（DTO）
      di/            HttpClient 與所有 API service 的註冊一覽
    storage/         本機儲存：TokenStore（KSafe 加密）、Settings
    repository/      依業務分資料夾，feature 唯一的資料入口（DTO → domain model 也在這裡）
    designsystem/    AppTheme、Spacing、AppTopBar
    ui/              Loading/Error 畫面、ObserveAsEvents、DataError 訊息
    navigation/      NavigationState（每個 tab 各一條 back stack）、NavKey 序列化、HideTabBar
  feature/
    auth/            登入畫面（App 依登入狀態切換登入頁 / 主畫面）
    home/            範例：列表畫面
    detail/          範例：帶參數的畫面（NavKey 參數 → ViewModel）
    settings/        範例：第二個 tab，含會隱藏 tab 列的 About 頁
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

腳本會以 `feature/home` 為範本產生程式碼與測試，接著依照輸出的指示在 `AppNavigation.kt`、`Koin.kt` 和兩支測試中完成註冊。

> NavKey 沒註冊時 iOS 會在儲存 back stack 時 crash，`AppNavKeyConfigurationTest` 就是用來擋這件事的。

## 網路層與登入

分三層，每層一個明確職責：

| 層 | 位置 | 職責 |
|---|---|---|
| 網路層 | `core/network/client` | 送請求、參數轉換、錯誤 → `AppResult<T, DataError.Network>`。與後端無關，換專案不用改 |
| API service | `core/network/api/<業務>` | 後端有什麼：一支方法對應一支 API。介面與 Impl 同檔；`request/` 放 path / query / body，`response/` 放 DTO，一個 class 一個檔 |
| Repository | `core/repository/<業務>` | App 需要什麼：呼叫 API、組合儲存、DTO → domain model、保存狀態。Feature 唯一能碰的資料入口 |

簡單的業務 Repository 會很薄（幾乎只是轉手 + 轉換），這是正常的：feature 因此永遠看不到 DTO，之後要加快取、合併多支 API 也不用改 feature。

```kotlin
// API service 只描述請求：path / query 參數由 @Serializable class 自動轉換
override suspend fun getItem(pathParams: ItemPathParameters) =
    network.get<ItemResponse>(path = "{id}", pathParams = pathParams)
```

- **參數**：`{name}` 由 pathParams 的欄位替換並做 URL encoding，沒替換到會直接拋例外；queryParams 的 null 欄位省略、List 展開成重複參數；名稱不同用 `@SerialName`
- **錯誤**：`DataError.Network` 是 sealed（`NoInternet`、`Timeout`、`Unauthorized`、`Http(code)`、`Business(code, message)`、`Serialization`、`Unknown`）。取消會照常往外拋
- **Response 格式**：預設 body 就是資料。後端有 envelope（`{success, data, error}` 之類）時，實作一個 `ResponseDecoder` 傳給 `NetworkService`，API service 不用改。寫法見 `ResponseDecoder` 的 KDoc 與 `ResponseDecoderTest`
- **重試**：只重試 GET / PUT / DELETE 等可安全重送的請求（5xx 或連線失敗，指數退避），POST 永遠不重試
- **登入 token**：
  - `TokenStore` 以 [KSafe](https://github.com/ioannisa/KSafe) 加密保存（Android Keystore / iOS Keychain）
  - 一般 API 走 `AuthenticatedApi` client，自動帶 bearer token，401 時自動刷新；login / refresh 走不帶 token 的 `PublicApi` client
  - 同時多個請求 401 時只會刷新一次；refresh token 被拒時自動登出，App 回到登入頁
- **備份**：Android 的備份規則（`androidApp/src/main/res/xml`）排除 KSafe 的檔案，因為解密金鑰無法隨備份還原。一般設定（multiplatform-settings）照常備份
- **示範模式**：目前綁定 `DemoAuthRepository`（任何帳號、非空密碼都能登入）與 `DemoItemRepository`，不需要後端就能執行。接上後端時，到 `RepositoryModule` 換成 `Default…Repository`（註解裡有寫法）
- **不需要登入的 App**：`App.kt` 直接呼叫 `AppNavigation()`，再移除 `feature/auth`

新增一支 API：在 `core/network/api/<業務>/request|response/` 新增 model → 在 `XxxApiService` 介面加方法 → 在 Impl 描述請求 → 用 MockEngine 寫測試（參考 `ItemApiServiceTest`）→ 在 Repository 加對應方法。新業務就各開一個資料夾，API service 註冊在 `NetworkModule`、Repository 註冊在 `RepositoryModule`。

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
./gradlew :shared:check                   # 測試 + package 邊界檢查
```

## 什麼時候該拆多模組

出現以下情況時再考慮：

- 增量編譯明顯變慢（改一行要等很久）
- 多人同時開發，常改到同一區塊而衝突
- 需要真正的編譯期隔離，或想讓 feature 可以單獨 build 和測試

拆的時候，`core/*`、`feature/*` 各自對應一個 Gradle 模組，再用 convention plugins（`build-logic`）共用設定即可。
