package pk.outsy.app

import pk.outsy.app.data.local.CoachHistory
import pk.outsy.app.domain.quest.*
import org.junit.Assert.*
import org.junit.Test

class FreeTimeCoachTest {
    @Test fun plansRespectAllFiltersAndTime() {
        for (minutes in listOf(5, 10, 15, 30, 60, 120, 240, 480))
            for (focus in CoachFocus.entries)
                for (energy in CoachEnergy.entries)
                    for (place in CoachPlace.entries) {
                        val request = CoachRequest(minutes, focus, energy, place)
                        val plan = FreeTimeCoach.recommend(request)
                        assertTrue(plan.sumOf { it.minutes } <= minutes)
                        assertTrue(plan.size <= 3)
                        assertEquals(plan.size, plan.map { it.id }.distinct().size)
                        assertTrue(plan.all {
                            (focus == CoachFocus.ANY || it.focus == focus) &&
                            it.energy.ordinal <= energy.ordinal &&
                            (place == CoachPlace.ANY || it.place == CoachPlace.ANY || it.place == place)
                        })
                    }
    }

    @Test fun shortFitnessPlanIncludesPushups() {
        val tasks = FreeTimeCoach.recommend(CoachRequest(5, CoachFocus.MOVE, CoachEnergy.MEDIUM))
        assertEquals("pushups", tasks.first().id)
        assertTrue(tasks.first().steps.isNotEmpty())
    }

    @Test fun lowEnergyAvoidsMoreDemandingTasks() {
        val plan = FreeTimeCoach.recommend(CoachRequest(30, CoachFocus.MOVE, CoachEnergy.LOW))
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.all { it.energy == CoachEnergy.LOW })
    }

    @Test fun completedTasksExcludedAndEmptyStateIsHonest() {
        val request = CoachRequest(5, CoachFocus.MOVE, CoachEnergy.MEDIUM)
        assertTrue(FreeTimeCoach.recommend(request, setOf("pushups","mobility")).isEmpty())
        assertTrue(FreeTimeCoach.recommend(CoachRequest(0)).isEmpty())
    }

    @Test fun surpriseChangesPlanAndRepeatsDeterministically() {
        val request = CoachRequest(30)
        assertNotEquals(FreeTimeCoach.recommend(request), FreeTimeCoach.recommend(request, variation = 1))
        assertEquals(FreeTimeCoach.recommend(request, variation = 1), FreeTimeCoach.recommend(request, variation = 1))
    }

    @Test fun historyOnlyCountsSelectedDayAndDistinctTasks() {
        assertEquals(setOf("walk", "recall"), CoachHistory.completedOn(
            setOf("2026-12-16|walk", "2026-12-16|recall", "2026-12-15|walk"),
            "2026-12-16"))
    }

    @Test fun interestsAndSoloAffectTheFirstIdea() {
        val r = CoachRequest(15, interests = setOf("Photography"), solo = true)
        assertEquals("photo", FreeTimeCoach.recommend(r).first().id)
        for (i in 0..25) assertTrue(FreeTimeCoach.recommend(r, variation = i).none { it.focus == CoachFocus.CONNECT })
    }

    @Test fun repeatCreditIsLimitedToSeparateDays() {
        val records = setOf("2026-12-15|pushups", "2026-12-16|pushups", "2026-12-16|walk", "2026-12-16|unknown")
        assertEquals(35, CoachHistory.points(records))
        assertEquals(25, CoachHistory.points(records, listOf("2026-12-16")))
        assertEquals(7, CoachHistory.recentDays().distinct().size)
    }
}
