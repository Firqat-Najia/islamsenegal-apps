package com.islamsenegal.history

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.inMemoryDriver
import com.islamsenegal.db.IslamSenegalDatabase

actual fun historyTestDriver(): SqlDriver = inMemoryDriver(IslamSenegalDatabase.Schema)
