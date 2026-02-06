package com.islamsenegal.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.islamsenegal.db.IslamSenegalDatabase

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        return NativeSqliteDriver(
            schema = IslamSenegalDatabase.Schema,
            name = "islamsenegal.db"
        )
    }
}
