package com.islamsenegal.ui.components.common

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class BrowsingRetryTest {
    @Test
    fun backsOffToOneMinuteAndResetsAfterReconnecting() =
        runTest {
            val offline = MutableStateFlow(true)
            val attempts = mutableListOf<Long>()
            backgroundScope.launch { retryWhileOffline(offline) { attempts.add(currentTime) } }
            advanceTimeBy(140_000)
            assertEquals(listOf(5_000L, 15_000L, 35_000L, 75_000L, 135_000L), attempts)
            offline.value = false
            advanceTimeBy(60_000)
            assertEquals(5, attempts.size)
            offline.value = true
            advanceTimeBy(5_000)
            runCurrent()
            assertEquals(205_000L, attempts.last())
        }
}
