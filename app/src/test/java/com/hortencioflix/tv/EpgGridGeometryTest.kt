package com.hortencioflix.tv

import com.hortencioflix.tv.data.Epg
import com.hortencioflix.tv.ui.EpgGridGeometry
import org.junit.Assert.*
import org.junit.Test

class EpgGridGeometryTest {
    @Test fun clipsAndResolvesOverlapsWithoutChangingOriginalTimes() {
        val first = Epg.Prog(0, 50, "Primeiro")
        val covered = Epg.Prog(25, 45, "Duplicado")
        val second = Epg.Prog(40, 90, "Segundo")
        val third = Epg.Prog(95, 120, "Terceiro")
        val result = EpgGridGeometry.blocks(listOf(third, covered, second, first), 10, 110, 100, 2)
        assertEquals(listOf(first, second, third), result.map { it.programme })
        assertEquals(listOf(0, 40, 85), result.map { it.left })
        assertEquals(listOf(38, 38, 13), result.map { it.width })
        assertTrue(result.zipWithNext().all { (a, b) -> a.left + a.width <= b.left })
    }

    @Test fun tinyOrInvalidWindowsDoNotCreateOutOfBoundsBlocks() {
        val p = Epg.Prog(10, 11, "Curto")
        assertEquals(1, EpgGridGeometry.blocks(listOf(p), 10, 11, 1, 8).single().width)
        assertTrue(EpgGridGeometry.blocks(listOf(p), 10, 10, 100, 4).isEmpty())
        assertTrue(EpgGridGeometry.blocks(listOf(p), 10, 11, 0, 4).isEmpty())
    }

    @Test fun randomizedProgrammeWindowsHaveNonOverlappingBoundedTargets() {
        val random = kotlin.random.Random(1337)
        repeat(1000) {
            val width = random.nextInt(1, 2001)
            val gap = random.nextInt(0, 15)
            val programmes = List(random.nextInt(0, 80)) { i ->
                Epg.Prog(random.nextLong(-100, 1200), random.nextLong(-100, 1200), "P$i")
            }
            val blocks = EpgGridGeometry.blocks(programmes, 0, 1000, width, gap)
            assertTrue(blocks.all { it.left >= 0 && it.width > 0 && it.left + it.width <= width })
            assertTrue(blocks.zipWithNext().all { (a, b) -> a.left + a.width <= b.left })
        }
    }

    @Test fun markerOnlyAppearsWithinTheWindow() {
        assertEquals(50, EpgGridGeometry.marker(150, 100, 200, 100))
        assertNull(EpgGridGeometry.marker(200, 100, 200, 100))
        assertNull(EpgGridGeometry.marker(99, 100, 200, 100))
    }
}
