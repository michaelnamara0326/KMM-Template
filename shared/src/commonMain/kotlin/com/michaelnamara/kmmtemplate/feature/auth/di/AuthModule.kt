package com.michaelnamara.kmmtemplate.feature.auth.di

import com.michaelnamara.kmmtemplate.feature.auth.LoginViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val authModule = module {
    viewModelOf(::LoginViewModel)
}
