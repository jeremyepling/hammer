package net.j40climb.florafauna_hammer.client;

import net.j40climb.florafauna_hammer.HammerMod;
import net.j40climb.florafauna_hammer.common.item.abilities.multiblock.MultiBlockOutlineRenderer;
import net.j40climb.florafauna_hammer.common.item.abilities.multiblock.MultiBlockVisualFeedback;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = HammerMod.MOD_ID, value = Dist.CLIENT)
public final class NeoForgeHammerClientEvents {
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        KeyInputEvents.onClientTick();
        MultiBlockVisualFeedback.onClientTick();
        SeismicScanEffects.tick();
    }

    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        KeyInputEvents.onControlKey(event.getKey(), event.getScanCode(), event.getAction());
    }

    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Post event) {
        KeyInputEvents.onControlMouse(event.getButton(), event.getAction());
    }

    @SubscribeEvent
    public static void mining(PlayerInteractEvent.LeftClickBlock event) {
        var player = event.getEntity();
        if (!player.level().isClientSide()) return;
        switch (event.getAction()) {
            case START -> MultiBlockVisualFeedback.start(player, event.getPos(), event.getFace());
            case CLIENT_HOLD -> MultiBlockVisualFeedback.hold(player, event.getPos());
            case STOP, ABORT -> MultiBlockVisualFeedback.clear(player);
        }
    }

    @SubscribeEvent
    public static void outlines(RenderHighlightEvent.Block event) {
        var camera = event.getCamera();
        var view = camera.getEntity();
        if (view == null) return;
        var preview = MultiBlockOutlineRenderer.extract(view.level(), event.getTarget(),
                net.minecraft.world.phys.shapes.CollisionContext.of(view));
        if (preview == null) return;
        MultiBlockOutlineRenderer.draw(preview, event.getMultiBufferSource(), event.getPoseStack(), camera.getPosition());
        if (preview.replacesVanillaOutline()) event.setCanceled(true);
    }

    private NeoForgeHammerClientEvents() {}
}
