/*
 * Copyright (c) 2026 Element Creations Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl

import java.net.URI

/**
 * Normalize and validate a homeserver base URL.
 *
 * @return the URL without trailing slashes, or `null` if it is not an absolute HTTP(S) URL.
 */
internal fun normalizedServerAddress(input: String?): String? {
    val url = input?.trim()?.trimEnd('/') ?: return null
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    val hasValidScheme = uri.scheme == "http" || uri.scheme == "https"
    return url.takeIf { hasValidScheme && !uri.host.isNullOrBlank() }
}
