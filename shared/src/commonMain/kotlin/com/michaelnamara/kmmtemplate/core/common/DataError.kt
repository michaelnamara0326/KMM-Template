package com.michaelnamara.kmmtemplate.core.common

/**
 * 資料層的錯誤分類。UI 層依此決定顯示訊息或重試策略。
 * 用 sealed 型別而不是字串錯誤碼：`when` 會檢查是否漏掉情況。
 */
sealed interface DataError : AppError {

    /** 網路相關錯誤，由 NetworkService 產生。 */
    sealed interface Network : DataError {
        /** 連不上網路（DNS 失敗、離線、連線中斷）。 */
        data object NoInternet : Network

        data object Timeout : Network

        /** 401：token 無效且刷新失敗，需要重新登入。 */
        data object Unauthorized : Network

        /** 其他非 2xx 的 HTTP 狀態碼。 */
        data class Http(val statusCode: Int) : Network {
            val isServerError: Boolean get() = statusCode in 500..599
        }

        /**
         * 後端回傳的業務錯誤（例如 envelope 裡 success=false）。保留後端原始的錯誤碼與訊息。
         * [statusCode] 為非 2xx 回應的 HTTP 狀態碼；2xx 但 envelope 標示失敗時為 null。
         */
        data class Business(
            val code: String,
            val message: String? = null,
            val statusCode: Int? = null,
        ) : Network

        /** 回應內容無法解析成預期的型別。 */
        data class Serialization(val cause: Throwable? = null) : Network

        /** 未預期的錯誤；保留例外方便記錄。 */
        data class Unknown(val cause: Throwable? = null) : Network
    }

    enum class Local : DataError {
        NOT_FOUND,
        DISK_FULL,
        UNKNOWN,
    }
}
