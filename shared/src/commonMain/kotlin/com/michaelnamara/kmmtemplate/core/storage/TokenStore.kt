package com.michaelnamara.kmmtemplate.core.storage

import eu.anifantakis.lib.ksafe.KSafe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
)

/** 保存登入 token。介面讓測試可以換成記憶體版本，也方便日後替換儲存方案。 */
interface TokenStore {
    suspend fun get(): AuthTokens?
    suspend fun save(tokens: AuthTokens)
    suspend fun clear()

    /** 目前的 token；登入、登出、刷新時都會發出新值。 */
    fun observe(): Flow<AuthTokens?>
}

/**
 * 以 KSafe 加密保存（Android Keystore / iOS Keychain，AES-256-GCM）。
 *
 * - Android 備份還原到新裝置時，Keystore 金鑰不會跟著還原：KSafe 會把解不開的資料視為不存在，
 *   效果等同登出，不會 crash。
 * - iOS 解除安裝時，加密資料隨 App 一起刪除，重新安裝不會讀到舊的登入狀態。
 */
internal class KSafeTokenStore(
    private val ksafe: KSafe,
) : TokenStore {

    override suspend fun get(): AuthTokens? = ksafe.get(KEY, EMPTY).orNull()

    override suspend fun save(tokens: AuthTokens) = ksafe.put(KEY, tokens)

    override suspend fun clear() = ksafe.delete(KEY)

    override fun observe(): Flow<AuthTokens?> =
        ksafe.getFlow(KEY, EMPTY).map { it.orNull() }.distinctUntilChanged()

    private fun AuthTokens.orNull(): AuthTokens? = takeIf { it != EMPTY }

    private companion object {
        const val KEY = "auth_tokens"

        // 以空值代表「沒有 token」，避免依賴 nullable 泛型的序列化行為
        val EMPTY = AuthTokens(accessToken = "", refreshToken = "")
    }
}
