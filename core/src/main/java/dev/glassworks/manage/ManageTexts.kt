/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.manage

import dev.glassworks.i18n.Catalog
import dev.glassworks.i18n.PluralRules
import org.json.JSONObject

internal val manageText = Catalog("manage")

internal fun String.inPanelLanguage() =
    replaceFirst("<html lang=\"en\">", """<html lang="${manageText.language()}">""")
