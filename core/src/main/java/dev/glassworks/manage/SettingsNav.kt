/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.manage

import dev.glassworks.pane.SettingsSection
import dev.glassworks.settings.CoreSettings

/**
 * The settings sidebar, the same on the panel's menu and on the Manage page: Overview, then Panel (the
 * core's own sections), then System (Log, Security, Vitro details, About). Only its foot differs: Done
 * on the panel, who is signed in on the Manage page.
 */
data class SettingsNav(val panel: List<Item>, val system: List<Item>) {
    /** A row: a section's id and title. */
    data class Item(val id: String, val title: String)

    /** Every row in its order. */
    val all: List<Item> get() = panel + system

    companion object {
        /** The Overview's id, never a section's. */
        const val OVERVIEW = "overview"
        /** The pages under System, in their order: sections of the core's, or pages of a surface's own. */
        val SYSTEM = listOf("log", "security", CoreSettings.VITRO_DETAILS, "about")
    }
}

/** The sidebar from the panel's [sections]. [systemPages]: System pages a surface has besides the sections (the Manage page's Security), titled by id. */
fun settingsNav(sections: List<SettingsSection>, systemPages: Map<String, String> = emptyMap()): SettingsNav = SettingsNav(
    panel = sections.filter { it.id !in SettingsNav.SYSTEM }.map { SettingsNav.Item(it.id, it.title) },
    system = SettingsNav.SYSTEM.mapNotNull { id -> sections.firstOrNull { it.id == id }?.let { SettingsNav.Item(id, it.title) } ?: systemPages[id]?.let { SettingsNav.Item(id, it) } },
)

/** The Overview's buttons, in their order, with what each says once started. Both surfaces offer these; Reboot is the Manage page's, behind the panel's code. */
enum class OverviewAction(val key: String, private val button: () -> String, private val notice: () -> String, val run: (PanelActions) -> String?) {
    RELOAD("reload", { manageText("manage.overview.reload") }, { manageText("manage.overview.reloadStarted") }, PanelActions::reloadDashboard),
    RESTART("restart", { manageText("manage.overview.restart") }, { manageText("manage.overview.restartStarted") }, PanelActions::restartApp);

    val label: String get() = button()
    val started: String get() = notice()
}
