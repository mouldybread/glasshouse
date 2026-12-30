/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.auth

/**
 * Upstream's Vitro (HaWsTransport) asks for Home Assistant's websocket address here. This fork has no Thread client,
 * so this only forwards to [HaWebSocket.url]. Kept so engines/engine-vitro stays identical to upstream.
 */
object HaThreadClient {
    fun websocketUrl(haBase: String): String? = HaWebSocket.url(haBase)
}
