package net.j40climb.hammer.playtest;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.menu.HammerMenuScreen;
import net.j40climb.hammer.common.item.hammer.HammerItem;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Exercise both installed mods through the same key, without linking against Workshop. */
final class SharedWheelsPlaytest {
    private static final Identifier MALLET = Identifier.fromNamespaceAndPath("builders_workshop", "mallet");
    //? if <26.3 {
    private static final InputConstants.Key C = InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_C);
    //?} else {
    /*private static final InputConstants.Key C = InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_C);
    *///?}

    static void steps(Playtest t) {
        t.server("Equip the Tempest Hammer in the test plot", HammerPlaytest::prepare);
        t.client("Select the first hotbar slot", mc -> mc.player.getInventory().setSelectedSlot(0));
        t.awaitClient("Receive the Hammer", mc -> HammerItem.isHammer(mc.player.getMainHandItem()));
        holdC(t, "Hammer");
        t.awaitClient("Show the Hammer wheels", mc -> Playtest.screen(mc) instanceof HammerMenuScreen);
        t.client("Click Walkable", mc -> HammerRadialPlaytest.select(mc, "shape.walkable_tunnel"));
        t.awaitServer("Apply Walkable to the held Hammer", p ->
                p.getMainHandItem().get(HammerRegistry.MULTI_BLOCK_MINING.get()).shape() == MiningShape.WALKABLE_TUNNEL);
        t.screenshot("shared-wheels-hammer");
        releaseC(t, "Hammer");

        t.server("Equip the Workshop Mallet in the same slot", p -> {
            var mallet = BuiltInRegistries.ITEM.getOptional(MALLET)
                    .orElseThrow(() -> new AssertionError("Workshop did not register " + MALLET));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(mallet));
            p.inventoryMenu.broadcastChanges();
        });
        t.awaitClient("Receive the Mallet", mc ->
                MALLET.equals(BuiltInRegistries.ITEM.getKey(mc.player.getMainHandItem().getItem())));
        holdC(t, "Mallet");
        t.awaitClient("Show the Mallet wheel", mc -> Playtest.screen(mc) != null
                && Playtest.screen(mc).getTitle().equals(mc.player.getMainHandItem().getHoverName()));
        t.client("Click Roof", mc -> HammerPlaytest.click(mc,
                HammerPlaytest.button(mc, Component.translatable("wheel.builders_workshop.roof"))));
        t.awaitClient("Receive the server's Roof mode confirmation", SharedWheelsPlaytest::roofConfirmed);
        t.screenshot("shared-wheels-mallet");
        releaseC(t, "Mallet");
    }

    private static void holdC(Playtest t, String tool) {
        t.client("Hold default C with the " + tool, mc -> {
            Playtest.require(Playtest.screen(mc) == null, "Unexpected screen before pressing C");
            KeyMapping.set(C, true);
            KeyMapping.click(C);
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
            var chat = mc.gui.getChat();
            //?} else {
            /*var chat = mc.gui.hud.getChat();
            *///?}
            @SuppressWarnings("unchecked")
            var messages = (List<GuiMessage>) field.get(chat);
            return messages.stream().anyMatch(message -> message.content().getString().equals("mallet · roof"));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Could not inspect Workshop's mode confirmation", e);
        }
    }
}
