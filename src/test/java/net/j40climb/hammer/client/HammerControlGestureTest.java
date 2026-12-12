package net.j40climb.hammer.client;

import java.util.ArrayList;
import java.util.List;
import net.j40climb.hammer.internal.toolkit.input.TapHoldGesture;
import org.junit.jupiter.api.Test;

import static net.j40climb.hammer.internal.toolkit.input.TapHoldGesture.Action.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class HammerControlGestureTest {
    private final TapHoldGesture gesture = new TapHoldGesture();
    private final List<TapHoldGesture.Action> actions = new ArrayList<>();

    @Test
    void physicalEdgesAndClientTicksDoNotDoubleCountTheSamePress() {
        gesture.update(true, 1, 0, actions::add);
        gesture.update(true, 0, 1, actions::add);
        gesture.update(false, 0, 30, actions::add);
        gesture.update(false, 0, 280, actions::add);
        assertEquals(List.of(), actions);
        gesture.update(false, 0, 281, actions::add);
        gesture.update(false, 2, 310, actions::add);
        assertEquals(List.of(TAP, DOUBLE_TAP), actions);
    }

    @Test
    void openingTheScreenAndClearingItsKeyMappingNeverCycles() {
        gesture.update(true, 1, 0, actions::add);
        gesture.update(true, 0, 300, actions::add);
        gesture.reset();
        gesture.update(false, 0, 400, actions::add);
        gesture.update(false, 0, 800, actions::add);
        assertEquals(List.of(HOLD), actions);
    }
}
