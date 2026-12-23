# 資源：文字、圖片、字型、顏色

都放在 `shared/src/commonMain/composeResources/`，兩個平台共用。產生的 `Res` 在 `<package>.core.resources`。使用說明見 README「多語系」和「圖片、字型與其他檔案」。

## 文字

| 資料夾 | 語系 |
|---|---|
| `values/strings.xml` | 英文，也是找不到對應語系時的預設 |
| `values-zh/strings.xml` | 繁中（簡中、港澳的使用者也會看到繁中） |

- 每個語系一個 `strings.xml`，不要拆成多個檔案。檔案裡用 `<!-- feature 名稱 -->` 註解分段。
- key 用前綴分類：
  - feature 名稱，例如 `home_title`、`settings_about`
  - `common_`：共用文字
  - `error_`：錯誤訊息
- **每個語系都要加同一個 key**。`./gradlew :shared:checkStringResources` 會比對，漏翻不會編譯失敗，只會悄悄顯示英文。
- 參數用 `%1$s`、`%2$d`。
- 在畫面上用 `stringResource(Res.string.xxx)`。
- 在 suspend 函式裡用 `getString(Res.string.xxx)`。
- 錯誤訊息：
  - 在 Composable 裡用 `DataError.toMessage()`。
  - 在 suspend 函式裡用 `DataError.message()`。
  - 新增錯誤種類時，改 `core/ui/DataErrorText.kt`，並在每個語系補上 `error_` 字串。
- 後端回傳的訊息（`Business.message`）原樣顯示，不翻譯。

新增語系（例如日文），三個地方都要改：
1. 加 `values-ja/strings.xml`，翻譯所有 key。
2. `androidApp/src/main/res/xml/locales_config.xml` 加 `<locale android:name="ja" />`。
3. `iosApp/iosApp/Info.plist` 的 `CFBundleLocalizations` 加 `ja`。

## 圖片、字型、其他檔案

| 資料夾 | 用法 |
|---|---|
| `drawable/` | `painterResource(Res.drawable.xxx)`。格式：PNG、JPG、WebP、Android Vector Drawable XML |
| `font/` | `Font(Res.font.xxx)`。`Font()` 是 Composable，所以 `Typography` 要在 `AppTheme` 裡建立 |
| `files/` | `Res.readBytes("files/xxx.json")`（suspend） |

- 檔名只能用小寫英文、數字和底線，檔名就是程式裡的名稱。
- **SVG 不能直接放**，要先轉成 Vector Drawable XML。
- `drawable-dark/`、`drawable-zh/`、`drawable-xxhdpi/` 等資料夾需要時再建立，檔名要和 `drawable/` 裡的一樣。
- 空資料夾裡有 `.gitkeep`，不會被打包；放入第一個檔案後可以刪掉。
- 圖示可以用 `Icons.*`（`material-icons-core`，版本停在 1.7.3）。裡面沒有的圖示，就下載 Material Symbols 的 XML 放進 `drawable/`。

## 顏色與尺寸

- Compose 的資源系統**不支援顏色**。顏色定義在 `core/designsystem/theme/Color.kt`，畫面用 `MaterialTheme.colorScheme.xxx` 取色，不要在 feature 裡寫 `Color(0x...)`。
- 深色與淺色由 `AppTheme` 的 `ColorScheme` 切換。
- 間距用 `Spacing.xs`、`Spacing.md` 等，不要直接寫 dp。

## 留在各平台的

App icon、啟動畫面、Android 推播小圖示、iOS 的 `AccentColor`、iOS 權限說明文字（`NS…UsageDescription`）。這些是 Compose 啟動前系統就要讀的，位置見 README。
