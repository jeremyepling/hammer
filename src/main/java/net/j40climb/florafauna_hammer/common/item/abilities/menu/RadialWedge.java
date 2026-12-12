package net.j40climb.florafauna_hammer.common.item.abilities.menu;

/** Wheel slots start at noon and advance clockwise. Only the painted sector has a gap. */
record RadialWedge(int cx, int cy, int inner, int outer, double direction, double halfAngle) {
    static RadialWedge at(int cx, int cy, int inner, int outer, int index, int count) {
        return new RadialWedge(cx, cy, inner, outer, -Math.PI / 2 + Math.TAU * index / count, Math.PI / count);
    }

    private double radius() { return (outer + inner) / 2.0; }

    int labelX() { return cx + (int) Math.round(radius() * Math.cos(direction)); }
    int labelY() { return cy + (int) Math.round(radius() * Math.sin(direction)); }

    int labelWidth() {
        return Math.max(30, (int) Math.min(outer - inner + 8,
                (outer + inner) * Math.sin(Math.min(halfAngle, Math.PI / 2)) - 7));
    }

    double start() { return direction - halfAngle + 0.9 / radius(); }
    double end() { return direction + halfAngle - 0.9 / radius(); }

    boolean contains(double x, double y) {
        double dx = x - cx, dy = y - cy;
        double r2 = dx * dx + dy * dy;
        if (r2 < inner * inner || r2 >= outer * outer) return false;
        double angle = Math.IEEEremainder(Math.atan2(dy, dx) - direction, Math.TAU);
        return angle >= -halfAngle && angle < halfAngle;
    }
}
