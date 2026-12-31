/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.manage

import dev.glassworks.pane.SettingsSection

/**
 * One status tile on the Overview: a label, the value with its dot, and a line under it. [href]: the tile
 * opens a page (one of the QR flows, e.g. `/signin` while the panel isn't signed in).
 */
data class Tile(val label: String, val value: String, val detail: String, val tone: Tone?, val href: String? = null) {
    enum class Tone { OK, WORKING, PROBLEM, OFF }
}

/** Everything the Manage page shows about the panel now. Read on each page load, off the main thread. */
data class PanelStatus(
    /** What people call the panel in Home Assistant, where the app knows; else "Glasshouse". Only for a signed-in browser. */
    val name: String,
    /** The frame's name in words ("S1 Plus"). */
    val frame: String,
    /** The app's version as people see it ("0.4.3", or "0.4.3 · test build 28c157d"). */
    val version: String,
    /** How long the app has run (since its process started), not the device. */
    val uptimeMs: Long,
    /** The HA address the panel uses, or null when it has none yet. */
    val haBase: String?,
    val tiles: List<Tile>,
    /** Every settings section in the panel's order (`settingsOrder`). */
    val sections: List<SettingsSection>,
    /** Lines for About, as label to value. */
    val about: List<Pair<String, String>>,
    /** The legacy build's frozen engine (Engine.lockedDown): the Overview shows a Legacy chip that says what it can't do (#29). */
    val legacy: Boolean = false,
)

/** The actions the Overview offers. Each returns null when it was started, else why not, in words. */
interface PanelActions {
    fun reloadDashboard(): String?
    fun restartApp(): String?
    /** Null when the frame can't reboot from the app; the button is left out then. */
    val canReboot: Boolean
    fun reboot(): String?
}

/** What the Manage server asks the app. */
interface ManageHost {
    /** "Glasshouse", for any browser, signed in or not: never the name [status] may have. Cheap. */
    val name: String

    /**
     * The device's model as the panel gives it to Home Assistant ("Panel Hub S1 Plus (Glassworks)"), for a page on
     * another panel to match against Home Assistant's device registry before it sends a token ([ManageApi.HELLO]).
     * Cheap. "" when the app doesn't say.
     */
    val model: String get() = ""
    fun status(): PanelStatus
    val actions: PanelActions
    /** The panel's diagnostics, as text, before redaction (the server redacts the whole file). */
    fun diagnostics(): String

    /**
     * Runs [f] where the panel's own settings menu changes settings (Android: the main thread), so a change
     * from the Manage page takes the same path as one made on the panel (#242). Called from a request's thread.
     */
    fun onMain(f: () -> Unit) = f()
}
