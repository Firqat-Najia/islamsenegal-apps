package com.islamsenegal.di

import org.koin.core.module.Module

fun doInitKoin(additionalModules: List<Module> = emptyList()) {
    initKoin(additionalModules = additionalModules)
}
