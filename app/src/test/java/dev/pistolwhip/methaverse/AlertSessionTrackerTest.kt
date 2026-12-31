package dev.pistolwhip.methaverse

import org.junit.Assert.*
import org.junit.Test

class AlertSessionTrackerTest {
    @Test fun oneReceiverStoppingDoesNotEndOtherReceiverAlert() {
        val tracker = AlertSessionTracker()
        tracker.discovered("A")
        tracker.discovered("B")
        tracker.alerting("A")
        tracker.alerting("B")
        tracker.stopped("A")
        assertTrue(tracker.hasActiveReceivers())
        assertFalse(tracker.allStopped())
        assertEquals(1, tracker.activeCount())
    }

    @Test fun sessionCompletesOnlyAfterEveryReceiverStops() {
        val tracker = AlertSessionTracker()
        tracker.discovered("A")
        tracker.discovered("B")
        tracker.alerting("A")
        tracker.alerting("B")
        tracker.stopped("A")
        tracker.stopped("B")
        assertTrue(tracker.allStopped())
        assertEquals(0, tracker.activeCount())
    }

    @Test fun noReceiverDoesNotCountAsCompletedSession() {
        val tracker = AlertSessionTracker()
        assertFalse(tracker.allStopped())
        assertFalse(tracker.hasReceivers())
    }
}
