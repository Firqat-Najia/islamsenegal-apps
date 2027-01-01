package com.islamsenegal

import com.islamsenegal.data.models.allowPlainHttpFixture
import com.islamsenegal.di.initKoin
import com.islamsenegal.ui.app.viewModelModule

fun enablePlainHttpFixture() {
    allowPlainHttpFixture()
}

fun doInitKoinWithViewModels() {
    initKoin(additionalModules = listOf(viewModelModule))
}
