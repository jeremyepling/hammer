package net.j40climb.hammer.setup;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.j40climb.hammer.HammerMod;
import net.j40climb.hammer.common.item.projectile.ThrownItemRenderer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.j40climb.hammer.client.*;
import net.j40climb.hammer.common.item.abilities.multiblock.MultiBlockVisualFeedback;
import net.j40climb.hammer.common.item.abilities.networking.HammerCorePayload;
import net.j40climb.hammer.common.item.abilities.networking.SeismicScanPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.client.KeyMapping;

public final class ClientSetup implements net.fabricmc.api.ClientModInitializer {

    static KeyMapping createKey(String translationKey, int defaultKey) {
        return new KeyMapping(translationKey, defaultKey, "key.category.hammer.hammer");
    }

    public static InputConstants.Key boundKey(KeyMapping mapping) {
        return KeyBindingHelper.getBoundKeyOf(mapping);
    }

    public static void sendToServer(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    @Override
    public void onInitializeClient() {
        HammerKey.registerAll(KeyBindingHelper::registerKeyBinding);
        EntityRendererRegistry.register(HammerRegistry.THROWN_ITEM.get(), ThrownItemRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(HammerCorePayload.TYPE, (packet, context) -> HammerAbilityFeedback.receive(packet));
        ClientPlayNetworking.registerGlobalReceiver(SeismicScanPayload.TYPE, (packet, context) -> SeismicScanEffects.receive(packet));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KeyInputEvents.onClientTick();
            MultiBlockVisualFeedback.onClientTick();
            SeismicScanEffects.tick();
        });
        HudRenderCallback.EVENT.register(SeismicScanEffects::drawMarkers);
        FabricLoader.getInstance().getObjectShare().put(HammerMod.MOD_ID + ":tool_diagnostics", HammerDiagnostics.PROVIDER);
        FabricHammerOutlines.register();
    }
}
