package net.j40climb.florafauna_hammer.playtest;

import net.j40climb.florafauna_hammer.HammerMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
//? if >=26.1 {
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
//?} else {
/*import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
*///?}

@EventBusSubscriber(modid = HammerMod.MOD_ID, value = Dist.CLIENT)
public final class NeoForgeHammerPlaytest {
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Playtest.tick();
    }

    @SubscribeEvent
    //? if >=26.1 {
    public static void captureOutline(ExtractLevelRenderStateEvent event) {
        var state = event.getRenderState();
        var outline = state.blockOutlineRenderState;
        HammerPlaytest.captureCracks(state);
        HammerPlaytest.captureOutline(outline != null && !outline.customRenderers().isEmpty() ? outline.pos() : null);
    //?} else {
    /*public static void captureOutline(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        HammerPlaytest.captureCracks(event.getLevelRenderer());
        HammerPlaytest.captureOutline(net.j40climb.florafauna_hammer.common.item.abilities.multiblock.MultiBlockOutlineRenderer.lastRenderedTarget());
    *///?}
    }
}
