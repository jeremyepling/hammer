package net.j40climb.hammer.common.item.abilities.menu;

import java.util.Locale;
import net.j40climb.hammer.HammerMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.1 {
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.gui.GuiPipeline;
*///?}
//?}
import net.minecraft.resources.Identifier;

/** A wheel glyph is a flat GUI texture, independent of item models and their display transforms. */
enum WheelIcon {
    SINGLE, FLAT_3X3, FLAT_5X5, FLAT_7X7,
    WALKABLE_TUNNEL, LARGE_TUNNEL, BORE, VEIN, STAIRS_UP, STAIRS_DOWN,
    AUTO, STRIP, PATH, TILL, THROW, LIGHTNING, TELEPORT, SCAN,
    ENCHANTMENT, MINING_SPEED, VEIN_MATCHING, TUNNEL_LIGHTING, SETTINGS, BACK,
    FORGED, RESONANT, TEMPEST;

    final Identifier texture = Identifier.fromNamespaceAndPath(HammerMod.MOD_ID,
            "textures/gui/wheel/" + name().toLowerCase(Locale.ROOT) + ".png");

    void draw(GuiGraphicsExtractor gui, int x, int y) {
        //? if <26.1 {
        /*gui.blit(texture, x, y, 0, 0, 16, 16, 16, 16);
        *///?} else {
        //? if <26.4 {
        gui.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, 16, 16, 16, 16);
        //?} else {
        /*gui.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, 16, 16, 16, 16);
        *///?}
        //?}
    }
}
