/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.web

import android.content.Context

/**
 * Shim for upstream's Vitro. Upstream rotates a web context per Pocket home on sign-out;
 * Glasshouse has one home and never rotates, so the context is the space itself.
 */
object WebContexts {
    @Suppress("UNUSED_PARAMETER")
    fun current(app: Context, space: String): String = space
}
