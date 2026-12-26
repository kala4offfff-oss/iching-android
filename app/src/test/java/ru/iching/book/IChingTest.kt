package ru.iching.book

import org.junit.Assert.*
import org.junit.Test
import ru.iching.book.data.IChing

class IChingTest {
    @Test fun all64KingWenNumbersAreUnique() {
        assertEquals(64, IChing.all.size)
        assertEquals(64, IChing.all.map { it.binary }.toSet().size)
        assertEquals((1..64).toList(), IChing.all.map { it.number })
    }
    @Test fun firstAndSecondHexagrams() {
        assertEquals(1, IChing.fromThrows(listOf(9,9,9,9,9,9)).original.number)
        assertEquals(2, IChing.fromThrows(listOf(6,6,6,6,6,6)).original.number)
    }
    @Test fun movingLinesFlipAndKeepBottomToTopOrder() {
        val r = IChing.fromThrows(listOf(6,7,8,9,7,8))
        assertEquals(listOf(1,4), r.changingLines)
        assertEquals(listOf(false,true,false,true,true,false), r.original.lines())
        assertEquals(listOf(true,true,false,false,true,false), r.changed.lines())
        assertEquals(60, r.changed.number)
    }
    @Test fun stableLinesDoNotChange() {
        val r = IChing.fromThrows(listOf(7,8,7,8,7,8))
        assertTrue(r.changingLines.isEmpty())
        assertEquals(r.original.number, r.changed.number)
    }
    @Test fun probabilitiesAreCorrectForThreeFairCoins() {
        val counts = (0..7).map { mask -> (0..2).map { if (((mask shr it) and 1) == 1) 3 else 2 }.sum() }.groupingBy { it }.eachCount()
        assertEquals(1, counts[6]); assertEquals(3, counts[7]); assertEquals(3, counts[8]); assertEquals(1, counts[9])
    }
}
