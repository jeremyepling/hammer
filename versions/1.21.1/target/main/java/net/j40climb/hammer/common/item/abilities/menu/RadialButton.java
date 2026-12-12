package net.j40climb.hammer.common.item.abilities.menu;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.j40climb.hammer.internal.toolkit.radial.RadialWedge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/** A focusable widget whose pointer target follows its annular sector. */
final class RadialButton extends Button {
    private final RadialWedge wedge;
    private final WheelIcon icon;
    private final boolean compact;
    private final @Nullable Runnable alternate;
    private @Nullable Component caption;
    private boolean selected, favorite;

    RadialButton(RadialWedge wedge, int count, Component label,
                 @Nullable Component caption, WheelIcon icon, OnPress press, @Nullable Runnable alternate) {
        super(wedge.labelX() - 8, wedge.labelY() - 8, 16, 16, label, press, DEFAULT_NARRATION);
        this.wedge = wedge;
        this.caption = caption;
        this.icon = icon;
        compact = wedge.outer() < 95 && count >= 7;
        this.alternate = alternate;
    }

    void setSelected(boolean value) { selected = value; }
    void setFavorite(boolean value) { favorite = value; }
    void setCaption(@Nullable Component value) { caption = value; }

    boolean toggleFavorite() {
        if (!isActive() || alternate == null) return false;
        alternate.run();
        return true;
    }

    boolean contains(double x, double y) {
        return wedge.contains(x, y);
    }

    @Override
    public boolean isMouseOver(double x, double y) {
        return isActive() && contains(x, y);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (!active || !visible || !contains(x, y)) return false;
        if (button == 1 && alternate != null) {
            playDownSound(Minecraft.getInstance().getSoundManager());
            return toggleFavorite();
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    protected boolean clicked(double x, double y) {
        return active && visible && contains(x, y);
    }

    @Override
    protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        isHovered = contains(mouseX, mouseY);
        int cx = wedge.cx(), cy = wedge.cy(), inner = wedge.inner(), outer = wedge.outer();
        boolean highlighted = active && (isHovered || isFocused());
        int rim = WheelContent.rim(active, selected, highlighted);
        int face = WheelContent.face(active, selected, highlighted);
        drawSector(gui, cx, cy, inner, outer, wedge.start(), wedge.end(), face, rim);

        WheelContent.draw(gui, wedge, icon, getMessage(), caption, compact, active, selected, favorite);
    }

    static void drawHub(GuiGraphics gui, int cx, int cy, int radius, int face, int rim) {
        drawSector(gui, cx, cy, 0, radius, 0, Math.TAU, face, rim);
    }

    private static void drawSector(GuiGraphics gui, int cx, int cy, int inner, int outer,
                                   double start, double end, int face, int rim) {
        var vertices = gui.bufferSource().getBuffer(RenderType.gui());
        var pose = gui.pose().last().pose();
        int segments = Math.max(2, (int) Math.ceil((end - start) * outer / 5));
        double x = Math.cos(start), y = Math.sin(start);
        for (int i = 1; i <= segments; i++) {
            double angle = start + (end - start) * i / segments;
            double nx = Math.cos(angle), ny = Math.sin(angle);
            band(vertices, pose, cx, cy, x, y, nx, ny, inner, outer - 2, face);
            band(vertices, pose, cx, cy, x, y, nx, ny, outer - 2, outer, rim);
            x = nx;
            y = ny;
        }
        gui.flush();
    }

    private static void band(VertexConsumer out, Matrix4f pose, int cx, int cy, double x, double y,
                             double nx, double ny, int from, int to, int color) {
        out.addVertex(pose, (float) (cx + x * from), (float) (cy + y * from), 0).setColor(color);
        out.addVertex(pose, (float) (cx + nx * from), (float) (cy + ny * from), 0).setColor(color);
        out.addVertex(pose, (float) (cx + nx * to), (float) (cy + ny * to), 0).setColor(color);
        out.addVertex(pose, (float) (cx + x * to), (float) (cy + y * to), 0).setColor(color);
    }
}
