package com.michaelnamara.kmmtemplate.core.ui

import androidx.compose.runtime.Composable
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.resources.Res
import com.michaelnamara.kmmtemplate.core.resources.error_disk_full
import com.michaelnamara.kmmtemplate.core.resources.error_forbidden
import com.michaelnamara.kmmtemplate.core.resources.error_no_internet
import com.michaelnamara.kmmtemplate.core.resources.error_not_found
import com.michaelnamara.kmmtemplate.core.resources.error_server
import com.michaelnamara.kmmtemplate.core.resources.error_timeout
import com.michaelnamara.kmmtemplate.core.resources.error_too_many_requests
import com.michaelnamara.kmmtemplate.core.resources.error_unauthorized
import com.michaelnamara.kmmtemplate.core.resources.error_unexpected_response
import com.michaelnamara.kmmtemplate.core.resources.error_unknown
import com.michaelnamara.kmmtemplate.core.resources.error_unknown_with_code
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** [DataError] → 使用者看得懂的訊息，給畫面用。語系改變時會自動更新。 */
@Composable
fun DataError.toMessage(): String = backendMessage() ?: messageResource().let { stringResource(it.resource, *it.args) }

/** 同 [toMessage]，給拿不到 Composable 的地方用，例如在 LaunchedEffect 裡顯示 Snackbar。 */
suspend fun DataError.message(): String = backendMessage() ?: messageResource().let { getString(it.resource, *it.args) }

/** 後端有提供訊息時直接顯示，不翻譯。 */
private fun DataError.backendMessage(): String? = (this as? DataError.Network.Business)?.message

private class MessageResource(val resource: StringResource, vararg val args: Any)

private fun DataError.messageResource(): MessageResource = when (this) {
    DataError.Network.NoInternet -> MessageResource(Res.string.error_no_internet)
    DataError.Network.Timeout -> MessageResource(Res.string.error_timeout)
    DataError.Network.Unauthorized -> MessageResource(Res.string.error_unauthorized)
    is DataError.Network.Http -> when (statusCode) {
        403 -> MessageResource(Res.string.error_forbidden)
        404 -> MessageResource(Res.string.error_not_found)
        429 -> MessageResource(Res.string.error_too_many_requests)
        in 500..599 -> MessageResource(Res.string.error_server)
        else -> MessageResource(Res.string.error_unknown_with_code, statusCode)
    }
    is DataError.Network.Business -> MessageResource(Res.string.error_unknown_with_code, code)
    is DataError.Network.Serialization -> MessageResource(Res.string.error_unexpected_response)
    is DataError.Network.Unknown -> MessageResource(Res.string.error_unknown)
    DataError.Local.NOT_FOUND -> MessageResource(Res.string.error_not_found)
    DataError.Local.DISK_FULL -> MessageResource(Res.string.error_disk_full)
    DataError.Local.UNKNOWN -> MessageResource(Res.string.error_unknown)
}
