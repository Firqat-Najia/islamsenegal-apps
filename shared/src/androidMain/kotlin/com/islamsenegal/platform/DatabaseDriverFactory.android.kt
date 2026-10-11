package com.islamsenegal.data.local

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.islamsenegal.db.IslamSenegalDatabase

actual class DatabaseDriverFactory(
    private val context: Context,
) {
    actual fun createDriver(): SqlDriver =
        AndroidSqliteDriver(
            schema = IslamSenegalDatabase.Schema,
            context = context,
            name = "islamsenegal.db",
        )
}
