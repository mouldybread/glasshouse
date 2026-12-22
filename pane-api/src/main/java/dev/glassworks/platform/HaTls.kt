/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.platform

import java.net.InetAddress
import java.net.Socket
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSession
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

/**
 * "Accept invalid certificate": for Home Assistant's own host only ([acceptInvalidHost]), the app takes whatever
 * certificate it presents (self-signed, expired, another name). Every other host is checked as before. [install]
 * wraps HttpsURLConnection's default socket factory and hostname verifier, which the app's HTTP client, its sign-in
 * calls and the Vitro ingress sockets use; WsClient asks [wrap] and [applies] itself.
 */
object HaTls {
    /** The host the exception covers, or null for none. */
    @Volatile var acceptInvalidHost: String? = null

    fun applies(host: String?): Boolean {
        val accepted = acceptInvalidHost ?: return false
        return host != null && accepted.equals(host.removeSurrounding("[", "]"), ignoreCase = true)
    }

    private val trustAll = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    private val lax: SSLSocketFactory by lazy {
        SSLContext.getInstance("TLS").apply { init(null, arrayOf(trustAll), SecureRandom()) }.socketFactory
    }

    fun wrap(base: SSLSocketFactory): SSLSocketFactory = if (base is Switching) base else Switching(base)

    fun verifier(base: HostnameVerifier): HostnameVerifier = if (base is Accepting) base else Accepting(base)

    /** Idempotent. Never throws: a device that won't take it keeps the defaults. */
    @Synchronized fun install() {
        runCatching {
            HttpsURLConnection.setDefaultSSLSocketFactory(wrap(HttpsURLConnection.getDefaultSSLSocketFactory()))
            HttpsURLConnection.setDefaultHostnameVerifier(verifier(HttpsURLConnection.getDefaultHostnameVerifier()))
        }
    }

    private class Switching(private val base: SSLSocketFactory) : SSLSocketFactory() {
        private fun pick(host: String?) = if (applies(host)) lax else base
        override fun getDefaultCipherSuites(): Array<String> = base.defaultCipherSuites
        override fun getSupportedCipherSuites(): Array<String> = base.supportedCipherSuites
        override fun createSocket(s: Socket, host: String, port: Int, autoClose: Boolean): Socket = pick(host).createSocket(s, host, port, autoClose)
        override fun createSocket(host: String, port: Int): Socket = pick(host).createSocket(host, port)
        override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket = pick(host).createSocket(host, port, localHost, localPort)
        override fun createSocket(host: InetAddress, port: Int): Socket = base.createSocket(host, port)
        override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket = base.createSocket(address, port, localAddress, localPort)
    }

    private class Accepting(private val base: HostnameVerifier) : HostnameVerifier {
        override fun verify(hostname: String?, session: SSLSession?): Boolean = applies(hostname) || base.verify(hostname, session)
    }
}