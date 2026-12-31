/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.manage

import dev.glassworks.pane.SettingsChange
import dev.glassworks.pane.SettingsItem
import dev.glassworks.pane.SettingsSection
import dev.glassworks.pane.keyed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A pane's settings copied between panels by copy key (#1350): a German panel and an English one name a keyed setting
 * the same, whatever its titles read. A setting without a key goes by its titles, as before keys.
 */
class PaneCopyKeysTest {
    private var saved = ""

    /** The lamp pane's page, its titles in a panel's language: [group] holds [wake], keyed or not. */
    private fun lamp(group: String, wake: String, keyed: Boolean = true): SettingsSection {
        val wakeItem = SettingsItem.Switch(wake, "", { true }) { on, done -> saved = "$wake=$on"; done(null) }
        val volume = SettingsItem.Slider(if (keyed) "Lautstärke" else "Volume", { 0.5f }, 0f, 1f, 0.1f, { "" }) { _, done -> done(null) }
        val items = if (keyed) listOf(SettingsItem.Group(group, listOf(wakeItem.keyed("wake"), volume)).keyed("behaviour"))
            else listOf(SettingsItem.Group(group, listOf(wakeItem, volume)))
        return SettingsSection("lamp", "Lamp", items)
    }

    @Test
    fun aTitlePathNeverStandsForAnotherItemsKey() {
        // "Wecken" is the first switch's title and, by chance, the second one's key: each space finds its own item.
        val first = SettingsItem.Switch("Wecken", "", { true }) { _, done -> done(null) }.keyed("wake")
        val second = SettingsItem.Switch("Lautstärke", "", { true }) { _, done -> done(null) }.keyed("Wecken")
        val s = SettingsSection("lamp", "Lamp", listOf(first, second))
        assertSame(second, SettingsChange.find(s, "Wecken"))
        assertSame(first, SettingsChange.findByPath(s, "Wecken"))
        assertSame(first, ManageApi.find(s, "wake"))
        assertNull(SettingsChange.find(s, "Lautstärke"))
    }

}
