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

/**
 * Tells a click from a press-and-hold on a ring segment. A press released within the threshold is a click;
 * a press held longer starts a hold, which ends on release or when the mouse leaves. Times are passed in
 * by the caller, so the logic can be tested without a clock.
 */
final class PressClassifier {

    /** What a mouse event means for the segment. */
    enum Outcome {
        /** nothing to do */
        NONE,
        /** a click: do one step */
        CLICK,
        /** the press became a hold: start the continuous rotation */
        HOLD_START,
        /** a hold ended: stop the continuous rotation */
        HOLD_END
    }

    private enum State { IDLE, PRESSED, HOLDING }

    private final long thresholdNanos;
    private final boolean holdable;
    private State state = State.IDLE;
    private long pressedAt;

    /**
     * @param thresholdMillis the longest press that still counts as a click
     * @param holdable        false for segments that only react to clicks
     */
    PressClassifier(long thresholdMillis, boolean holdable) {
        this.thresholdNanos = thresholdMillis * 1_000_000L;
        this.holdable = holdable;
    }

    /** The mouse button went down on the segment. */
    Outcome press(long nowNanos) {
        state = State.PRESSED;
        pressedAt = nowNanos;
        return Outcome.NONE;
    }

    /** Time passed while the button is down; becomes a hold once the threshold is reached. */
    Outcome tick(long nowNanos) {
        if (holdable && state == State.PRESSED && nowNanos - pressedAt >= thresholdNanos) {
            state = State.HOLDING;
            return Outcome.HOLD_START;
        }
        return Outcome.NONE;
    }

    /** The mouse button was released. */
    Outcome release(long nowNanos) {
        var previous = state;
        state = State.IDLE;
        return switch (previous) {
            case HOLDING -> Outcome.HOLD_END;
            case PRESSED -> !holdable || nowNanos - pressedAt < thresholdNanos ? Outcome.CLICK : Outcome.NONE;
            case IDLE -> Outcome.NONE;
        };
    }

    /** The mouse left the segment or the ring was hidden: a hold ends, a pending press is dropped. */
    Outcome cancel() {
        var previous = state;
        state = State.IDLE;
        return previous == State.HOLDING ? Outcome.HOLD_END : Outcome.NONE;
    }

    boolean isHolding() {
        return state == State.HOLDING;
    }
}
