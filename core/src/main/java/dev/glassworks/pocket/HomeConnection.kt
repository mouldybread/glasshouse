/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.pocket

import dev.glassworks.net.SocketConnector
import java.io.IOException
import java.net.Socket

/**
 * Shim for upstream's Vitro, which types a Pocket home's network-bound connection as this class. Glasshouse has no
 * Pocket and no per-home network binding, so [dev.glassworks.auth.HaAuth] never hands one out and none is ever built.
 */
class HomeConnection private constructor() : SocketConnector {
    fun check() = Unit
    fun checkSocket(@Suppress("UNUSED_PARAMETER") url: String) = Unit
    override fun connect(host: String, port: Int, timeoutMs: Int): Socket = throw IOException("No Pocket home connections")
}
