package com.islamsenegal.history

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.islamsenegal.db.IslamSenegalDatabase

actual fun historyTestDriver(): SqlDriver =
    JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also {
        IslamSenegalDatabase.Schema.create(it)
    }
