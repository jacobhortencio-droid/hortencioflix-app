package com.hortencioflix.tv

import com.hortencioflix.tv.ui.ChannelPickerPolicy as P
import org.junit.Assert.*
import org.junit.Test

class ChannelPickerPolicyTest {
    @Test fun accentAndWordOrder() {
        assertTrue(P.matches("Rádio Nacional", "Angola", 0, P.tokens("ANGOLA radio")))
        assertFalse(P.matches("Rádio Nacional", "Angola", 0, P.tokens("radio portugal")))
        assertTrue(P.matches("Notícias", "Informação", 2, P.tokens("noticias informacao")))
    }
    @Test fun channelNumberAndEmptyQuery() {
        assertTrue(P.matches("Canal", "", 11, P.tokens("12")))
        assertFalse(P.matches("Canal", "", 1, P.tokens("12")))
        assertTrue(P.matches("Canal", "", 0, P.tokens("  ")))
        assertEquals(100, P.tokens("x".repeat(200)).single().length)
    }
}
