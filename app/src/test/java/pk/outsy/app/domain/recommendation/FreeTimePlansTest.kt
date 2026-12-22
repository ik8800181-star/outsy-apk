package pk.outsy.app.domain.recommendation

import pk.outsy.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class FreeTimePlansTest {
    @Test fun ideasAreSeparateAndFitTime() {
        val ideas = FreeTimePlans.ideas(ImFreeQuery(availableMinutes = 30, maxBudgetPkr = 0, energyLevel = EnergyLevel.LOW, environmentType = EnvironmentType.INDOOR))
        assertTrue(ideas.isNotEmpty())
        assertTrue(ideas.all { it.minutes <= 30 })
        assertEquals(ActivityCategory.BOOK_CLUBS, ideas.first().category)
    }

    @Test fun shortWindowHasNoMisleadingPlan() {
        assertTrue(FreeTimePlans.ideas(ImFreeQuery(availableMinutes = 5)).isEmpty())
    }
}
