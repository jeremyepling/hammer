package net.j40climb.hammer.common.item.abilities.menu;

//? if <26.3 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?} else if <26.4 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?}
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.j40climb.hammer.internal.toolkit.radial.RadialWedge;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.gui.GuiPipeline;
*///?}
import net.j40climb.hammer.setup.ClientSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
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
    protected boolean isValidClickButton(MouseButtonInfo info) {
        return super.isValidClickButton(info) || (info.button() == InputConstants.MOUSE_BUTTON_RIGHT && alternate != null);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean twice) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) toggleFavorite();
        else super.onClick(event, twice);
    }

    @Override
    //? if <26.4 {
    protected void extractContents(GuiGraphicsExtractor gui, int mouseX, int mouseY, float partialTick) {
    //?} else {
    /*protected void extractContents(GuiGraphicsExtractor gui) {
        int mouseX = gui.mouseX(), mouseY = gui.mouseY();
    *///?}
        isHovered = contains(mouseX, mouseY);
        int cx = wedge.cx(), cy = wedge.cy(), inner = wedge.inner(), outer = wedge.outer();
        boolean highlighted = active && (isHovered || isFocused());
        int rim = WheelContent.rim(active, selected, highlighted);
        int face = WheelContent.face(active, selected, highlighted);
        var pose = new Matrix3x2f(gui.pose());
        var bounds = new ScreenRectangle(cx - outer, cy - outer, outer * 2, outer * 2).transformMaxBounds(pose);
        ClientSetup.submit(gui, new Sector(pose, bounds, cx, cy, inner, outer,
                wedge.start(), wedge.end(), face, rim));

        WheelContent.draw(gui, wedge, icon, getMessage(), caption, compact, active, selected, favorite);
    }

    static void drawHub(GuiGraphicsExtractor gui, int cx, int cy, int radius, int face, int rim) {
        var pose = new Matrix3x2f(gui.pose());
        var bounds = new ScreenRectangle(cx - radius, cy - radius, radius * 2, radius * 2).transformMaxBounds(pose);
        ClientSetup.submit(gui, new Sector(pose, bounds, cx, cy, 0, radius, 0, Math.TAU, face, rim));
    }

    private record Sector(Matrix3x2fc pose, ScreenRectangle bounds, int cx, int cy, int inner, int outer,
                          double start, double end, int face, int rim) implements GuiElementRenderState {
        //? if <26.4 {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        //?} else {
        /*@Override public GuiPipeline pipeline() { return GuiPipeline.DEFAULT; }
        *///?}
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
        @Override public @Nullable ScreenRectangle scissorArea() { return null; }

        @Override
        public void buildVertices(VertexConsumer out) {
            int segments = Math.max(2, (int)Math.ceil((end - start) * outer / 5));
            double x = Math.cos(start), y = Math.sin(start);
            for (int i = 1; i <= segments; i++) {
                double angle = start + (end - start) * i / segments;
                double nx = Math.cos(angle), ny = Math.sin(angle);
                band(out, x, y, nx, ny, inner, outer - 2, face);
                band(out, x, y, nx, ny, outer - 2, outer, rim);
                x = nx;
                y = ny;
            }
        }

        private void band(VertexConsumer out, double x, double y, double nx, double ny, int from, int to, int color) {
            vertex(out, x, y, from, color);
            vertex(out, nx, ny, from, color);
            vertex(out, nx, ny, to, color);
            vertex(out, x, y, to, color);
        }

        private void vertex(VertexConsumer out, double x, double y, int radius, int color) {
            out.addVertexWith2DPose(pose, (float)(cx + x * radius), (float)(cy + y * radius)).setColor(color);
        }
    }
}
