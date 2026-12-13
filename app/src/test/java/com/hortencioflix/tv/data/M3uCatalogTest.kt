package com.hortencioflix.tv.data

import org.junit.Assert.*
import org.junit.Test

class M3uCatalogTest {
    @Test fun routeRequiresExactSourceAndMediaDigests() {
        val source = "a".repeat(64)
        val media = "b".repeat(64)
        assertTrue(M3uCatalog.isCurrent("m3u:$source:$media", setOf(source)))
        assertFalse(M3uCatalog.isCurrent("m3u:$source:$media", emptySet()))
        assertFalse(M3uCatalog.isCurrent("m3u:$source:bad", setOf(source)))
        assertFalse(M3uCatalog.isCurrent("m3u:$source:$media:extra", setOf(source)))
    }

    @Test fun posterRejectsCredentialsAndUnsupportedSchemes() {
        assertEquals("", M3uCatalog.safePoster("file:///private/image.png"))
        assertEquals("", M3uCatalog.safePoster("https://user:secret@example.invalid/poster.png"))
        assertEquals("", M3uCatalog.safePoster("https://example.invalid/poster.png?TOKEN=secret"))
        assertEquals("https://example.invalid/poster.png?w=300", M3uCatalog.safePoster("https://example.invalid/poster.png?w=300"))
    }
}
