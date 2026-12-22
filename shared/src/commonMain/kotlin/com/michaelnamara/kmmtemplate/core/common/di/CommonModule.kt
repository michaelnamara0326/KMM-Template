package com.michaelnamara.kmmtemplate.core.common.di

import com.michaelnamara.kmmtemplate.core.common.AppDispatchers
import com.michaelnamara.kmmtemplate.core.common.DefaultAppDispatchers
import org.koin.dsl.module

val commonModule = module {
    single<AppDispatchers> { DefaultAppDispatchers }
}
