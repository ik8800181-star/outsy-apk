package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CoachHistory
import com.example.data.local.DemoSeedData
import com.example.data.remote.FriendService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FriendServiceTest {
    @Test fun scoresAreSearchableButChatRequiresAnAcceptedRequest() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val a = DemoSeedData.demoCurrentUser.id
        val b = "host_hamza"
        val alice = FriendService(context, true, a)
        val bob = FriendService(context, true, b)
        alice.call("reset")
        CoachHistory(context, a, true).complete("walk", setOf(0, 1), CoachHistory.today())
        assertEquals(15, bob.call("list").people.single { it.id == a }.points)
        assertTrue(runCatching { alice.call("request", a) }.isFailure)
        assertTrue(runCatching { alice.call("send", b, "hello") }.isFailure)
        alice.call("request", b)
        assertTrue(runCatching { alice.call("accept", b) }.isFailure)
        assertEquals("incoming", bob.call("list").people.single { it.id == a }.relation)
        bob.call("accept", a)
        assertTrue(runCatching { alice.call("send", b, "  ") }.isFailure)
        alice.call("send", b, "Badminton?")
        assertEquals("Badminton?", bob.call("chat", a).messages.single().text)
        bob.call("send", a, "Yes")
        assertEquals(2, alice.call("chat", b).messages.size)
        alice.call("remove", b)
        assertTrue(runCatching { bob.call("chat", a) }.isFailure)
        bob.call("request", a)
        alice.call("accept", b)
        assertTrue(alice.call("chat", b).messages.isEmpty())
    }
}
