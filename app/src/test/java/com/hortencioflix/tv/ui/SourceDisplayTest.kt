package com.hortencioflix.tv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceDisplayTest {
    @Test fun hidesCredentialsAndBoundsLabels() {
        assertEquals("Cinema", SourceDisplay.name(" Cinema ", "Conta"))
        assertEquals("Conta", SourceDisplay.name("https://provider.test/get.php?username=a&password=b", "Conta"))
        assertEquals("Conta", SourceDisplay.name("test@host", "Conta"))
        assertEquals("Conta", SourceDisplay.name("A\nB", "Conta"))
        assertEquals(64, SourceDisplay.name("a".repeat(200), "Conta").length)
    }
}
