package com.michaelnamara.kmmtemplate.core.common

/** 所有錯誤型別的共同介面，讓 [AppResult] 的錯誤端保持有型別。 */
interface AppError

/**
 * Repository / DataSource 的統一回傳型別。
 *
 * 不拋例外到 UI 層：網路、序列化等錯誤都轉成 [AppError]，由 ViewModel 決定如何呈現。
 */
sealed interface AppResult<out D, out E : AppError> {
    data class Success<out D>(val data: D) : AppResult<D, Nothing>
    data class Failure<out E : AppError>(val error: E) : AppResult<Nothing, E>
}

inline fun <D, E : AppError, R> AppResult<D, E>.map(transform: (D) -> R): AppResult<R, E> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}

inline fun <D, E : AppError> AppResult<D, E>.onSuccess(action: (D) -> Unit): AppResult<D, E> {
    if (this is AppResult.Success) action(data)
    return this
}

inline fun <D, E : AppError> AppResult<D, E>.onFailure(action: (E) -> Unit): AppResult<D, E> {
    if (this is AppResult.Failure) action(error)
    return this
}

fun <D, E : AppError> AppResult<D, E>.getOrNull(): D? = (this as? AppResult.Success)?.data

/** 只在乎成功與否、不需要資料時使用。 */
typealias EmptyResult<E> = AppResult<Unit, E>

fun <D, E : AppError> AppResult<D, E>.asEmptyResult(): EmptyResult<E> = map { }
