package pk.outsy.app

import pk.outsy.app.data.local.DemoSeedData
import pk.outsy.app.domain.search.ActivitySearch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivitySearchTest {
    private val cricket = DemoSeedData.demoActivities.first { it.category.name == "CRICKET" }

    @Test
    fun `finds cricket by category even when title does not contain exact category label`() {
        assertTrue(ActivitySearch.matches(cricket, "cricket"))
    }

    @Test
    fun `finds cricket by common local activity terms`() {
        assertTrue(ActivitySearch.matches(cricket, "tape ball"))
        assertTrue(ActivitySearch.matches(cricket, "bowling"))
        assertTrue(ActivitySearch.matches(cricket, "criket"))
    }

    @Test
    fun `does not match unrelated categories`() {
        val yoga = DemoSeedData.demoActivities.first { it.category.name == "YOGA" }
        assertFalse(ActivitySearch.matches(yoga, "cricket"))
    }

    @Test
    fun `matches all words in a multi word query`() {
        assertTrue(ActivitySearch.matches(cricket, "tape ball lahore"))
        assertFalse(ActivitySearch.matches(cricket, "tape ball karachi"))
    }
}
