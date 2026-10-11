package com.islamsenegal.platform

expect class ShareHandler {
    fun share(
        title: String,
        url: String,
    )
}
