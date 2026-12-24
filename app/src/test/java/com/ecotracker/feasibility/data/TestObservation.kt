package com.wildlife.feasibility.data

/** A plain Research Grade sighting of a species; tests change what they are about. */
internal fun testObservation(id: Long, speciesId: Long? = 42L, vararg placeIds: Long) = Observation(
    id = id, uuid = "uuid-$id", observedOn = "2026-05-12", observedAtMs = null,
    createdAtMs = null, updatedAtMs = 0, qualityGrade = "research", captive = false,
    latitude = null, longitude = null, obscured = false, placeIds = placeIds.toList(),
    taxonId = speciesId, speciesId = speciesId, taxonRank = "species",
    scientificName = "Species $speciesId", commonName = null, iconicTaxon = null,
    photoUrl = null, photoLicence = null, photoAttribution = null,
)
