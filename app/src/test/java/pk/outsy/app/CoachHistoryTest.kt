package pk.outsy.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import pk.outsy.app.data.local.CoachHistory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CoachHistoryTest {
    @Test fun simultaneousCheckOffsAwardOnceAndStayIsolated() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val history = CoachHistory(ctx, "test", true)
        val day = CoachHistory.today()
        assertTrue(runCatching { history.complete("pushups", setOf(0), day) }.isFailure)
        val results = List(4) { async { history.complete("pushups", setOf(0, 1, 2), day) } }.awaitAll()
        assertEquals(1, results.count { it })
        assertEquals(10, CoachHistory(ctx, "test", true).progress.first().total)
        assertEquals(0, CoachHistory(ctx, "test", false).progress.first().total)
        assertEquals(0, CoachHistory(ctx, "other", true).progress.first().total)
    }
}
