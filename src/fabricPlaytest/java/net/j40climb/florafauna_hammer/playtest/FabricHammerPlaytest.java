package net.j40climb.florafauna_hammer.playtest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
*///?}
import net.j40climb.florafauna_hammer.common.item.abilities.multiblock.MultiBlockOutlineRenderer;

public final class FabricHammerPlaytest implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> Playtest.tick());
        //? if >=26.1 {
        LevelRenderEvents.END_EXTRACTION.register(context -> HammerPlaytest.captureCracks(context.levelState()));
        //?} else {
        /*WorldRenderEvents.END.register(context -> HammerPlaytest.captureCracks(context.worldRenderer()));
        *///?}
        //? if >=26.1 {
        LevelRenderEvents.END_MAIN.register(context -> HammerPlaytest.captureOutline(MultiBlockOutlineRenderer.lastRenderedTarget()));
        //?} else {
        /*WorldRenderEvents.END.register(context -> HammerPlaytest.captureOutline(MultiBlockOutlineRenderer.lastRenderedTarget()));
        *///?}
    }
}
