package com.islamsenegal.ui.util

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSLocale
import platform.Foundation.dateWithTimeIntervalSince1970

actual fun formatHistoryDate(
    epochMs: Long,
    languageTag: String,
): String =
    NSDateFormatter()
        .apply {
            locale = NSLocale(localeIdentifier = languageTag)
            dateStyle = NSDateFormatterMediumStyle
            timeStyle = NSDateFormatterNoStyle
        }.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMs / 1000.0))
