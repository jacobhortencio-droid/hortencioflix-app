package com.hortencioflix.tv

import com.hortencioflix.tv.ui.HomeCatalogueStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeCatalogueStatusTest {
    @Test fun freshResultReplacesSavedCataloguesAndDismissesNotice() {
        assertEquals(HomeCatalogueStatus.READY, HomeCatalogueStatus.afterLoad(true, true, true))
    }

    @Test fun failedRefreshKeepsSavedCatalogueAvailable() {
        assertEquals(HomeCatalogueStatus.SAVED, HomeCatalogueStatus.afterLoad(false, true, true))
    }

    @Test fun noSourcesOpensSettingsInsteadOfRepeatingRequest() {
        assertEquals(HomeCatalogueStatus.NO_SOURCES, HomeCatalogueStatus.afterLoad(false, false, false))
    }

    @Test fun configuredSourcesOfferRetryWhenNoCatalogueIsAvailable() {
        assertEquals(HomeCatalogueStatus.UNAVAILABLE, HomeCatalogueStatus.afterLoad(false, false, true))
    }
    @Test fun removedSourceWinsOverStaleRowsAndEmptyStates() {
        assertEquals(HomeCatalogueStatus.REMOVED, HomeCatalogueStatus.afterLoad(true, true, false, removed = true))
        assertEquals(HomeCatalogueStatus.REMOVED, HomeCatalogueStatus.afterLoad(false, false, false, removed = true))
    }
}
