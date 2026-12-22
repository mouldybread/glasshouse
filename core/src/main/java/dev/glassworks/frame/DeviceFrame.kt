/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.frame

/**
 * A device or full frame (frames/README.md, kind `device` or `full`) that runs the generic app and is one product, which the app
 * recognises by a [mark] the device carries. On one, [GenericAndroid] goes by the frame instead of its ROM's
 * `Build` values: frame.json's `id` ([id]) and `name` ([name]) for Home Assistant, its `brand` ([brand]) as the maker.
 * A mark must never match another device: a wrong name is worse than the ROM's. Each one must match its frame.json.
 * This fork lists none ([ALL] is empty), so every device goes by its own `Build` values.
 */
class DeviceFrame(
    val id: String,
    val brand: String,
    val modelName: String,
    private val mark: (prop: (String) -> String) -> Boolean,
    /** The frame's own release line (#139) on a device with these system properties, or null when it has none. */
    val release: (prop: (String) -> String) -> FrameRelease? = { null },
    /** frame.json's `camera.maxPixels` ([Frame.cameraMaxPixels]), or null when it sets none. */
    val cameraMaxPixels: Int? = null,
    /** frame.json's `camera.sensorDegrees` ([Frame.cameraSensorDegrees]), or null when it sets none. */
    val cameraSensorDegrees: Int? = null,
    /** How the frame's screen stands ([Frame.orientation]), or null to turn as Android says ([Orientation.ANY]). */
    val orientation: Orientation? = null,
    /** How the frame's screen sleeps ([Frame.sleepMode]). */
    val sleepMode: SleepMode = SleepMode.LOCK,
    /** Whether the device may run on a battery ([Frame.mayHaveBattery]). */
    val mayHaveBattery: Boolean = true,
    /** Whether the device may auto-rotate with an orientation sensor ([Frame.mayAutoRotate]). */
    val mayAutoRotate: Boolean = true,
) {
    /**
     * frame.json's `name`: [brand], a space, then [modelName], the product's model as Home Assistant's device info gives
     * it. Not frame.json's `model`, which is the 3D body.
     */
    val name: String get() = "$brand $modelName"

    companion object {
        /**
         * The device frames the app recognises. None in this fork: the lululemon Mirror's two entries went with their
         * frames' folders and Kiln.
         */
        val ALL: List<DeviceFrame> = emptyList()

        /** The device frame whose mark this device carries, by its system properties ([prop]); null for any other device. */
        fun of(prop: (String) -> String): DeviceFrame? = ALL.firstOrNull { it.mark(prop) }

        /** An Android system property, "" when it isn't set or can't be read. */
        fun systemProperty(name: String): String = runCatching {
            Class.forName("android.os.SystemProperties").getMethod("get", String::class.java).invoke(null, name) as? String
        }.getOrNull().orEmpty()
    }
}
