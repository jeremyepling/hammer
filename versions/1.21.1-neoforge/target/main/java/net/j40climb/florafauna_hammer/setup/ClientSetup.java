package net.j40climb.florafauna_hammer.setup;

import com.mojang.blaze3d.platform.InputConstants;
import net.j40climb.florafauna_hammer.client.HammerAbilityFeedback;
import net.j40climb.florafauna_hammer.client.SeismicScanEffects;
import net.j40climb.florafauna_hammer.common.item.abilities.networking.HammerCorePayload;
import net.j40climb.florafauna_hammer.common.item.abilities.networking.SeismicScanPayload;
import net.j40climb.florafauna_hammer.common.item.projectile.ThrownItemRenderer;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientSetup {
    static KeyMapping createKey(String name, int key) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, "key.category.hammer.hammer");
    }

    public static InputConstants.Key boundKey(KeyMapping key) { return key.getKey(); }
    public static void sendToServer(CustomPacketPayload payload) { PacketDistributor.sendToServer(payload); }
    public static void receive(HammerCorePayload payload) { HammerAbilityFeedback.receive(payload); }
    public static void receive(SeismicScanPayload payload) { SeismicScanEffects.receive(payload); }

    public static void init(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent event) -> HammerKey.registerAll(event::register));
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(HammerRegistry.THROWN_ITEM.get(), ThrownItemRenderer::new));
        bus.addListener((RegisterGuiLayersEvent event) -> event.registerBelowAll(
                ResourceLocation.fromNamespaceAndPath("hammer", "ore_echoes"), SeismicScanEffects::drawMarkers));
    }
}
