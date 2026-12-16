package dev.infinityf4p.tiebapure.peace

import java.net.URI

/**
 * Strips common tracking & share attribution parameters from outbound URLs
 * without altering meaningful content parameters (e.g. kz, pid, cid, pn, kw, id, un).
 */
object PeaceLinkSanitizer {
    private val blockedExactKeys = setOf(
        "spm",
        "share_from",
        "share_id",
        "share_source",
        "share_medium",
        "tb_share",
        "tb_from",
        "bd_source",
        "cuid",
        "fr",
        "from",
        "fbclid",
        "gclid",
        "igshid",
        "mc_cid",
        "mc_eid",
        "vd_source",
    )

    fun sanitize(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return trimmed
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return trimmed
        val query = uri.rawQuery ?: return trimmed
        val keptParts = query.split("&").filter { pair ->
            if (pair.isEmpty()) return@filter false
            val key = pair.substringBefore('=').lowercase()
            !key.startsWith("utm_") && key !in blockedExactKeys
        }
        val rebuiltQuery = keptParts.takeIf { it.isNotEmpty() }?.joinToString("&")
        return runCatching {
            URI(
                uri.scheme,
                uri.rawAuthority,
                uri.rawPath,
                rebuiltQuery,
                uri.rawFragment,
            ).toASCIIString()
        }.getOrDefault(trimmed)
    }
}
