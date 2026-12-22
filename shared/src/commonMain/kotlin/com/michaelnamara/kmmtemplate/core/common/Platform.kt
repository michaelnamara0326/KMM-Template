package com.michaelnamara.kmmtemplate.core.common

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
