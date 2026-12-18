package club.touchtech.openmemeband.protocol.activity

/** Labels for the band's training numbers (docs/protocol/spec-hrv-vo2-load.md §3, §6). */
public object Training {
    /**
     * Training-effect level 1–6 (none, minor, maintaining, improving, highly improving, overreaching).
     * The band's own level wins; when it is missing or out of range, take the value's whole-number
     * bucket: below 1 is 1, 1.x is 2, … 4.x is 5, 5.0 is 6.
     */
    public fun effectLevel(value: Double?, bandLevel: Int?): Int? {
        if (bandLevel != null && bandLevel in 1..6) return bandLevel
        if (value == null || value < 0) return null
        return (value.toInt() + 1).coerceIn(1, 6)
    }

    public enum class Vo2Rating { POOR, FAIR, GOOD, EXCELLENT, SUPERIOR }

    /*
     * Lower bounds of fair, good, excellent and superior in mL/kg/min: the Cooper Institute's 40th,
     * 60th, 80th and 95th percentiles by age and sex, as reprinted in ACSM's Guidelines for Exercise
     * Testing and Prescription and in Garmin's "VO2 Max. Standard Ratings" table. Rows are ages
     * 20–29, 30–39, 40–49, 50–59, 60–69 and 70–79.
     */
    private val MEN = arrayOf(
        doubleArrayOf(41.7, 45.4, 51.1, 55.4),
        doubleArrayOf(40.5, 44.0, 48.3, 54.0),
        doubleArrayOf(38.5, 42.4, 46.4, 52.5),
        doubleArrayOf(35.6, 39.2, 43.4, 48.9),
        doubleArrayOf(32.3, 35.5, 39.5, 45.7),
        doubleArrayOf(29.4, 32.3, 36.7, 42.1),
    )
    private val WOMEN = arrayOf(
        doubleArrayOf(36.1, 39.5, 43.9, 49.6),
        doubleArrayOf(34.4, 37.8, 42.4, 47.4),
        doubleArrayOf(33.0, 36.3, 39.7, 45.3),
        doubleArrayOf(30.1, 33.0, 36.7, 41.1),
        doubleArrayOf(27.5, 30.0, 33.0, 37.8),
        doubleArrayOf(25.9, 28.1, 30.9, 36.7),
    )

    /** [sex] 1 male, 2 female, as in UserProfile. Ages outside 20–79 use the nearest row. */
    public fun vo2Rating(vo2: Int, ageYears: Int, sex: Int): Vo2Rating {
        val row = (if (sex == 2) WOMEN else MEN)[((ageYears - 20) / 10).coerceIn(0, 5)]
        val above = row.count { vo2 >= it }
        return Vo2Rating.entries[above]
    }

    /** One estimated race time. [seconds] is rounded and only as good as the input effort. */
    public data class RacePrediction(val label: String, val distanceM: Int, val seconds: Int)

    private val RACES = listOf(
        "5K" to 5_000,
        "10K" to 10_000,
        "Half" to 21_097,
        "Marathon" to 42_195,
    )

    /**
     * Estimates race times from the best recent workout or, when there is none, from VO2max.
     * Riegel's 1.06 exponent is used for a real effort; the VO2max path uses the usual sustainable
     * fractions (90% for 5K down to 72% for a marathon). These are training estimates, not promises.
     */
    public fun racePredictions(
        bestDistanceM: Int? = null,
        bestDurationS: Int? = null,
        vo2max: Int? = null,
    ): List<RacePrediction> {
        val effortDistance = bestDistanceM?.takeIf { it >= 1_000 }
        val effortSeconds = bestDurationS?.takeIf { it >= 60 }
        if (effortDistance != null && effortSeconds != null) {
            return RACES.map { (label, distance) ->
                val seconds = effortSeconds * Math.pow(distance.toDouble() / effortDistance, 1.06)
                RacePrediction(label, distance, seconds.toInt().coerceAtLeast(1))
            }
        }
        val vo2 = vo2max?.takeIf { it in 10..90 } ?: return emptyList()
        val fractions = listOf(0.90, 0.85, 0.80, 0.72)
        return RACES.mapIndexed { index, (label, distance) ->
            // ACSM running equation: VO2 = 0.2 * speed(m/min) + 3.5.
            val speedMpm = ((vo2 * fractions[index]) - 3.5) / 0.2
            val seconds = (distance / speedMpm * 60.0).toInt().coerceAtLeast(1)
            RacePrediction(label, distance, seconds)
        }
    }

    /** Daily training suggestion. [reason] explains the choice without promising medical advice. */
    public enum class Recommendation { REST, EASY, MODERATE, HARD }
    public enum class Reason { RECOVERY_LOW, SHORT_SLEEP, RESTING_HR_HIGH, LOAD_SPIKE, READY_TO_PUSH, BALANCED }

    public data class DailyPlan(val recommendation: Recommendation, val reason: Reason)

    /**
     * A conservative daily plan. Missing inputs are skipped, so the result only uses what the band
     * actually measured. [loadRatio] is acute (7-day) load divided by chronic (28-day) load.
     */
    public fun dailyPlan(
        recoveryScore: Int? = null,
        sleepMinutes: Int? = null,
        restingHrDelta: Int? = null,
        loadRatio: Double? = null,
    ): DailyPlan {
        if (recoveryScore != null && recoveryScore < 40) {
            return DailyPlan(Recommendation.REST, Reason.RECOVERY_LOW)
        }
        if (sleepMinutes != null && sleepMinutes < 300) {
            return DailyPlan(Recommendation.EASY, Reason.SHORT_SLEEP)
        }
        if (restingHrDelta != null && restingHrDelta >= 7) {
            return DailyPlan(Recommendation.REST, Reason.RESTING_HR_HIGH)
        }
        if (loadRatio != null && loadRatio > 1.5) {
            return DailyPlan(Recommendation.EASY, Reason.LOAD_SPIKE)
        }
        if (recoveryScore != null && recoveryScore >= 70 && (loadRatio == null || loadRatio <= 1.2)) {
            return DailyPlan(Recommendation.HARD, Reason.READY_TO_PUSH)
        }
        return DailyPlan(Recommendation.MODERATE, Reason.BALANCED)
    }

    /** Acute:chronic workload ratio. Both inputs are average daily loads. Null when chronic is 0. */
    public fun loadRatio(acuteDaily: Double?, chronicDaily: Double?): Double? {
        val chronic = chronicDaily?.takeIf { it > 0.0 } ?: return null
        return (acuteDaily ?: 0.0) / chronic
    }

    /**
     * Heart-rate zone 1–5 for [hr], or null below 50% of [maxHr]. Zones use the usual
     * 50/60/70/80/90% boundaries and are only a training aid.
     */
    public fun hrZone(hr: Int?, maxHr: Int): Int? {
        val value = hr?.takeIf { it > 0 } ?: return null
        val max = maxHr.coerceIn(120, 220)
        return when {
            value < max * 0.50 -> null
            value < max * 0.60 -> 1
            value < max * 0.70 -> 2
            value < max * 0.80 -> 3
            value < max * 0.90 -> 4
            else -> 5
        }
    }
}
