package com.islamsenegal.history

import app.cash.sqldelight.db.SqlDriver
import com.islamsenegal.data.local.DatabaseDriverFactory

actual fun historyTestDriver(): SqlDriver = DatabaseDriverFactory().createDriver()
