package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.models.tmdb.TmdbSearchItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IptvTmdbMatcherTest {
    @Test fun removesQualityLanguageAndDiacritics() {
        assertEquals("senor de los anillos", IptvTmdbMatcher.normalize("Señor de los Anillos 4K Latino 2001"))
    }

    @Test fun prefersExactTitleAndYear() {
        val exact = TmdbSearchItem(1, title = "Dune", releaseDate = "2021-10-22")
        val old = TmdbSearchItem(2, title = "Dune", releaseDate = "1984-12-14")
        assertEquals(1, IptvTmdbMatcher.best("Dune 4K 2021", 2021, listOf(old, exact))?.id)
        assertTrue(IptvTmdbMatcher.score("Dune", 2021, exact) > IptvTmdbMatcher.score("Dune", 2021, old))
    }

    @Test fun rejectsAmbiguousLowConfidenceMatch() {
        val unrelated = TmdbSearchItem(9, title = "Completely Different Movie", releaseDate = "2021-01-01")
        assertNull(IptvTmdbMatcher.best("Dune", 2021, listOf(unrelated)))
    }
}
