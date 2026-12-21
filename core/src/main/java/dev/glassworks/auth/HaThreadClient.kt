package dev.glassworks.auth

/**
 * Upstream's Vitro (HaWsTransport) asks for Home Assistant's websocket address here. This fork has no Thread client,
 * so this only forwards to [HaWebSocket.url]. Kept so engines/engine-vitro stays identical to upstream.
 */
object HaThreadClient {
    fun websocketUrl(haBase: String): String? = HaWebSocket.url(haBase)
}
