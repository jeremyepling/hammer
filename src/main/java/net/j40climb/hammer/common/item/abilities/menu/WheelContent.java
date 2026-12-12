package net.j40climb.hammer.common.item.abilities.menu;

import java.util.List;
import net.j40climb.hammer.internal.toolkit.radial.RadialWedge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/** Content layout is shared by the two renderers. Scale only the artwork and type, never the hit area. */
final class WheelContent {
    private WheelContent() {}

    static int rim(boolean active, boolean selected, boolean highlighted) {
        return !active ? 0xff505050 : selected ? 0xffffcc72 : highlighted ? 0xffd0d0d0 : 0xff797979;
    }

    static int face(boolean active, boolean selected, boolean highlighted) {
        return !active ? 0xff222222 : highlighted ? 0xff545454 : selected ? 0xff404040 : 0xff303030;
    }

    static void draw(GuiGraphicsExtractor g, RadialWedge wedge, WheelIcon icon, Component label,
                     @Nullable Component caption, boolean compact, boolean active, boolean selected, boolean favorite) {
        var font = Minecraft.getInstance().font;
        int x = wedge.labelX();
        int width = wedge.labelWidth();
        // The left and right settings captions must fit between the hub and outer rim.
        boolean sideSetting = caption != null && wedge.labelY() == wedge.cy();
        if (sideSetting) width = Math.min(width, wedge.outer() - wedge.inner() - (wedge.outer() >= 120 ? 12 : 6));
        int size = iconSize(wedge.outer());
        float scale = wedge.outer() >= 120 ? 1.25f : 1;
        boolean oneWord = !label.getString().contains(" ");
        int textWidth = font.width(label);
        if (oneWord && textWidth * scale > width) scale = 1;
        int wrap = (int) (width / scale);
        int labelWidth = wrap;
        // Allow a short, unbroken name a little extra room before splitting it.
        if (!sideSetting && oneWord && textWidth * scale <= width + 12) {
            labelWidth = Math.max(wrap, textWidth);
        }
        List<FormattedCharSequence> lines = compact ? List.of() : font.split(label, labelWidth);
        var details = compact || caption == null ? List.<FormattedCharSequence>of() : font.split(caption, wrap);
        int gap = compact ? 0 : 2;
        int height = size + gap + Math.round((lines.size() + details.size()) * font.lineHeight * scale);
        int y = wedge.labelY() - height / 2;
        push(g, x, y, size / 16f);
        icon.draw(g, -8, 0);
        if (!active) {
            g.fill(4, 8, 10, 14, 0xff242424);
            //? if >=26.1 {
            g.outline(5, 5, 4, 6, 0xffd0d0d0);
            //?} else {
            /*g.renderOutline(5, 5, 4, 6, 0xffd0d0d0);
            *///?}
            g.fill(4, 9, 10, 14, 0xffd0d0d0);
        }
        pop(g);
        if (favorite && active) {
            //? if >=26.1 {
            g.text(font, "★", x + size / 2 + 1, y, 0xffffd778);
            //?} else {
            /*g.drawString(font, "★", x + size / 2 + 1, y, 0xffffd778);
            *///?}
        }
        if (compact) return;
        push(g, x, y + size + gap, scale);
        int offset = 0;
        for (var line : lines) {
            g.centeredText(font, line, 0, offset, !active ? 0xffababab : selected ? 0xffffdfa5 : 0xfffafafa);
            offset += font.lineHeight;
        }
        for (var line : details) {
            g.centeredText(font, line, 0, offset, 0xffd0d0d0);
            offset += font.lineHeight;
        }
        pop(g);
    }

    static int iconSize(int radius) {
        return radius >= 120 ? 24 : radius >= 85 ? 20 : 16;
    }

    static void push(GuiGraphicsExtractor g, int x, int y, float scale) {
        //? if >=26.1 {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        //?} else {
        /*g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        *///?}
    }

    static void pop(GuiGraphicsExtractor g) {
        //? if >=26.1 {
        g.pose().popMatrix();
        //?} else {
        /*g.pose().popPose();
        *///?}
    }
}
