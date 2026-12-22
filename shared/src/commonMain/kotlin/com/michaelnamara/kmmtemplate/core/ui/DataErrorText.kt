package com.michaelnamara.kmmtemplate.core.ui

import com.michaelnamara.kmmtemplate.core.common.DataError

/**
 * [DataError] → 使用者看得懂的訊息。
 * 需要多語系時，改用 Compose resources 的 StringResource 回傳。
 */
fun DataError.toMessage(): String = when (this) {
    DataError.Network.NoInternet -> "No internet connection."
    DataError.Network.Timeout -> "The request timed out."
    DataError.Network.Unauthorized -> "Please sign in again."
    is DataError.Network.Http -> when (statusCode) {
        403 -> "You don't have permission to do that."
        404 -> "Not found."
        429 -> "Too many requests. Please try again later."
        in 500..599 -> "Server error. Please try again later."
        else -> "Something went wrong. ($statusCode)"
    }
    // 後端有提供訊息時直接顯示；否則依 code 對應文案
    is DataError.Network.Business -> message ?: "Something went wrong. ($code)"
    is DataError.Network.Serialization -> "Unexpected response from the server."
    is DataError.Network.Unknown -> "Something went wrong."
    DataError.Local.NOT_FOUND -> "Not found."
    DataError.Local.DISK_FULL -> "Not enough storage space."
    DataError.Local.UNKNOWN -> "Something went wrong."
}
