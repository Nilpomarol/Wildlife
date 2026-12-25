package com.wildlife.feasibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Parsing of the nearby species_counts response.
 *
 * These guard two things that fail *silently* rather than loudly: an un-normalized taxon
 * group draws no silhouette and reports no error, and a photo whose licence was never
 * checked would be displayed with no credit anywhere on the card.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NearbySpeciesParsingTest {
    private val client = INaturalistClient()

    private fun response(taxon: String) = org.json.JSONObject(
        """{"results":[{"count":412,"taxon":$taxon}]}""",
    )

    @Test
    fun normalizesIconicTaxonNameToTheGroupKeyUsedByTheSilhouetteAssets() {
        val parsed = client.parseNearbySpecies(
            response(
                """{"id":1,"name":"Erithacus rubecula","iconic_taxon_name":"Aves"}""",
            ),
        )

        // "Aves" would find no asset in taxon-glyphs/ and render an empty plate.
        assertEquals("birds", parsed.single().taxonGroup)
    }

    @Test
    fun usesTheEnglishNameWhenThereIsNoCatalanOne() {
        val parsed = client.parseNearbySpecies(
            response("""{"id":1,"name":"Erithacus rubecula","english_common_name":"European Robin"}"""),
        )

        assertEquals("European Robin", parsed.single().commonName)
    }

    @Test
    fun leavesAnUnknownIconicTaxonAsNoGroupRatherThanGuessing() {
        val parsed = client.parseNearbySpecies(
            response("""{"id":1,"name":"Bombus terrestris","iconic_taxon_name":"Insecta"}"""),
        )

        assertNull(parsed.single().taxonGroup)
    }

    @Test
    fun readsTheDefaultPhotoSoATileCostsNoExtraRequest() {
        val parsed = client.parseNearbySpecies(
            response(
                """{"id":1,"name":"Erithacus rubecula","iconic_taxon_name":"Aves",
                   "default_photo":{"medium_url":"https://example.test/robin.jpg",
                   "attribution":"(c) someone","license_code":"cc0"}}""",
            ),
        ).single()

        assertEquals("https://example.test/robin.jpg", parsed.photoUrl)
        assertEquals("cc0", parsed.photoLicenseCode)
        assertEquals("https://example.test/robin.jpg", parsed.tilePhotoUrl())
    }

    @Test
    fun withholdsAPhotoWhoseLicenceForbidsReuse() {
        val parsed = client.parseNearbySpecies(
            response(
                """{"id":1,"name":"Erithacus rubecula","iconic_taxon_name":"Aves",
                   "default_photo":{"medium_url":"https://example.test/robin.jpg",
                   "attribution":"(c) someone","license_code":"cc-by-nc"}}""",
            ),
        ).single()

        assertEquals("https://example.test/robin.jpg", parsed.photoUrl)
        assertNull(parsed.tilePhotoUrl())
    }

    @Test
    fun withholdsAPhotoThatArrivedWithoutAnAttribution() {
        val parsed = client.parseNearbySpecies(
            response(
                """{"id":1,"name":"Erithacus rubecula","iconic_taxon_name":"Aves",
                   "default_photo":{"medium_url":"https://example.test/robin.jpg",
                   "license_code":"cc0"}}""",
            ),
        ).single()

        assertNull(parsed.tilePhotoUrl())
    }

    @Test
    fun toleratesATaxonWithNoPhotoAtAll() {
        val parsed = client.parseNearbySpecies(
            response("""{"id":1,"name":"Erithacus rubecula","iconic_taxon_name":"Aves"}"""),
        ).single()

        assertNull(parsed.photoUrl)
        assertNull(parsed.tilePhotoUrl())
    }
}

/** A photo needs an open licence and a creator; anything else falls back to the silhouette. */
class NearbyPhotoLicenceTest {

    private fun species(licence: String?, attribution: String? = "(c) someone") = NearbySpecies(
        taxonId = 1,
        commonName = "European robin",
        scientificName = "Erithacus rubecula",
        taxonGroup = "birds",
        observationCount = 1,
        photoUrl = "https://example.test/robin.jpg",
        photoAttribution = attribution,
        photoLicenseCode = licence,
    )

    @Test
    fun openLicencesAreAllowed() {
        listOf("cc0", "cc-by", "cc-by-sa").forEach { licence ->
            assertEquals("https://example.test/robin.jpg", species(licence).tilePhotoUrl())
        }
    }

    @Test
    fun aTileImageAlwaysHasACreditToShowWithIt() {
        val entry = species("cc-by")
        assertNotNull(entry.tilePhotoUrl())
        assertNotNull(entry.tileAttribution())
    }

    @Test
    fun nonCommercialAndNoDerivativesAreRejected() {
        listOf("cc-by-nc", "cc-by-nd", "cc-by-nc-sa", "c", null).forEach { licence ->
            assertNull("$licence must not reach a tile", species(licence).tilePhotoUrl())
        }
    }

    @Test
    fun anImageWithNoAttributionIsRejectedEvenUnderAPermissiveLicence() {
        assertNull(species("cc-by", attribution = null).tilePhotoUrl())
        assertNull(species("cc0", attribution = null).tilePhotoUrl())
    }
}

/**
 * The one-line credit used on a narrow tile.
 *
 * The point of these is that shortening must never cost the licence: ellipsising the raw
 * iNaturalist string drops it, which credits *less* completely in the same space.
 */
class CompactCreditTest {

    @Test
    fun keepsTheAuthorAndTheLicenceAndDiscardsTheBoilerplate() {
        assertEquals(
            "Jörg Hempel / CC-BY-SA",
            CataloguePhotoPolicy.compactCredit(
                "(c) Jörg Hempel, some rights reserved (CC BY-SA)",
                "cc-by-sa",
            ),
        )
    }

    @Test
    fun handlesAPublicDomainDedicationWithNoRightsReserved() {
        assertEquals(
            "Anna Roca / CC0",
            CataloguePhotoPolicy.compactCredit("(c) Anna Roca, no rights reserved", "cc0"),
        )
    }

    @Test
    fun toleratesACopyrightSymbolInsteadOfTheAsciiForm() {
        assertEquals(
            "Anna Roca / CC-BY",
            CataloguePhotoPolicy.compactCredit("© Anna Roca, some rights reserved", "cc-by"),
        )
    }

    @Test
    fun fallsBackToTheLicenceAloneWhenNoAuthorSurvives() {
        assertEquals("CC-BY", CataloguePhotoPolicy.compactCredit("(c)", "cc-by"))
    }

    @Test
    fun yieldsNothingWithoutALicenceOrWithoutAnAttribution() {
        assertNull(CataloguePhotoPolicy.compactCredit("(c) Anna Roca", null))
        assertNull(CataloguePhotoPolicy.compactCredit(null, "cc-by"))
    }
}
