package com.islamsenegal

import com.islamsenegal.di.initKoin
import com.islamsenegal.ui.app.viewModelModule

fun doInitKoinWithViewModels() {
    initKoin(additionalModules = listOf(viewModelModule))
}
