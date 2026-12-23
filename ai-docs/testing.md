# 測試

測試都放在 `shared/src/commonTest`，package 和被測的程式相同，同一份測試會在兩個平台各跑一次。

```bash
./gradlew :shared:testAndroidHostTest     # JVM，較快
./gradlew :shared:iosSimulatorArm64Test   # iOS 模擬器
./gradlew :shared:check                   # 兩者都跑，加上 package 邊界和多語系 key 檢查
```

## 工具（`core/testing/`）

| 工具 | 用途 |
|---|---|
| `MainDispatcherTest` | ViewModel 測試的基底類別，把 `Dispatchers.Main` 換成 `testDispatcher` |
| `TestAppDispatchers` | 需要注入 `AppDispatchers` 時使用 |
| `FakeItemRepository` | 可以設定 `items`、`error`，並記錄呼叫次數。新的 Repository 照這個寫法做一份 Fake |
| `FakeTokenStore` | 記憶體裡的 `TokenStore` |
| `MockHttp` | 用 Ktor 的 MockEngine 建立 `NetworkService`，設定和正式環境相同；可透過 `requests`、`lastRequest` 檢查送出的請求 |

## 各層怎麼測

- **ViewModel**：繼承 `MainDispatcherTest`，用 `runTest(testDispatcher)`。
  - 要看狀態的變化過程，用 Turbine 的 `state.test { awaitItem() }`。
  - 只要看最後的狀態，用 `testScheduler.advanceUntilIdle()` 後檢查 `state.value`。
  - 範例：`HomeViewModelTest`。
- **Repository**：`MockHttp { respondJson("...") }`，檢查 method、`url.encodedPath`、`encodedQuery`、`bodyText`。範例：`DefaultItemRepositoryTest`。
- **網路層、token**：範例：`NetworkServiceTest`、`AuthTokenProviderTest`。
- **新 feature**：記得更新 `AppModulesTest` 和 `AppNavKeyConfigurationTest`。
- 目前沒有 UI 測試，畫面用 Preview 確認。

## 慣例

- 測試名稱用 camelCase 描述行為，例如 `loadsItemsOnInit`、`exposesErrorAndRecoversOnRefresh`。
- 用 `kotlin.test` 的斷言（`assertEquals`、`assertIs`…）。
- 測試沒過時，不要為了通過而刪測試或放寬斷言。

## 並行測試

`runTest` 的虛擬時間不會跑出真正的競爭狀況。要驗證並行行為時：

- 用真的 dispatcher（例如 `Dispatchers.Default`），讓請求錯開時間發出。
- 在**全新的 JVM** 裡重複跑很多次（例如 40 次）才算通過。在同一個 JVM 裡重跑容易漏掉問題。
- 加一個能固定重現問題的測試，並確認把修正拿掉後這個測試會失敗。

```bash
for i in $(seq 1 40); do ./gradlew :shared:testAndroidHostTest --rerun -q --tests '*AuthTokenProviderTest*' || echo "FAIL $i"; done
```
