package com.example.doutodo

import com.example.doutodo.ui.calendar.HOUR_H
import com.example.doutodo.ui.calendar.WINDOW_END
import com.example.doutodo.ui.calendar.WINDOW_START
import com.example.doutodo.ui.calendar.findPlacementStart
import com.example.doutodo.ui.calendar.resolveMoveStart
import com.example.doutodo.ui.calendar.resolvePlacementStart
import com.example.doutodo.ui.calendar.snapNearest15
import com.example.doutodo.ui.calendar.sundayOf
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarModelTest {
    @Test fun sundayOf_mapsWeekToSunday() {
        assertEquals(LocalDate.of(2026, 12, 27), sundayOf(LocalDate.of(2026, 12, 29))) // Tue -> Sun
        assertEquals(LocalDate.of(2026, 12, 27), sundayOf(LocalDate.of(2026, 12, 27))) // Sun -> Sun
        assertEquals(LocalDate.of(2026, 12, 27), sundayOf(LocalDate.of(2027, 1, 2)))   // Sat -> prev Sun
    }

    @Test fun snapNearest15_roundsToQuarterHour() {
        assertEquals(0, snapNearest15(7f))
        assertEquals(15, snapNearest15(8f))
        assertEquals(15, snapNearest15(22f))
        assertEquals(30, snapNearest15(23f))
    }

    @Test fun windowConstants_are14Hours() {
        assertEquals(450, WINDOW_START)
        assertEquals(1290, WINDOW_END)
        assertEquals(14f, (WINDOW_END - WINDOW_START) / 60f)
        assertEquals(592f / 14f, HOUR_H.value, 0.0001f)
    }

    @Test fun findPlacementStart_freeSpaceClampsToWindow() {
        assertEquals(480, findPlacementStart(480, 60, emptyList()))
        assertEquals(WINDOW_START, findPlacementStart(100, 60, emptyList()))
        assertEquals(WINDOW_END - 60, findPlacementStart(1300, 60, emptyList()))
    }

    @Test fun findPlacementStart_collisionMovesBelow() {
        assertEquals(540, findPlacementStart(500, 60, listOf(480 to 540)))
        // chain of collisions keeps moving down
        assertEquals(600, findPlacementStart(500, 60, listOf(480 to 540, 540 to 600)))
    }

    @Test fun findPlacementStart_movesAboveWhenBelowDoesNotFit() {
        // 1200..1260 + 60 exceeds WINDOW_END(1290) below, so moves above to 1140
        assertEquals(1140, findPlacementStart(1210, 60, listOf(1200 to 1260)))
    }

    @Test fun findPlacementStart_returnsNullWhenNoRoomEitherSide() {
        assertNull(findPlacementStart(600, 60, listOf(450 to 1290)))
    }

    @Test fun resolveMoveStart_freeSpace() {
        assertEquals(480, resolveMoveStart(480, 60, emptyList()))
        assertEquals(WINDOW_START, resolveMoveStart(100, 60, emptyList()))
    }

    @Test fun resolveMoveStart_prefersBelowWhenCandidateCenterIsLower() {
        // hit center=630; candidate center=640 → below=660
        assertEquals(660, resolveMoveStart(610, 60, listOf(600 to 660)))
    }

    @Test fun resolveMoveStart_prefersAboveWhenCandidateCenterIsHigher() {
        // hit center=630; candidate center=570 → above=540 (no overlap at 540..600)
        assertEquals(540, resolveMoveStart(540, 60, listOf(600 to 660)))
    }

    @Test fun resolveMoveStart_fallsBackToOtherSideWhenPreferredDoesNotFit() {
        // hit 1200..1260, dur 60: below exceeds window end; above=1140 fits
        assertEquals(1140, resolveMoveStart(1210, 60, listOf(1200 to 1260)))
    }

    @Test fun findPlacementStart_doesNotFit45Into30MinuteGap() {
        // blocks 10:00-10:30 and 11:00-12:00 leave a 30-minute gap 10:30-11:00
        val others = listOf(600 to 630, 660 to 720)
        assertEquals(720, findPlacementStart(630, 45, others))
        // when no later room exists, 45 min cannot be forced into the 30-min gap
        assertNull(findPlacementStart(630, 45, listOf(600 to 630, 660 to 1290)))
    }

    @Test fun resolvePlacementStart_snapsThenAvoidsOverlap() {
        // 10:40 -> snaps 10:45; overlaps 11:00-12:00 -> moved below to 12:00
        assertEquals(720, resolvePlacementStart(640f, 45, listOf(600 to 630, 660 to 720)))
        assertEquals(450, resolvePlacementStart(420f, 30, emptyList()))
    }
}
