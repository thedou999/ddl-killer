package com.example.doutodo

import com.example.doutodo.ui.calendar.BlockBucket
import com.example.doutodo.ui.calendar.HOUR_H
import com.example.doutodo.ui.calendar.MAX_ZOOM
import com.example.doutodo.ui.calendar.blockBucket
import com.example.doutodo.ui.calendar.MAX_VISIBLE_HOURS
import com.example.doutodo.ui.calendar.MIN_VISIBLE_HOURS
import com.example.doutodo.ui.calendar.hourHeightPx
import com.example.doutodo.ui.calendar.pinchScrollTargetPx
import com.example.doutodo.ui.calendar.timelineContentHeightPx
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

    @Test fun windowConstants_are24Hours() {
        assertEquals(0, WINDOW_START)
        assertEquals(1440, WINDOW_END)
        assertEquals(24f, (WINDOW_END - WINDOW_START) / 60f)
        assertEquals(592f / 14f, HOUR_H.value, 0.0001f)
    }

    @Test fun findPlacementStart_freeSpaceClampsToWindow() {
        assertEquals(480, findPlacementStart(480, 60, emptyList()))
        assertEquals(WINDOW_START, findPlacementStart(-10, 60, emptyList()))
        assertEquals(WINDOW_END - 60, findPlacementStart(1430, 60, emptyList()))
    }

    @Test fun findPlacementStart_collisionMovesBelow() {
        assertEquals(540, findPlacementStart(500, 60, listOf(480 to 540)))
        // chain of collisions keeps moving down
        assertEquals(600, findPlacementStart(500, 60, listOf(480 to 540, 540 to 600)))
    }

    @Test fun findPlacementStart_movesAboveWhenBelowDoesNotFit() {
        // 1200..1440 + 60 exceeds WINDOW_END(1440) below, so moves above to 1140
        assertEquals(1140, findPlacementStart(1210, 60, listOf(1200 to 1440)))
    }

    @Test fun findPlacementStart_returnsNullWhenNoRoomEitherSide() {
        assertNull(findPlacementStart(600, 60, listOf(0 to 1440)))
    }

    @Test fun resolveMoveStart_freeSpace() {
        assertEquals(480, resolveMoveStart(480, 60, emptyList()))
        assertEquals(WINDOW_START, resolveMoveStart(-10, 60, emptyList()))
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
        // hit 1200..1440, dur 60: below exceeds window end; above=1140 fits
        assertEquals(1140, resolveMoveStart(1210, 60, listOf(1200 to 1440)))
    }

    @Test fun findPlacementStart_doesNotFit45Into30MinuteGap() {
        // blocks 10:00-10:30 and 11:00-12:00 leave a 30-minute gap 10:30-11:00
        val others = listOf(600 to 630, 660 to 720)
        assertEquals(720, findPlacementStart(630, 45, others))
        // when no later room exists, 45 min cannot be forced into the 30-min gap
        assertNull(findPlacementStart(630, 45, listOf(0 to 630, 660 to 1440)))
    }

    @Test fun resolvePlacementStart_snapsThenAvoidsOverlap() {
        // 10:40 -> snaps 10:45; overlaps 11:00-12:00 -> moved below to 12:00
        assertEquals(720, resolvePlacementStart(640f, 45, listOf(600 to 630, 660 to 720)))
        assertEquals(420, resolvePlacementStart(420f, 30, emptyList()))
        assertEquals(0, resolvePlacementStart(-30f, 30, emptyList()))
    }

    @Test fun zoomViewport_maps14hTo5hAndFullDayContentIs24h() {
        // 14h reference hour height 42.2857dp; 2.8x = 118.4dp
        assertEquals(118.4f, HOUR_H.value * MAX_ZOOM, 0.001f)
        assertEquals(14f, MAX_VISIBLE_HOURS)
        assertEquals(5f, MIN_VISIBLE_HOURS)
        // 1400px tall viewport: 1x shows 14h (100px/h), 2.8x shows 5h (280px/h)
        assertEquals(100f, hourHeightPx(1400f, 1f), 0.001f)
        assertEquals(280f, hourHeightPx(1400f, MAX_ZOOM), 0.001f)
        // content always covers full 24h: 1400 * 24/14 = 2400px at 1x
        assertEquals(2400f, timelineContentHeightPx(1400f, 1f), 0.001f)
        assertEquals(6720f, timelineContentHeightPx(1400f, MAX_ZOOM), 0.001f)
    }

    @Test fun blockBucket_baseZoomMatchesMinutesBuckets() {
        assertEquals(BlockBucket.M15, blockBucket(15, 1f))
        assertEquals(BlockBucket.M30, blockBucket(30, 1f))
        assertEquals(BlockBucket.M45, blockBucket(45, 1f))
        assertEquals(BlockBucket.H60, blockBucket(60, 1f))
        assertEquals(BlockBucket.H60, blockBucket(180, 1f))
    }

    @Test fun blockBucket_upgradesByRenderedHeightWhenZoomed() {
        // 15m at max zoom: 25.6dp tall -> reaches 30m height (17.14dp), not yet 45m (27.71dp)
        assertEquals(BlockBucket.M30, blockBucket(15, MAX_ZOOM))
        // 30m at 1.5x: 27.71dp -> exactly 45m threshold -> M45
        assertEquals(BlockBucket.M45, blockBucket(30, 1.5f))
        // 30m at max zoom: 55.2dp -> H60
        assertEquals(BlockBucket.H60, blockBucket(30, MAX_ZOOM))
        // 45m at 1.5x: 43.57dp -> H60
        assertEquals(BlockBucket.H60, blockBucket(45, 1.5f))
    }

    @Test fun pinchMath_keepsFocalContentPointUnderCentroid() {
        val startScroll = 100f
        val startFocusY = 100f
        // at gesture start scroll target equals existing scroll
        assertEquals(startScroll, pinchScrollTargetPx(startScroll, startFocusY, 1f, 1f, startFocusY), 0.001f)
        // zoom to 2x around same centroid: content coordinate 200 -> 400; scroll = 400 - 100 = 300
        val newScroll = pinchScrollTargetPx(startScroll, startFocusY, 1f, 2f, 100f)
        assertEquals(300f, newScroll, 0.001f)
        // viewport y = contentY*scale - scroll = 200*2 - 300 = 100 (under centroid)
        assertEquals(100f, (startScroll + startFocusY) * 2f - newScroll, 0.001f)
        // if centroid moves to 150 while zooming to 2x, keep focus under it: 400 - 150 = 250
        assertEquals(250f, pinchScrollTargetPx(startScroll, startFocusY, 1f, 2f, 150f), 0.001f)
    }

    @Test fun resolveMoveStart_snapsToNearestAboveOrBelowFreeEdge() {
        // block 10:00-12:00, moved block 60m
        val others = listOf(600 to 720)
        // raw 09:30 overlaps from above → snap to block top: 09:00-10:00
        assertEquals(540, resolveMoveStart(570, 60, others))
        // raw 11:30 overlaps near bottom → snap to block bottom: 12:00-13:00
        assertEquals(720, resolveMoveStart(690, 60, others))
        // free raw unchanged
        assertEquals(780, resolveMoveStart(780, 60, others))
    }

    @Test fun resolveMoveStart_canDragDownPastBlockWhenRoomBelow() {
        // deep work 14:00-17:00; dragging a 60m block to raw 16:45 must land at 17:00 with room below
        assertEquals(1020, resolveMoveStart(16 * 60 + 45, 60, listOf(840 to 1020)))
        // raw 14:30 overlapping deep work top snaps above to 13:00
        assertEquals(780, resolveMoveStart(14 * 60 + 30, 60, listOf(840 to 1020)))
    }

    @Test fun resolveMoveStart_resultNeverOverlapsExistingBlocks() {
        val others = listOf(480 to 540, 600 to 660, 700 to 760, 900 to 1080)
        val dur = 45
        for (raw in 0..1440 step 15) {
            val s = resolveMoveStart(raw, dur, others)
            val overlaps = others.any { s < it.second && s + dur > it.first }
            org.junit.Assert.assertFalse("raw=$raw -> $s overlaps", overlaps)
        }
    }
}
