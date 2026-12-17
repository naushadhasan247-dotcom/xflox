package com.arshfaris.xflox

import com.arshfaris.xflox.model.SelfDestructOption
import com.arshfaris.xflox.model.computeChatId
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun deterministicChatIdIsSymmetric() {
        assertEquals(computeChatId("alice", "bob"), computeChatId("bob", "alice"))
    }

    @Test
    fun selfDestructLookupMatchesDurations() {
        assertEquals(SelfDestructOption.TEN_SECONDS, SelfDestructOption.fromSeconds(10L))
        assertEquals(SelfDestructOption.ONE_MINUTE, SelfDestructOption.fromSeconds(60L))
        assertEquals(SelfDestructOption.TWENTY_FOUR_HOURS, SelfDestructOption.fromSeconds(86400L))
        assertEquals(SelfDestructOption.OFF, SelfDestructOption.fromSeconds(0L))
    }
}
