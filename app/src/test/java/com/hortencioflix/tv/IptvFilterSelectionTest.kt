package com.hortencioflix.tv

import com.hortencioflix.tv.data.IptvFilterSelection
import org.junit.Assert.assertEquals
import org.junit.Test

class IptvFilterSelectionTest {
    @Test fun restoresCountryWhenItBecomesAvailableAgain() {
        val saved = "AO"
        assertEquals("AO", IptvFilterSelection.activeRegion(saved, true, setOf("AO", "PT")))
        assertEquals("", IptvFilterSelection.activeRegion(saved, true, setOf("PT", "BR")))
        assertEquals("AO", IptvFilterSelection.activeRegion(saved, true, setOf("AO", "PT")))
    }

    @Test fun suspendsCountryWhenTheControlIsHidden() {
        assertEquals("", IptvFilterSelection.activeRegion("AO", false, setOf("AO")))
    }

    @Test fun doesNotRestoreAfterExplicitClear() {
        assertEquals("", IptvFilterSelection.activeRegion("", true, setOf("AO", "PT")))
    }

    @Test fun removingTheOpenListCancelsTheScreenEvenBeforeItWasRemembered() {
        assertEquals(IptvFilterSelection.Removal(false, true),
            IptvFilterSelection.onListRemoved("B", "B", "A", false))
    }

    @Test fun removingThePreviouslyRememberedListDoesNotClearTheNewScreen() {
        assertEquals(IptvFilterSelection.Removal(true, false),
            IptvFilterSelection.onListRemoved("A", "B", "A", false))
    }

    @Test fun removingTheRememberedListDoesNotClearFavorites() {
        assertEquals(IptvFilterSelection.Removal(true, false),
            IptvFilterSelection.onListRemoved("A", "A", "A", true))
    }
}
