package net.j40climb.hammer.playtest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import net.j40climb.hammer.HammerMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
//? if >=26.1 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
//?}
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Drives one real client and its integrated server. Only loaded by the playtest run. */
public final class Playtest {
    //? if >=26.1 {
    static KeyEvent keyEvent(int key) {
        //? if <26.4 {
        return new KeyEvent(key, 0, 0);
        //?} else {
        /*return new KeyEvent(key, 0, 0, false);
        *///?}
    }
    //?}

    private static final Logger LOG = LogUtils.getLogger();
    private static final long TIMEOUT = Duration.ofSeconds(35).toNanos();
    private static Playtest active;
    private final Deque<Step> steps = new ArrayDeque<>();
    private final Path directory;
    private final String scenario;
    private final int phase;
    private long deadline;
    private CompletableFuture<Boolean> pending;
    private boolean finished;
    private Screen lastUpgradePrompt;

    private record Step(String name, Function<Minecraft, CompletableFuture<Boolean>> run) {}

    private Playtest(Path directory, String scenario, int phase) {
        this.directory = directory;
        this.scenario = scenario;
        this.phase = phase;
        awaitClient("Join the copied world", mc -> {
            handleCopyUpgradePrompt(mc);
            if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null || Playtest.screen(mc) != null) return false;
            try {
                Path expected = directory.resolve("saves/playtest").toRealPath();
                verifyCopyDirectory(mc);
                require(mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toRealPath().equals(expected), "Wrong save");
            } catch (IOException e) {
                throw new IllegalStateException("Cannot verify the copied world", e);
            }
            return true;
        });
        // The server ignores interaction packets until the client acknowledges the level load.
        //? if >=26.1 {
        awaitServer("Wait for the server to accept player input", player -> player.connection.hasClientLoaded());
        //?} else {
        /*awaitServer("Wait for the server player", player -> player.isAlive());
        *///?}
        if ("stair-outline".equals(scenario)) HammerStairOutlinePlaytest.steps(this);
        else if ("progression".equals(scenario)) HammerProgressionPlaytest.steps(this, phase);
        else if ("radial".equals(scenario)) HammerRadialPlaytest.steps(this);
        else if ("shared-wheels".equals(scenario)) SharedWheelsPlaytest.steps(this);
        else if ("powers".equals(scenario)) HammerPowerPlaytest.steps(this);
        else if ("throw-input".equals(scenario)) ChargedHammerPlaytest.rightClickSteps(this);
        else HammerPlaytest.steps(this, phase);
        deadline = System.nanoTime() + Duration.ofSeconds(90).toNanos();
    }

    /** Follow vanilla's backup and file migration only for the runner's disposable copy. */
    private void handleCopyUpgradePrompt(Minecraft mc) {
        Screen screen = Playtest.screen(mc);
        if (screen == null || screen == lastUpgradePrompt) return;
        Component label;
        if (screen instanceof BackupConfirmScreen && (screen.getTitle().equals(Component.translatable("selectWorld.backupQuestion.file_fixing_required"))
                || screen.getTitle().equals(Component.translatable("selectWorld.backupQuestion.experimental")))) {
            //? if >=26.1 {
            label = BackupConfirmScreen.BACKUP_AND_JOIN;
            //?} else {
            /*label = Component.translatable("selectWorld.backupJoinConfirmButton");
            *///?}
        } else if (screen instanceof ConfirmScreen && screen.getTitle().equals(Component.translatable("upgradeWorld.done"))) {
            label = CommonComponents.GUI_YES;
        } else {
            return;
        }
        verifyCopyDirectory(mc);
        for (var child : screen.children()) {
            //? if <26.4 {
            if (child instanceof Button button && button.active && button.visible && label.equals(button.getMessage())) {
            //?} else {
            /*if (child instanceof Button button && button.isActive() && label.equals(button.getMessage())) {
            *///?}
                //? if >=26.1 {
                var click = new MouseButtonEvent(button.getX() + button.getWidth() / 2.0,
                        button.getY() + button.getHeight() / 2.0, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
                require(screen.mouseClicked(click, false), "World upgrade button did not accept click");
                //?} else {
                /*require(screen.mouseClicked(button.getX() + button.getWidth() / 2.0,
                        button.getY() + button.getHeight() / 2.0, 0), "World upgrade button did not accept click");
                *///?}
                lastUpgradePrompt = screen;
                return;
            }
        }
    }

    private void verifyCopyDirectory(Minecraft mc) {
        try {
            require(mc.gameDirectory.toPath().toRealPath().equals(directory.toRealPath()), "Wrong game directory");
            require(Files.readString(directory.resolve(".hammer-playtest")).trim().equals(scenario), "Missing test marker");
        } catch (IOException e) {
            throw new IllegalStateException("Cannot verify the copy's game directory", e);
        }
    }

    static void setScreen(Minecraft mc, Screen screen) {
        //? if >=26.3 {
        /*mc.gui.setScreen(screen);*/
        //?} else {
        mc.setScreen(screen);
        //?}
    }

    private static com.mojang.blaze3d.pipeline.RenderTarget mainRenderTarget(Minecraft mc) {
        //? if >=26.3 {
        /*return mc.gameRenderer.mainRenderTarget();*/
        //?} else {
        return mc.getMainRenderTarget();
        //?}
    }

    static Screen screen(Minecraft mc) {
        //? if >=26.3 {
        /*return mc.gui.screen();*/
        //?} else {
        return mc.screen;
        //?}
    }

    /** Deliver a client-local mouse event. Screen rendering reads MouseHandler coordinates each frame. */
    static void pointAt(Minecraft mc, double guiX, double guiY) {
        var window = mc.getWindow();
        double x = guiX * window.getScreenWidth() / window.getGuiScaledWidth();
        double y = guiY * window.getScreenHeight() / window.getGuiScaledHeight();
        //? if >=26.3 {
        /*mc.mouseHandler.onMove(window.handle(), x, y, 0, 0);*/
        //?} else {
        try {
            var move = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
            move.setAccessible(true);
            move.invoke(mc.mouseHandler, window.handle(), x, y);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Cannot dispatch the playtest mouse movement", e);
        }
        //?}
        Playtest.screen(mc).mouseMoved(guiX, guiY);
    }

    static void showHud(Minecraft mc) {
        //? if >=26.3 {
        /*if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();*/
        //?} else {
        mc.options.hideGui = false;
        //?}
    }

    void client(String name, Consumer<Minecraft> action) {
        awaitClient(name, mc -> { action.accept(mc); return true; });
    }

    void awaitClient(String name, Predicate<Minecraft> ready) {
        steps.add(new Step(name, mc -> CompletableFuture.completedFuture(ready.test(mc))));
    }

    static net.minecraft.world.phys.Vec3 project(Minecraft mc, net.minecraft.world.phys.Vec3 point) {
        //? if >=26.1 {
        return mc.gameRenderer.projectPointToScreen(point);
        //?} else {
        /*var camera = mc.gameRenderer.getMainCamera();
        var relative = point.subtract(camera.getPosition()).toVector3f();
        relative.rotate(camera.rotation().conjugate(new org.joml.Quaternionf()));
        return new net.minecraft.world.phys.Vec3(mc.gameRenderer.getProjectionMatrix(mc.options.fov().get()).transformProject(relative));
        *///?}
    }

    void screenshot(String stem) {
        String filename = stem + ".png";
        client("Capture " + filename, mc ->
                //? if >=26.1 {
                Screenshot.grab(mc.gameDirectory, filename, mainRenderTarget(mc), 1, ignored -> {}));
                //?} else {
                /*Screenshot.grab(mc.gameDirectory, filename, mainRenderTarget(mc), ignored -> {}));
                *///?}
        awaitClient("Write " + filename, mc ->
                Files.isRegularFile(directory.resolve("screenshots").resolve(filename)));
    }

    void server(String name, Consumer<ServerPlayer> action) {
        awaitServer(name, player -> { action.accept(player); return true; });
    }

    void awaitServer(String name, Predicate<ServerPlayer> ready) {
        steps.add(new Step(name, mc -> {
            var server = mc.getSingleplayerServer();
            if (server == null || mc.player == null) return CompletableFuture.completedFuture(false);
            UUID id = mc.player.getUUID();
            return server.submit(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                return player != null && ready.test(player);
            });
        }));
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    static void tick() {
        String path = System.getProperty("hammer.playtest.directory");
        if (path == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (active == null) {
            active = new Playtest(Path.of(path), System.getProperty("hammer.playtest.scenario"),
                    Integer.getInteger("hammer.playtest.phase"));
        }
        if (!active.finished) active.advance(mc);
    }

    private void advance(Minecraft mc) {
        Step step = steps.peek();
        try {
            if (step == null) {
                finish(mc, "PASS");
                return;
            }
            if (Playtest.screen(mc) instanceof PauseScreen) setScreen(mc, null);
            if (System.nanoTime() > deadline) {
                Screen screen = Playtest.screen(mc);
                throw new AssertionError("Timed out; screen=" + (screen == null ? "none"
                        : screen.getClass().getSimpleName() + " (" + screen.getTitle().getString() + ")"));
            }
            if (pending == null) pending = step.run().apply(mc);
            if (!pending.isDone()) return;
            if (pending.join()) {
                LOG.info("PLAYTEST {} phase {} OK: {}", scenario, phase, step.name());
                steps.remove();
                deadline = System.nanoTime() + TIMEOUT;
            }
            pending = null;
        } catch (AssertionError | RuntimeException e) {
            LOG.error("Playtest failed at {}", step == null ? "completion" : step.name(), e);
            finish(mc, "FAIL " + (step == null ? "completion" : step.name()) + ": " + e);
        }
    }

    private void finish(Minecraft mc, String result) {
        finished = true;
        LOG.info("PLAYTEST {} phase {}: {}", scenario, phase, result);
        try {
            Files.writeString(directory.resolve("phase-" + phase + ".result"), result + System.lineSeparator());
        } catch (IOException e) {
            LOG.error("Cannot write playtest result", e);
        } finally {
            mc.stop(); // Normal game shutdown saves the world and player before the next phase starts.
        }
    }
}
