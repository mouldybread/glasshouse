/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.platform

import android.os.Build
import android.util.Log
import org.conscrypt.Conscrypt
import java.security.Security
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext

/**
 * TLS 1.3 on Android 9 and earlier, whose own TLS stops at 1.2: a Home Assistant that takes only TLS 1.3 (`ssl_profile:
 * modern`) closes the handshake, so the token check and Vitro's socket fail there while Gecko, with its own TLS, works.
 * The bundled Conscrypt goes first among the providers, so every `SSLContext`, `SSLSocketFactory.getDefault()` and
 * HttpsURLConnection after it speaks TLS 1.3 too. Android 10 and later keep their own, which has it.
 *
 * Call before anything opens a TLS connection ([dev.glassworks.platform.HaTls.install] wraps the default factory
 * this sets). Idempotent; never throws: a device whose Conscrypt won't load keeps Android's.
 */
object ModernTls {
    @Volatile private var done = false

    /** Whether this Android needs the bundled TLS. */
    val needed: Boolean get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    @Synchronized fun install() {
        if (done || !needed) return
        done = true
        runCatching {
            val provider = Conscrypt.newProvider()
            Security.insertProviderAt(provider, 1)
            HttpsURLConnection.setDefaultSSLSocketFactory(SSLContext.getInstance("TLS", provider).apply { init(null, null, null) }.socketFactory)
            Log.i(TAG, "Bundled TLS (Conscrypt ${Conscrypt.version().major()}.${Conscrypt.version().minor()}) installed: TLS 1.3 on Android ${Build.VERSION.RELEASE}")
        }.onFailure { Log.w(TAG, "Bundled TLS not installed (${it.javaClass.simpleName}); Android's own TLS stays") }
    }

    private const val TAG = "Glassworks.Tls"
}
