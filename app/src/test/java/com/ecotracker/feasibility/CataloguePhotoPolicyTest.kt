package com.wildlife.feasibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CataloguePhotoPolicyTest {
    @Test
    fun `a photo without a creator is not reusable`() {
        assertNull(CataloguePhotoPolicy.creditedUrl(PHOTO, null, "cc0"))
        assertNull(CataloguePhotoPolicy.creditedAttribution(PHOTO, " ", "cc0"))
    }

    @Test
    fun `a photo with a creator and an open licence carries its credit`() {
        assertEquals(PHOTO, CataloguePhotoPolicy.creditedUrl(PHOTO, "Open photographer", "cc0"))
        assertEquals(
            "Open photographer / CC0",
            CataloguePhotoPolicy.creditedAttribution(PHOTO, "Open photographer", "cc0"),
        )
    }

    @Test
    fun `existing spaced licence text is not duplicated in a credit`() {
        val credit = "Photographer, some rights reserved (CC BY)"

        assertEquals(credit, CataloguePhotoPolicy.creditedAttribution(PHOTO, credit, "cc-by"))
    }

    @Test
    fun `the short credit keeps every author and the licence and leaves the rest`() {
        fun credit(attribution: String, licence: String) = CataloguePhotoPolicy.shortCredit(PHOTO, attribution, licence)

        assertEquals(ShortCredit("Ann", "CC BY"), credit("(c) Ann, some rights reserved (CC BY)", "cc-by"))
        assertEquals(ShortCredit("Ann", "CC BY-SA"), credit("(c) Ann, some rights reserved (CC BY-SA), uploaded by Bob", "cc-by-sa"))
        assertEquals(ShortCredit("Ann", "CC BY-SA"), credit("(c) Ann, alguns direitos reservados (CC BY-SA)", "cc-by-sa"))
        assertEquals(ShortCredit("NOAA", "Public Domain"), credit("NOAA, no known copyright restrictions (public domain)", "pdm"))
        assertEquals(ShortCredit("Ann, Bob", "CC BY"), credit("Ann, Bob", "cc-by"))
        assertEquals(ShortCredit("Ann", "CC0"), credit("no rights reserved, uploaded by Ann", "cc0"))
        assertEquals(ShortCredit(null, "CC0"), credit("no rights reserved", "cc0"))
        assertNull(credit("Ann", "cc-by-nc"))
        assertEquals("Ann / CC0", CataloguePhotoPolicy.compactCredit("no rights reserved, uploaded by Ann", "cc0"))
    }

    @Test
    fun `only explicit open licences are reusable`() {
        assertEquals("cc-by-sa", CataloguePhotoPolicy.reusableLicence(" CC-BY-SA "))
        assertNull(CataloguePhotoPolicy.reusableLicence("cc-by-nc"))
        assertNull(CataloguePhotoPolicy.reusableLicence(null))
    }

    private companion object {
        const val PHOTO = "https://example.test/photo.jpg"
    }
}
