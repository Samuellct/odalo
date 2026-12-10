package io.github.samuellct.odalo.domain.model

/** Yearly window used by the statistics. */
enum class AnalysisPeriod {
    /** January 1 to December 31. */
    CALENDAR_YEAR,

    /** From the insurance anniversary date to the day before the next one. */
    INSURANCE_YEAR,
}

/** User settings. Defaults apply until the user changes a value. */
data class Settings(
    /** Bluetooth MAC address of the car device that starts trip recording; none until chosen. */
    val triggerDeviceAddress: String? = null,
    val graceDelaySeconds: Int = DEFAULT_GRACE_DELAY_SECONDS,
    val minTripDistanceM: Int = DEFAULT_MIN_TRIP_DISTANCE_M,
    val stillnessTimeoutMinutes: Int = DEFAULT_STILLNESS_TIMEOUT_MINUTES,
    val analysisPeriod: AnalysisPeriod = AnalysisPeriod.CALENDAR_YEAR,
) {
    companion object {
        const val DEFAULT_GRACE_DELAY_SECONDS = 60
        const val DEFAULT_MIN_TRIP_DISTANCE_M = 500
        const val DEFAULT_STILLNESS_TIMEOUT_MINUTES = 15
    }
}
