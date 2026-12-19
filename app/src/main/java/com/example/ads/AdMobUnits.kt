package com.example.ads

/**
 * Categorized Google AdMob configuration for all live ad placements.
 * All users who install the APK receive these live production ad units by default.
 */
enum class AdCategory(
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
        placementSummary = "Opt-in only • 60 min ad-free reward"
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
        placementSummary = "Skippable prompt on CSV export • 30 min ad-free"
    ),
    APP_OPEN(
        title = "App Open",
        unitId = AdMobUnits.APP_OPEN_AD_UNIT_ID,
        placementSummary = "On return to app • 4 min cooldown"
    )
}

object AdMobUnits {
    const val APP_ID = "ca-app-pub-2445365456381337~4947775466"

    // Live Ad Unit IDs organized by category
    const val BANNER_AD_UNIT_ID = "ca-app-pub-2445365456381337/8928061690"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-2445365456381337/7382367114"
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-2445365456381337/4877136047"
    const val NATIVE_AD_UNIT_ID = "ca-app-pub-2445365456381337/5518107757"
    const val REWARDED_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-2445365456381337/8695448783"
    const val APP_OPEN_AD_UNIT_ID = "ca-app-pub-2445365456381337/4695980679"

    const val APP_ADS_TXT_RECORD = "google.com, pub-2445365456381337, DIRECT, f08c47fec0942fa0"
}
