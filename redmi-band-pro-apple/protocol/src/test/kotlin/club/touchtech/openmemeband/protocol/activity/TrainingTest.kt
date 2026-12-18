package club.touchtech.openmemeband.protocol.activity

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrainingTest {
    @Test
    fun riegelPredictionsGrowWithDistance() {
        val predictions = Training.racePredictions(bestDistanceM = 5_000, bestDurationS = 1_500)
        assertEquals(listOf("5K", "10K", "Half", "Marathon"), predictions.map { it.label })
        assertEquals(1_500, predictions.first().seconds)
        assertTrue(predictions.zipWithNext().all { (a, b) -> b.seconds > a.seconds })
        // 10K from a 25:00 5K is about 52 minutes with the 1.06 exponent.
        assertTrue(abs(predictions[1].seconds - 3_127) < 5, "got ${predictions[1].seconds}")
    }

    @Test
    fun vo2maxFallbackProducesPlausibleTimes() {
        val predictions = Training.racePredictions(vo2max = 50)
        assertEquals(4, predictions.size)
        // 50 mL/kg/min at 90% is roughly a 24-minute 5K.
        assertTrue(predictions.first().seconds in 1_380..1_500, "got ${predictions.first().seconds}")
        assertTrue(predictions.last().seconds > predictions.first().seconds * 3)
    }

    @Test
    fun noInputsGiveNoPredictions() {
        assertEquals(emptyList(), Training.racePredictions())
        assertEquals(emptyList(), Training.racePredictions(bestDistanceM = 500, bestDurationS = 300))
        assertEquals(emptyList(), Training.racePredictions(vo2max = 5))
    }

    @Test
    fun dailyPlanUsesTheStrongestSignalFirst() {
        assertEquals(
            Training.DailyPlan(Training.Recommendation.REST, Training.Reason.RECOVERY_LOW),
            Training.dailyPlan(recoveryScore = 30, sleepMinutes = 480, restingHrDelta = 0),
        )
        assertEquals(
            Training.DailyPlan(Training.Recommendation.EASY, Training.Reason.SHORT_SLEEP),
            Training.dailyPlan(recoveryScore = 55, sleepMinutes = 280),
        )
        assertEquals(
            Training.DailyPlan(Training.Recommendation.REST, Training.Reason.RESTING_HR_HIGH),
            Training.dailyPlan(recoveryScore = 60, restingHrDelta = 9),
        )
        assertEquals(
            Training.DailyPlan(Training.Recommendation.EASY, Training.Reason.LOAD_SPIKE),
            Training.dailyPlan(recoveryScore = 60, loadRatio = 1.8),
        )
        assertEquals(
            Training.DailyPlan(Training.Recommendation.HARD, Training.Reason.READY_TO_PUSH),
            Training.dailyPlan(recoveryScore = 80, loadRatio = 1.0),
        )
        assertEquals(
            Training.DailyPlan(Training.Recommendation.MODERATE, Training.Reason.BALANCED),
            Training.dailyPlan(recoveryScore = 60, loadRatio = 1.3),
        )
    }

    @Test
    fun loadRatioNeedsAChronicBase() {
        assertNull(Training.loadRatio(100.0, 0.0))
        assertNull(Training.loadRatio(100.0, null))
        assertEquals(1.25, Training.loadRatio(50.0, 40.0))
        assertEquals(0.0, Training.loadRatio(null, 40.0))
    }

    @Test
    fun heartRateZonesFollowTheUsualBoundaries() {
        assertNull(Training.hrZone(null, 190))
        assertNull(Training.hrZone(90, 190))
        assertEquals(1, Training.hrZone(100, 190))
        assertEquals(2, Training.hrZone(120, 190))
        assertEquals(3, Training.hrZone(140, 190))
        assertEquals(4, Training.hrZone(160, 190))
        assertEquals(5, Training.hrZone(180, 190))
        assertEquals(5, Training.hrZone(200, 190))
    }
}
