/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.settings

import android.app.Activity
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import dev.glassworks.pane.SettingsItem
import dev.glassworks.pane.SettingsSection
import dev.glassworks.ui.Inter
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The settings menu is one page: the sidebar scrolls it to a section's heading, and marks the section it is at. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-mdpi")
class OnePageSettingsTest {

    @Before fun font() {
        Inter.load = { c -> c.resources.openRawResource(dev.glassworks.core.R.font.inter).use { it.readBytes() } }
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))

    /** [n] read-only rows: enough to make a section taller than a third of the screen. */
    private fun rows(n: Int) = (1..n).map { k -> SettingsItem.Info(title = { "Row $k" }, detail = { "value" }) }

    private val refusing = SettingsItem.Switch("Refuses", "", { false }) { _, done -> done("Not now") }

    private val sections = listOf(
        SettingsSection("dashboard", "Dashboard", rows(6)),
        SettingsSection("screen", "Screen", rows(6) + refusing),
        SettingsSection("device", "Device", rows(6)),
        SettingsSection("about", "About", rows(2)),
    )

    private fun menu(): KioskSettingsOverlay {
        val a: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val o = KioskSettingsOverlay(a)
        a.setContentView(o, ViewGroup.LayoutParams(-1, -1))
        o.show(KioskSettingsOverlay.Model(sections, "1.0"))
        idle()
        return o
    }

    private fun all(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { all(g.getChildAt(it)) } } ?: emptyList())

    /** The sidebar's row for [title]: the first clickable view so described, left of the page. */
    private fun railRow(o: KioskSettingsOverlay, title: String): View =
        all(o).first { it.isClickable && it.contentDescription == title && it !is TextView }

    private fun page(o: KioskSettingsOverlay): ScrollView = all(o).filterIsInstance<ScrollView>().first { it.findViewWithTag<View>(KioskSettingsOverlay.PAGE_TAG) != null }

    @Test fun everySectionIsOnThePageInTheSidebarsOrder() {
        val o = menu()
        val tops = listOf("dashboard", "screen", "device", "about").map { assertNotNull(it, o.headingTop(it)); o.headingTop(it)!! }
        assertEquals(tops.sorted(), tops)
        assertEquals("opens at the top", 0, o.scrolledTo)
        assertEquals("dashboard", o.marked)
    }

    @Test fun aTapInTheSidebarScrollsToTheSectionsHeadingAndMarksIt() {
        val o = menu()
        railRow(o, "Device").performClick()
        idle()
        assertEquals(o.headingTop("device"), o.scrolledTo)
        assertEquals("device", o.marked)
        assertTrue(railRow(o, "Device").isSelected)
    }

    @Test fun theLastSectionStaysMarkedWhenItsHeadingCantReachTheTop() {
        val o = menu()
        railRow(o, "About").performClick()
        idle()
        assertTrue("scrolled as far as it goes", o.scrolledTo < o.headingTop("about")!!)
        assertEquals("about", o.marked)
    }

    @Test fun scrollingByHandMarksTheSectionThePageIsAt() {
        val o = menu()
        page(o).scrollTo(0, o.headingTop("screen")!!)
        idle()
        assertEquals("screen", o.marked)
        assertTrue(railRow(o, "Screen").isSelected)
        page(o).scrollTo(0, 0)
        idle()
        assertEquals("dashboard", o.marked)
    }

    @Test fun aRefusedChangeSaysSoUnderItsOwnSectionsHeading() {
        val o = menu()
        // The innermost clickable view holding the switch's name: its row (the overlay itself is clickable too).
        val row = all(o).last { it.isClickable && it !is TextView && all(it).any { v -> v is TextView && v.text == "Refuses" } }
        row.performClick()
        idle()
        val shown = all(o).filterIsInstance<TextView>().filter { it.text == "Not now" && it.isShown }
        assertEquals(1, shown.size)
        // Between the Screen heading and the Device one, on the page.
        val y = topInPage(shown.single(), o)
        assertTrue("at $y", y > o.headingTop("screen")!! && y < o.headingTop("device")!!)
    }

    /** [v]'s top within the page under the sidebar's scroll, as [KioskSettingsOverlay.headingTop] counts it. */
    private fun topInPage(v: View, o: KioskSettingsOverlay): Int {
        val page = o.findViewWithTag<ViewGroup>(KioskSettingsOverlay.PAGE_TAG)
        var y = 0
        var at: View = v
        while (at !== page) { y += at.top; at = at.parent as View }
        return y - page.paddingTop
    }
}
