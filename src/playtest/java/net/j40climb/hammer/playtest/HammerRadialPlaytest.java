package net.j40climb.hammer.playtest;

import static net.j40climb.hammer.common.item.hammer.HammerItem.isHammer;

import net.j40climb.hammer.common.item.abilities.data.HammerAction;
import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.data.MiningSpeed;
import net.j40climb.hammer.common.item.abilities.menu.HammerMenuScreen;
import net.j40climb.hammer.client.KeyInputEvents;
import net.j40climb.hammer.setup.ClientSetup;
import net.j40climb.hammer.setup.HammerKey;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
//? if >=26.1 {
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
//?}
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?}

final class HammerRadialPlaytest {
    private static final String MENU = "gui.hammer.hammer_menu.";

    static void steps(Playtest t) {
        t.server("Equip a Tempest Hammer with Efficiency V in the test plot", HammerPlaytest::prepare);
        t.awaitClient("Receive the Hammer", mc -> isHammer(mc.player.getMainHandItem()));
        replaceWhileOpen(t);
        HammerPlaytest.openMenu(t);
        t.client("Verify ten mining choices on the left and eight abilities on the right", HammerRadialPlaytest::checkBothWheels);
        t.client("Releasing the default C key leaves the remapped V hold active", mc -> {
            var mapped = ClientSetup.boundKey(HammerKey.CYCLE_MINING_MODE.mapping());
            Playtest.require(mapped.equals(InputConstants.getKey("key.keyboard.v")), "Test wheel is not remapped to V");
            //? if >=26.1 {
            Playtest.screen(mc).keyReleased(Playtest.keyEvent(InputConstants.KEY_C));
            //?} else {
            /*Playtest.screen(mc).keyReleased(InputConstants.KEY_C, 0, 0);
            *///?}
            Playtest.require(Playtest.screen(mc) instanceof HammerMenuScreen, "Unbound C closed the wheels");
        });
        t.screenshot("hammer-wheels");
        t.client("Select Walkable with an off-label click in the left wheel", mc -> {
            var wedge = HammerPlaytest.button(mc, shapeLabel(MiningShape.WALKABLE_TUNNEL));
            clickOuterSector(mc, wedge, HammerPlaytest.button(mc, CommonComponents.GUI_DONE));
        });
        t.awaitServer("Apply the left wedge before touching the right wheel", p ->
                p.getMainHandItem().get(HammerRegistry.MULTI_BLOCK_MINING.get()).shape() == MiningShape.WALKABLE_TUNNEL);
        t.client("Select Scan directly on the right wheel", mc -> {
            checkBothWheels(mc);
            HammerPlaytest.click(mc, HammerPlaytest.button(mc, actionLabel(HammerAction.SCAN)));
        });
        t.awaitServer("Keep the selected mining shape while setting the grounded ability", p ->
                p.getMainHandItem().get(HammerRegistry.HAMMER_ACTION.get()) == HammerAction.SCAN
                        && p.getMainHandItem().get(HammerRegistry.MULTI_BLOCK_MINING.get()).shape() == MiningShape.WALKABLE_TUNNEL);
        releaseOver(t, "mining then ability", actionLabel(HammerAction.THROW), MiningShape.WALKABLE_TUNNEL, HammerAction.SCAN);

        HammerPlaytest.openMenu(t);
        t.client("Choose Throw then Large during the same hold", mc -> {
            HammerPlaytest.click(mc, HammerPlaytest.button(mc, actionLabel(HammerAction.THROW)));
            select(mc, "shape.large_tunnel");
        });
        releaseOver(t, "ability then mining", shapeLabel(MiningShape.SINGLE), MiningShape.LARGE_TUNNEL, HammerAction.THROW);

        HammerPlaytest.openMenu(t);
        releaseOver(t, "V release over Bore", shapeLabel(MiningShape.BORE), MiningShape.BORE, HammerAction.THROW);

        HammerPlaytest.openMenu(t);
        t.client("Hover Single before moving out of the wheel", mc -> pointAt(mc, shapeLabel(MiningShape.SINGLE)));
        releaseOver(t, "release in the space between wheels", null, MiningShape.BORE, HammerAction.THROW);

        HammerPlaytest.openMenu(t);
        t.client("Choose only Walkable", mc -> select(mc, "shape.walkable_tunnel"));
        releaseOver(t, "mining only", actionLabel(HammerAction.STRIP), MiningShape.WALKABLE_TUNNEL, HammerAction.THROW);

        HammerPlaytest.openMenu(t);
        releaseOver(t, "V release over Strip", actionLabel(HammerAction.STRIP), MiningShape.WALKABLE_TUNNEL, HammerAction.STRIP);

        HammerPlaytest.openMenu(t);
        t.client("Choose only Scan", mc -> HammerPlaytest.click(mc, HammerPlaytest.button(mc, actionLabel(HammerAction.SCAN))));
        releaseOver(t, "ability only", shapeLabel(MiningShape.SINGLE), MiningShape.WALKABLE_TUNNEL, HammerAction.SCAN);
        HammerPlaytest.openMenu(t);
        t.client("Right-click Walkable to favorite it", mc -> favorite(mc, MiningShape.WALKABLE_TUNNEL));
        t.awaitServer("A secondary click favorites Walkable and preserves the selected mode", p -> {
            var mode = p.getMainHandItem().get(HammerRegistry.MULTI_BLOCK_MINING.get());
            return mode.shape() == MiningShape.WALKABLE_TUNNEL && mode.isFavorite(MiningShape.WALKABLE_TUNNEL);
        });
        releaseOver(t, "right-click favorite", shapeLabel(MiningShape.SINGLE), MiningShape.WALKABLE_TUNNEL, HammerAction.SCAN);

        HammerPlaytest.openMenu(t);
        t.client("Use F to favorite the hovered Large wedge", mc -> {
            pointAt(mc, shapeLabel(MiningShape.LARGE_TUNNEL));
            key(mc, InputConstants.KEY_F);
        });
        t.awaitServer("F favorites Large without switching the selected shape", p -> {
            var mode = p.getMainHandItem().get(HammerRegistry.MULTI_BLOCK_MINING.get());
            return mode.shape() == MiningShape.WALKABLE_TUNNEL && mode.isFavorite(MiningShape.LARGE_TUNNEL);
        });
        releaseOver(t, "F favorite", actionLabel(HammerAction.THROW), MiningShape.WALKABLE_TUNNEL, HammerAction.SCAN);

        HammerPlaytest.openMenu(t);
        t.client("Move keyboard focus to Large and select it with Enter", mc -> {
            Playtest.screen(mc).clearFocus();
            for (int step = 0; step < 5; step++) key(mc, InputConstants.KEY_LEFT);
            key(mc, InputConstants.KEY_RETURN);
        });
        t.awaitServer("Persist Large Tunnel from the keyboard", p ->
                p.getMainHandItem().get(HammerRegistry.MULTI_BLOCK_MINING.get()).shape() == MiningShape.LARGE_TUNNEL);
        t.screenshot("hammer-wheels-selected");
        releaseOver(t, "Enter selection", shapeLabel(MiningShape.SINGLE), MiningShape.LARGE_TUNNEL, HammerAction.SCAN);

        HammerPlaytest.openMenu(t);
        t.client("Open settings from the right hub", mc -> select(mc, "settings"));
        t.screenshot("hammer-wheels-settings");
        t.client("Change the left wheel while Settings stays open", mc -> select(mc, "shape.bore"));
        t.client("Cycle the right wheel's speed setting", mc -> HammerPlaytest.click(mc, HammerPlaytest.button(mc,
                Component.translatable("gui.hammer.tool_config.speed.efficiency.5"))));
        t.awaitServer("Keep Bore, Scan and Instabreak together", p -> {
            var tool = p.getMainHandItem();
            return tool.get(HammerRegistry.TOOL_CONFIG.get()).miningSpeed() == MiningSpeed.INSTABREAK
                    && tool.get(HammerRegistry.HAMMER_ACTION.get()) == HammerAction.SCAN
                    && tool.get(HammerRegistry.MULTI_BLOCK_MINING.get()).shape() == MiningShape.BORE;
        });
        t.client("Backspace restores the eight right-hand abilities", mc -> {
            key(mc, InputConstants.KEY_BACKSPACE);
            checkBothWheels(mc);
        });
        t.client("Resize the disposable client to 1280 by 720 at GUI scale two", mc -> resize(mc, 1280, 720));
        t.awaitClient("Lay out the labeled wheels at 640 by 360", mc -> Playtest.screen(mc) instanceof HammerMenuScreen
                && Playtest.screen(mc).width == 640 && Playtest.screen(mc).height == 360);
        t.client("Keep the labeled choices on their own sides", HammerRadialPlaytest::checkBothWheels);
        t.screenshot("hammer-wheels-wide");
        t.client("Open Settings in the wide layout", mc -> select(mc, "settings"));
        t.client("Verify the Back hub on the right", mc -> Playtest.require(
                HammerPlaytest.button(mc, CommonComponents.GUI_BACK).getX() > Playtest.screen(mc).width / 2,
                "Missing Settings hub on the right"));
        t.screenshot("hammer-wheels-wide-settings");
        t.client("Restore both labeled wheels before narrowing the screen", mc -> {
            key(mc, InputConstants.KEY_BACKSPACE);
            checkBothWheels(mc);
        });
        t.client("Resize the disposable client to 680 by 480 at GUI scale two", mc -> resize(mc, 680, 480));
        t.awaitClient("Lay out both wheels on a narrow screen", mc -> Playtest.screen(mc) instanceof HammerMenuScreen
                && Playtest.screen(mc).width <= 350 && Playtest.screen(mc).height >= 240);
        t.client("Keep all choices on their own side in the narrow layout", HammerRadialPlaytest::checkBothWheels);
        t.screenshot("hammer-wheels-narrow");
        t.client("Select Throw at narrow width", mc -> HammerPlaytest.click(mc, HammerPlaytest.button(mc, actionLabel(HammerAction.THROW))));
        t.awaitServer("Apply Throw from the narrow right wheel", p -> p.getMainHandItem().get(HammerRegistry.HAMMER_ACTION.get()) == HammerAction.THROW);
        releaseOver(t, "narrow layout", shapeLabel(MiningShape.SINGLE), MiningShape.BORE, HammerAction.THROW);

        HammerPlaytest.openMenu(t);
        t.client("Open Settings without choosing a wedge", mc -> select(mc, "settings"));
        releaseOver(t, "V release over the mining speed setting", Component.translatable("gui.hammer.tool_config.speed.instabreak"),
                MiningShape.BORE, HammerAction.THROW);
        t.server("Release cycles the speed setting once to Standard", p ->
                Playtest.require(p.getMainHandItem().get(HammerRegistry.TOOL_CONFIG.get()).miningSpeed() == MiningSpeed.STANDARD,
                        "Settings hub navigation blocked the release selection, or release cycled speed more than once"));

        mouseRelease(t);
    }

    private static void replaceWhileOpen(Playtest t) {
        var key = ClientSetup.boundKey(HammerKey.CYCLE_MINING_MODE.mapping());
        var name = Component.literal("Second Tempest");
        ItemStack[] original = {ItemStack.EMPTY};
        HammerPlaytest.openMenu(t);
        t.client("Hover Bore and keep the remapped key down without a second press", mc -> {
            pointAt(mc, shapeLabel(MiningShape.BORE));
            KeyMapping.set(key, true);
        });
        t.server("Replace a Tempest with another in the same slot while held", p -> {
            original[0] = p.getMainHandItem().copy();
            var replacement = original[0].copy();
            replacement.set(DataComponents.CUSTOM_NAME, name);
            p.getInventory().setItem(1, p.getMainHandItem());
            p.getInventory().setItem(0, replacement);
            p.inventoryMenu.broadcastChanges();
        });
        t.awaitClient("Receive the second Tempest", mc -> name.equals(mc.player.getMainHandItem().get(DataComponents.CUSTOM_NAME)));
        releaseCanceledHold(t, key);
        t.server("Neither Tempest changed on canceled release", p -> {
            var replacement = original[0].copy();
            replacement.set(DataComponents.CUSTOM_NAME, name);
            Playtest.require(p.getInventory().getSelectedSlot() == 0 && p.getInventory().countItem(original[0].getItem()) == 2
                    && ItemStack.matches(original[0], p.getInventory().getItem(1))
                    && ItemStack.matches(replacement, p.getMainHandItem()), "Changed slot, count, charge or tool settings");
        });
    }

    static void releaseCanceledHold(Playtest t, InputConstants.Key key) {
        long[] since = {0};
        t.client("Replacing the held tool closed the wheel before release", mc -> {
            Playtest.require(Playtest.screen(mc) == null, "Old wheel survived replacement");
            since[0] = System.nanoTime();
        });
        t.awaitClient("No new wheel during the original hold", mc -> closed(mc, since[0]));
        t.client("Release the original binding after cancellation", mc -> {
            KeyMapping.set(key, false);
            // The old screen is gone, so deliver the physical edge through the input callback.
            //? if >=26.1 {
            KeyInputEvents.onControlKey(Playtest.keyEvent(key.getValue()), InputConstants.RELEASE);
            //?} else {
            /*KeyInputEvents.onControlKey(key.getValue(), 0, InputConstants.RELEASE);
            *///?}
            since[0] = System.nanoTime();
        });
        t.awaitClient("No late wheel or camera switch on release", mc -> closed(mc, since[0]));
    }

    private static boolean closed(Minecraft mc, long since) {
        Playtest.require(Playtest.screen(mc) == null && mc.player.getInventory().getSelectedSlot() == 0
                && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson(),
                "Old gesture opened a wheel, switched slots or moved the camera");
        return System.nanoTime() - since >= 500_000_000L;
    }

    private static void resize(Minecraft mc, int width, int height) {
        mc.options.guiScale().set(2);
        //? if <26.3 {
        // The playtest guard blocks monitor changes. Resize only this GLFW window in place.
        var window = mc.getWindow();
        GLFW.glfwSetWindowSize(window.handle(), width, height);
        //?} else {
        /*mc.getWindow().setWindowed(width, height);
        *///?}
        mc.resizeGui();
    }

    private static void releaseOver(Playtest t, String gesture, Component hovered, MiningShape shape, HammerAction action) {
        long[] released = {0};
        t.client("Move the pointer and release V for " + gesture, mc -> {
            if (hovered == null) {
                Playtest.pointAt(mc, Playtest.screen(mc).width / 2.0, Playtest.screen(mc).height / 2.0);
            } else {
                pointAt(mc, hovered);
            }
            HammerPlaytest.releaseWheel(mc);
            released[0] = System.nanoTime();
        });
        checkRelease(t, gesture, released, shape, action);
    }

    private static void mouseRelease(Playtest t) {
        var binding = InputConstants.getKey("key.mouse.5");
        t.client("Remap the Hammer wheel to mouse button five", mc -> {
            HammerKey.CYCLE_MINING_MODE.mapping().setKey(binding);
            KeyMapping.resetMapping();
        });
        HammerPlaytest.openMenu(t);
        long[] released = {0};
        t.client("Release the mapped mouse button over Scan without clicking a wedge", mc -> {
            pointAt(mc, shapeLabel(MiningShape.SINGLE));
            var wedge = HammerPlaytest.button(mc, actionLabel(HammerAction.SCAN));
            double x = wedge.getX() + wedge.getWidth() / 2.0;
            double y = wedge.getY() + wedge.getHeight() / 2.0;
            // Give the release its own coordinates to catch a selection from stale mouse motion.
            //? if >=26.1 {
            var release = new MouseButtonEvent(x, y, new MouseButtonInfo(binding.getValue(), 0));
            Playtest.require(Playtest.screen(mc).mouseReleased(release), "Wheel ignored the mapped mouse release");
            //?} else {
            /*Playtest.require(Playtest.screen(mc).mouseReleased(x, y, binding.getValue()), "Wheel ignored the mapped mouse release");
            *///?}
            KeyInputEvents.onControlMouse(binding.getValue(), InputConstants.RELEASE);
            released[0] = System.nanoTime();
        });
        checkRelease(t, "mouse release over Scan", released, MiningShape.BORE, HammerAction.SCAN);
    }

    private static void checkRelease(Playtest t, String gesture, long[] released, MiningShape shape, HammerAction action) {
        t.awaitClient("Keep the wheel closed beyond the tap and hold windows after " + gesture, mc -> {
            Playtest.require(Playtest.screen(mc) == null, "Wheel reopened after " + gesture);
            return System.nanoTime() - released[0] >= 500_000_000L;
        });
        t.server("Verify exactly the intended choices after " + gesture, player -> {
            var tool = player.getMainHandItem();
            var actualShape = tool.get(HammerRegistry.MULTI_BLOCK_MINING.get()).shape();
            var actualAction = tool.get(HammerRegistry.HAMMER_ACTION.get());
            Playtest.require(actualShape == shape && actualAction == action,
                    gesture + " expected " + shape + "/" + action + ", got " + actualShape + "/" + actualAction);
        });
    }

    private static void pointAt(Minecraft mc, Component label) {
        var wedge = HammerPlaytest.button(mc, label);
        Playtest.pointAt(mc, wedge.getX() + wedge.getWidth() / 2.0, wedge.getY() + wedge.getHeight() / 2.0);
    }

    private static void checkBothWheels(Minecraft mc) {
        int middle = Playtest.screen(mc).width / 2;
        for (var shape : MiningShape.values()) {
            var wedge = HammerPlaytest.button(mc, shapeLabel(shape));
            Playtest.require(wedge.getX() >= 0 && wedge.getRight() < middle, "Mining wedge off its side: " + shape);
        }
        for (var action : HammerAction.values()) {
            var wedge = HammerPlaytest.button(mc, actionLabel(action));
            Playtest.require(wedge.getX() > middle && wedge.getRight() <= Playtest.screen(mc).width, "Ability wedge off its side: " + action);
        }
    }

    private static Component shapeLabel(MiningShape shape) {
        return Component.translatable(MENU + "shape." + shape.getSerializedName());
    }

    static Component actionLabel(HammerAction action) {
        return switch (action) {
            case SCAN, TELEPORT -> Component.translatable(MENU + action.getSerializedName());
            default -> action.label();
        };
    }

    static void select(Minecraft mc, String choice) {
        HammerPlaytest.click(mc, HammerPlaytest.button(mc, Component.translatable(MENU + choice)));
    }

    static void favorite(Minecraft mc, MiningShape shape) {
        Button wedge = HammerPlaytest.button(mc, shapeLabel(shape));
        clickAt(mc, wedge.getX() + wedge.getWidth() / 2.0, wedge.getY() + wedge.getHeight() / 2.0, InputConstants.MOUSE_BUTTON_RIGHT);
    }

    private static void clickOuterSector(Minecraft mc, Button wedge, Button center) {
        double cx = center.getX() + center.getWidth() / 2.0;
        double cy = center.getY() + center.getHeight() / 2.0;
        double dx = wedge.getX() + wedge.getWidth() / 2.0 - cx;
        double dy = wedge.getY() + wedge.getHeight() / 2.0 - cy;
        // Probe just beyond the label's rectangular input target along the wedge's radial axis.
        double scale = 1 + Math.min((wedge.getWidth() / 2.0 + 3) / Math.abs(dx),
                (wedge.getHeight() / 2.0 + 3) / Math.abs(dy));
        double x = cx + dx * scale, y = cy + dy * scale;
        Playtest.require(x < wedge.getX() || x >= wedge.getRight() || y < wedge.getY() || y >= wedge.getBottom(),
                "Probe must hit the sector outside its nominal button rectangle");
        clickAt(mc, x, y, InputConstants.MOUSE_BUTTON_LEFT);
    }

    private static void clickAt(Minecraft mc, double x, double y, int button) {
        Playtest.screen(mc).mouseMoved(x, y);
        //? if >=26.1 {
        var click = new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0));
        Playtest.require(Playtest.screen(mc).mouseClicked(click, false), "Ignored radial mouse button " + button);
        Playtest.screen(mc).mouseReleased(click);
        //?} else {
        /*Playtest.require(Playtest.screen(mc).mouseClicked(x, y, button), "Ignored radial mouse button " + button);
        Playtest.screen(mc).mouseReleased(x, y, button);
        *///?}
    }

    private static void key(Minecraft mc, int key) {
        //? if >=26.1 {
        var event = Playtest.keyEvent(key);
        Playtest.require(Playtest.screen(mc).keyPressed(event), "Ignored radial keyboard input " + key);
        Playtest.screen(mc).keyReleased(event);
        //?} else {
        /*Playtest.require(Playtest.screen(mc).keyPressed(key, 0, 0), "Ignored radial keyboard input " + key);
        Playtest.screen(mc).keyReleased(key, 0, 0);
        *///?}
    }
}
