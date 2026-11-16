package com.islamsenegal.ui.components.common

import androidx.compose.runtime.staticCompositionLocalOf
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import com.islamsenegal.platform.StoreReview
import com.islamsenegal.platform.StoreReviewPolicy

/** Asks the store for a review once, after a few favourites, and never again. */
class RatingController(
    private val appPreferences: AppPreferences,
    private val storeReview: StoreReview,
) {
    fun onFavoriteAdded() {
        // HAS_RATED was set by the former in-app dialog: those users are not asked again.
        val alreadyAsked =
            appPreferences.getBoolean(PrefsKeys.HAS_RATED, false) ||
                appPreferences.getBoolean(PrefsKeys.REVIEW_REQUESTED, false)
        if (alreadyAsked) return

        val count = appPreferences.getInt(PrefsKeys.FAVORITE_COUNT, 0) + 1
        appPreferences.putInt(PrefsKeys.FAVORITE_COUNT, count)
        // Marked as asked only once a request was made; otherwise the next favourite tries again.
        if (StoreReviewPolicy.shouldRequest(count, alreadyAsked = false) && storeReview.requestReview()) {
            appPreferences.putBoolean(PrefsKeys.REVIEW_REQUESTED, true)
        }
    }
}

val LocalRatingController =
    staticCompositionLocalOf<RatingController> {
        error("No RatingController provided")
    }
