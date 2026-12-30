/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.auth

import dev.glassworks.platform.HaTls
import dev.glassworks.sendspin.WsClient
import javax.net.ssl.SSLSocketFactory
import dev.glassworks.net.HappyEyeballs
import java.io.IOException
import java.net.URI

/** One Home Assistant websocket connection, as the Home Assistant clients use it (a fake in tests). */
interface HaSocket {
    fun send(text: String)
    /** The next text message, or null when the connection closed. */
    fun receive(): String?
    fun close()
    /** Known to be closed, by either side: a write that fails now is no news. */
    val isClosed: Boolean get() = false
}

object HaWebSocket {
    /** `http://h:8123/x` becomes `ws://h:8123/api/websocket`, `https://...` becomes `wss://...`; null if not http(s). */
    fun url(haBase: String): String? {
        val origin = OAuth.origin(haBase) ?: return null
        val u = URI(origin)
        val scheme = if (u.scheme == "https") "wss" else "ws"
        return "$scheme://${u.rawAuthority}/api/websocket"
    }
}

/** [HaSocket] over the kiosk's own RFC 6455 client (ws:// and wss://). */
class WsHaSocket private constructor(private val ws: WsClient) : HaSocket {
    override fun send(text: String) = ws.sendText(text)

    override fun receive(): String? {
        while (true) {
            val m = ws.receive() ?: return null
            if (m.text) return m.data.toString(Charsets.UTF_8)
        }
    }

    override fun close() = ws.close()

    companion object {
        /**
         * Connects as a browser does ([HappyEyeballs]), so an IPv6 address the panel can't reach doesn't stall it. `wss://`
         * goes through [HaTls], as Vitro's socket does: "Accept invalid certificate" covers Home Assistant's host here too.
         */
        @Throws(IOException::class)
        fun connect(
            url: String,
            connector: HappyEyeballs = HappyEyeballs(),
            connectTimeoutMs: Int = 8_000,
            readTimeoutMs: Int = 15_000,
        ): WsHaSocket =
            WsHaSocket(WsClient.connect(url, connectTimeoutMs, readTimeoutMs, HaTls.wrap(SSLSocketFactory.getDefault() as SSLSocketFactory), connector::connect))
    }
}
