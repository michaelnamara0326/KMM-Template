package com.michaelnamara.kmmtemplate.navigation

import androidx.navigation3.runtime.NavKey
import com.michaelnamara.kmmtemplate.feature.detail.navigation.DetailKey
import com.michaelnamara.kmmtemplate.feature.home.navigation.HomeKey
import com.michaelnamara.kmmtemplate.feature.settings.navigation.AboutKey
import com.michaelnamara.kmmtemplate.feature.settings.navigation.SettingsKey
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 確認每個 NavKey 都有註冊到 [AppNavKeyConfiguration]。
 * 漏註冊在 Android 不一定會出錯，但 iOS 儲存 back stack 時會 crash，所以用測試擋住。
 * 新增 NavKey 時把它加進 [allKeys]。
 */
class AppNavKeyConfigurationTest {

    private val allKeys: List<NavKey> = listOf(
        HomeKey,
        DetailKey(itemId = "42"),
        SettingsKey,
        AboutKey,
    )

    private val json = Json { serializersModule = AppNavKeyConfiguration.serializersModule }

    @Test
    fun everyNavKeyRoundTrips() {
        allKeys.forEach { key ->
            val serializer = PolymorphicSerializer(NavKey::class)
            val encoded = json.encodeToString(serializer, key)
            assertEquals(key, json.decodeFromString(serializer, encoded), "NavKey $key")
        }
    }
}
