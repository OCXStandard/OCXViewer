/*
Copyright 2026 Carsten Zerbst

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package de.cadoculus.ocxviewer.views.navigator;

import org.junit.jupiter.api.Test;

import static de.cadoculus.ocxviewer.views.navigator.PressClassifier.Outcome.CLICK;
import static de.cadoculus.ocxviewer.views.navigator.PressClassifier.Outcome.HOLD_END;
import static de.cadoculus.ocxviewer.views.navigator.PressClassifier.Outcome.HOLD_START;
import static de.cadoculus.ocxviewer.views.navigator.PressClassifier.Outcome.NONE;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** The click-versus-hold logic of the ring segments, driven by a fake clock in milliseconds. */
class PressClassifierTest {

    private static final long THRESHOLD = ViewActionRing.PRESS_THRESHOLD_MS;

    private static long ms(long millis) {
        return millis * 1_000_000L;
    }

    private static PressClassifier holdable() {
        return new PressClassifier(THRESHOLD, true);
    }

    @Test
    void holdStartsAfterHalfASecond() {
        assertEquals(500, THRESHOLD);
    }

    @Test
    void quickReleaseIsAClick() {
        var c = holdable();
        c.press(ms(1000));
        assertEquals(NONE, c.tick(ms(1050)));
        assertEquals(CLICK, c.release(ms(1100)));
    }

    @Test
    void slowReleaseBeforeTheThresholdIsStillAClick() {
        var c = holdable();
        c.press(ms(1000));
        assertEquals(NONE, c.tick(ms(1400)), "no continuous rotation after 0.4 s");
        assertEquals(CLICK, c.release(ms(1400)));
    }

    @Test
    void pressOfHalfASecondBecomesAHoldWithoutStep() {
        var c = holdable();
        c.press(ms(1000));
        assertEquals(NONE, c.tick(ms(1499)));
        assertEquals(HOLD_START, c.tick(ms(1500)));
        assertEquals(NONE, c.tick(ms(2000)), "the hold starts only once");
        assertEquals(HOLD_END, c.release(ms(3000)), "a hold ends without an extra step");
    }

    @Test
    void leavingTheSegmentEndsTheHold() {
        var c = holdable();
        c.press(ms(0));
        c.tick(ms(600));
        assertEquals(HOLD_END, c.cancel());
        assertEquals(NONE, c.release(ms(900)), "no click after the hold was cancelled");
    }

    @Test
    void leavingBeforeTheThresholdDropsThePress() {
        var c = holdable();
        c.press(ms(0));
        assertEquals(NONE, c.cancel());
        assertEquals(NONE, c.release(ms(50)));
    }

    @Test
    void clickOnlySegmentsNeverHold() {
        var c = new PressClassifier(THRESHOLD, false);
        c.press(ms(0));
        assertEquals(NONE, c.tick(ms(2000)));
        assertEquals(CLICK, c.release(ms(2100)));
    }
}
