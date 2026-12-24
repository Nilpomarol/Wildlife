package com.wildlife.feasibility

enum class EncounterRarity { UNKNOWN, COMMON, UNCOMMON, RARE, VERY_RARE }

data class InstalledRegionalCatalogue(val regionKey: String, val displayName: String, val version: String)

data class InstalledRegionalTaxon(
    val taxonId: Long,
    val commonName: String,
    val scientificName: String,
    val rarity: EncounterRarity,
    val taxonClass: String,
)

data class InstalledRegionalAchievement(val label: String, val taxonIds: Set<Long>)
