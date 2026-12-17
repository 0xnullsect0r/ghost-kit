package dev.nullsect0r.ghostkit.core

import dev.nullsect0r.ghostkit.core.wear.WearProtocol
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WearProtocolTest {
    @Test fun roundTripsAndRejectsGarbage() {
        val a = WearProtocol.Alert("k", "police", "Axon: Body camera", "BWCDEVICE", 90, 1L)
        assertEquals(a, WearProtocol.decode(WearProtocol.Alert.serializer(), WearProtocol.encode(WearProtocol.Alert.serializer(), a)))
        assertNull(WearProtocol.decode(WearProtocol.Mark.serializer(), "nope".toByteArray()))
    }

    @Test fun hapticsAreDistinctPerKind() {
        val kinds = listOf("tracker", "police", "drone", "radar")
        val patterns = kinds.map { WearProtocol.haptic(it).toList() }
        assertEquals(kinds.size, patterns.toSet().size)
        assertEquals(3, WearProtocol.haptic("tracker").drop(1).filterIndexed { i, _ -> i % 2 == 0 }.size) // 3 pulses
        assertEquals(5, WearProtocol.haptic("radar").drop(1).filterIndexed { i, _ -> i % 2 == 0 }.size)   // rapid 5
        assertTrue(WearProtocol.haptic("police")[1] > WearProtocol.haptic("police")[3])                     // long-short-long
    }
}
