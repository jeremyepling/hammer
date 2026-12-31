package net.j40climb.hammer.common.item.abilities.menu;

import net.j40climb.hammer.internal.toolkit.radial.RadialMesh;
import net.j40climb.hammer.internal.toolkit.radial.RadialSelection;
import net.j40climb.hammer.internal.toolkit.radial.RadialWedge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** A focusable widget whose pointer target follows its annular sector. */
final class RadialButton extends Button implements RadialSelection.Target {
    private final OnPress select;
    private final RadialWedge wedge;
    private final WheelIcon icon;
    private final boolean compact;
    private final @Nullable Runnable alternate;
    private @Nullable Component caption;
    private boolean selected, favorite;

    RadialButton(RadialWedge wedge, int count, Component label,
                 @Nullable Component caption, WheelIcon icon, OnPress press, @Nullable Runnable alternate) {
        super(wedge.labelX() - 8, wedge.labelY() - 8, 16, 16, label, press, DEFAULT_NARRATION);
        this.select = press;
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
    public void selectOnRelease() {
        select.onPress(this);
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
        RadialMesh.solid(cx, cy, inner, outer, start, end, face, rim,
                (x, y, color) -> vertices.addVertex(pose, x, y, 0).setColor(color));
        gui.flush();
    }
}
