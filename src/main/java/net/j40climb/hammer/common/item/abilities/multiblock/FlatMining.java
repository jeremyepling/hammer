package net.j40climb.hammer.common.item.abilities.multiblock;

/** Ordered square on the plane perpendicular to the hit face. */
public final class FlatMining {
    private FlatMining() {}

    public interface Offset {
        void visit(int x, int y, int z);
    }

    public static void forEach(int radius, int normalX, int normalY, Offset offset) {
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (normalX != 0) {
                    offset.visit(0, b, a);
                } else if (normalY != 0) {
                    offset.visit(a, 0, b);
                } else {
                    offset.visit(a, b, 0);
                }
            }
        }
    }
}
