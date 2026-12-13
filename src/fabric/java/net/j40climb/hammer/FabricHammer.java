package net.j40climb.hammer;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
//? if >=26.1 {
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
//?} else {
/*import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
*///?}
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.j40climb.hammer.common.HammerCommands;
import net.j40climb.hammer.common.item.abilities.FabricHammerEvents;
import net.j40climb.hammer.common.item.abilities.networking.HammerPackets;
import net.j40climb.hammer.common.item.hammer.HammerStage;
import net.j40climb.hammer.setup.HammerCreativeItems;
import net.j40climb.hammer.setup.HammerRegistry;
import net.j40climb.hammer.test.FabricHammerGameTests;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;

import java.util.function.BiConsumer;

public final class FabricHammer implements ModInitializer {
    @Override
    public void onInitialize() {
        HammerRegistry.initialize();
        FabricHammerEvents.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> HammerCommands.register(dispatcher));
        //? if >=26.1 {
        var tab = FabricCreativeModeTab.builder();
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(output -> HammerCreativeItems.acceptHammers(output::accept));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> HammerCreativeItems.acceptCores(output::accept));
        //?} else {
        /*var tab = FabricItemGroup.builder();
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(output -> HammerCreativeItems.acceptHammers(output::accept));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> HammerCreativeItems.acceptCores(output::accept));
        *///?}
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(HammerMod.MOD_ID, "hammer_items_tab"),
                tab.title(Component.translatable("itemGroup.hammer.hammer_items_tab"))
                        .icon(HammerStage.FORGED::createStack)
                        .displayItems((parameters, output) -> HammerCreativeItems.acceptAll(output::accept))
                        .build());
        if (System.getProperty("fabric-api.gametest") != null) FabricHammerGameTests.initialize();
        HammerPackets.register(new HammerPackets.Registrar() {
            @Override
            public <T extends CustomPacketPayload> void clientbound(Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
                PayloadTypeRegistry.clientboundPlay().register(type, codec);
            }

            @Override
            public <T extends CustomPacketPayload> void serverbound(String version, Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                     BiConsumer<T, ServerPlayer> handler) {
                PayloadTypeRegistry.serverboundPlay().register(type, codec);
                ServerPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> handler.accept(payload, ctx.player()));
            }
        });
    }
}
