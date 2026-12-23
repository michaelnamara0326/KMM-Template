# 網路與 Repository

使用說明見 README「網路層」和「Token 與登入」。這份只列規則和容易做錯的地方。

## 分工

| 位置 | 負責 | 平常要不要改 |
|---|---|---|
| `core/network/client` | 送請求、參數轉換、重試、錯誤轉成 `DataError.Network` | 不用改 |
| `core/network/auth` | token 怎麼讀、刷新後要存還是清掉（`AuthTokenProvider`） | 不用改 |
| `core/repository/<業務>` | 後端有哪些 API | 這裡是主要工作的地方 |

## 新增一支 API

1. 在 `core/repository/<業務>/request/`、`response/` 加 `@Serializable` model，一個 class 一個檔。
2. 在 `XxxRepository` 介面加方法，回傳 `AppResult<XxxResponse, DataError>`。
3. 在同一個檔案的 `DefaultXxxRepository` 描述請求，例如 `network.get(path = "{id}", pathParams = XxxPathParameters(id))`。
4. 用 `MockHttp` 測 method、path、query、body，參考 `DefaultItemRepositoryTest`。

新的業務就開一個新資料夾，並在 `core/repository/di/RepositoryModule.kt` 註冊：
- 一般 API：`get(AuthenticatedApi)`。
- login、refresh 這類取得 token 的 API：`get(PublicApi)`。

## 規則

- 一個方法對應一支 API，直接回傳 Response，不轉換資料、不組合多支 API。要組合就在 ViewModel 做。
- path 和 query 參數用 `@Serializable` 的參數 class 傳入，**不要自己拼 URL 字串**。名稱不同時用 `@SerialName`。
- 後端有共用的回應外殼（`{success, data, error}`）時，寫一個 `ResponseDecoder` 統一處理，不要在每個 Repository 各自解析。寫法見 `ResponseDecoder.kt` 的 KDoc。
- 自訂 decoder 遇到非 2xx 的回應時，`DataError.Network.Business` 要帶上 `statusCode`，token 刷新失敗時才能判斷要不要清掉 token。
- `ItemRepository` 目前綁定的是 `DemoItemRepository`，不需要後端就能跑。接上後端時，到 `RepositoryModule` 換掉綁定即可。

## Token 與 401：容易改壞的地方

- 401、刷新、排隊、重送都交給 **Ktor 的 bearer `Auth`** 處理（`HttpClientFactory`）。**不要自己加 `Mutex` 或攔截 401**。
- 設定是 `cacheTokens = false`，每次都從 `TokenStore` 讀取，所以登出或重新登入會立刻生效。
- `refreshTokens { }` 裡**不要用 `oldTokens`**：在這個設定下，它拿到的是目前存的 token，不是這次請求送出的 token。要比對請求 header 裡實際送出的 token（`failedAccessToken`）。
  - 曾經發生過：用 `oldTokens` 比對時，並行請求會重複刷新。
- 刷新失敗時只有這幾種情況會清掉 token：`Unauthorized`、HTTP 400 / 401 / 403、對應這些狀態碼的 `Business`。斷線、429、5xx 都保留 token。
- 已知限制：刷新進行到一半時，如果請求被取消（例如使用者離開畫面），後端換發的新 refresh token 可能沒有存到。目前沒有處理；Ktor 的 `nonCancellableRefresh` 可能可以解決，但還沒驗證。

## 改網路層行為之前

- 先讀 Ktor 的原始碼或寫測試證明，不要憑印象判斷它會怎麼做。
- 並行相關的測試要用真的 dispatcher，並在全新的 JVM 裡重複跑很多次。做法見 `ai-docs/testing.md`。
