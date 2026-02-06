package com.islamsenegal

import com.islamsenegal.platform.getPlatform

class Greeting {
    private val platform = getPlatform()

    fun greet(): String {
        return "Islam Sénégal — ${platform.name}"
    }
}
