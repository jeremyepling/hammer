package net.j40climb.hammer.playtest;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.menu.HammerMenuScreen;
import net.j40climb.hammer.common.item.hammer.HammerItem;
import net.j40climb.hammer.setup.ClientSetup;
import net.j40climb.hammer.setup.HammerKey;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
//? if >=26.1 {
import net.minecraft.client.multiplayer.chat.GuiMessage;
//?} else {
/*import net.minecraft.client.GuiMessage;
*///?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
//? if neoforge {
import net.neoforged.fml.ModList;
//?} else {
/*import net.fabricmc.loader.api.FabricLoader;
*///?}

/** Exercise both installed mods through the same key, without linking against Block & Brush. */
final class SharedWheelsPlaytest {
    private static final Identifier MALLET = Identifier.fromNamespaceAndPath("block_and_brush", "mallet");
    private static final String OUTLINE = "line"; // Block & Brush's server ID for a fresh Mallet's Outline mode.
    private static final String ROOF_CONFIRMATION = "mallet · roof";
    //? if <26.3 {
    private static final InputConstants.Key C = InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_C);
    //?} else {
    /*private static final InputConstants.Key C = InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_C);
    *///?}

    static void steps(Playtest t) {
        t.client("Identify the loaded mods before using either tool", mc -> {
            //? if neoforge {
            var mods = ModList.get();
            for (String id : new String[]{"minecraft", "neoforge", "hammer", "block_and_brush", "florafauna", "frenchies"}) {
                if (!mods.isLoaded(id) && (id.equals("florafauna") || id.equals("frenchies"))) continue;
                var version = mods.getModContainerById(id).orElseThrow().getModInfo().getVersion();
                com.mojang.logging.LogUtils.getLogger().info("PLAYTEST_PROVIDER {} {}", id, version);
            }
            //?} else {
            /*var mods = FabricLoader.getInstance();
            for (String id : new String[]{"minecraft", "fabricloader", "hammer", "block_and_brush", "florafauna", "frenchies"}) {
                if (!mods.isModLoaded(id) && (id.equals("florafauna") || id.equals("frenchies"))) continue;
                var version = mods.getModContainer(id).orElseThrow().getMetadata().getVersion();
                com.mojang.logging.LogUtils.getLogger().info("PLAYTEST_PROVIDER {} {}", id, version.getFriendlyString());
            }
            *///?}
        });
        t.server("Equip the Tempest Hammer in the test plot", HammerPlaytest::prepare);
        t.client("Select the first hotbar slot", mc -> mc.player.getInventory().setSelectedSlot(0));
        t.awaitClient("Receive the Hammer in Single mode", mc -> HammerItem.isHammer(mc.player.getMainHandItem())
                && mc.player.getMainHandItem().get(HammerRegistry.MULTI_BLOCK_MINING.get()).shape() == MiningShape.SINGLE);
        holdC(t, "Hammer");
        t.awaitClient("Show the Hammer wheels", mc -> Playtest.screen(mc) instanceof HammerMenuScreen);
        t.client("Click Walkable", mc -> HammerRadialPlaytest.select(mc, "shape.walkable_tunnel"));
        t.awaitServer("Apply Walkable to the held Hammer", p ->
                p.getMainHandItem().get(HammerRegistry.MULTI_BLOCK_MINING.get()).shape() == MiningShape.WALKABLE_TUNNEL);
        t.screenshot("shared-wheels-hammer");
        releaseC(t, "Hammer");

        holdC(t, "Hammer");
        t.awaitClient("Reopen the Hammer wheels before swapping tools", mc -> Playtest.screen(mc) instanceof HammerMenuScreen);
        t.client("Keep C down across the swap without a new press", mc -> KeyMapping.set(C, true));
        ItemStack[] parked = {ItemStack.EMPTY};
        t.server("Park the Hammer and equip the Block & Brush Mallet in the same slot", p -> {
            var mallet = BuiltInRegistries.ITEM.getOptional(MALLET)
                    .orElseThrow(() -> new AssertionError("Block & Brush did not register " + MALLET));
            Playtest.require(p.getMainHandItem().get(HammerRegistry.MULTI_BLOCK_MINING.get()).shape() == MiningShape.WALKABLE_TUNNEL,
                    "Hammer lost Walkable mode before swapping tools");
            parked[0] = p.getMainHandItem().copy();
            p.getInventory().setItem(1, p.getMainHandItem());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(mallet));
            p.inventoryMenu.broadcastChanges();
            checkTools(p, parked[0], OUTLINE);
        });
        t.awaitClient("Receive the Mallet", mc ->
                MALLET.equals(BuiltInRegistries.ITEM.getKey(mc.player.getMainHandItem().getItem())));
        HammerRadialPlaytest.releaseCanceledHold(t, C);
        t.server("The old Hammer hold must leave the Mallet in Outline mode", p -> checkTools(p, parked[0], OUTLINE));
        t.client("No Roof confirmation before fresh input", mc ->
                Playtest.require(!roofConfirmed(mc), "Roof was selected by the previous gesture"));
        holdC(t, "Mallet");
        t.awaitClient("Show the Mallet wheel", mc -> Playtest.screen(mc) != null
                && Playtest.screen(mc).getTitle().equals(mc.player.getMainHandItem().getHoverName()));
        t.client("Click Roof", mc -> HammerPlaytest.click(mc,
                HammerPlaytest.button(mc, Component.translatable("wheel.block_and_brush.roof"))));
        t.awaitClient("See the server's Roof confirmation only in the action bar", SharedWheelsPlaytest::roofConfirmed);
        t.screenshot("shared-wheels-mallet");
        releaseC(t, "Mallet");
        t.server("Only the fresh Mallet gesture selected Roof", p -> checkTools(p, parked[0], "roof"));
    }

    private static void checkTools(ServerPlayer player, ItemStack hammer, String expectedMode) {
        var inventory = player.getInventory();
        var held = player.getMainHandItem();
        Playtest.require(inventory.getSelectedSlot() == 0 && MALLET.equals(BuiltInRegistries.ITEM.getKey(held.getItem()))
                && ItemStack.matches(held, new ItemStack(held.getItem())) && inventory.countItem(held.getItem()) == 1
                && inventory.countItem(hammer.getItem()) == 1 && ItemStack.matches(hammer, inventory.getItem(1)),
                "Changed hotbar slot, Mallet, parked Hammer or charge");
        try {
            // Block & Brush keeps this choice per player, outside the Mallet stack.
            var mode = held.getItem().getClass().getDeclaredMethod("mode", ServerPlayer.class);
            mode.setAccessible(true);
            var actual = mode.invoke(held.getItem(), player);
            Playtest.require(expectedMode.equals(actual), "Expected Mallet " + expectedMode + ", got " + actual);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Could not inspect Block & Brush's server mode", e);
        }
    }

    private static void holdC(Playtest t, String tool) {
        t.client("Hold default C with the " + tool, mc -> {
            Playtest.require(Playtest.screen(mc) == null, "Unexpected screen before pressing C");
            KeyMapping.set(C, true);
            KeyMapping.click(C);
            if ("Hammer".equals(tool)) {
                var mapping = HammerKey.CYCLE_MINING_MODE.mapping();
                Playtest.require(C.equals(ClientSetup.boundKey(mapping)), "Hammer is not bound to default C");
                // Opening the wheel clears key state, so inspect dispatch before the next tick.
                if (!mapping.isDown()) {
                    String details = "";
                    //? if <26.1 {
                    /*details = "; C mappings: " + java.util.Arrays.stream(mc.options.keyMappings)
                            .filter(key -> C.equals(ClientSetup.boundKey(key)))
                            .map(key -> key.getName() + "=" + key.isDown()).toList();
                    *///?}
                    throw new AssertionError("C press did not reach the held Hammer's mining mode mapping" + details);
                }
            }
        });
    }

    private static void releaseC(Playtest t, String tool) {
        long[] released = {0};
        t.client("Release C to close the " + tool + " wheel", mc -> {
            Playtest.require(Playtest.screen(mc) != null, tool + " wheel closed before release");
            KeyMapping.set(C, false);
            HammerPlaytest.releaseWheel(mc, C);
            released[0] = System.nanoTime();
        });
        t.awaitClient("Keep both menus closed after releasing C with the " + tool, mc -> {
            Playtest.require(Playtest.screen(mc) == null, "A wheel reopened after releasing C");
            return System.nanoTime() - released[0] >= 500_000_000L;
        });
    }

    private static boolean roofConfirmed(Minecraft mc) {
        try {
            var field = ChatComponent.class.getDeclaredField("allMessages");
            field.setAccessible(true);
            //? if <26.3 {
            var hud = mc.gui;
            //?} else {
            /*var hud = mc.gui.hud;
            *///?}
            @SuppressWarnings("unchecked")
            var messages = (List<GuiMessage>) field.get(hud.getChat());
            Playtest.require(messages.stream().noneMatch(message -> ROOF_CONFIRMATION.equals(message.content().getString())),
                    "Block & Brush sent the Roof confirmation to chat");
            var text = hud.getClass().getDeclaredField("overlayMessageString");
            var time = hud.getClass().getDeclaredField("overlayMessageTime");
            text.setAccessible(true);
            time.setAccessible(true);
            var message = (Component) text.get(hud);
            return message != null && time.getInt(hud) > 0 && ROOF_CONFIRMATION.equals(message.getString());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Could not inspect Block & Brush's mode confirmation", e);
        }
    }
}
