package com.michaelnamara.kmmtemplate.core.storage.di

import org.koin.core.module.Module

/** 需要平台物件（例如 Android Context）才能建立的儲存元件，目前是 KSafe。 */
expect val platformStorageModule: Module
