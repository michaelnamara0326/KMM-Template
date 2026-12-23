package com.michaelnamara.kmmtemplate.core.repository.di

import com.michaelnamara.kmmtemplate.core.network.auth.TokenRefresher
import com.michaelnamara.kmmtemplate.core.network.di.PublicApi
import com.michaelnamara.kmmtemplate.core.repository.auth.AuthRepository
import com.michaelnamara.kmmtemplate.core.repository.auth.DefaultAuthRepository
import com.michaelnamara.kmmtemplate.core.repository.item.DemoItemRepository
import com.michaelnamara.kmmtemplate.core.repository.item.ItemRepository
import org.koin.dsl.binds
import org.koin.dsl.module

/**
 * App 用到的所有 repository 一覽。
 *
 * ItemRepository 目前綁定的是不需後端的 Demo 實作。接上真正的後端時，換成：
 *   single<ItemRepository> { DefaultItemRepository(network = get(AuthenticatedApi)) }
 */
val repositoryModule = module {
    single { DefaultAuthRepository(network = get(PublicApi), tokenStore = get()) } binds
        arrayOf(AuthRepository::class, TokenRefresher::class)
    single<ItemRepository> { DemoItemRepository(dispatchers = get()) }
}
