package pk.outsy.app

import org.junit.Assert.*
import org.junit.Test
import pk.outsy.app.domain.recommendation.GroupBreak

class GroupBreakTest {
    @Test fun intersectsAllSchedules() {
        assertEquals(GroupBreak(1020,1080), GroupBreak.common("16:00-20:00\n17:00-19:00\n15:00-18:00"))
    }
    @Test fun noEmptyOrMalformedWindows() {
        for (text in listOf("09:00-10:00\n10:00-12:00","09:00-10:00","10:30-11:00\n09:65-11:00","09:00-10:00\n09:00-25:00"))
            assertNull(GroupBreak.common(text))
    }
}
