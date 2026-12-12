package net.j40climb.florafauna_hammer.common.item.projectile;

//? if <26.1 {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
*///?}
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=26.3 {
/*import net.minecraft.util.Prediction;
*///?}
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Tracks the tool and unclaimed loot through partial inventory inserts, canceled drops and reloads. */
final class ThrownItemRecovery {
    private static final int RETRY_TICKS = 20;
    private final List<ItemStack> minedDrops = new ArrayList<>();
    private boolean toolDelivered;
    private int retryTicks;

    List<ItemStack> minedDrops() {
        return minedDrops;
    }

    boolean toolDelivered() {
        return toolDelivered;
    }

    void tick() {
        if (retryTicks > 0) retryTicks--;
    }

    /** The projectile can be discarded only after both the tool and all of its loot have been accepted. */
    boolean deliver(ServerLevel level, ThrownItemEntity projectile, @Nullable Player player) {
        if (retryTicks > 0) return false;
        retryTicks = RETRY_TICKS;

        if (!toolDelivered) {
            ItemStack tool = projectile.getThrownItem().copy();
            toolDelivered = player != null ? returnToPlayer(level, player, tool) : dropAt(level, projectile.position(), tool);
            if (!toolDelivered) return false;
            projectile.clearThrownItem();
        }

        Vec3 dropPosition = player != null ? player.position() : projectile.position();
        var iterator = minedDrops.iterator();
        while (iterator.hasNext()) {
            // Shrink the saved stack by exactly what the inventory accepted. Offer a copy to drop hooks.
            ItemStack stack = iterator.next();
            if (player != null) insertIntoInventory(player, stack);
            if (!stack.isEmpty() && !dropAt(level, dropPosition, stack.copy())) return false;
            iterator.remove();
        }
        return true;
    }

    private static boolean dropAt(ServerLevel level, Vec3 position, ItemStack stack) {
        ItemEntity drop = new ItemEntity(level, position.x, position.y, position.z, stack);
        drop.setDefaultPickUpDelay();
        return level.addFreshEntity(drop);
    }

    private static void insertIntoInventory(Player player, ItemStack stack) {
        var inventory = player.getInventory();
        while (!stack.isEmpty()) {
            int slot = inventory.getSlotWithRemainingSpace(stack);
            if (slot < 0) slot = inventory.getFreeSlot();
            if (slot < 0) break;
            int space = inventory.getMaxStackSize(stack) - inventory.getItem(slot).getCount();
            int count = Math.min(space, stack.getCount());
            if (count <= 0) break;
            ItemStack portion = stack.copyWithCount(count);
            inventory.add(slot, portion);
            int accepted = count - portion.getCount();
            if (accepted <= 0) break;
            stack.shrink(accepted);
            if (player instanceof ServerPlayer serverPlayer) {
                //? if >=26.1 {
                serverPlayer.connection.send(inventory.createInventoryUpdatePacket(slot));
                //?} else {
                /*serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(-2, 0, slot, inventory.getItem(slot)));
                *///?}
            }
        }
    }

    private static boolean returnToPlayer(ServerLevel level, Player player, ItemStack stack) {
        insertIntoInventory(player, stack);
        if (stack.isEmpty()) return true;

        // The toss hook may cancel, or entity admission may reject the returned entity.
        //? if <26.3 {
        ItemEntity drop = player.drop(stack, false);
        //?} else {
        /*ItemEntity drop = player.drop(stack, false, Prediction.SERVER_ONLY);
        *///?}
        return drop != null && level.getEntity(drop.getId()) == drop;
    }

    //? if >=26.1 {
    void read(ValueInput input) {
        minedDrops.clear();
        input.listOrEmpty("MinedDrops", ItemStack.CODEC).forEach(minedDrops::add);
        toolDelivered = input.getBooleanOr("ToolDelivered", false);
    }
    //?} else {
    /*void read(CompoundTag input, HolderLookup.Provider registries) {
        minedDrops.clear();
        for (Tag savedDrop : input.getList("MinedDrops", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, savedDrop).ifPresent(minedDrops::add);
        }
        toolDelivered = input.getBoolean("ToolDelivered");
    }
    *///?}

    //? if >=26.1 {
    void write(ValueOutput output) {
    //?} else {
    /*void write(CompoundTag output, HolderLookup.Provider registries) {
    *///?}
        if (!minedDrops.isEmpty()) {
            //? if >=26.1 {
            var drops = output.list("MinedDrops", ItemStack.CODEC);
            minedDrops.forEach(drops::add);
            //?} else {
            /*var drops = new ListTag();
            minedDrops.forEach(stack -> drops.add(stack.save(registries)));
            output.put("MinedDrops", drops);
            *///?}
        }
        output.putBoolean("ToolDelivered", toolDelivered);
    }
}
