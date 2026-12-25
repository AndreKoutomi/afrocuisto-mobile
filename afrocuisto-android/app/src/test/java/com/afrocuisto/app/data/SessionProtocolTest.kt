package com.afrocuisto.app.data.repository

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionProtocolTest {
    private fun token(claims: String) =
        "e30." + Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toByteArray()) + ".sig"

    @Test fun sessionIsReadFromTheToken() {
        assertEquals("abc-1", SessionProtocol.sessionIdOf(token("""{"sub":"u","session_id":"abc-1"}""")))
        assertNull(SessionProtocol.sessionIdOf(token("""{"sub":"u"}""")))
        assertNull(SessionProtocol.sessionIdOf(""))
        assertNull(SessionProtocol.sessionIdOf("pas.un jeton.valide"))
    }

    @Test fun deviceNameIsReadableAndSafeInAHeader() {
        assertEquals("Pixel 8", SessionProtocol.deviceName("Google", "Pixel 8"))
        assertEquals("Samsung SM-A546B", SessionProtocol.deviceName("samsung", "SM-A546B"))
        assertEquals("TECNO KI5", SessionProtocol.deviceName("TECNO", "TECNO KI5"))
        assertEquals("Android", SessionProtocol.deviceName("", "手机"))
        assertEquals("Acme X lite", SessionProtocol.deviceName("Acme", "X (lite)\n"))
    }

    /** Same shape as in migration 21: the database reads the device from it. */
    @Test fun userAgentIsTheOneTheDatabaseReads() {
        val agent = SessionProtocol.userAgent("1.1.0 bêta", "Pixel 8")
        assertEquals("Pixel 8", Regex("""^Kokot/\S+ \((.+)\)$""").find(agent)?.groupValues?.get(1))
    }

    /** Messages recorded from the server. */
    @Test fun serverMessages() {
        assertEquals(
            SessionSignal.Replaced("Pixel 8"),
            SessionProtocol.read("""{"ref":null,"event":"broadcast","payload":{"event":"replaced","meta":{"id":"1"},"payload":{"id":"1","device":"Pixel 8"},"type":"broadcast"},"topic":"realtime:session:a"}""")
        )
        assertEquals(
            SessionSignal.Joined,
            SessionProtocol.read("""{"ref":"1","event":"phx_reply","payload":{"status":"ok","response":{"postgres_changes":[]}},"topic":"realtime:session:a"}""")
        )
        assertEquals(
            SessionSignal.Refused,
            SessionProtocol.read("""{"ref":"1","event":"phx_reply","payload":{"status":"error","response":{"reason":"MissingPartition"}},"topic":"realtime:session:a"}""")
        )
        assertNull(SessionProtocol.read("""{"ref":"0","event":"phx_reply","payload":{"status":"ok","response":{}},"topic":"phoenix"}"""))
        assertNull(SessionProtocol.read("""{"ref":null,"event":"broadcast","payload":{"event":"autre","payload":{}},"topic":"realtime:session:a"}"""))
        assertNull(SessionProtocol.read("pas du json"))
    }

    @Test fun joinAsksForThePrivateChannel() {
        val join = SessionProtocol.join("a", "jeton")
        assertTrue("\"private\":true" in join && "\"topic\":\"realtime:session:a\"" in join)
    }
}
