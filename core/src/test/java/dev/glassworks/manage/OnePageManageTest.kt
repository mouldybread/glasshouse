/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.manage

import dev.glassworks.pane.SettingsItem
import dev.glassworks.pane.SettingsSection
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

/** The Manage page's settings on one page: every section under the Overview, the nav jumping to each. */
class OnePageManageTest {
    private val actions = object : PanelActions {
        override fun reloadDashboard(): String? = null
        override fun restartApp(): String? = null
        override val canReboot = false
        override fun reboot(): String? = null
    }

    private fun page(restart: Boolean = false, focus: ManagePages.Focus? = null): String {
        val screen = SettingsSection("screen", "Screen", listOf(SettingsItem.Switch("Keep awake", "", { true }) { _, d -> d(null) }))
        val sound = SettingsSection("sound", "Sound", listOf(SettingsItem.Switch("Chime", "", { false }) { _, d -> d(null) }))
        val s = PanelStatus("Glasshouse", "S1", "0.1", 0, null, emptyList(), listOf(screen, sound), emptyList())
        return ManagePages(TimeZone.getTimeZone("UTC")) { 0 }.overview(s, ManagePages.Viewer("me", "t"), actions, null, restart, focus)
    }

    @Test
    fun everySectionIsOnTheOverviewUnderItsAnchor() {
        val html = page()
        for (id in listOf("screen", "sound")) {
            assertTrue(id, html.contains("""id="s-$id""""))
            assertTrue(id, html.contains("""href="/#s-$id""""))
        }
        assertTrue(html.contains("Keep awake") && html.contains("Chime"))
        assertTrue(html.indexOf("Keep awake") < html.indexOf("Chime"))
    }

    @Test
    fun theNavNoLongerOpensAPagePerSection() {
        val html = page()
        assertFalse(html.contains("""href="/screen""""))
        assertFalse(html.contains("""href="/sound""""))
    }

    @Test
    fun aProblemShowsInItsSectionWithEverySectionStillThere() {
        val html = page(focus = ManagePages.Focus("sound", problem = "Couldn't save"))
        assertTrue(html.contains("""id="s-screen"""") && html.contains("""id="s-sound""""))
        assertTrue(html.indexOf("Couldn't save") > html.indexOf("""id="s-sound""""))
    }

    @Test
    fun aChangeComesBackToItsSection() {
        assertTrue(page().contains("""action="/settings#s-screen""""))
    }

    @Test
    fun theRestartPromptStaysAtTheTopUntilTheAppRestarts() {
        val html = page(restart = true)
        assertTrue(html.contains("/action/restart"))
        assertTrue(html.indexOf("/action/restart") < html.indexOf("""id="s-screen""""))
        assertFalse(page().contains("""class="banner""""))
    }
}
