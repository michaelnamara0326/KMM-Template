package com.michaelnamara.kmmtemplate.feature.detail.di

import com.michaelnamara.kmmtemplate.feature.detail.DetailViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val detailModule = module {
    // itemId 由 koinViewModel { parametersOf(itemId) } 提供，其餘從容器注入
    viewModelOf(::DetailViewModel)
}
