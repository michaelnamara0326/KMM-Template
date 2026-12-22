package com.michaelnamara.kmmtemplate.core.testing

import com.michaelnamara.kmmtemplate.core.storage.AuthTokens
import com.michaelnamara.kmmtemplate.core.storage.TokenStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** 記憶體版 [TokenStore]：測試不依賴 KSafe（需要 Android Context / iOS Keychain）。 */
class FakeTokenStore(initial: AuthTokens? = null) : TokenStore {

    val tokens = MutableStateFlow(initial)

    override suspend fun get(): AuthTokens? = tokens.value
    override suspend fun save(tokens: AuthTokens) { this.tokens.value = tokens }
    override suspend fun clear() { tokens.value = null }
    override fun observe(): Flow<AuthTokens?> = tokens
}
