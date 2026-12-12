package com.jdte.client;

import com.jdte.JDTE;
import com.jdte.client.screens.PlayerCloneScreen;
import com.jdte.common.network.data.OpenPlayerClonePayload;
import com.jdte.common.network.data.PlayerCloneRecordingPayload;
import com.jdte.common.player.PlayerCloneRecording.Frame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import static com.jdte.common.player.PlayerCloneRecording.*;

@EventBusSubscriber(modid = JDTE.MODID, value = Dist.CLIENT)
public final class PlayerCloneClientEvents {
    private static int recording;
    private static int pulses;

    private PlayerCloneClientEvents() {
    }

    public static void play(PlayerCloneRecordingPayload.Playback playback) {
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen instanceof PlayerCloneScreen screen && screen.accepts(playback)) {
            mc.player.closeContainer();
            ControlledClonePlayback.start(playback);
        }
    }

    @SubscribeEvent
    public static void preparePlayback(ClientTickEvent.Pre event) {
        ControlledClonePlayback.beforeTick(Minecraft.getInstance());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ControlledClonePlayback.afterTick();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            recordingChanged(0);
        } else if (recording != 0) {
            sample(minecraft);
        }
        if (!JDTEKeyMappings.PLAYER_CLONE.consumeClick()) {
            return;
        }
        while (JDTEKeyMappings.PLAYER_CLONE.consumeClick()) {
            // A burst of input only needs one menu request.
        }
        if (minecraft.player != null && minecraft.screen == null) {
            if (ControlledClonePlayback.status() != 0 && Screen.hasShiftDown()) {
                ControlledClonePlayback.stop();
                return;
            }
            PacketDistributor.sendToServer(OpenPlayerClonePayload.INSTANCE);
        }
    }

    public static void recordingChanged(int session) {
        ControlledClonePlayback.stop();
        recording = session;
        pulses = 0;
    }

    private static void sample(Minecraft minecraft) {
        var player = minecraft.player;
        var keys = minecraft.options;
        int buttons = 0;
        if (minecraft.screen == null) {
            buttons = pulses | (keys.keyUp.isDown() ? FORWARD : 0) | (keys.keyDown.isDown() ? BACK : 0)
                    | (keys.keyLeft.isDown() ? LEFT : 0) | (keys.keyRight.isDown() ? RIGHT : 0)
                    | (player.isShiftKeyDown() ? SNEAK : 0) | (player.isSprinting() ? SPRINT : 0)
                    | (keys.keyJump.isDown() ? JUMP : 0) | (keys.keyAttack.isDown() ? ATTACK : 0)
                    | (keys.keyUse.isDown() ? USE : 0);
        }
        pulses = 0;
        PacketDistributor.sendToServer(new PlayerCloneRecordingPayload.Sample(recording,
                new Frame(buttons, player.getYRot(), player.getXRot(), player.getInventory().selected).pack()));
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (recording != 0 && event.isAttack()) {
            pulses |= ATTACK_ONCE;
        } else if (recording != 0 && event.isUseItem() && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) {
            pulses |= USE_ONCE;
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (recording != 0 && event.getAction() == GLFW.GLFW_PRESS && Minecraft.getInstance().screen == null) {
            var keys = Minecraft.getInstance().options;
            recordInventoryKeys(keys.keyDrop.matches(event.getKey(), event.getScanCode()),
                    keys.keySwapOffhand.matches(event.getKey(), event.getScanCode()));
        }
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Post event) {
        if (recording != 0 && event.getAction() == GLFW.GLFW_PRESS && Minecraft.getInstance().screen == null) {
            var keys = Minecraft.getInstance().options;
            recordInventoryKeys(keys.keyDrop.matchesMouse(event.getButton()), keys.keySwapOffhand.matchesMouse(event.getButton()));
        }
    }

    private static void recordInventoryKeys(boolean drop, boolean swap) {
        if (drop) {
            pulses |= Screen.hasControlDown() ? DROP_STACK : DROP;
        }
        if (swap) {
            pulses |= SWAP;
        }
    }

    @SubscribeEvent
    public static void renderRecording(RenderGuiEvent.Post event) {
        if (ControlledClonePlayback.status() != 0 && Minecraft.getInstance().screen == null) {
            var graphics = event.getGuiGraphics();
            graphics.drawCenteredString(Minecraft.getInstance().font,
                    Component.translatable("jdte.screen.player_clone.playback_hud", JDTEKeyMappings.PLAYER_CLONE.getTranslatedKeyMessage()),
                    graphics.guiWidth() / 2, graphics.guiHeight() - 65, 0xFF79DDBE);
        } else if (recording != 0 && Minecraft.getInstance().screen == null) {
            var graphics = event.getGuiGraphics();
            graphics.drawCenteredString(Minecraft.getInstance().font,
                    Component.translatable("jdte.screen.player_clone.record_hud", JDTEKeyMappings.PLAYER_CLONE.getTranslatedKeyMessage()),
                    graphics.guiWidth() / 2, graphics.guiHeight() - 65, 0xFFEC786B);
        }
    }
}
