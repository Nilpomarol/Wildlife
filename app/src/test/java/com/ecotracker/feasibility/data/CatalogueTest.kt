package com.wildlife.feasibility.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Reads the real bundled guides, so broken content fails here rather than on a phone. */
@RunWith(AndroidJUnit4::class)
class CatalogueTest {
    private val content = Catalogue(ApplicationProvider.getApplicationContext()).gameContent()

    @Test
    fun `every guide has complete checklists made of its own species`() {
        assertEquals(
            listOf("mediterranean_europe", "east_africa", "caribbean").sorted(),
            content.guides.map { it.regionKey }.sorted(),
        )
        content.guides.forEach { guide ->
            assertTrue(guide.rarity.size >= 800)
            assertEquals(10, guide.essentials.size)
            assertEquals(5, guide.icons.size)
            assertTrue(guide.rarity.keys.containsAll(guide.essentials + guide.icons))
        }
    }

    @Test
    fun `countries cover all regions and renames lead to guide species`() {
        assertEquals(24, content.placeRegions.values.toSet().size)
        assertEquals("mediterranean_europe", content.placeRegions[6774L])
        val guideSpecies = content.guides.flatMap { it.rarity.keys }.toSet()
        assertTrue(guideSpecies.containsAll(content.renamedTaxa.values))
        assertTrue(content.renamedTaxa.keys.none(guideSpecies::contains))
    }
}
