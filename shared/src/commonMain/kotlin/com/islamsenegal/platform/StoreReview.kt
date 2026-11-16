package com.islamsenegal.platform

/**
 * The stores' own rating flow: the platform review sheet, which the OS may
 * decline to show and limits on its own, and the app's store page.
 */
expect class StoreReview {
    /** False when the app is not on screen, so no request could be made. */
    fun requestReview(): Boolean

    fun openStorePage()
}

/** The review sheet is requested once per install, when the third favourite is added. */
object StoreReviewPolicy {
    private const val FAVORITES_BEFORE_REQUEST = 3

    fun shouldRequest(
        favoritesAdded: Int,
        alreadyAsked: Boolean,
    ): Boolean = !alreadyAsked && favoritesAdded >= FAVORITES_BEFORE_REQUEST
}
