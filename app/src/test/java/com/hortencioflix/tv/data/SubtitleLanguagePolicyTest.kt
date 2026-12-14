package com.hortencioflix.tv.data

import org.junit.Assert.*
import org.junit.Test

class SubtitleLanguagePolicyTest {
    @Test fun englishMustNotPreventPortugueseRecovery() {
        assertTrue(SubtitleLanguagePolicy.needsFallback("por", listOf("en"), false))
        assertFalse(SubtitleLanguagePolicy.needsFallback("por", listOf("pt_PT", "en"), false))
    }

    @Test fun neutralPortugueseDoesNotSatisfyAnExplicitVariant() {
        assertTrue(SubtitleLanguagePolicy.needsFallback("pt-pt", listOf("por", "pob"), false))
        assertFalse(SubtitleLanguagePolicy.needsFallback("pt-br", listOf("pob"), false))
        assertTrue(SubtitleLanguagePolicy.ranking("pt-pt").indexOf("pt-pt") < SubtitleLanguagePolicy.ranking("pt-pt").indexOf("por"))
    }

    @Test fun fallbackIsAtMostOnceAndEnglishCanBePreferred() {
        assertFalse(SubtitleLanguagePolicy.needsFallback("pt-pt", listOf("en"), true))
        assertFalse(SubtitleLanguagePolicy.needsFallback("eng", listOf("en"), false))
        assertTrue(SubtitleLanguagePolicy.needsFallback("eng", emptyList(), false))
    }
}
