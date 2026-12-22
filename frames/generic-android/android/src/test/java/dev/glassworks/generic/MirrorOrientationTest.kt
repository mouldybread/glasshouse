/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.generic

import android.content.pm.ActivityInfo
import dev.glassworks.MainActivity
import dev.glassworks.engine.gecko.GeckoPinHarness
import dev.glassworks.engine.gecko.GeckoShadows
import dev.glassworks.frame.Orientation
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild
import org.robolectric.shadows.ShadowSystemProperties

/**
 * The orientation the generic app asks Android for (#686): no device frame fixes it any more, so every device turns as
 * Android says, except the Pixel Tablet, which stands landscape on its dock.
 */
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    application = GenericApp::class,
    instrumentedPackages = ["org.mozilla.geckoview"],
    shadows = [
        GeckoShadows.ShadowRuntime::class, GeckoShadows.ShadowExtensionController::class,
        GeckoShadows.ShadowSessionController::class, GeckoShadows.ShadowSession::class, GeckoShadows.ShadowView::class,
    ],
)
class MirrorOrientationTest {
    @After fun tearDown() {
        ShadowSystemProperties.reset()
        ShadowBuild.reset()
    }

    private fun requested(): Int = GeckoPinHarness().use { it.activity.requestedOrientation }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-xhdpi")
    fun anotherMsm8916DeviceStillTurnsAsAndroidSays() {
        ShadowBuild.setModel("MSM8916 for arm64")
        ShadowSystemProperties.override("ro.board.platform", "msm8916")
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_FULL_USER, requested())
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-xhdpi")
    fun aTabletStillTurnsAsAndroidSays() {
        ShadowBuild.setManufacturer("Example")
        ShadowBuild.setModel("Example Tab 10")
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_FULL_USER, requested())
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-xhdpi")
    fun aPixelTabletStillStandsLandscape() {
        ShadowBuild.setManufacturer("Google")
        ShadowBuild.setModel("Pixel Tablet")
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, requested())
    }

    /** The one place each orientation becomes Android's request. Only the fixed one is new (#686). */
    @Test fun eachOrientationsRequest() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, MainActivity.screenOrientation(Orientation.LANDSCAPE))
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT, MainActivity.screenOrientation(Orientation.PORTRAIT))
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_FULL_USER, MainActivity.screenOrientation(Orientation.ANY))
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, MainActivity.screenOrientation(Orientation.PORTRAIT_FIXED))
    }
}
