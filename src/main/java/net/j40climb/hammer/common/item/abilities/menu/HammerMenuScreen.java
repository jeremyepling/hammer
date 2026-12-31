package net.j40climb.hammer.common.item.abilities.menu;

import static net.j40climb.hammer.common.item.hammer.HammerItem.isHammer;
import static net.j40climb.hammer.common.item.hammer.HammerItem.matchesIgnoringCharge;

import net.j40climb.hammer.common.item.hammer.HammerStage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.j40climb.hammer.common.item.abilities.data.HammerAction;
import net.j40climb.hammer.common.item.abilities.data.MiningModeData;
import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.hammer.common.item.abilities.data.MiningSpeed;
import net.j40climb.hammer.common.item.hammer.HammerEnchantments;
import net.j40climb.hammer.common.item.abilities.networking.SelectHammerActionPayload;
import net.j40climb.hammer.common.item.abilities.networking.SelectMiningModePayload;
import net.j40climb.hammer.common.item.abilities.networking.UpdateToolConfigPayload;
import net.j40climb.hammer.internal.toolkit.radial.RadialSelection;
import net.j40climb.hammer.internal.toolkit.radial.RadialWheel;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
//? if >=26.1 {
import net.minecraft.client.input.KeyEvent;
//?}
import net.j40climb.hammer.client.KeyInputEvents;
import net.j40climb.hammer.setup.ClientSetup;
import net.j40climb.hammer.setup.HammerKey;
//? if >=26.1 {
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?} else {
/*import com.mojang.blaze3d.platform.InputConstants;
*///?}

public final class HammerMenuScreen extends Screen {
    private static final String MENU = "gui.hammer.hammer_menu.";
    private static final String CONFIG = "gui.hammer.tool_config.";

    private static final List<MiningShape> SHAPES = List.of(
            MiningShape.SINGLE, MiningShape.FLAT_3X3, MiningShape.FLAT_5X5, MiningShape.FLAT_7X7,
            MiningShape.WALKABLE_TUNNEL, MiningShape.LARGE_TUNNEL, MiningShape.BORE,
            MiningShape.SHAPELESS, MiningShape.TUNNEL_UP, MiningShape.TUNNEL_DOWN);

    private final int slot;
    private final ItemStack tool;
    private final List<ItemStack> expectedTools = new ArrayList<>();
    private final HammerStage stage;
    private final List<RadialButton> leftWheel = new ArrayList<>();
    private final List<RadialButton> rightWheel = new ArrayList<>();
    private final Map<RadialButton, Component> details = new HashMap<>();
    private final Map<RadialButton, Component> hints = new HashMap<>();
    private final EnumMap<MiningShape, RadialButton> shapeButtons = new EnumMap<>(MiningShape.class);
    private final EnumMap<HammerAction, RadialButton> actionButtons = new EnumMap<>(HammerAction.class);
    private MiningModeData mining;
    private HammerAction action;
    private ToolConfig config;
    private final RadialSelection selection = new RadialSelection();
    private boolean settingsOpen;
    private RadialWheel leftRing, rightRing;
    private Button rightHub;
    private boolean keyboardNavigation;
    private boolean favoriteKeyDown;
    private double pointerX, pointerY;

    public HammerMenuScreen(int slot, ItemStack stack) {
        super(Component.translatable("item.hammer.hammer"));
        this.slot = slot;
        tool = stack.copy();
        expectedTools.add(tool);
        stage = HammerStage.of(stack);
        mining = stack.has(HammerRegistry.MULTI_BLOCK_MINING.get()) ? MiningModeData.effective(stack) : null;
        action = stack.get(HammerRegistry.HAMMER_ACTION.get());
        config = stack.get(HammerRegistry.TOOL_CONFIG.get());
        if (config != null) config = HammerEnchantments.current(stack);
        settingsOpen = action == null && config != null;
    }

    @Override
    protected void init() {
        int outer = RadialWheel.fitRadius((width - 24) / 2, height - 90);
        leftRing = new RadialWheel(width / 2 - outer - 5, height / 2 - 5, outer);
        rightRing = new RadialWheel(width / 2 + outer + 5, height / 2 - 5, outer);
        leftWheel.clear();
        rightWheel.clear();
        shapeButtons.clear();
        actionButtons.clear();
        details.clear();
        hints.clear();

        for (var shape : SHAPES) {
            var slice = wedge(leftWheel, SHAPES.size(), shortShape(shape), null, shapeIcon(shape),
                    ignored -> chooseShape(shape), () -> favorite(shape));
            slice.active = mining != null && stage.allows(shape);
            slice.setSelected(mining != null && shape == mining.shape());
            slice.setFavorite(mining != null && mining.isFavorite(shape));
            shapeButtons.put(shape, slice);
            details.put(slice, Component.translatable("mining_shape.hammer." + shape.getSerializedName()));
            if (!stage.allows(shape)) hints.put(slice, requires(HammerStage.required(shape)));
        }
        addRenderableWidget(new HubButton(leftRing, CommonComponents.GUI_DONE, ignored -> onClose()));
        if (settingsOpen) {
            var earned = HammerEnchantments.unlocks(tool);
            var drops = setting("enchantment", WheelIcon.ENCHANTMENT, () -> config.fortune()
                    ? "enchantment.fortune." + earned.fortune()
                    : config.silkTouch() ? "enchantment.silk_touch" : "enchantment.normal", earned::nextDrops);
            drops.active = earned.fortune() > 0 || earned.silk();
            if (earned.fortune() == 0 || !earned.silk()) {
                details.put(drops, label(!drops.active ? "drops_locked" : earned.silk() ? "fortune_locked" : "silk_locked"));
                hints.put(drops, label("enchant_hint"));
            }
            var speed = setting("mining_speed", WheelIcon.MINING_SPEED, () -> config.miningSpeed() == MiningSpeed.EFFICIENCY
                    ? "speed.efficiency." + earned.efficiency() : "speed." + config.miningSpeed().getSerializedName(), earned::nextSpeed);
            speed.active = earned.efficiency() > 0;
            if (!earned.allowsSpeed(MiningSpeed.INSTABREAK)) details.put(speed, label("speed_locked"));
            if (!speed.active) hints.put(speed, label("efficiency_locked"));
            var vein = setting("vein_matching", WheelIcon.VEIN_MATCHING, () -> config.exactVein() ? "vein.exact" : "vein.same_ore",
                    ToolConfig::withToggledVeinMatching);
            if (stage == HammerStage.FORGED) {
                vein.active = false;
                details.put(vein, requires(HammerStage.RESONANT));
            }
            setting("tunnel_lighting", WheelIcon.TUNNEL_LIGHTING, () -> config.tunnelLighting() ? "lighting.on" : "lighting.off",
                    ToolConfig::withToggledTunnelLighting);
        } else {
            for (var choice : HammerAction.values()) {
                var slice = wedge(rightWheel, HammerAction.values().length, shortAction(choice), null, actionIcon(choice),
                        ignored -> chooseAction(choice), null);
                slice.active = action != null && choice.availableOn(tool);
                slice.setSelected(choice == action);
                actionButtons.put(choice, slice);
                details.put(slice, choice.label());
                if (!stage.allows(choice)) hints.put(slice, requires(HammerStage.required(choice)));
                if (choice == HammerAction.THROW && isHammer(tool)) {
                    hints.put(slice, label(stage == HammerStage.FORGED ? "throw_locked" : "charged_throw"));
                }
            }
        }
        rightHub = addRenderableWidget(new HubButton(rightRing, settingsOpen ? CommonComponents.GUI_BACK : label("settings"),
                ignored -> toggleSettings()));
        rightHub.active = config != null && (!settingsOpen || action != null);
    }

    private void toggleSettings() {
        settingsOpen = !settingsOpen;
        rebuildWidgets();
        if (keyboardNavigation) setFocused(rightWheel.getFirst());
    }

    private RadialButton wedge(List<RadialButton> wheel, int count, Component label, Component caption, WheelIcon icon,
                               Button.OnPress select, Runnable alternate) {
        var ring = wheel == leftWheel ? leftRing : rightRing;
        var slice = new RadialButton(ring.wedge(wheel.size(), count), count,
                label, caption, icon, button -> {
                    selection.choseExplicitly();
                    select.onPress(button);
                }, alternate == null ? null : () -> {
                    selection.choseExplicitly();
                    alternate.run();
                });
        wheel.add(addRenderableWidget(slice));
        return slice;
    }

    private void chooseShape(MiningShape shape) {
        if (!stillHoldingTool()) return;
        mining = mining.withShape(shape);
        nextTool().set(HammerRegistry.MULTI_BLOCK_MINING.get(), mining);
        shapeButtons.forEach((candidate, button) -> button.setSelected(candidate == shape));
        ClientSetup.sendToServer(new SelectMiningModePayload(slot, shape, false));
    }

    private void favorite(MiningShape shape) {
        if (!stillHoldingTool()) return;
        mining = mining.toggleFavorite(shape);
        nextTool().set(HammerRegistry.MULTI_BLOCK_MINING.get(), mining);
        shapeButtons.get(shape).setFavorite(mining.isFavorite(shape));
        ClientSetup.sendToServer(new SelectMiningModePayload(slot, shape, true));
    }

    private void chooseAction(HammerAction choice) {
        if (!stillHoldingTool()) return;
        action = choice;
        nextTool().set(HammerRegistry.HAMMER_ACTION.get(), action);
        actionButtons.forEach((candidate, button) -> button.setSelected(candidate == choice));
        ClientSetup.sendToServer(new SelectHammerActionPayload(slot, choice));
    }

    private RadialButton setting(String name, WheelIcon icon, Supplier<String> value, UnaryOperator<ToolConfig> change) {
        return wedge(rightWheel, 4, Component.translatable(CONFIG + value.get()), Component.translatable(CONFIG + name), icon, button -> {
            if (!stillHoldingTool()) return;
            config = change.apply(config);
            HammerEnchantments.select(nextTool(), config);
            button.setMessage(Component.translatable(CONFIG + value.get()));
            ClientSetup.sendToServer(new UpdateToolConfigPayload(slot, config));
        }, null);
    }

    private static WheelIcon shapeIcon(MiningShape shape) {
        return switch (shape) {
            case SINGLE -> WheelIcon.SINGLE;
            case FLAT_3X3 -> WheelIcon.FLAT_3X3;
            case FLAT_5X5 -> WheelIcon.FLAT_5X5;
            case FLAT_7X7 -> WheelIcon.FLAT_7X7;
            case WALKABLE_TUNNEL -> WheelIcon.WALKABLE_TUNNEL;
            case LARGE_TUNNEL -> WheelIcon.LARGE_TUNNEL;
            case BORE -> WheelIcon.BORE;
            case SHAPELESS -> WheelIcon.VEIN;
            case TUNNEL_UP -> WheelIcon.STAIRS_UP;
            case TUNNEL_DOWN -> WheelIcon.STAIRS_DOWN;
        };
    }

    private static WheelIcon actionIcon(HammerAction choice) {
        return switch (choice) {
            case AUTO -> WheelIcon.AUTO;
            case STRIP -> WheelIcon.STRIP;
            case PATH -> WheelIcon.PATH;
            case TILL -> WheelIcon.TILL;
            case THROW -> WheelIcon.THROW;
            case LIGHTNING -> WheelIcon.LIGHTNING;
            case TELEPORT -> WheelIcon.TELEPORT;
            case SCAN -> WheelIcon.SCAN;
        };
    }

    private static Component shortShape(MiningShape shape) {
        return Component.translatable(MENU + "shape." + shape.getSerializedName());
    }

    private static Component shortAction(HammerAction choice) {
        return switch (choice) {
            case TELEPORT, SCAN -> Component.translatable(MENU + choice.getSerializedName());
            default -> choice.label();
        };
    }

    private static Component requires(HammerStage required) {
        var core = required == HammerStage.TEMPEST ? HammerRegistry.TEMPEST_CORE.get() : HammerRegistry.RESONANCE_CORE.get();
        return Component.translatable(MENU + "requires", core.getDefaultInstance().getHoverName());
    }

    private static Component label(String key) {
        return Component.translatable(MENU + key);
    }

    private RadialButton pointedWedge(List<RadialButton> wheel, double x, double y) {
        if (keyboardNavigation) {
            return getFocused() instanceof RadialButton focused && wheel.contains(focused) ? focused : null;
        }
        for (var button : wheel) {
            if (button.contains(x, y)) return button;
        }
        return null;
    }

    @Override
    //? if <26.4 {
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    //?} else {
    /*public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int mouseX = g.mouseX(), mouseY = g.mouseY();
    *///?}
        int leftX = leftRing.cx(), rightX = rightRing.cx(), cy = leftRing.cy(), outer = leftRing.outer();
        int headingY = cy - outer - 25;
        int detailY = cy + outer + 7;
        if (isHammer(tool)) g.centeredText(font, stage.label(), width / 2, headingY - 10, 0xfffafafa);
        g.centeredText(font, label("mining"), leftX, headingY, 0xffffe1aa);
        g.centeredText(font, label(settingsOpen ? "settings" : "abilities"), rightX, headingY, 0xffffe1aa);
        if (mining != null) {
            g.centeredText(font, shortShape(mining.shape()), leftX, headingY + 11, 0xffffd17e);
            var pointed = pointedWedge(leftWheel, mouseX, mouseY);
            if (pointed != null) {
                g.centeredText(font, details.get(pointed), leftX, detailY, 0xfffafafa);
            }
            g.centeredText(font, hints.getOrDefault(pointed, label("favorites_hint")), leftX, detailY + 12, 0xffdedede);
        }
        if (!settingsOpen && action != null) g.centeredText(font, action.label(), rightX, headingY + 11, 0xffffd17e);
        var pointed = pointedWedge(rightWheel, mouseX, mouseY);
        var release = Component.translatable(MENU + (selection.consumed() ? "close_hint" : "release_hint"),
                HammerKey.CYCLE_MINING_MODE.mapping().getTranslatedKeyMessage());
        g.centeredText(font, hints.getOrDefault(pointed, release), rightX, detailY + 12, 0xffdedede);
        Component detail = details.get(pointed);
        if (detail == null && !settingsOpen && isHammer(tool)) {
            detail = label(stage == HammerStage.TEMPEST ? "slam" : "slam_locked");
        }
        if (detail != null) g.centeredText(font, detail, rightX, detailY, 0xfffafafa);
    }

    private final class HubButton extends Button {
        private final RadialWheel ring;

        HubButton(RadialWheel ring, Component label, OnPress press) {
            super(ring.cx() - ring.inner(), ring.cy() - ring.inner(), 2 * ring.inner(), 2 * ring.inner(),
                    label, press, DEFAULT_NARRATION);
            this.ring = ring;
        }

        @Override
        public boolean isMouseOver(double x, double y) {
            return ring.containsHub(x, y);
        }

        //? if <26.1 {
        /*@Override
        protected boolean clicked(double x, double y) {
            return active && visible && isMouseOver(x, y);
        }
        *///?}

        @Override
        //? if <26.4 {
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        //?} else {
        /*protected void extractContents(GuiGraphicsExtractor g) {
            int mouseX = g.mouseX(), mouseY = g.mouseY();
        *///?}
            int centerX = ring.cx(), cy = ring.cy(), radius = ring.inner() - 2;
            boolean highlighted = isMouseOver(mouseX, mouseY) || isFocused();
            RadialButton.drawHub(g, centerX, cy, radius, highlighted ? 0xff404040 : 0xff232323,
                    highlighted ? 0xffd0d0d0 : 0xff797979);
            int size = WheelContent.iconSize(ring.outer());
            int textWidth = font.width(getMessage());
            // Leave room for the circular rim below the icon. The button retains its narration.
            boolean showLabel = textWidth <= 2 * radius - 12;
            WheelContent.push(g, centerX, cy - size / 2 - (showLabel ? 6 : 0), size / 16f);
            if (ring == rightRing) {
                (settingsOpen ? WheelIcon.BACK : WheelIcon.SETTINGS).draw(g, -8, 0);
            } else if (isHammer(tool)) {
                WheelIcon hammer = switch (stage) {
                    case FORGED -> WheelIcon.FORGED;
                    case RESONANT -> WheelIcon.RESONANT;
                    case TEMPEST -> WheelIcon.TEMPEST;
                };
                hammer.draw(g, -8, 0);
            } else {
                g.item(tool, -8, 0);
            }
            WheelContent.pop(g);
            if (!showLabel) return;
            float scale = ring.outer() >= 120 && textWidth * 1.25f <= 2 * radius - 12 ? 1.25f : 1;
            WheelContent.push(g, centerX, cy + size / 2 - 3, scale);
            g.centeredText(font, getMessage(), 0, 0, 0xfffafafa);
            WheelContent.pop(g);
        }
    }

    public void releaseAt(double x, double y) {
        if (stillHoldingTool()) selection.release(children(), x, y);
        onClose();
    }

    @Override
    public void mouseMoved(double x, double y) {
        keyboardNavigation = false;
        pointerX = x;
        pointerY = y;
        super.mouseMoved(x, y);
    }

    @Override
    //? if >=26.1 {
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (HammerKey.CYCLE_MINING_MODE.mapping().matchesMouse(event)) return true;
        mouseMoved(event.x(), event.y());
        boolean handled = super.mouseClicked(event, doubleClick);
    //?} else {
    /*public boolean mouseClicked(double x, double y, int button) {
        if (HammerKey.CYCLE_MINING_MODE.mapping().matchesMouse(button)) return true;
        mouseMoved(x, y);
        boolean handled = super.mouseClicked(x, y, button);
    *///?}
        // A navigation click may have replaced the widget that just handled it.
        if (getFocused() != null && !children().contains(getFocused())) clearFocus();
        return handled;
    }

    @Override
    //? if >=26.1 {
    public boolean mouseReleased(MouseButtonEvent event) {
        if (HammerKey.CYCLE_MINING_MODE.mapping().matchesMouse(event)) {
            KeyInputEvents.releaseMenuHold(minecraft, event.x(), event.y());
    //?} else {
    /*public boolean mouseReleased(double x, double y, int button) {
        if (HammerKey.CYCLE_MINING_MODE.mapping().matchesMouse(button)) {
            KeyInputEvents.releaseMenuHold(minecraft, x, y);
    *///?}
            return true;
        }
        //? if >=26.1 {
        return super.mouseReleased(event);
        //?} else {
        /*return super.mouseReleased(x, y, button);
        *///?}
    }

    @Override
    //? if >=26.1 {
    public boolean keyPressed(KeyEvent event) {
    //?} else {
    /*public boolean keyPressed(int key, int scancode, int modifiers) {
    *///?}
        // A repeat of the held control must never activate a focused widget, even when remapped to Enter or F.
        //? if >=26.1 {
        if (HammerKey.CYCLE_MINING_MODE.mapping().matches(event)) return true;
        switch (event.key()) {
        //?} else {
        /*if (HammerKey.CYCLE_MINING_MODE.mapping().matches(key, scancode)) return true;
        switch (key) {
        *///?}
            //? if <26.3 {
            case GLFW.GLFW_KEY_BACKSPACE -> {
            //?} else {
            /*case InputConstants.KEY_BACKSPACE -> {
            *///?}
                if (settingsOpen && action != null) toggleSettings();
                else onClose();
                return true;
            }
            //? if <26.3 {
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_UP -> {
            //?} else {
            /*case InputConstants.KEY_RIGHT, InputConstants.KEY_DOWN, InputConstants.KEY_LEFT, InputConstants.KEY_UP -> {
            *///?}
                keyboardNavigation = true;
                //? if <26.3 {
                //? if >=26.1 {
                int step = event.key() == GLFW.GLFW_KEY_RIGHT || event.key() == GLFW.GLFW_KEY_DOWN ? 1 : -1;
                //?} else {
                /*int step = key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_DOWN ? 1 : -1;
                *///?}
                //?} else {
                /*int step = event.key() == InputConstants.KEY_RIGHT || event.key() == InputConstants.KEY_DOWN ? 1 : -1;
                *///?}
                var wedges = getFocused() == rightHub || rightWheel.contains(getFocused()) ? rightWheel : leftWheel;
                int index = wedges.indexOf(getFocused());
                if (index < 0 && step < 0) index = 0;
                for (int i = 0; i < wedges.size(); i++) {
                    index = Math.floorMod(index + step, wedges.size());
                    if (wedges.get(index).active) {
                        setFocused(wedges.get(index));
                        break;
                    }
                }
                return true;
            }
            //? if <26.3 {
            case GLFW.GLFW_KEY_F -> {
            //?} else {
            /*case InputConstants.KEY_F -> {
            *///?}
                if (mining == null) break;
                if (favoriteKeyDown) return true;
                favoriteKeyDown = true;
                var shape = pointedWedge(leftWheel, pointerX, pointerY);
                if (shape != null) return shape.toggleFavorite();
                return getFocused() instanceof RadialButton button && button.toggleFavorite();
            }
            //? if <26.3 {
            case GLFW.GLFW_KEY_TAB -> keyboardNavigation = true;
            //?} else {
            /*case InputConstants.KEY_TAB -> keyboardNavigation = true;
            *///?}
        }
        //? if >=26.1 {
        return super.keyPressed(event);
        //?} else {
        /*return super.keyPressed(key, scancode, modifiers);
        *///?}
    }

    @Override
    //? if >=26.1 {
    public boolean keyReleased(KeyEvent event) {
        if (HammerKey.CYCLE_MINING_MODE.mapping().matches(event)) {
    //?} else {
    /*public boolean keyReleased(int key, int scancode, int modifiers) {
        if (HammerKey.CYCLE_MINING_MODE.mapping().matches(key, scancode)) {
    *///?}
            KeyInputEvents.releaseMenuHold(minecraft);
            return true;
        }
        //? if <26.3 {
        //? if >=26.1 {
        if (event.key() == GLFW.GLFW_KEY_F) favoriteKeyDown = false;
        //?} else {
        /*if (key == GLFW.GLFW_KEY_F) favoriteKeyDown = false;
        *///?}
        //?} else {
        /*if (event.key() == InputConstants.KEY_F) favoriteKeyDown = false;
        *///?}
        //? if >=26.1 {
        return super.keyReleased(event);
        //?} else {
        /*return super.keyReleased(key, scancode, modifiers);
        *///?}
    }

    // Inventory synchronization replaces the client stack even for our own clicks. Accept those
    // intermediate results in order, plus charge regeneration, without accepting a different tool.
    private ItemStack nextTool() {
        var next = expectedTools.getLast().copy();
        expectedTools.add(next);
        return next;
    }

    private boolean stillHoldingTool() {
        if (minecraft.player == null || minecraft.player.getInventory().getSelectedSlot() != slot) return false;
        var held = minecraft.player.getMainHandItem();
        for (int i = expectedTools.size() - 1; i >= 0; i--) {
            if (matchesIgnoringCharge(expectedTools.get(i), held)) {
                if (i > 0) expectedTools.subList(0, i).clear();
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        if (!stillHoldingTool()) onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
