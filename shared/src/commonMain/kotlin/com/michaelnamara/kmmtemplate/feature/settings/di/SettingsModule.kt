package com.michaelnamara.kmmtemplate.feature.settings.di

import com.michaelnamara.kmmtemplate.feature.settings.SettingsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val settingsModule = module {
    viewModelOf(::SettingsViewModel)
}
