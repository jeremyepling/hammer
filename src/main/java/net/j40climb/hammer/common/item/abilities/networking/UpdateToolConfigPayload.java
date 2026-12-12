package net.j40climb.hammer.common.item.abilities.networking;

import io.netty.buffer.ByteBuf;
import net.j40climb.hammer.HammerMod;
import net.j40climb.hammer.common.item.abilities.HammerAuthorization;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.hammer.common.item.hammer.HammerEnchantments;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Network packet to update tool configuration.
 * Sent from client to server when the player changes config settings.
 * Works with any item that has the TOOL_CONFIG data component.
 */
public record UpdateToolConfigPayload(int slot, ToolConfig config) implements CustomPacketPayload {

    public static final Type<UpdateToolConfigPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(HammerMod.MOD_ID, "update_tool_config")
    );

    public static final StreamCodec<ByteBuf, UpdateToolConfigPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, UpdateToolConfigPayload::slot,
            ToolConfig.STREAM_CODEC,
            UpdateToolConfigPayload::config,
            UpdateToolConfigPayload::new
    );

    public static void onServerReceived(final UpdateToolConfigPayload data, final ServerPlayer player) {
        if (HammerAuthorization.canConfigure(player, data.slot)) {
            applyToHeldItem(player, data.config);
        }
    }

    public static void applyToHeldItem(Player player, ToolConfig config) {
        ItemStack stack = player.getMainHandItem();
        HammerEnchantments.select(stack, config);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
