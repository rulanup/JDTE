package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.items.GooBrushItem;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GlowBrushPayload(InteractionHand hand, int slot, int expected, int light) implements CustomPacketPayload {
    public static final Type<GlowBrushPayload> TYPE = new Type<>(JDTE.id("glow_brush"));
    public static final StreamCodec<FriendlyByteBuf, GlowBrushPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL.map(off -> off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, hand -> hand == InteractionHand.OFF_HAND), GlowBrushPayload::hand,
            ByteBufCodecs.VAR_INT, GlowBrushPayload::slot,
            ByteBufCodecs.VAR_INT, GlowBrushPayload::expected,
            ByteBufCodecs.VAR_INT, GlowBrushPayload::light, GlowBrushPayload::new);

    @Override public Type<GlowBrushPayload> type() { return TYPE; }

    public static void handle(GlowBrushPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()
                    || packet.light < 0 || packet.light > 15 || player.getInventory().selected != packet.slot) return;
            var stack = player.getItemInHand(packet.hand);
            if (stack.is(JDTEItems.GLOW_GOO_BRUSH.get()) && GooBrushItem.light(stack) == packet.expected) {
                stack.set(JDTEDataComponents.BRUSH_LIGHT.get(), packet.light);
                player.containerMenu.broadcastChanges();
            }
        });
    }
}
