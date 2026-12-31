/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.auth

import dev.glassworks.dashboard.Dashboard
import dev.glassworks.dashboard.DashboardOptions
import dev.glassworks.i18n.Catalog
import dev.glassworks.manage.HaGateway
import dev.glassworks.manage.HaUser
import org.json.JSONArray
import org.json.JSONObject

private val T = Catalog("auth")

/**
 * Home Assistant for the Manage page's sign-in and the dashboard sign-in row: the token endpoint,
 * `auth/current_user` over the websocket, revoke.
 */
class HaGatewayClient(private val connect: (String) -> HaSocket) : HaGateway {
    override fun currentUser(haBase: String, accessToken: String): HaUser? = (checkToken(haBase, accessToken) as? TokenCheck.Ok)?.user

    /** What Home Assistant said about a token, or why it couldn't be asked. */
    sealed interface TokenCheck {
        class Ok(val user: HaUser) : TokenCheck
        /** Home Assistant answered, and doesn't take the token. */
        data object Refused : TokenCheck
        /** Home Assistant couldn't be asked: [why] in a few words, never the token. */
        class Unreachable(val why: String) : TokenCheck
    }

    /**
     * Asks Home Assistant who [accessToken] belongs to (`auth/current_user` over the websocket). A connection that fails,
     * or ends before Home Assistant answers, is [TokenCheck.Unreachable], not a refusal: the token may be fine.
     */
    fun checkToken(haBase: String, accessToken: String): TokenCheck {
        val url = HaWebSocket.url(haBase) ?: return TokenCheck.Unreachable("not a Home Assistant address")
        // The lookup's own thread must not die of a failure to connect.
        val ws = try { connect(url) } catch (e: Exception) { return TokenCheck.Unreachable(why(e)) }
        try {
            val hello = next(ws) ?: return TokenCheck.Unreachable("the connection closed before Home Assistant answered")
            if (hello.optString("type") != "auth_required") return TokenCheck.Unreachable("unexpected answer: ${hello.optString("type")}")
            ws.send(JSONObject().put("type", "auth").put("access_token", accessToken).toString())
            val auth = next(ws) ?: return TokenCheck.Unreachable("the connection closed during sign-in")
            when (auth.optString("type")) {
                "auth_ok" -> Unit
                "auth_invalid" -> return TokenCheck.Refused
                else -> return TokenCheck.Unreachable("unexpected answer: ${auth.optString("type")}")
            }
            ws.send(JSONObject().put("id", 1).put("type", "auth/current_user").toString())
            while (true) {
                val m = next(ws) ?: return TokenCheck.Unreachable("the connection closed before the user was read")
                if (m.optString("type") != "result" || m.optInt("id", -1) != 1) continue
                if (!m.optBoolean("success", false)) return TokenCheck.Refused
                val u = m.optJSONObject("result") ?: return TokenCheck.Refused
                return TokenCheck.Ok(HaUser(u.optString("name").ifEmpty { T("auth.user.ha") }, u.optBoolean("is_admin", false)))
            }
        } catch (e: Exception) {
            return TokenCheck.Unreachable(why(e))
        } finally {
            runCatching { ws.close() }
        }
    }

    /** An exception in a few words: its type and message, with the causes', so a TLS failure says which. */
    private fun why(e: Throwable): String =
        generateSequence(e) { it.cause }.take(3).joinToString(" ← ") { "${it.javaClass.simpleName}${it.message?.let { m -> ": " + m.take(160) } ?: ""}" }

    /**
     * Fetches the Lovelace dashboards visible to [accessToken]'s user (`auth/current_user` + `lovelace/dashboards/list`),
     * leaving out `require_admin` dashboards for non-administrators just like the kiosk web extension does.
     * Null when Home Assistant didn't answer or refused the request.
     */
    fun dashboards(haBase: String, accessToken: String): List<Dashboard>? =
        signedIn(haBase, accessToken) { ws, _ ->
            val user = ask(ws, 1, JSONObject().put("type", "auth/current_user")) ?: return@signedIn null
            val isAdmin = user.takeIf { it.optBoolean("success", false) }?.optJSONObject("result")?.optBoolean("is_admin", false) == true
            val res = ask(ws, 2, JSONObject().put("type", "lovelace/dashboards/list")) ?: return@signedIn null
            if (!res.optBoolean("success", false)) return@signedIn null
            val list = res.optJSONArray("result") ?: return@signedIn null
            DashboardOptions.fromJson(list, includeAdmin = isAdmin)
        }

    /** One short-lived socket, one config at a time. get_panels applies per-user overrides absent from the dashboard list. */
    internal fun checkDashboards(
        base: String, token: String, paths: List<String>, current: () -> Boolean, publish: (String, Int) -> Unit,
        plan: (userId: String, resources: JSONArray, config: JSONObject) -> Int?,
    ) {
        val start = System.nanoTime()
        fun active() = System.nanoTime() - start < 10_000_000_000L && current()
        if (!active()) return
        try {
            signedIn<Unit>(base, token, current = ::active) { ws, _ ->
                var id = 0
                fun read(type: String, path: String? = null): Any? {
                    if (!active()) return null
                    ws.send(JSONObject().put("id", ++id).put("type", type).put("url_path", path).toString())
                    val text = ws.receive() ?: return null
                    if (text.length > 512 * 1024 || !active()) return null
                    val reply = JSONObject(text)
                    if (reply.optString("type") != "result" || reply.optInt("id") != id || !reply.optBoolean("success")) return null
                    return reply.opt("result")
                }
                val user = read("auth/current_user") as? JSONObject ?: return@signedIn Unit
                val userId = (user.opt("id") as? String)?.takeIf { it.isNotBlank() } ?: return@signedIn Unit
                val panels = read("get_panels") as? JSONObject ?: return@signedIn Unit
                val resources = read("lovelace/resources") as? JSONArray ?: return@signedIn Unit
                for (path in paths) {
                    val panel = panels.optJSONObject(path) ?: continue
                    if (panel.optString("component_name") != "lovelace") continue
                    if (panel.optBoolean("require_admin") && !user.optBoolean("is_admin")) continue
                    if (!active()) break
                    val config = read("lovelace/config", path) as? JSONObject ?: continue
                    val count = try { plan(userId, resources, config) } catch (_: Exception) { null }
                    if (count != null && active()) publish(path, count)
                }
            }
        } catch (_: StackOverflowError) {
            // Deeply nested JSON can exhaust the parser's stack. Leave the remaining dashboards unchecked.
        }
    }

    /** The profile's answer to [profileLanguage]: [tag] is null when the profile has no language saved. */
    data class ProfileLanguage(val tag: String?)

    /**
     * The HA user's profile language (`frontend/get_user_data` key `language`, its `language`), as HA's frontend reads
     * it (docs/i18n.md). Null when HA didn't answer; a [ProfileLanguage] with no tag when the profile has none, which
     * means the browser's language, on a panel the Android one. HA's server-wide `language` is never read.
     */
    fun profileLanguage(haBase: String, accessToken: String): ProfileLanguage? =
        signedIn(haBase, accessToken) { ws, _ ->
            val m = ask(ws, 1, JSONObject().put("type", "frontend/get_user_data").put("key", "language")) ?: return@signedIn null
            if (!m.optBoolean("success", false)) return@signedIn null
            val value = m.optJSONObject("result")?.optJSONObject("value")
            ProfileLanguage(value?.takeUnless { it.isNull("language") }?.optString("language")?.trim()?.takeIf { it.isNotEmpty() })
        }

    /**
     * [body] on a websocket signed in with [token]; null when HA didn't answer. When HA refuses the token itself, the
     * answer is [refusedMeans] (a token HA no longer takes is as good as deleted), else null.
     */
    private fun <T> signedIn(
        haBase: String, token: String, refusedMeans: T? = null, current: () -> Boolean = { true },
        body: (HaSocket, JSONObject) -> T?,
    ): T? {
        val url = HaWebSocket.url(haBase) ?: return null
        val ws = try { connect(url) } catch (e: Exception) { return null }
        try {
            if (next(ws)?.optString("type") != "auth_required" || !current()) return null
            ws.send(JSONObject().put("type", "auth").put("access_token", token).toString())
            val auth = next(ws) ?: return null
            return when (auth.optString("type")) {
                "auth_ok" -> body(ws, auth)
                "auth_invalid" -> refusedMeans
                else -> null
            }
        } catch (_: Exception) {
            return null
        } finally {
            runCatching { ws.close() }
        }
    }

    /** Sends [msg] as call [id] and waits for its result (other messages skipped); null when the connection ended. */
    private fun ask(ws: HaSocket, id: Int, msg: JSONObject): JSONObject? {
        ws.send(msg.put("id", id).toString())
        while (true) {
            val m = next(ws) ?: return null
            if (m.optString("type") == "result" && m.optInt("id", -1) == id) return m
        }
    }

    private fun next(ws: HaSocket): JSONObject? = ws.receive()?.let(::JSONObject)

    private companion object {

    }
}
