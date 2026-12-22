package com.michaelnamara.kmmtemplate

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
