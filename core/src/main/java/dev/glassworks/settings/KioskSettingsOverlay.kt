/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.settings

import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import dev.glassworks.pane.BlueprintAction
import dev.glassworks.pane.BlueprintSurface
import dev.glassworks.manage.PanelActions
import dev.glassworks.manage.PanelStatus
import dev.glassworks.manage.SettingsNav
import dev.glassworks.manage.paneRow
import dev.glassworks.manage.settingsNav
import dev.glassworks.pane.SettingsItem
import dev.glassworks.pane.SettingsSection
import dev.glassworks.pane.SettingsChange
import dev.glassworks.pane.SettingsChange.couldNot
import dev.glassworks.pane.SettingsChange.hhmm
import dev.glassworks.pane.SettingsChange.parseRange
import dev.glassworks.pane.shown
import dev.glassworks.setup.Backdrop
import dev.glassworks.ui.DetailRow
import dev.glassworks.ui.NameValueRow
import dev.glassworks.ui.Glass
import dev.glassworks.ui.Glass.Companion.AMBER
import dev.glassworks.ui.Glass.Companion.BD
import dev.glassworks.ui.Glass.Companion.FA
import dev.glassworks.ui.Glass.Companion.MU
import dev.glassworks.ui.Glass.Companion.ROSE
import dev.glassworks.ui.Glass.Companion.TX
import dev.glassworks.ui.GlassSlider
import dev.glassworks.ui.Inter
import dev.glassworks.ui.QrCode
import dev.glassworks.ui.StackView
import dev.glassworks.ui.TileGrid
import dev.glassworks.ui.TileView
import dev.glassworks.theme.Themes
import dev.glassworks.ui.Wrap
import kotlin.math.roundToInt

/**
 * The kiosk settings menu, in the Manage page's layout (approved 2026-11-15). Left: the sidebar
 * ([SettingsSidebar], from the same [settingsNav] as the Manage page's): Overview, Panel, Panes and System,
 * and Done at the foot. Right: every section on one page, in the sidebar's order, each under its own heading with the
 * pane's on/off at its top right ([SettingsSection.master]). A tap in the sidebar scrolls the page to that heading, and
 * the sidebar marks the section the page is at as it scrolls. The Overview ([OverviewPage]) is the Manage page's, from
 * its [PanelStatus] and [PanelActions], first on the page. A switch applies when tapped, a slider when let go, a
 * duration or a time window when picked, a typed value on Save. A change that only takes effect at start shows #33's
 * banner with Restart now, at the top of the page.
 *
 * A screen under [NARROW_DP] wide has no room for the sidebar: the page fills it, under a bar with Done.
 * Which one it is follows the screen as it turns (a phone turns without a new activity).
 *
 * A full-screen overlay in MainActivity's window, above the setup screen. Main thread only.
 */
class KioskSettingsOverlay(context: Context) : FrameLayout(context) {

    data class Model(
        val sections: List<SettingsSection>,
        val version: String,
        /** The ids of the panes' sections: the sidebar's Panes. */
        val panes: Set<String> = emptySet(),
        /** The frame's name in words ("S1 Plus"), under "Settings". */
        val frame: String = "",
    )

    /** What the Overview shows and does: the Manage page's own ([dev.glassworks.manage.ManageHost]). */
    class Overview(val status: () -> PanelStatus, val actions: PanelActions)

    /** The Overview's source; without one the menu has no Overview and opens on its first section. */
    var overview: Overview? = null

    /** "Restart now": a change waits for the app to start again. */
    var onRestart: (() -> Unit)? = null

    /**
     * The model as it is now. After a pane is turned on or off its page changes (#212: an off pane's page
     * says what that means), so the menu asks again.
     */
    var reload: (() -> Model)? = null

    var isShowing = false
        private set

    private val g = Glass(context)
    private fun px(v: Float) = g.px(v)

    private var model: Model? = null
    private var current: String? = null
    /** A change that needs a restart was made since the app started. */
    private var restartPending = false

    private val listDone = g.primary("").apply {
        setPadding(0, px(12f), 0, px(12f))
        setOnClickListener { hide() }
    }
    private val sidebar = SettingsSidebar(context).apply {
        onTap = { id -> select(id) }
        foot.addView(listDone, FrameLayout.LayoutParams(-1, -2))
    }

    /** The Overview's tiles go two to a row until [onMeasure] knows the page's width. */
    private val overviewPage = OverviewPage(context, 2).apply { onPane = { id -> select(id) } }

    private val banner = Banner()

    /**
     * One section on the page: its heading with the pane's on/off at the right, what stands in its way, a problem from
     * its last change, then its rows.
     */
    private inner class Block(val id: String) {
        val title = g.heading(28f).apply { setSingleLine(); ellipsize = TextUtils.TruncateAt.END }
        val masterSlot = FrameLayout(context)
        val unavailable = g.text(15f, MU).apply { setLineSpacing(0f, 1.2f); visibility = View.GONE }
        val problem = g.text(15f, ROSE).apply { setLineSpacing(0f, 1.2f); visibility = View.GONE }
        val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        var master: Glass.Toggle? = null
        var masterBusy = false
        val head = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title, LinearLayout.LayoutParams(0, -2, 1f))
            addView(masterSlot, LinearLayout.LayoutParams(-2, -2).apply { marginStart = px(16f) })
        }
        val view = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(head, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(6f) })
            addView(unavailable, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(6f) })
            addView(problem, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(6f) })
            addView(rows, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(6f) })
        }
    }

    /** The widest a row's value gets on the right, so its name keeps room. */
    private val valueMax get() = px(resources.configuration.screenWidthDp * 0.3f)

    /** The page's sections by id, in the page's order. */
    private val blocks = LinkedHashMap<String, Block>()
    /** The Overview's own heading and tiles, first on the page while there is an Overview. */
    private val overviewTitle = g.heading(28f)
    private val overviewBlock = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(overviewTitle, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(12f) })
        addView(overviewPage, LinearLayout.LayoutParams(-1, -2))
    }
    /** The section [layOut] is drawing, for rows that look themselves up again ([now]). */
    private var drawing: String? = null
    /** Its block: a row marks it [active] when used, so the row's problem shows under its own heading. */
    private var building: Block? = null
    /** Where [layOut] adds the section being drawn. */
    private var rows: LinearLayout = LinearLayout(context)
    /** The section of the row the person last used: a sheet's or a row's problem shows under its heading. */
    private var active: Block? = null
    /** What went wrong with the last change, under the heading of the section it was made in. */
    private val problem: TextView get() = (active ?: blocks.values.firstOrNull())?.problem ?: spareProblem
    private val spareProblem = g.text(15f, ROSE)
    /** The banner, the Overview and every section, one under the other. */
    private val sectionsPage = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    /** Its padding follows the screen ([onMeasure]). */
    private val page = FrameLayout(context).apply { tag = PAGE_TAG }
    /** A page taller than the card fades at the edge it continues past, and shows its scroll bar (#63 D5). */
    private val scroll = object : ScrollView(context) {
        override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
            super.onScrollChanged(l, t, oldl, oldt)
            markSection()
        }
    }.apply {
        isVerticalScrollBarEnabled = true
        isScrollbarFadingEnabled = false
        isVerticalFadingEdgeEnabled = true
        setFadingEdgeLength(px(36f))
        overScrollMode = View.OVER_SCROLL_NEVER
        addView(page, LayoutParams(-1, -2))
    }
    private val sheet = Sheet()

    private fun pageButton(label: String) = g.plain(label).apply {
        minimumHeight = px(NAV_TARGET_DP)
        minimumWidth = px(NAV_TARGET_DP)
        setPadding(px(16f), px(14f), px(16f), px(14f))
    }
    private val pageDone = pageButton("").apply { setTextColor(TX); setOnClickListener { hide() } }

    /** On a narrow screen, over the page: Done. */
    private val pageBar = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(View(context), LinearLayout.LayoutParams(0, 0, 1f))
        addView(pageDone)
        visibility = View.GONE
    }
    private val divider = View(context).apply { setBackgroundColor(BD) }
    /** The page side: [pageBar] over the page's scroll. */
    private val pageSide = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(pageBar, LinearLayout.LayoutParams(-1, -2))
        addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    /** The layout was last set for a narrow screen. */
    private var narrow: Boolean? = null
    /** The sidebar's width and the page's padding were last set for this screen width, in dp. */
    private var laidOutFor = -1

    /** Native items' views ([SettingsItem.Native], e.g. the radio's): made once, kept across show()s. */
    private val natives = LinkedHashMap<String, SettingsItem.NativeView>()
    private val nativeHost = object : SettingsItem.NativeHost {
        override val context: Context get() = this@KioskSettingsOverlay.context
        override fun addLayer(layer: View) { addView(layer, LayoutParams(-1, -1)) }
        override fun reveal(field: View) = this@KioskSettingsOverlay.reveal(field)
        override fun hideKeyboard() = this@KioskSettingsOverlay.hideKeyboard()
    }

    init {
        background = Backdrop()
        isClickable = true // nothing reaches the page underneath
        isFocusable = true
        isFocusableInTouchMode = true // takes focus from the page, so its keyboard closes
        elevation = 24 * g.dp // above the setup screen (20 dp) and the voice overlay (16 dp)
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(sidebar.apply { setPadding(px(12f), px(18f), px(12f), px(14f)) }, LinearLayout.LayoutParams(px(200f), -1))
            addView(divider, LinearLayout.LayoutParams(px(1f).coerceAtLeast(1), -1))
            addView(pageSide, LinearLayout.LayoutParams(0, -1, 1f))
        }, LayoutParams(-1, -1))
        addView(sheet.view, LayoutParams(-1, -1))
        page.addView(sectionsPage, LayoutParams(-1, -2))
        visibility = View.GONE
    }

    /**
     * Shows the menu for [m]. Opened, the page starts at the top (the Overview, or the first section); shown again while
     * open, it stays where it was scrolled. Values are read again.
     */
    fun show(m: Model) {
        listDone.text = settingsText("settings.nav.done")
        pageDone.text = listDone.text
        model = m
        val opening = !isShowing
        if (opening) { overviewPage.reset(); place(); current = firstPage(m) }
        sheet.close()
        build(keepScroll = !opening)
        if (opening) {
            isShowing = true
            animate().cancel()
            if (visibility != View.VISIBLE) alpha = 0f
            visibility = View.VISIBLE
            bringToFront()
            animate().alpha(1f).setDuration(220).start()
        }
        requestFocus()
    }

    /**
     * The panel's language changed (dev.glassworks.i18n.Language): while open, the menu is made again from a new model
     * and drawn in it, on the page it was on. An open sheet (a picker, a question) closes, as on [show].
     */
    fun languageChanged() {
        if (!isShowing) return
        overviewPage.reset()
        reload?.invoke()?.let(::show)
    }

    /**
     * Back: closes the topmost layer only, an open sheet (a picker, an editor, a question), then a pane's
     * own dialog, then the menu (#63 round 2: Back on a picker closed the whole menu).
     */
    fun back() {
        when {
            sheet.isOpen -> sheet.close()
            natives.values.any { it.back() } -> {}
            else -> hide()
        }
    }

    /** The sidebar's list fits without scrolling (tests). */
    val railFits: Boolean get() = sidebar.fits

    private fun firstPage(m: Model): String? = if (overview != null) SettingsNav.OVERVIEW else m.sections.firstOrNull()?.id

    fun hide() {
        if (!isShowing) return
        isShowing = false
        natives.values.forEach { it.reset() }
        sheet.close()
        hideKeyboard()
        findFocus()?.clearFocus()
        animate().alpha(0f).setDuration(200).withEndAction { if (!isShowing) visibility = View.GONE }.start()
    }

    /** While the menu is open (MainActivity, every couple of seconds): native views, live rows and the rail read their state again. */
    fun refresh() {
        if (!isShowing) return
        if (!sheet.isOpen && blocks.values.none { it.masterBusy }) reload?.invoke()?.let { next ->
            model = next
            // A section changed under the person (a base mounted, a pane turned off from Home Assistant, the device
            // started, Vitro turned on): the page is drawn again from the new model, where it was scrolled.
            if (shapes(next) != builtShape) { build(keepScroll = true); return }
        }
        natives.values.forEach { if (it.view.parent != null) it.refresh() }
        // A row can draw the page again (the theme picker, when its colors changed): the rest of the old page's rows stop.
        val page = pages
        for (l in live.toList()) { l(); if (pages != page) break }
        bindRail()
        model?.let { m -> for (s in m.sections) blocks[s.id]?.let { bindMaster(it, s) } }
        bindOverview()
    }

    /** The shape the page was drawn from ([shapes]). */
    private var builtShape: List<Any?> = emptyList()

    /** What a page is made of: what it reads ([SettingsSection.source]), its master's value, whether it can run, and its items' kinds and names. */
    private fun shape(s: SettingsSection): List<Any?> {
        fun of(items: List<SettingsItem>): List<Any?> = items.flatMap { i ->
            when (i) {
                is SettingsItem.Group -> listOf("group ${i.title}") + of(i.items)
                is SettingsItem.Native -> listOf("native ${i.key}")
                // A switch's line can say why it is refused (the camera's stream): a new line draws the page again.
                is SettingsItem.Switch -> listOf("Switch ${i.title} ${i.detail}")
                else -> listOf("${i::class.simpleName} ${titleOf(i).orEmpty()}")
            }
        }
        return listOf(s.source, s.master?.value(), s.unavailable() != null) + of(s.items)
    }

    /** Every section's [shape], in the page's order, and whether there is an Overview. */
    private fun shapes(m: Model): List<Any?> = listOf(overview != null) + ordered(m).map { listOf(it.id) + shape(it) }

    /** The page's read-only rows ([SettingsItem.States]) that read their values again on [refresh]. */
    private val live = ArrayList<() -> Unit>()

    /** How many times a page was drawn: [refresh] stops reading the old page's rows once one draws it again. */
    private var pages = 0

    /** Previews (the mock-ups): the page scrolled to a section's heading, an open editor or picker, a native view, the restart banner. */
    fun previewSection(id: String) { build(keepScroll = false); scrollTo(id, smooth = false) }
    /** The open sheet's card, or null: where it sits on the screen (#2825). */
    fun previewSheet(): View? = sheet.openCard
    /** The native views kept now, by key (tests). */
    val keptNatives: Set<String> get() = natives.keys.toSet()
    /** The section the sidebar marks now (tests). */
    val marked: String? get() = current
    /** Where [id]'s heading sits on the page, in px from its top, or null when the page has no such section (tests). */
    fun headingTop(id: String): Int? = headingView(id)?.let(::topOf)
    /** How far the page is scrolled, in px (tests). */
    val scrolledTo: Int get() = scroll.scrollY
    // ------------------------------------------------------------------ building

    /** The sidebar's tap, and a link to another section: the page scrolls to its heading. */
    private fun select(id: String) {
        sheet.close(); hideKeyboard()
        scrollTo(id, smooth = true)
    }

    private fun headingView(id: String): View? = if (id == SettingsNav.OVERVIEW) overviewBlock.takeIf { overview != null } else blocks[id]?.view

    /** [v]'s top on the page, below the page's own padding: the scroll position that brings it to the top. */
    private fun topOf(v: View): Int {
        var y = 0
        var at: View = v
        while (at !== page) { y += at.top; at = at.parent as? View ?: return y }
        return y
    }

    private var scrolling: android.animation.ValueAnimator? = null

    /** A tap's section is marked at once, even when its heading is too far down to reach the top. */
    private var pinned: String? = null

    private fun scrollTo(id: String, smooth: Boolean) {
        val v = headingView(id) ?: return
        pinned = id
        current = id
        bindRail()
        val doIt = Runnable {
            val y = topOf(v).coerceIn(0, ((scroll.getChildAt(0)?.height ?: 0) - scroll.height).coerceAtLeast(0))
            scrolling?.cancel()
            if (!smooth) { scroll.scrollTo(0, y); return@Runnable }
            // An animator rather than smoothScrollTo, which moves only as the page is drawn.
            scrolling = android.animation.ValueAnimator.ofInt(scroll.scrollY, y).apply {
                duration = SCROLL_MS
                interpolator = android.view.animation.DecelerateInterpolator()
                addUpdateListener { scroll.scrollTo(0, it.animatedValue as Int) }
                start()
            }
        }
        // Not laid out yet (just built): wait for the layout.
        if (v.height == 0 && v.top == 0) scroll.post(doIt) else doIt.run()
    }

    /**
     * The page scrolled: the sidebar marks the last section whose heading is at or above the page's top third. A
     * section picked in the sidebar stays marked until the person touches the page: the last sections' headings can't
     * all reach the top.
     */
    private fun markSection() {
        if (!isShowing || pinned != null) return
        val m = model ?: return
        val line = scroll.scrollY + scroll.height / 3
        val ids = listOfNotNull(SettingsNav.OVERVIEW.takeIf { overview != null }) + ordered(m).map { it.id }
        var at = ids.firstOrNull()
        for (id in ids) { val v = headingView(id) ?: continue; if (topOf(v) <= line) at = id else break }
        if (at != current) { current = at; bindRail() }
    }


    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                val s = Rect(); scroll.getGlobalVisibleRect(s)
                // A finger on the page: what it scrolls is the person's own, and ends a picked section's mark.
                if (s.contains(ev.rawX.toInt(), ev.rawY.toInt())) { scrolling?.cancel(); pinned = null }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    /** The page is on screen: always, beside the sidebar or alone on a narrow screen. */
    val pageShown: Boolean get() = true

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // The screen's own size, not the room left beside the keyboard: typing a value doesn't change the layout.
        val c = resources.configuration
        val n = c.screenWidthDp < NARROW_DP
        if (n != narrow) {
            narrow = n
            listDone.minimumHeight = if (n) px(NAV_TARGET_DP) else 0
            place()
        }
        if (c.screenWidthDp != laidOutFor) {
            laidOutFor = c.screenWidthDp
            banner.stackButton(c.screenWidthDp < 420)
            // Wide screens get a wider sidebar: about a fifth of the width.
            val side = (c.screenWidthDp * 0.22f).coerceIn(200f, 300f)
            if (!n) (sidebar.layoutParams as LinearLayout.LayoutParams).width = px(side)
            val tall = c.screenHeightDp >= 600
            val (h, top) = when { n -> NARROW_PADDING_DP to 8f; tall -> 36f to 28f; else -> 28f to 20f }
            page.setPadding(px(h), px(top), px(h), px(20f))
            // Four tiles to a row where each gets about 150 dp (the S1); two on a tablet, whose page is tall, and on a phone.
            val pageDp = if (n) c.screenWidthDp - 2 * h else c.screenWidthDp - side - 1 - 2 * h
            overviewPage.columns = if (tall || pageDp < 4 * OVERVIEW_TILE_DP) 2 else 4
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    /** Sidebar and page side by side, or on a narrow screen the page alone under its Done bar. */
    private fun place() {
        val n = narrow ?: return
        if (!n) laidOutFor = -1
        sidebar.visibility = if (n) View.GONE else View.VISIBLE
        divider.visibility = if (n) View.GONE else View.VISIBLE
        pageSide.visibility = View.VISIBLE
        pageBar.visibility = if (n) View.VISIBLE else View.GONE
        requestLayout()
    }

    /** The sections in the sidebar's order: Panel, the panes that run, those turned off, then System. */
    private fun ordered(m: Model): List<SettingsSection> {
        val panes = m.sections.filter { it.id in m.panes }.map { paneRow(it.id, it) }
        val nav = settingsNav(m.sections, panes)
        val ids = (nav.panel + nav.panes + nav.off + nav.system).map { it.id }
        val byId = m.sections.associateBy { it.id }
        return ids.mapNotNull(byId::get) + m.sections.filter { it.id !in ids }
    }

    /** Draws the whole page from the model. [keepScroll]: where the person had scrolled stays; otherwise the top. */
    private fun build(keepScroll: Boolean = true) {
        val m = model ?: return
        val y = scroll.scrollY
        builtShape = shapes(m)
        live.clear(); pages++
        natives.values.forEach { n -> (n.view.parent as? ViewGroup)?.removeView(n.view); n.reset() }
        // A key no section has now (a pane from before a device restart, another base) is let go of.
        val keys = m.sections.flatMap { nativeKeys(it.items) }.toSet()
        natives.keys.retainAll(keys)
        val wasActive = active?.id
        blocks.clear()
        sectionsPage.removeAllViews()
        sectionsPage.addView(banner.view, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10f) })
        banner.bind()
        var first = true
        fun gap() = LinearLayout.LayoutParams(-1, -2).apply { if (!first) topMargin = px(SECTION_GAP_DP); first = false }
        (overviewBlock.parent as? ViewGroup)?.removeView(overviewBlock)
        if (overview != null) {
            overviewTitle.text = settingsText("settings.nav.overview")
            sectionsPage.addView(overviewBlock, gap())
        }
        for (s in ordered(m)) {
            val b = Block(s.id)
            blocks[s.id] = b
            sectionsPage.addView(b.view, gap())
            b.title.text = s.heading
            val why = s.unavailable()
            b.unavailable.text = why?.let { settingsText("settings.menu.unavailable", "it" to it) }
            b.unavailable.visibility = if (why != null) View.VISIBLE else View.GONE
            bindMaster(b, s)
            rows = b.rows
            drawing = s.id
            building = b
            layOut(s.items)
        }
        active = wasActive?.let(blocks::get)
        if (current != SettingsNav.OVERVIEW && current !in blocks) current = firstPage(m)
        bindRail()
        bindOverview()
        if (keepScroll) scroll.post { scroll.scrollTo(0, y) } else scroll.scrollTo(0, 0)
    }

    /** The sidebar, from the same [settingsNav] as the Manage page's: each pane's state from its section ([paneRow]). */
    private fun bindRail() {
        val m = model ?: return
        val panes = m.sections.filter { it.id in m.panes }.map { paneRow(it.id, it) }
        sidebar.bind(settingsNav(m.sections, panes), current, overview != null, m.frame)
    }

    private fun bindOverview() {
        val o = overview ?: return
        runCatching { o.status() }.onSuccess { overviewPage.bind(it, o.actions) }
    }

    /** The pane's on/off at the right of [b]'s heading. Asks first when the pane says so; locked while it applies. */
    private fun bindMaster(b: Block, s: SettingsSection) {
        val m = s.master
        if (m == null || s.unavailable() != null) { b.masterSlot.removeAllViews(); b.master = null; return }
        val t = b.master?.takeIf { it.tag === m } ?: g.toggle(m.value()) { on -> masterChanged(b, m, on) }.also {
            it.tag = m
            b.masterSlot.removeAllViews()
            b.masterSlot.addView(it)
            b.master = it
        }
        t.contentDescription = settingsText("settings.menu.master", "title" to s.title)
        if (!b.masterBusy) t.checked = m.value()
    }

    private fun masterChanged(b: Block, m: SettingsItem.Switch, on: Boolean) {
        val t = b.master ?: return
        active = b
        if (b.masterBusy) { t.checked = !on; return }
        val ask = m.confirm(on)
        if (ask == null) { applyMaster(b, m, on); return }
        t.checked = !on // not until it's answered
        sheet.confirm(ask) { t.checked = on; applyMaster(b, m, on) }
    }

    private fun applyMaster(b: Block, m: SettingsItem.Switch, on: Boolean) {
        b.masterBusy = true
        save({ done -> m.save(on, done) }) { why ->
            b.masterBusy = false
            if (why != null) { b.master?.checked = !on; active = b; showProblem(why) }
            else {
                b.problem.visibility = View.GONE
                if (m.restartsApp) restartPending = true
                reload?.invoke()?.let { model = it }
                build()
            }
        }
    }

    private fun nativeKeys(items: List<SettingsItem>): List<String> = items.flatMap { i ->
        when (i) {
            is SettingsItem.Native -> listOf(i.key)
            is SettingsItem.Group -> nativeKeys(i.items)
            else -> emptyList()
        }
    }

    /** The item called [key] in section [section] of the model as it is now. */
    private fun now(section: String?, key: String): SettingsItem? {
        fun find(items: List<SettingsItem>, prefix: String): SettingsItem? = items.firstNotNullOfOrNull { i ->
            if (i is SettingsItem.Group) find(i.items, prefix + i.title + "/") else i.takeIf { prefix + SettingsChange.titleOf(it) == key }
        }
        return model?.sections?.firstOrNull { it.id == section }?.let { find(it.items, "") }
    }

    private fun flat(items: List<SettingsItem>): List<SettingsItem> =
        items.flatMap { if (it is SettingsItem.Group) flat(it.items) else listOf(it) }

    private fun titleOf(i: SettingsItem): String? = when (i) {
        is SettingsItem.Text -> i.title
        is SettingsItem.Switch -> i.title
        is SettingsItem.Slider -> i.title
        is SettingsItem.Duration -> i.title
        is SettingsItem.TimeRange -> i.title
        is SettingsItem.Link -> i.title
        is SettingsItem.Choice -> i.title
        is SettingsItem.SignIn -> i.title
        // A changed action (Connect for Disconnect) draws the page again, with its own run (CodeRabbit on #331).
        is SettingsItem.Action -> i.title
        else -> null
    }

    /**
     * [items] as the approved layout draws them: the rows in cards, one per group with its name at the top,
     * and the rows before any group in a card of their own; "In Home Assistant" as its own card. A status
     * line, tiles and a pane's own view sit between the cards.
     */
    private fun layOut(items: List<SettingsItem>) {
        var open: LinearLayout? = null
        for (i in items) when (i) {
            is SettingsItem.Status, is SettingsItem.Tiles, is SettingsItem.Native -> { addBlock(between(i)); open = null }
            is SettingsItem.States -> { addBlock(states(i)); open = null }
            is SettingsItem.Blueprints -> { addBlock(blueprints(i)); open = null }
            is SettingsItem.Group -> { addBlock(card(i.title).also { c -> i.items.forEach { addRow(c, it, i.title + "/") } }); open = null }
            else -> addRow(open ?: card(null).also { addBlock(it); open = it }, i, "")
        }
    }

    private fun addBlock(v: View) = rows.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(OverviewPage.GAP) })

    private fun between(i: SettingsItem): View = when (i) {
        is SettingsItem.Status -> status(i)
        is SettingsItem.Tiles -> tiles(i)
        else -> item(i)
    }

    /**
     * A card: the same padding on every side, its [title] at the top with a hairline under it, or its first
     * row right at the top (the maintainer's fix to the mockup's spacing, 2026-11-15).
     */
    private fun card(title: String?, aside: String? = null) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = g.surface(dev.glassworks.brand.Tokens.R_TILE.toFloat())
        val p = px(OverviewPage.CARD_PAD)
        setPadding(px(OverviewPage.CARD_PAD + 4f), p, px(OverviewPage.CARD_PAD + 4f), p)
        if (title != null) addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            tag = HEADER
            setPadding(0, 0, 0, px(10f))
            addView(g.text(16.5f, TX, Inter.MEDIUM).apply { text = title }, LinearLayout.LayoutParams(0, -2, 1f))
            aside?.let { addView(g.text(14f, MU).apply { text = it }) }
        }, LinearLayout.LayoutParams(-1, -2))
    }

    /**
     * [i] at the end of [c], with a hairline above it unless it is the card's first row. [prefix]: the groups
     * it sits in, `/`-joined, so a row finds itself again by the pane API's key ([SettingsChange.changeable]).
     */
    private fun addRow(c: LinearLayout, i: SettingsItem, prefix: String) {
        if (i is SettingsItem.Group) {
            c.addView(g.label(i.title).apply { tag = LABEL }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(18f); bottomMargin = px(4f) })
            i.items.forEach { addRow(c, it, prefix + i.title + "/") }
            return
        }
        val last = c.getChildAt(c.childCount - 1)
        if (last != null && last.tag != LABEL) c.addView(View(context).apply { setBackgroundColor(BD) }, LinearLayout.LayoutParams(-1, px(1f).coerceAtLeast(1)))
        c.addView(when (i) {
            // In a group as at the top: each to its own builder.
            is SettingsItem.States -> states(i)
            is SettingsItem.Blueprints -> blueprints(i)
            is SettingsItem.Status, is SettingsItem.Tiles -> between(i)
            else -> item(i, prefix)
        }, LinearLayout.LayoutParams(-1, -2))
    }

    private fun item(i: SettingsItem, prefix: String = ""): View { val b = building; fun use() { active = b }; return when (i) {
        is SettingsItem.Text -> {
            val edit: () -> Unit = { use(); if (i.enabled()) sheet.text(i) { build() } }
            val r = valueRow(i.title, shownOf(i), chevron = i.enabled(), dim = !i.enabled(), address = i.kind == SettingsItem.TextKind.ADDRESS, onClick = edit)
            follow(r) { shownOf(i) }
        }
        is SettingsItem.Switch -> toggleRow(i, ::use)
        is SettingsItem.Slider -> sliderRow(i, ::use)
        is SettingsItem.Duration -> follow(valueRow(i.title, i.shown(i.value()), chevron = true, dim = false) { use(); sheet.duration(i) { build() } }) { i.shown(i.value()) }
        is SettingsItem.TimeRange -> follow(valueRow(i.title, i.shown(i.value()), chevron = true, dim = false) { use(); sheet.range(i) { build() } }) { i.shown(i.value()) }
        // A link's line comes with the model, made again on each refresh: follow it (the Device page's radio mode).
        is SettingsItem.Link -> { val section = drawing; follow(row(i.title, i.detail, chevron = true, dim = i.detail.isEmpty() && i.section == null) { i.section?.let(::select) ?: i.open(context) }) {
            (now(section, prefix + i.title) as? SettingsItem.Link)?.detail ?: i.detail
        } }
        is SettingsItem.Note -> g.text(14.5f, MU).apply { text = i.text(); setLineSpacing(0f, 1.25f); setPadding(0, px(14f), 0, px(14f)) }
        is SettingsItem.Info -> infoRow(i)
        is SettingsItem.Choice -> follow(valueRow(i.title, choiceName(i), chevron = true, dim = false) { use(); sheet.choice(i) { build() } }) { choiceName(i) }
        is SettingsItem.SignIn -> follow(valueRow(i.title, i.shown(i.isSet()), chevron = true, dim = false) { use(); sheet.signIn(i) { build() } }) { i.shown(i.isSet()) }
        is SettingsItem.Action -> actionRow(i, prefix, ::use)
        is SettingsItem.Group, is SettingsItem.States, is SettingsItem.Status, is SettingsItem.Tiles, is SettingsItem.Blueprints -> error("laid out by layOut")
        is SettingsItem.Native -> natives.getOrPut(i.key) { i.create(nativeHost) }.also { it.refresh() }.view
    } }

    /** The row's value follows a change made elsewhere: Home Assistant (the wake word select) or the Manage page (#242). */

    private fun follow(r: LinearLayout, now: () -> String): LinearLayout = r.also {
        (r.findViewWithTag<TextView>(VALUE))?.let { value ->
            live += { val n = now(); if (value.text != n) { value.text = n; value.visibility = if (n.isEmpty()) View.GONE else View.VISIBLE } }
        }
    }

    /** A name and a status line under it, read again on [refresh] (#212: what plays now). */
    private fun infoRow(i: SettingsItem.Info): View {
        val name = g.text(16.5f, TX)
        val value = g.text(15f, MU).apply { setLineSpacing(0f, 1.15f) }
        fun bind() {
            name.text = i.title()
            val v = i.detail()
            if (value.text != v) value.text = v
            value.setTextColor(if (i.fixable()) AMBER else MU)
            value.visibility = if (v.isEmpty()) View.GONE else View.VISIBLE
        }
        bind()
        live += ::bind
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = px(OverviewPage.ROW_MIN)
            setPadding(0, px(10f), 0, px(10f))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(name)
                addView(value, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(6f) })
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(16f) })
        }
    }

    private fun choiceName(i: SettingsItem.Choice): String = SettingsChange.shown(i)

    /**
     * "In Home Assistant" (#212): its label, then a name on the left and its value on the right.
     * On narrow panels both may wrap instead of truncating a connected client or an error.
     * Rows off by default in Home Assistant are dimmed, with a line that says why. Without Home
     * Assistant, a line says so instead (#261). Read again on [refresh].
     */
    private fun states(i: SettingsItem.States): View {
        val box = card(i.title)
        var drawn: List<Any?>? = null
        val values = ArrayList<TextView>()
        fun bind() {
            val now = i.shown()
            val list = now.rows
            val shape = listOf(now.note, now.dimmed) + list.map { it.name }
            if (shape == drawn) {
                list.forEachIndexed { n, r -> if (values[n].text != r.value) values[n].text = r.value }
                return
            }
            drawn = shape
            values.clear()
            while (box.childCount > 1) box.removeViewAt(1)
            now.note?.let { box.addView(g.text(14.5f, MU).apply { text = it; setLineSpacing(0f, 1.25f); setPadding(0, 0, 0, if (list.isEmpty()) 0 else px(10f)) }, LinearLayout.LayoutParams(-1, -2)) }
            list.forEach { r ->
                val dim = r.offByDefault || now.dimmed
                box.addView(View(context).apply { setBackgroundColor(BD) }, LinearLayout.LayoutParams(-1, px(1f).coerceAtLeast(1)))
                val name = g.text(16f, if (dim) MU else TX).apply { text = r.name }
                val value = g.text(15f, if (dim) FA else MU).apply { text = r.value; gravity = Gravity.END }
                values += value
                box.addView(object : LinearLayout(context) {
                    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                        val width = MeasureSpec.getSize(widthMeasureSpec)
                        val lines = if (width < px(ROW_WRAP_DP)) Int.MAX_VALUE else 1
                        if (name.maxLines != lines) for (label in listOf(name, value)) {
                            label.maxLines = lines
                            label.ellipsize = if (lines == 1) TextUtils.TruncateAt.END else null
                        }
                        val limit = minOf(valueMax, (width - px(16f)).coerceAtLeast(0) / 2)
                        if (value.maxWidth != limit) value.maxWidth = limit
                        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
                    }
                }.apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = px(OverviewPage.ROW_MIN)
                    addView(name, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(16f) })
                    addView(value)
                }, LinearLayout.LayoutParams(-1, -2))
            }
            // Every row dimmed for the link: the off-by-default line would explain the wrong thing.
            if (!now.dimmed && list.any { it.offByDefault }) box.addView(g.text(13.5f, FA).apply { text = OFF_BY_DEFAULT; setLineSpacing(0f, 1.2f) },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(10f) })
        }
        bind()
        live += ::bind
        return box
    }

    /**
     * A pane's blueprints for Home Assistant, as a card of its own: its title, a line that says why the buttons are off or lead to
     * a phone, then each blueprint's name and summary with its button ([dev.glassworks.pane.blueprintCard]).
     * Add and Create automation open Home Assistant's own pages in the dashboard; Add from your phone shows
     * a QR code. Read again on [refresh]: the panel's sign-in check answers after the page opens.
     */
    private fun blueprints(i: SettingsItem.Blueprints): View {
        val box = card(settingsText("settings.blueprints.title")).apply { visibility = View.GONE }
        var drawn: List<Any?>? = null
        fun pill(label: String, on: Boolean, tap: () -> Unit) = g.ghost(label).apply {
            textSize = 15f
            setPadding(px(18f), px(10f), px(18f), px(10f))
            setSingleLine()
            isEnabled = on
            alpha = if (on) 1f else 0.4f
            if (on) setOnClickListener { tap() }
        }
        fun bind() {
            val card = runCatching { i.card(BlueprintSurface.PANEL) }.getOrNull() ?: return
            val now = listOf(card.note) + card.rows.map { it.second }
            if (now == drawn) return
            drawn = now
            box.visibility = View.VISIBLE
            while (box.childCount > 1) box.removeViewAt(1) // the card's title stays
            card.note?.let { note ->
                box.addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, px(4f), 0, px(10f))
                    addView(g.dot(FA), LinearLayout.LayoutParams(px(8f), px(8f)).apply { marginEnd = px(10f) })
                    addView(g.text(14.5f, MU).apply { text = note; setLineSpacing(0f, 1.2f) }, LinearLayout.LayoutParams(0, -2, 1f))
                }, LinearLayout.LayoutParams(-1, -2))
            }
            for ((bp, action) in card.rows) {
                box.addView(View(context).apply { setBackgroundColor(BD) }, LinearLayout.LayoutParams(-1, px(1f).coerceAtLeast(1)))
                val right = Wrap(context, px(14f), px(8f))
                when (action) {
                    is BlueprintAction.Add -> right.addView(pill(settingsText("settings.blueprints.add"), true) { hide(); i.open(action.url) })
                    is BlueprintAction.CreateAutomation -> {
                        right.addView(LinearLayout(context).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            addView(g.dot(Glass.GREEN), LinearLayout.LayoutParams(px(8f), px(8f)).apply { marginEnd = px(8f) })
                            addView(g.text(14.5f, MU).apply { text = settingsText("settings.blueprints.installed"); setSingleLine() })
                        })
                        right.addView(pill(settingsText("settings.blueprints.create"), true) { hide(); i.open(action.url) })
                    }
                    is BlueprintAction.Phone -> right.addView(pill(settingsText("settings.blueprints.phone"), true) { sheet.qr(bp.name, action.url) })
                    BlueprintAction.Off -> right.addView(pill(settingsText("settings.blueprints.add"), false) {})
                }
                // The installed badge and Create automation together take most of a portrait row.
                box.addView(DetailRow(texts(bp.name, bp.summary, TX), right, px(16f), stackBelow = px(520f)).apply {
                    minimumHeight = px(64f)
                    setPadding(0, px(12f), 0, px(12f))
                }, LinearLayout.LayoutParams(-1, -2))
            }
        }
        bind()
        live += ::bind
        return box
    }

    /** The line under the heading: a green dot while the pane works, a grey one otherwise, and its words. */
    private fun status(i: SettingsItem.Status): View {
        val dot = View(context)
        val words = g.text(15f, MU)
        fun bind() {
            dot.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(if (i.problem()) ROSE else if (i.ok()) Glass.GREEN else FA) }
            words.text = i.text()
        }
        bind()
        live += ::bind
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(2f), 0, px(6f))
            addView(dot, LinearLayout.LayoutParams(px(8f), px(8f)).apply { marginEnd = px(10f) })
            addView(words, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    /** Readings as tiles, [SettingsItem.Tiles.columns] to a row or as many as fit ([TileGrid]); values read again on [refresh]. */
    private fun tiles(i: SettingsItem.Tiles): View {
        val grid = TileGrid(context, i.columns, gap = px(if (i.columns >= 4) 10f else 12f), minWidth = px(TileGrid.TILE_MIN_DP)) { width ->
            // Keep portrait readings full width on the Mirror. Recheck the measured page as it turns.
            narrow == true && width < px(NARROW_DP - 2 * NARROW_PADDING_DP)
        }
        val views = ArrayList<TileView>()
        fun bind() {
            val list = i.tiles()
            if (list.size != views.size) {
                views.clear()
                grid.removeAllViews()
                val graph = list.any { it.history != null || it.meter != null }
                repeat(list.size) { grid.addView(TileView(context, if (i.columns >= 4) 22f else 27f, graph).also { views += it }) }
            }
            list.forEachIndexed { n, t -> views[n].bind(t) }
        }
        bind()
        live += ::bind
        return grid
    }

    private fun shownOf(i: SettingsItem.Text): String = SettingsChange.shown(i)

    /** A name, a line under it and, when it opens something, a chevron. [dim]: a quieter row (Aqara's own settings). */
    private fun row(name: String, value: String, chevron: Boolean, dim: Boolean, onClick: (() -> Unit)?) = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = px(OverviewPage.ROW_MIN)
        setPadding(0, px(10f), 0, px(10f))
        addView(texts(name, value, if (dim) MU else TX), LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(16f) })
        if (chevron) addView(chevron())
        if (onClick != null) { isClickable = true; setOnClickListener { onClick() } }
    }

    /** A name on the left, its value on the right and, when it opens something, a chevron (the approved layout's rows). */
    private fun valueRow(name: String, value: String, chevron: Boolean, dim: Boolean, address: Boolean = false, onClick: (() -> Unit)?) = object : LinearLayout(context) {
        // Measure against this row, including after rotation. Leave half the text space for a wrapping label.
        private val end = if (chevron) chevron() else null
        private val label = g.text(16.5f, if (dim) MU else TX).apply { text = name }
        private val detail = g.text(15f, MU).apply {
            text = value; tag = VALUE; gravity = Gravity.END; maxLines = 2; ellipsize = TextUtils.TruncateAt.END
            visibility = if (value.isEmpty()) View.GONE else View.VISIBLE
        }

        // Keep the chevron beside both lines when an address needs the full row.
        private val words: LinearLayout = if (address) LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL } else this

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val width = MeasureSpec.getSize(widthMeasureSpec)
            val stack = address && width < px(ROW_WRAP_DP)
            if (stack != (words.orientation == VERTICAL)) {
                words.orientation = if (stack) VERTICAL else HORIZONTAL
                label.layoutParams = if (stack) LinearLayout.LayoutParams(-1, -2)
                    else LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(16f) }
                detail.layoutParams = LinearLayout.LayoutParams(-2, -2).apply { if (stack) topMargin = px(4f) }
                detail.gravity = if (stack) Gravity.START else Gravity.END
                detail.maxLines = if (stack) Int.MAX_VALUE else 2
                detail.ellipsize = if (stack) null else TextUtils.TruncateAt.END
            }
            val limit = when {
                stack -> width
                address -> width - px(180f)
                narrow == true -> {
                    end?.let { measureChild(it, widthMeasureSpec, heightMeasureSpec) }
                    (width - px(16f) - (end?.measuredWidth ?: 0)).coerceAtLeast(0) / 2
                }
                else -> valueMax
            }
            if (detail.maxWidth != limit) detail.maxWidth = limit
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }

        init {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = px(OverviewPage.ROW_MIN)
            setPadding(0, px(10f), 0, px(10f))
            if (address) addView(words, LinearLayout.LayoutParams(0, -2, 1f))
            words.addView(label, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(16f) })
            words.addView(detail)
            end?.let { addView(it) }
            if (onClick != null) { isClickable = true; setOnClickListener { onClick() } }
        }
    }

    private fun chevron() = g.text(24f, FA, Inter.LIGHT).apply { text = "›"; setPadding(px(12f), 0, 0, 0) }

    private fun toggleRow(i: SettingsItem.Switch, use: () -> Unit): View {
        lateinit var t: Glass.Toggle
        var saving = false
        fun apply(on: Boolean) {
            saving = true
            save({ done -> i.save(on, done) }) { why ->
                saving = false
                if (why != null) { t.checked = !on; showProblem(why) }
                else {
                    problem.visibility = View.GONE // what went wrong before is over
                    if (i.restartsApp) { restartPending = true; banner.bind() }
                    refresh()
                }
            }
        }
        t = g.toggle(i.value()) { on ->
            use()
            val ask = i.confirm(on)
            if (ask == null) apply(on)
            else { t.checked = !on; sheet.confirm(ask) { t.checked = on; apply(on) } }
        }
        // Changed elsewhere while the page is open (Home Assistant, the Manage page, a card above it): follow, unless a change is on its way.
        live += { if (!saving && !sheet.isOpen) i.value().let { v -> if (t.checked != v) t.checked = v } }
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = px(OverviewPage.ROW_MIN)
            setPadding(0, px(10f), 0, px(10f))
            addView(texts(i.title, i.detail, TX), LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(16f) })
            addView(t)
            isClickable = true
            setOnClickListener { t.performClick() }
        }
    }

    /**
     * A name, its line, and a button at the end (#269); one that asks first asks in the sheet. Its line, its
     * button's word and its run are the model's action as it is now: a reload can bring the same title with another detail and
     * run (Home Assistant's zone changed; CodeRabbit on #331). Done, the page is drawn again from the model:
     * what the action changed shows at once.
     */
    private fun actionButton(i: SettingsItem.Action, current: () -> SettingsItem.Action, use: () -> Unit): TextView {
        val button = g.ghost(i.label).apply { setPadding(px(18f), px(8f), px(18f), px(8f)) }
        fun run(a: SettingsItem.Action) {
            button.isEnabled = false
            save({ done -> a.run(done) }) { why ->
                button.isEnabled = true
                if (why != null) showProblem(why)
                else {
                    problem.visibility = View.GONE
                    reload?.invoke()?.let { model = it }
                    build()
                }
            }
        }
        button.setOnClickListener { use(); val a = current(); a.confirm?.let { sheet.confirm(it) { run(a) } } ?: run(a) }
        return button
    }

    private fun actionRow(i: SettingsItem.Action, prefix: String, use: () -> Unit): View {
        val section = drawing
        fun current() = now(section, prefix + i.title) as? SettingsItem.Action ?: i
        val button = actionButton(i, ::current, use)
        return follow(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = px(OverviewPage.ROW_MIN)
            setPadding(0, px(10f), 0, px(10f))
            addView(texts(i.title, i.detail(), TX), LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(16f) })
            addView(button)
        }) { val a = current(); if (button.text != a.label) button.text = a.label; a.detail() }
    }

    /** The name with the value on its right (or under it, on a narrow row: #2144), the slider under them; saved when let go. */
    private fun sliderRow(i: SettingsItem.Slider, use: () -> Unit): View {
        val shown = g.text(15f, MU).apply { text = i.shown(i.value()) }
        val slider = GlassSlider(context, i.min, i.max, i.step).apply {
            value = i.value()
            contentDescription = i.title
            onMove = { v -> shown.text = i.shown(v) }
            onSet = { v ->
                use()
                if (v != i.value()) save({ done -> i.save(v, done) }) { why ->
                    if (why != null) { showProblem(why); value = i.value(); shown.text = i.shown(value) }
                    else problem.visibility = View.GONE
                }
            }
        }
        // A value changed elsewhere (Home Assistant set the volume) moves the slider too, unless it is held.
        live += {
            val v = i.value()
            if (!slider.dragging && v != slider.value) { slider.value = v; shown.text = i.shown(v) }
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, px(14f), 0, px(8f))
            addView(NameValueRow(context, g.text(16.5f, TX).apply { text = i.title }, shown, px(16f), px(2f)).apply {
                // Every value the slider can take (a middle one, "2,5 m", can be wider than either end), at most ~100 of them.
                widest = {
                    val steps = if (i.step > 0f) ((i.max - i.min) / i.step).roundToInt().coerceIn(1, 100) else 1
                    (0..steps).map { k -> i.shown(i.min + (i.max - i.min) * k / steps) } + i.shown(i.value())
                }
            }, LinearLayout.LayoutParams(-1, -2))
            addView(slider, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(4f) })
        }
    }

    private fun texts(name: String, value: String, color: Int) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(g.text(16.5f, color).apply { text = name }, LinearLayout.LayoutParams(-1, -2))
        // Always there, gone while empty: a row that follows a change ([follow]) can fill it later.
        addView(g.text(15f, MU).apply { text = value; tag = VALUE; setLineSpacing(0f, 1.15f); visibility = if (value.isEmpty()) View.GONE else View.VISIBLE },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(4f) })
    }

    /**
     * Runs a save and hands its answer to [after] on the main thread. A save that throws is an answer
     * too (#63 F8): the menu says what went wrong instead of closing the app.
     */
    private fun save(run: ((String?) -> Unit) -> Unit, after: (String?) -> Unit) {
        val answer: (String?) -> Unit = { why -> post { after(why) } }
        runCatching { run(answer) }.onFailure { answer(couldNot(it)) }
    }

    private fun showProblem(why: String) {
        problem.text = why
        problem.visibility = View.VISIBLE
    }

    /** Scrolls [v] (a native view's field) near the top of the page, above where the keyboard comes up. */
    internal fun reveal(v: View) {
        if (!isShowing) return
        val r = Rect()
        v.getDrawingRect(r)
        runCatching { scroll.offsetDescendantRectToMyCoords(v, r) }.onFailure { return }
        scroll.smoothScrollTo(0, (r.top - px(60f)).coerceAtLeast(0))
    }

    private fun hideKeyboard() {
        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.hideSoftInputFromWindow(windowToken, 0)
    }

    // ------------------------------------------------------------------ pieces

    /** #33's "restart needed": an amber line with the one white button, while a change waits for it. */
    private inner class Banner {
        private val hint = g.text(15.5f, TX).apply { setLineSpacing(0f, 1.2f) }
        private val restart = g.primary("").apply {
            setPadding(px(22f), px(11f), px(22f), px(11f))
            setOnClickListener { onRestart?.invoke() }
        }
        private val message = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(g.dot(AMBER), LinearLayout.LayoutParams(px(9f), px(9f)).apply { marginEnd = px(13f) })
            addView(hint, LinearLayout.LayoutParams(0, -2, 1f))
        }
        val view = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = 20 * g.dp
                setColor(Color.argb(20, 251, 191, 36))
                setStroke(px(1f).coerceAtLeast(1), Color.argb(90, 251, 191, 36))
            }
            setPadding(px(18f), px(10f), px(10f), px(10f))
            addView(message, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(12f) })
            addView(restart)
        }

        // On a small phone the button would leave less than 200 dp for the message.
        fun stackButton(stack: Boolean) {
            if (stack == (view.orientation == LinearLayout.VERTICAL)) return
            view.orientation = if (stack) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            view.gravity = if (stack) Gravity.END else Gravity.CENTER_VERTICAL
            message.layoutParams = if (stack) LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10f) }
                else LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(12f) }
        }

        fun bind() {
            view.visibility = if (restartPending) View.VISIBLE else View.GONE
            if (restartPending) {
                hint.text = RESTART_TEXT
                restart.text = settingsText("settings.menu.restart")
            }
        }
    }

    /**
     * The sheet a row opens (not in the design: the rows' chevrons open it): a typed value, a duration's
     * choices, a time window, or a question before a change. A sheet with a text field sits near the top, so the
     * keyboard never covers it; one without (a question, choices) sits in the middle of the screen (#2825).
     */
    private inner class Sheet {
        private val name = g.heading(26f)
        private val hint = g.text(15f, MU).apply { setLineSpacing(0f, 1.2f) }
        private val fieldSp = if (resources.configuration.screenWidthDp < NARROW_DP) 16f else 18f
        private fun edit() = EditText(context).apply {
            textSize = fieldSp
            typeface = Inter.typeface(context, Inter.REGULAR, fieldSp)
            setTextColor(TX)
            setHintTextColor(FA)
            imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_FULLSCREEN or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            setSingleLine()
            background = g.surface(16f, Glass.S2)
            setPadding(px(18f), px(14f), px(18f), px(14f))
            setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_DONE) { onSave?.invoke(); true } else false }
        }
        val field = edit()
        /** A sign-in's new password ([signIn]): always empty when the sheet opens, emptied when it closes. */
        val password = edit()
        private fun clearPassword() {
            password.setText("")
            password.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            password.typeface = Inter.typeface(context, Inter.REGULAR, fieldSp) // the password type sets monospace
        }
        private val passwordRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        /** What the sheet shows under its name: the field, the choices or the window. */
        private val body = FrameLayout(context)
        private val why = g.text(15f, ROSE)
        private val cancel = g.plain("").apply { setOnClickListener { close() } }
        private val saveButton = g.primary("").apply { setOnClickListener { onSave?.invoke() } }
        private var onSave: (() -> Unit)? = null
        /** A sign-in's Clear, while one is set. */
        private val clearButton = g.plain("").apply { setOnClickListener { onClear?.invoke() } }
        private var onClear: (() -> Unit)? = null
        private val buttons = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            addView(cancel, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(14f) })
            addView(clearButton, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(14f) })
            addView(saveButton)
        }
        private val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = g.surface(28f, Color.parseColor("#17181e"))
            setPadding(px(30f), px(26f), px(30f), px(22f))
            isClickable = true
            addView(name)
            addView(hint, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(8f) })
            addView(body, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(18f) })
            addView(why, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(8f) })
            addView(buttons, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(14f) })
        }
        val view = object : FrameLayout(context) {
            // 560 dp, or the room less a margin on a narrow screen: from the width it has now, so a phone turned upright
            // while a sheet is open keeps the card inside it.
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val lp = card.layoutParams as LayoutParams
                val w = minOf(px(560f), MeasureSpec.getSize(widthMeasureSpec) - px(32f))
                if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED && lp.width != w) lp.width = w
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            }
        }.apply {
            setBackgroundColor(Color.argb(170, 10, 11, 15))
            isClickable = true
            setOnClickListener { close() }
            addView(card, LayoutParams(minOf(px(560f), context.resources.displayMetrics.widthPixels - px(32f)), -2, Gravity.CENTER_HORIZONTAL or Gravity.TOP).apply { topMargin = px(TOP_DP) })
            visibility = View.GONE
        }

        /** The open sheet's card, or null when none is open ([previewSheet]). */
        val openCard: View? get() = if (isOpen) card else null

        /** [typing]: the sheet has a text field, so it sits near the top, clear of the keyboard; else in the middle. */
        private fun open(title: String, hintText: String, content: View?, action: String?, typing: Boolean = false) {
            cancel.text = settingsText("settings.edit.cancel")
            clearButton.text = settingsText("settings.edit.clear")
            val lp = card.layoutParams as LayoutParams
            lp.gravity = Gravity.CENTER_HORIZONTAL or (if (typing) Gravity.TOP else Gravity.CENTER_VERTICAL)
            // In the middle, a margin all round, so a tall sheet on a short screen still clears the edges.
            lp.topMargin = px(if (typing) TOP_DP else EDGE_DP)
            lp.bottomMargin = if (typing) 0 else px(EDGE_DP)
            card.layoutParams = lp
            name.text = title
            hint.text = hintText
            hint.visibility = if (hintText.isEmpty()) View.GONE else View.VISIBLE
            (field.parent as? android.view.ViewGroup)?.removeView(field)
            passwordRow.removeAllViews()
            (passwordRow.parent as? android.view.ViewGroup)?.removeView(passwordRow)
            clearPassword()
            clearButton.visibility = View.GONE
            onClear = null
            body.removeAllViews()
            content?.let { body.addView(it, LayoutParams(-1, -2)) }
            body.visibility = if (content != null) View.VISIBLE else View.GONE
            why.visibility = View.GONE
            cancel.visibility = View.VISIBLE
            saveButton.visibility = if (action != null) View.VISIBLE else View.GONE
            saveButton.text = action.orEmpty()
            busy(false)
            view.visibility = View.VISIBLE
            view.bringToFront()
        }

        private fun busy(on: Boolean) { saveButton.isEnabled = !on; saveButton.alpha = if (on) 0.5f else 1f }

        /** Runs [run]; closes the sheet and calls [after] once it applied, or says why not. */
        private fun commit(restarts: Boolean, after: () -> Unit, run: ((String?) -> Unit) -> Unit) {
            busy(true)
            val open = onSave
            save(run) { problem ->
                // A change that saved needs its restart, also when the sheet was closed meanwhile.
                if (problem == null && restarts) { restartPending = true; banner.bind() }
                if (onSave !== open || view.visibility != View.VISIBLE) return@save
                if (problem != null) { why.text = problem; why.visibility = View.VISIBLE; busy(false) }
                else {
                    this@KioskSettingsOverlay.problem.visibility = View.GONE
                    close()
                    after()
                }
            }
        }

        fun text(i: SettingsItem.Text, after: () -> Unit) {
            field.inputType = when (i.kind) {
                SettingsItem.TextKind.PLAIN -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                SettingsItem.TextKind.ADDRESS -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                SettingsItem.TextKind.NUMBER -> InputType.TYPE_CLASS_NUMBER
                SettingsItem.TextKind.DECIMAL -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            }
            // Checked as the Manage page checks it (#242): one path for a typed value.
            onSave = { commit(i.restartsApp, after) { done -> SettingsChange.change(i, field.text?.toString().orEmpty(), done) } }
            field.setText(i.value())
            open(i.title, i.hint, field, settingsText("settings.edit.save"), typing = true)
            field.hint = i.hint
            field.setSelection(field.text.length)
            // The keyboard once the field has focus and is laid out: asked at once, it didn't come up on
            // the panel (#63 round 2).
            field.requestFocus()
            field.post {
                field.requestFocus()
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.showSoftInput(field, InputMethodManager.SHOW_IMPLICIT)
            }
        }

        /**
         * A user name and a password, saved together after [SettingsChange.signIn]'s checks. The stored password
         * never comes back: while one is set, the field takes a new one, an empty field keeps it, and Clear removes it.
         */
        fun signIn(i: SettingsItem.SignIn, after: () -> Unit) {
            val fields = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            val set = i.isSet()
            // open() takes the fields out of the last sheet: add them to this one after it.
            open(i.title, "", fields, settingsText("settings.edit.save"), typing = true)
            // A secret alone (an API key): no user name field.
            if (i.askUser) fields.addView(field, LinearLayout.LayoutParams(-1, -2))
            passwordRow.addView(password, LinearLayout.LayoutParams(0, -2, 1f))
            password.hint = if (set) settingsText("settings.edit.newPassword") else settingsText("settings.edit.password")
            fields.addView(passwordRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = if (i.askUser) px(12f) else 0 })
            field.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            field.hint = settingsText("settings.edit.user")
            field.setText(i.user().orEmpty())
            onSave = { commit(false, after) { done -> SettingsChange.signIn(i, field.text?.toString().orEmpty(), password.text?.toString().orEmpty(), done) } }
            if (set) {
                clearButton.visibility = View.VISIBLE
                onClear = { commit(false, after) { done -> SettingsChange.clear(i, done) } }
            }
            if (i.askUser) field.requestFocus() else password.requestFocus()
        }

        /** The choices as chips; picking one applies it. */
        fun duration(i: SettingsItem.Duration, after: () -> Unit) {
            val now = i.value()
            val choices = (i.choices + now).distinct().sortedWith(compareBy<Int> { it == 0 }.thenBy { it })
            val chips = Wrap(context, px(10f), px(10f))
            onSave = null
            choices.forEach { sec ->
                chips.addView(g.chip(i.shown(sec).removePrefix(settingsText("settings.edit.after"))).apply {
                    chosen = sec == now
                    setOnClickListener { onSave = {}; commit(false, after) { done -> i.save(sec, done) } }
                })
            }
            open(i.title, "", chips, null)
        }

        /** On or off, then From and To, each a step back or forward; Save applies both. */
        fun range(i: SettingsItem.TimeRange, after: () -> Unit) {
            val (from0, to0) = parseRange(i.value()) ?: (22 * 60 to 7 * 60)
            var from = from0; var to = to0
            var on = i.value().isNotBlank()
            val fromText = g.text(22f, TX).apply { gravity = Gravity.CENTER }
            val toText = g.text(22f, TX).apply { gravity = Gravity.CENTER }
            val times = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            fun bind() { fromText.text = hhmm(from); toText.text = hhmm(to); times.alpha = if (on) 1f else 0.4f }
            fun stepper(label: String, shown: TextView, change: (Int) -> Unit) = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(g.text(16.5f, MU).apply { text = label }, LinearLayout.LayoutParams(0, -2, 1f))
                fun step(glyph: String, desc: String, d: Int) = g.ghost(glyph).apply {
                    setPadding(0, 0, 0, 0); gravity = Gravity.CENTER; textSize = 22f
                    contentDescription = desc
                    setOnClickListener { if (on) { change(d); bind() } }
                }
                addView(step("−", settingsText("settings.edit.earlier", "label" to label), -i.stepMin), LinearLayout.LayoutParams(px(56f), px(44f)))
                addView(shown, LinearLayout.LayoutParams(px(100f), -2))
                addView(step("+", settingsText("settings.edit.later", "label" to label), i.stepMin), LinearLayout.LayoutParams(px(56f), px(44f)))
            }
            times.addView(stepper(settingsText("settings.edit.from"), fromText) { d -> from = Math.floorMod(from + d, 24 * 60) }, LinearLayout.LayoutParams(-1, -2))
            times.addView(stepper(settingsText("settings.edit.to"), toText) { d -> to = Math.floorMod(to + d, 24 * 60) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(10f) })
            val content = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(g.text(16.5f, TX).apply { text = settingsText("settings.edit.on") }, LinearLayout.LayoutParams(0, -2, 1f))
                    addView(g.toggle(on) { v -> on = v; bind() })
                }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(14f) })
                addView(times, LinearLayout.LayoutParams(-1, -2))
            }
            bind()
            onSave = { commit(false, after) { done -> i.save(if (on) "${hhmm(from)}-${hhmm(to)}" else "", done) } }
            open(i.title, "", content, settingsText("settings.edit.save"))
        }

        /** The options as chips; picking one applies it. */
        fun choice(i: SettingsItem.Choice, after: () -> Unit) {
            val now = i.value()
            val chips = Wrap(context, px(10f), px(10f))
            onSave = null
            i.options().forEach { (id, name) ->
                chips.addView(g.chip(name).apply {
                    chosen = id == now
                    setOnClickListener {
                        // One that asks first (the radio's role, #269): the question replaces the list, then it applies.
                        val ask = i.confirm(id)
                        if (ask == null) { onSave = {}; commit(false, after) { done -> i.save(id, done) } }
                        else confirm(ask) { save({ done -> i.save(id, done) }) { why -> after(); if (why != null) showProblem(why) } } // rebuild first: it hides the problem line
                    }
                })
            }
            open(i.title, "", chips, null)
        }

        /**
         * A blueprint's import as a QR code, for a phone signed in to Home Assistant as an administrator: the
         * panel's own sign-in isn't one. [url] is My Home Assistant's link, which the phone app opens signed in.
         */
        fun qr(blueprint: String, url: String) {
            val words = g.text(15f, MU).apply {
                text = settingsText("settings.blueprints.instructions", "blueprint" to blueprint)
                setLineSpacing(0f, 1.25f)
            }
            val code = FrameLayout(context).apply {
                background = g.surface(14f, Color.WHITE, Color.TRANSPARENT)
                setPadding(px(12f), px(12f), px(12f), px(12f))
                addView(ImageView(context).apply { setImageBitmap(QrCode.bitmap(url, px(176f))); contentDescription = settingsText("settings.blueprints.qr", "blueprint" to blueprint) }, LayoutParams(px(176f), px(176f)))
            }
            val content = DetailRow(words, code, px(24f), stackBelow = px(460f))
            onSave = { close() }
            open(settingsText("settings.blueprints.addPhone"), "", content, settingsText("settings.nav.done"))
            cancel.visibility = View.GONE
        }

        /** A question before a change: its words, Cancel and the action. */
        fun confirm(c: SettingsItem.Confirm, yes: () -> Unit) {
            onSave = { close(); yes() }
            open(c.title, c.detail, null, c.action)
        }

        val isOpen: Boolean get() = view.visibility == View.VISIBLE

        fun close() {
            if (view.visibility != View.VISIBLE) return
            onSave = null
            clearPassword()
            hideKeyboard()
            view.visibility = View.GONE
        }
    }

    companion object {
        /** A sheet with a text field: this far from the top, above where the keyboard comes up (#2825). */
        private const val TOP_DP = 40f
        /** A sheet in the middle: at least this far from the top and bottom. */
        private const val EDGE_DP = 24f
        /** Room between one section's last card and the next one's heading. */
        private const val SECTION_GAP_DP = 44f
        /** How long a tap in the sidebar takes to bring its section's heading up. */
        private const val SCROLL_MS = 280L
        /** Below 600 dp the sidebar leaves too little room for the page, which then fills the screen. */
        const val NARROW_DP = 600
        /** Room for a label and a long value, after the sidebar and card padding. */
        private const val ROW_WRAP_DP = 520f
        private const val NARROW_PADDING_DP = 16f
        /** About 7.5 mm on a 4.7-inch panel reporting 500 dp across. */
        private const val NAV_TARGET_DP = 64f
        /** The least an Overview tile gets before four to a row become two, in dp. */
        const val OVERVIEW_TILE_DP = 150f
        val RESTART_TEXT: String get() = settingsText("settings.menu.restartHint")
        val OFF_BY_DEFAULT: String get() = settingsText("settings.menu.dimmed")
        /** Tags: a card's title row, a group's name inside a card, and a row's value (what [follow] updates). */
        /** The page under the sidebar's scroll, for the mock-ups' whole-page picture. */
        const val PAGE_TAG = "settings-page"
        private const val HEADER = "header"
        private const val LABEL = "label"
        private const val VALUE = "value"
    }
}
