/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HaWebSocketTest {
    @Test
    fun httpBecomesWsAndHttpsBecomesWss() {
        assertEquals("ws://192.168.1.10:8123/api/websocket", HaWebSocket.url("http://192.168.1.10:8123"))
        assertEquals("wss://ha.example.com/api/websocket", HaWebSocket.url("https://ha.example.com"))
        assertNull(HaWebSocket.url("homeassistant.local"))
    }
}
