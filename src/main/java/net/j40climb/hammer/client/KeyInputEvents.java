package net.j40climb.hammer.client;

import static net.j40climb.hammer.common.item.hammer.HammerItem.isHammer;

import net.j40climb.hammer.common.item.abilities.networking.CycleMiningModePayload;
import net.j40climb.hammer.common.item.abilities.networking.ChargedThrowPayload;
import net.j40climb.hammer.common.item.hammer.HammerItem;
import net.j40climb.hammer.internal.toolkit.input.TapHoldGesture;
import net.j40climb.hammer.setup.ClientSetup;
import net.j40climb.hammer.setup.HammerKey;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.client.Minecraft;
import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.menu.HammerMenuScreen;
import net.j40climb.hammer.common.item.abilities.networking.SelectMiningModePayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;

public class KeyInputEvents {

    private static Player throwPlayer;
    private static net.minecraft.world.level.Level throwLevel;
    private static InteractionHand throwHand;
    private static int throwSlot;
    private static boolean waitForUseUp;
    private static boolean waitForThrowUp;

    /** The interaction callback has selected Throw after vanilla and tool interactions. */
    public static void onUseThrow(Player player, InteractionHand hand) {
        if (player != Minecraft.getInstance().player || waitForUseUp) return;
        if (throwHand == null) {
            throwPlayer = player;
            throwLevel = player.level();
            throwSlot = player.getInventory().getSelectedSlot();
            throwHand = hand;
        }
    }

    public static boolean suppressRepeatedUse() {
        return throwHand != null || waitForUseUp;
    }

    public static boolean canUseHammerBinding(Player player) {
        return player != null && (isHammer(player.getMainHandItem())
                || isHammer(player.getOffhandItem()));
    }

    private static boolean hammerBindingDown() {
        var key = HammerKey.USE_HAMMER.mapping();
        return !key.isUnbound() && key.isDown();
    }

    public static boolean hammerBindingDown(Player player) {
        return canUseHammerBinding(player) && hammerBindingDown();
    }

    private static void clearThrow() {
        throwPlayer = null;
        throwLevel = null;
        throwHand = null;
    }

    private static void updateThrow(Minecraft mc) {
        var player = mc.player;
        boolean useDown = mc.options.keyUse.isDown() || hammerBindingDown();
        if (!useDown) waitForUseUp = false;
        //? if <26.3 {
        boolean screenOpen = mc.screen != null;
        //?} else {
        /*boolean screenOpen = mc.gui.screen() != null;
        *///?}
        if (throwHand != null && (player != throwPlayer || player.level() != throwLevel || screenOpen || !player.isAlive() || player.isSpectator()
                || player.getInventory().getSelectedSlot() != throwSlot
                || !isHammer(player.getItemInHand(throwHand)))) {
            if (player != null && mc.getConnection() != null) sendThrowAction(ChargedThrowPayload.CANCEL);
            waitForUseUp = useDown;
            clearThrow();
        }
        if (throwHand != null && !useDown) {
            sendThrowAction(ChargedThrowPayload.RELEASE);
            clearThrow();
        }
    }

    private static void sendThrowAction(int action) {
        ClientSetup.sendToServer(new ChargedThrowPayload(action));
    }

    private static final TapHoldGesture gesture = new TapHoldGesture();
    private static Player gesturePlayer;
    private static int gestureSlot = -1;
    private static ItemStack gestureTool = ItemStack.EMPTY;
    private static boolean waitForRelease;
    private static boolean menuHold;

    // Observe physical edges before another input can arrive in the same tick. Tick polling also
    // supports injected key mappings and fires deadlines while the keyboard is idle.
    //? if >=26.1 {
    public static void onControlKey(net.minecraft.client.input.KeyEvent event, int action) {
        if (HammerKey.CYCLE_MINING_MODE.mapping().matches(event)) controlEdge(action);
    //?} else {
    /*public static void onControlKey(int key, int scancode, int action) {
        if (HammerKey.CYCLE_MINING_MODE.mapping().matches(key, scancode)) controlEdge(action);
    *///?}
    }

    public static void onControlMouse(int button, int action) {
        if (ClientSetup.boundKey(HammerKey.CYCLE_MINING_MODE.mapping()).equals(InputConstants.Type.MOUSE.getOrCreate(button))) controlEdge(action);
    }

    private static void controlEdge(int action) {
        var mc = Minecraft.getInstance();
        if (menuHold && action == InputConstants.RELEASE) {
            releaseMenuHold(mc);
            return;
        }
        // Escape, changing worlds, or another screen may have consumed the old release.
        //? if <26.3 {
        if (menuHold && action == InputConstants.PRESS && mc.screen == null) resetMenuHold();
        //?} else {
        /*if (menuHold && action == InputConstants.PRESS && mc.gui.screen() == null) resetMenuHold();
        *///?}
        updateControl(mc);
    }

    /** Opening a Screen clears KeyMapping.isDown. Its keyboard/mouse release is the authoritative edge. */
    public static void releaseMenuHold(Minecraft mc) {
        var window = mc.getWindow();
        var mouse = mc.mouseHandler;
        //? if >=26.1 {
        releaseMenuHold(mc, mouse.getScaledXPos(window), mouse.getScaledYPos(window));
        //?} else {
        /*releaseMenuHold(mc, mouse.xpos() * window.getGuiScaledWidth() / window.getScreenWidth(),
                mouse.ypos() * window.getGuiScaledHeight() / window.getScreenHeight());
        *///?}
    }

    public static void releaseMenuHold(Minecraft mc, double x, double y) {
        //? if <26.3 {
        if (mc.screen instanceof HammerMenuScreen screen) {
        //?} else {
        /*if (mc.gui.screen() instanceof HammerMenuScreen screen) {
        *///?}
            if (menuHold && mc.player == gesturePlayer) screen.releaseAt(x, y);
            else screen.onClose();
        }
        resetMenuHold();
        var key = HammerKey.CYCLE_MINING_MODE.mapping();
        key.setDown(false);
        while (key.consumeClick()) { } // Discard any repeat queued before the screen grabbed input.
    }

    private static void resetMenuHold() {
        menuHold = false;
        waitForRelease = false;
        gesture.reset();
    }

    public static boolean supportsWheel(ItemStack held) {
        return held.has(HammerRegistry.MULTI_BLOCK_MINING.get()) || held.has(HammerRegistry.HAMMER_ACTION.get())
                || held.has(HammerRegistry.TOOL_CONFIG.get());
    }

    private static void updateControl(Minecraft mc) {
        var key = HammerKey.CYCLE_MINING_MODE.mapping();
        var player = mc.player;
        boolean down = key.isDown();
        int clicks = 0;
        while (key.consumeClick()) clicks++;
        if (menuHold) {
            if (player != gesturePlayer) {
                releaseMenuHold(mc);
                gesturePlayer = player;
            }
            return;
        }

        int slot = player == null ? -1 : player.getInventory().getSelectedSlot();
        var held = player == null ? ItemStack.EMPTY : player.getMainHandItem();
        boolean changed = held != gestureTool && !HammerItem.matchesIgnoringCharge(gestureTool, held);
        gestureTool = held;
        boolean usable = supportsWheel(held);
        //? if <26.3 {
        if (player != gesturePlayer || slot != gestureSlot || changed || mc.screen != null || !usable) {
        //?} else {
        /*if (player != gesturePlayer || slot != gestureSlot || changed || mc.gui.screen() != null || !usable) {
        *///?}
            //? if <26.3 {
            waitForRelease = down && (gesture.isDown() || mc.screen != null || !usable);
            //?} else {
            /*waitForRelease = down && (gesture.isDown() || mc.gui.screen() != null || !usable);
            *///?}
            gesture.reset();
            gesturePlayer = player;
            gestureSlot = slot;
        }
        if (!down) waitForRelease = false;
        //? if <26.3 {
        if (mc.screen != null || !usable || waitForRelease) return;
        //?} else {
        /*if (mc.gui.screen() != null || !usable || waitForRelease) return;
        *///?}

        gesture.update(down, clicks, System.nanoTime() / 1_000_000L, action -> dispatch(mc, action));
    }

    private static void dispatch(Minecraft mc, TapHoldGesture.Action action) {
        switch (action) {
            case TAP -> ClientSetup.sendToServer(CycleMiningModePayload.INSTANCE);
            case DOUBLE_TAP -> ClientSetup.sendToServer(new SelectMiningModePayload(gestureSlot, MiningShape.SINGLE, false));
            case HOLD -> {
                menuHold = true;
                //? if <26.3 {
                mc.setScreen(new HammerMenuScreen(gestureSlot, mc.player.getMainHandItem()));
                //?} else {
                /*mc.gui.setScreen(new HammerMenuScreen(gestureSlot, mc.player.getMainHandItem()));
                *///?}
            }
        }
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        updateControl(mc);
        updateThrow(mc);
    }
}
