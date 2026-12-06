package fr.prlive.shared

import fr.prlive.shared.util.matchesSearch
import fr.prlive.shared.util.searchKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SearchTest {
    @Test
    fun keysIgnoreCaseAndAccents() {
        assertEquals("geneve", searchKey("Genève"))
        assertEquals("zurich", searchKey("ZÜRICH"))
        assertEquals("strasse", searchKey("Straße"))
    }

    @Test
    fun everyWordMustAppearInOneOfTheTexts() {
        assertTrue(matchesSearch("zurich", "Zürich Seebach"))
        assertTrue(matchesSearch("st gallen", "St. Gallen", "Switzerland"))
        assertTrue(matchesSearch("bale campagne", "Bâle-Campagne"))
        assertTrue(matchesSearch("suisse", "Genève", "Suisse"))
        assertTrue(matchesSearch("winterthur", "Oberwinterthur", null))
        assertFalse(matchesSearch("zurich bern", "Zürich Seebach"))
    }

    @Test
    fun blankQueriesMatchEverything() {
        assertTrue(matchesSearch("", "Lyon"))
        assertTrue(matchesSearch("  ", "Lyon"))
    }
}
