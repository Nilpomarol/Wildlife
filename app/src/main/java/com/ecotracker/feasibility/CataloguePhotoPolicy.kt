package com.wildlife.feasibility

/** Who made a photo and its licence, without the words around them. [author] is null when no name is given. */
data class ShortCredit(val author: String?, val licence: String)

object CataloguePhotoPolicy {
    private val reusableLicences = setOf("pdm", "cc0", "cc-by", "cc-by-sa")

    /** The licence in its standard spelling, or null when it does not allow reuse here. */
    fun reusableLicence(value: String?): String? =
        value?.trim()?.lowercase()?.takeIf { it in reusableLicences }

    /**
     * A photo that may be shown **as long as its credit is shown with it**.
     *
     * A caller using this **must** render [creditedAttribution] next to the image.
     */
    fun creditedUrl(url: String?, attribution: String?, licenceCode: String?): String? {
        if (reusableLicence(licenceCode) == null) return null
        if (attribution.isNullOrBlank()) return null
        return url?.takeIf(String::isNotBlank)
    }

    /** The credit line that must accompany a [creditedUrl] image. */
    fun creditedAttribution(url: String?, attribution: String?, licenceCode: String?): String? {
        if (creditedUrl(url, attribution, licenceCode) == null) return null
        val licence = displayLicence(licenceCode) ?: return null
        return attribution?.trim()?.let { value ->
            val spacedLicence = licence.replace('-', ' ')
            if (
                value.contains(licence, ignoreCase = true) ||
                value.contains(spacedLicence, ignoreCase = true)
            ) {
                value
            } else {
                "$value / $licence"
            }
        }
    }

    /** The credit of a large card: the whole one is on the photo when it is open. */
    fun shortCredit(url: String?, attribution: String?, licenceCode: String?): ShortCredit? {
        if (creditedUrl(url, attribution, licenceCode) == null) return null
        return ShortCredit(authorIn(attribution), displayLicence(licenceCode) ?: return null)
    }

    /** The name in an attribution such as "(c) Name, some rights reserved (CC BY), uploaded by Name". */
    private fun authorIn(attribution: String?): String? {
        val raw = attribution?.trim().orEmpty().removePrefix("(c)").removePrefix("(C)").removePrefix("©").trim()
        // With CC0, iNaturalist names only who uploaded it.
        val name = if (raw.startsWith("no rights reserved", ignoreCase = true)) {
            raw.substringAfter("uploaded by ", "")
        } else {
            raw.replace(RIGHTS, "")
        }
        return name.trim().takeIf(String::isNotBlank)
    }

    /** What iNaturalist writes after the name, in any language. */
    private val RIGHTS = Regex(
        """,\s*(?:(?:some|no) rights reserved|[^,]*\((?:CC|public domain)).*$""", RegexOption.IGNORE_CASE,
    )

    /**
     * The credit shortened to fit one narrow line, as "Jorg Hempel / CC-BY-SA".
     *
     * Necessary rather than cosmetic. iNaturalist credits read
     * "(c) Name, some rights reserved (CC BY-SA)", and letting a 132dp tile ellipsise that
     * yields "(c) Name, ..." - which drops the licence and is therefore a *worse* attribution
     * than this, not a shorter one. Keeping the author and the licence and discarding only
     * the boilerplate between them credits more completely in less space.
     */
    fun compactCredit(attribution: String?, licenceCode: String?): String? {
        val licence = compactDisplayLicence(licenceCode) ?: return null
        if (attribution.isNullOrBlank()) return null
        val author = authorIn(attribution)?.substringBefore(',')?.trim()?.takeIf(String::isNotBlank) ?: return licence
        return "$author / $licence"
    }

    private fun displayLicence(value: String?): String? = when (value?.trim()?.lowercase()) {
        "pdm" -> "Public Domain"
        "cc0" -> "CC0"
        "cc-by" -> "CC BY"
        "cc-by-sa" -> "CC BY-SA"
        else -> null
    }

    /** Hyphenated Creative Commons labels preserve the licence name in narrow credits. */
    private fun compactDisplayLicence(value: String?): String? = when (value?.trim()?.lowercase()) {
        "pdm" -> "Public Domain"
        "cc0" -> "CC0"
        "cc-by" -> "CC-BY"
        "cc-by-sa" -> "CC-BY-SA"
        else -> null
    }
}
