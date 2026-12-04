package com.example.mobileapp.core.util

import com.example.mobileapp.BuildConfig

/**
 * Normalizes image URLs returned by the Ktor backend so they always match the
 * active [BuildConfig.API_BASE_URL] (whether running on a physical device via
 * `127.0.0.1` + `adb reverse`, an emulator via `10.0.2.2`, or a LAN IP).
 *
 * External HTTPS URLs (e.g. Google profile avatars or remote CDNs) are returned as-is.
 */
fun resolveBackendImageUrl(rawUrl: String?): String? {
    val trimmed = rawUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val base = BuildConfig.API_BASE_URL.trimEnd('/')

    if (trimmed.startsWith("/")) {
        return "$base$trimmed"
    }

    val staticIdx = trimmed.indexOf("/static/")
    if (staticIdx >= 0 && (
            trimmed.startsWith("http://10.0.2.2") ||
                trimmed.startsWith("http://localhost") ||
                trimmed.startsWith("http://127.0.0.1")
            )
    ) {
        return "$base${trimmed.substring(staticIdx)}"
    }

    return trimmed
}
