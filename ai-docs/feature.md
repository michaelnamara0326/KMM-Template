# Feature：畫面、ViewModel、導航

範例：`feature/home`（列表）、`feature/detail`（帶參數）、`feature/settings`（第二個 tab、隱藏 tab 列）。

## 新增 feature

```bash
./scripts/new-feature.sh profile
```

以 `feature/home` 為範本，產生程式碼、測試，以及每個 `strings.xml` 裡的 `profile_` 字串（值先填 `Profile`）。接著照腳本輸出完成註冊：

1. `navigation/AppNavigation.kt`：`AppNavKeyConfiguration` 加 `profileNavKeys()`；`entryProvider` 加 `profileEntry(...)`，並決定從哪裡 `navigate(ProfileKey)`
2. 如果是底部 tab：`navigation/TopLevelDestination.kt` 加一項
3. `di/Koin.kt`：`appModules` 加 `profileModule`
4. 測試：`AppNavKeyConfigurationTest.allKeys` 加 `ProfileKey`；`AppModulesTest` 解析 `ProfileViewModel`
5. 翻譯每個語系的 `profile_` 字串

## 檔案組成

| 檔案 | 內容 |
|---|---|
| `XxxUiState.kt` | `data class XxxUiState`，以及同檔的 `sealed interface XxxAction` |
| `XxxViewModel.kt` | 狀態與業務邏輯 |
| `XxxScreen.kt` | `XxxRoute`（取得 ViewModel）和 `XxxScreen`（純 UI），加上 Preview |
| `navigation/XxxNavigation.kt` | `XxxKey`、`xxxNavKeys()`、`xxxEntry(callbacks)` |
| `di/XxxModule.kt` | `val xxxModule = module { viewModelOf(::XxxViewModel) }` |

## ViewModel

照 `HomeViewModel` 的寫法：

- `private val _state = MutableStateFlow(XxxUiState())`，對外公開 `val state: StateFlow<XxxUiState>`，用 `_state.update { it.copy(...) }` 更新。
- 畫面的操作一律經過 `fun onAction(action: XxxAction)`。
- 只依賴 Repository **介面**，在 `viewModelScope` 裡呼叫，用 `onSuccess` / `onFailure` 處理結果。
- `UiState` 不放字串：錯誤放 `DataError?`，由畫面呼叫 `toMessage()` 轉成文字。
- 一次性事件（Snackbar、導航）：用 `Channel<Event>(Channel.BUFFERED)` 加 `receiveAsFlow()`，畫面用 `ObserveAsEvents` 收。
- 導航類的操作不經過 ViewModel，直接走 Route 的 callback。

## Route 與 Screen

- `XxxRoute`：唯一知道 Koin 的地方。用 `koinViewModel()` 取得 ViewModel；有參數時用 `koinViewModel { parametersOf(id) }`，參考 `DetailRoute`。
- `XxxScreen`：`internal`，只接收 state 和 callback，加 `@Preview`，並用 `AppTheme` 包起來。
- 共用元件：`AppTopBar`、`LoadingContent`、`ErrorContent`（在 `core/ui`）、`Spacing`。

## 導航

- `NavKey` 是 `@Serializable`：沒有參數用 `data object`，有參數用 `data class`，參數就是它的欄位。
- feature 之間不互相認識：要去哪裡，由 `AppNavigation` 傳入的 callback 決定。
- `navigationState.navigate(key)`：在目前的 tab 推進一頁。
- `navigateInTab(tab, key)`：跳到別的 tab。
- `goBack()`：返回。
- 隱藏 tab 列：`entry<XxxKey>(metadata = metadata { put(HideTabBar, true) })`，參考 `SettingsNavigation`。
- 平台差異（返回行為、切 tab 動畫）集中在 `core/navigation/PlatformNavigation`。行為說明見 README「導航」一節。
