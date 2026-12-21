package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.blocks.WarmLightTorchBlock;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record WarmLightRangePayload(boolean increase) implements CustomPacketPayload {
    public static final Type<WarmLightRangePayload> TYPE = new Type<>(JDTE.id("warm_light_range"));
    public static final StreamCodec<FriendlyByteBuf, WarmLightRangePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, WarmLightRangePayload::increase, WarmLightRangePayload::new);
    @Override public Type<WarmLightRangePayload> type() { return TYPE; }

    public static void handle(WarmLightRangePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            var stack = player.getMainHandItem();
            if (!stack.is(JDTEItems.WARM_LIGHT_TORCH.get())) return;
            int range = Math.clamp(WarmLightTorchBlock.range(stack) + (payload.increase ? 1 : -1), 1, 4);
            var properties = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
            stack.set(DataComponents.BLOCK_STATE, properties.with(WarmLightTorchBlock.RANGE, range));
            player.getInventory().setChanged();
            player.displayClientMessage(WarmLightTorchBlock.description(range), true);
        });
    }
}
