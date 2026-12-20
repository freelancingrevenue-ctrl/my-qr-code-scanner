package com.example.ads

/**
 * Internal categorized Google AdMob configuration.
 * All ad unit and publisher identifiers are kept private inside the ads module
 * and never displayed in user-facing UI screens.
 */
internal enum class AdCategory(
    val title: String,
    val unitId: String,
    val placementSummary: String
) {
    BANNER(
        title = "Banner",
        unitId = AdMobUnits.BANNER_AD_UNIT_ID,
        placementSummary = "Bottom-anchored adaptive banner"
    ),
    REWARDED(
        title = "Rewarded",
        unitId = AdMobUnits.REWARDED_AD_UNIT_ID,
        placementSummary = "Opt-in • 60 min ad-free reward"
    ),
    INTERSTITIAL(
        title = "Interstitial",
        unitId = AdMobUnits.INTERSTITIAL_AD_UNIT_ID,
        placementSummary = "After 5 scans • 2 min cooldown"
    ),
    NATIVE_ADVANCED(
        title = "Native Advanced",
        unitId = AdMobUnits.NATIVE_AD_UNIT_ID,
        placementSummary = "Single inline card in History"
    ),
    REWARDED_INTERSTITIAL(
        title = "Rewarded Interstitial",
        unitId = AdMobUnits.REWARDED_INTERSTITIAL_AD_UNIT_ID,
        placementSummary = "App start & CSV export prompt • 30 min ad-free"
    ),
    APP_OPEN(
        title = "App Open",
        unitId = AdMobUnits.APP_OPEN_AD_UNIT_ID,
        placementSummary = "On return to app • 4 min cooldown"
    )
}

internal object AdMobUnits {
    const val APP_ID = "ca-app-pub-2445365456381337~4947775466"

    // Private live Ad Unit IDs organized by category
    const val BANNER_AD_UNIT_ID = "ca-app-pub-2445365456381337/8928061690"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-2445365456381337/7382367114"
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-2445365456381337/4877136047"
    const val NATIVE_AD_UNIT_ID = "ca-app-pub-2445365456381337/5518107757"
    const val REWARDED_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-2445365456381337/8695448783"
    const val APP_OPEN_AD_UNIT_ID = "ca-app-pub-2445365456381337/4695980679"
}
