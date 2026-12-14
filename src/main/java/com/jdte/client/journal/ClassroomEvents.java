package com.jdte.client.journal;

import com.jdte.client.JDTEKeyMappings;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

/** A launch request belongs to exactly one save and one integrated server. */
public final class ClassroomEvents {
    private static boolean auto = "glow".equals(System.getProperty("jdte.lesson.launch"));
    private static Path pending;
    private static BrushLesson lesson;

    public static void key(InputEvent.Key e) {
        if (lesson != null && e.getAction() == GLFW.GLFW_PRESS) lesson.stop();
    }

    public static void mouse(InputEvent.MouseButton.Pre e) {
        if (lesson != null && e.getAction() == GLFW.GLFW_PRESS) lesson.stop();
    }

    public static void screen(ScreenEvent.Render.Pre e) {
        if (lesson != null) LessonPointer.render(e);
    }

    public static void beforeTick(ClientTickEvent.Pre event) {
        if (lesson != null) lesson.tick();
    }

    static BrushLesson current() { return lesson; }

    private static boolean preparing;
    private static int wait;
    private static final String MARKER = "jdte-brush-classroom-v1";

    private ClassroomEvents() {}

    public static void titleKey(ScreenEvent.KeyPressed.Pre e) {
        if (e.getScreen() instanceof TitleScreen && JDTEKeyMappings.JOURNAL.matches(e.getKeyCode(), e.getScanCode())) {
            e.setCanceled(true);
            confirm();
        }
    }

    static void confirm() {
        var mc = Minecraft.getInstance();
        var original = mc.level;
        mc.pushGuiLayer(new ConfirmScreen(yes -> {
            mc.popGuiLayer();
            if (!yes || mc.level != original) return;
            if (original == null) launch(mc);
            else mc.getReportingContext().draftReportHandled(mc, mc.screen, () -> {
                if (mc.level != original) return;
                original.disconnect();
                mc.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
                mc.setScreen(new TitleScreen());
                launch(mc);
            }, true);
        }, Component.translatable("jdte.journal.live.title"),
                Component.translatable(original == null ? "jdte.journal.live.intro" : "jdte.journal.live.confirm")));
    }

    private static void fail(Minecraft mc) {
        pending = null;
        preparing = false;
        if (mc.player == null) mc.setScreen(new AlertScreen(() -> mc.setScreen(new TitleScreen()),
                Component.translatable("jdte.journal.live.title"), Component.translatable("jdte.journal.live.error")));
        else mc.player.displayClientMessage(Component.translatable("jdte.journal.live.error"), false);
    }

    static boolean owned(Path directory) {
        return !Files.isSymbolicLink(directory) && Files.isRegularFile(directory.resolve(MARKER), LinkOption.NOFOLLOW_LINKS);
    }

    private static void launch(Minecraft mc) {
        if (mc.level != null || mc.getSingleplayerServer() != null || pending != null) return;
        var name = BrushClassroom.SAVE;
        var path = mc.getLevelSource().getLevelPath(name).toAbsolutePath().normalize();
        wait = 0;
        pending = path;
        if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            if (!owned(path)) { fail(mc); return; }
            mc.createWorldOpenFlows().openWorld(name, () -> fail(mc));
            return;
        }
        var rules = new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false,null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false,null);
        rules.getRule(GameRules.RULE_SPAWN_RADIUS).set(0,null);
        rules.getRule(GameRules.RULE_SPAWN_CHUNK_RADIUS).set(0,null);
        var settings = new LevelSettings(name, GameType.SURVIVAL,false,Difficulty.PEACEFUL,false,
                rules, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(BrushClassroom.SEED,false,false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT)
                        .value().createWorldDimensions(), new TitleScreen());
        if (mc.getSingleplayerServer() == null) { fail(mc); return; }
        try {
            Files.writeString(path.resolve(MARKER), "JDTE classroom", StandardOpenOption.CREATE_NEW);
        } catch (IOException ex) {
            LogUtils.getLogger().warn("Cannot mark classroom",ex);
            fail(mc);
        }
    }

    public static void tick(ClientTickEvent.Post event) {
        if (!auto && pending == null && lesson == null) return;
        var mc = Minecraft.getInstance();
        if (lesson != null && lesson.endTick()) lesson = null;
        if (auto && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            auto = false;
            launch(mc);
            return;
        }
        if (pending == null || preparing) return;
        if (++wait > 2400 || mc.screen instanceof TitleScreen || mc.screen instanceof DisconnectedScreen) {
            pending = null;
            return;
        }
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        var server = mc.getSingleplayerServer();
        if (server == null || server.isPublished() ||
                !server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().equals(pending)
                || !owned(pending)) {
            pending = null;
            return;
        }
        var player = mc.player;
        UUID id = player.getUUID();
        preparing = true;
        server.execute(() -> {
            var owner = server.getPlayerList().getPlayer(id);
            boolean ready = owner != null && !server.isPublished() && owner.serverLevel() == server.overworld()
                    && server.overworld().getSeed() == BrushClassroom.SEED
                    && BrushClassroom.SAVE.equals(server.getWorldData().getLevelName());
            if (ready) BrushClassroom.reset(owner);
            mc.execute(() -> {
                pending = null;
                preparing = false;
                if (server != mc.getSingleplayerServer() || mc.player != player) return;
                if (!ready) { fail(mc); return; }
                LogUtils.getLogger().info("JDTE classroom ready");
                lesson = new BrushLesson(mc);
            });
        });
    }
}
