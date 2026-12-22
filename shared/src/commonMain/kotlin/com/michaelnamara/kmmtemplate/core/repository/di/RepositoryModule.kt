package com.michaelnamara.kmmtemplate.core.repository.di

import com.michaelnamara.kmmtemplate.core.network.client.BearerTokenProvider
import com.michaelnamara.kmmtemplate.core.repository.auth.AuthRepository
import com.michaelnamara.kmmtemplate.core.repository.auth.DemoAuthRepository
import com.michaelnamara.kmmtemplate.core.repository.item.DemoItemRepository
import com.michaelnamara.kmmtemplate.core.repository.item.ItemRepository
import org.koin.dsl.binds
import org.koin.dsl.module

/**
 * 目前綁定的是不需後端的 Demo 實作。接上真正的後端時，換成：
 *   single { DefaultAuthRepository(authApi = get(), tokenStore = get()) } binds arrayOf(AuthRepository::class, BearerTokenProvider::class)
 *   single<ItemRepository> { DefaultItemRepository(itemApi = get()) }
 */
val repositoryModule = module {
    // AuthRepository 同時提供 token 給網路層，兩者必須是同一個實例
    single { DemoAuthRepository(tokenStore = get()) } binds arrayOf(AuthRepository::class, BearerTokenProvider::class)
    single<ItemRepository> { DemoItemRepository(dispatchers = get()) }
}
