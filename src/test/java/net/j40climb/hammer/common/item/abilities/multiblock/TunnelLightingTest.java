package net.j40climb.hammer.common.item.abilities.multiblock;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class TunnelLightingTest {
    @Test
    void readySecondCutCannotOvertakeQueuedFirstPlacement() {
        var order = new TunnelLighting.PlacementOrder();
        var tasks = new ArrayList<Runnable>();
        var placed = new ArrayList<Integer>();
        var first = new CompletableFuture<Void>();
        order.submit(first, tasks::add, () -> placed.add(0));
        order.submit(CompletableFuture.completedFuture(null), Runnable::run, () -> placed.add(5));
        assertTrue(placed.isEmpty());
        first.complete(null);
        assertTrue(placed.isEmpty(), "The first placement is still in the server queue");
        tasks.removeFirst().run();
        assertEquals(List.of(0, 5), placed);
    }

    @Test
    void failedLightingSkipsOnlyThatPlacement() {
        var order = new TunnelLighting.PlacementOrder();
        var placed = new ArrayList<Integer>();
        var first = new CompletableFuture<Void>();
        order.submit(first, Runnable::run, () -> placed.add(0));
        order.submit(CompletableFuture.completedFuture(null), Runnable::run, () -> placed.add(5));
        assertTrue(placed.isEmpty());
        first.completeExceptionally(new IllegalStateException("Lighting failed"));
        assertEquals(List.of(5), placed);
    }
}
