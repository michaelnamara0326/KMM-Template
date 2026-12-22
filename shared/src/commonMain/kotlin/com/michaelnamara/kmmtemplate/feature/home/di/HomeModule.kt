package com.michaelnamara.kmmtemplate.feature.home.di

import com.michaelnamara.kmmtemplate.feature.home.HomeViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val homeModule = module {
    viewModelOf(::HomeViewModel)
}
