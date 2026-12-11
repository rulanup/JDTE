package com.jdte.common.items;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;

import java.util.Optional;

public record EntitySample(ResourceLocation type, Optional<DyeColor> color) {
    public static final Codec<EntitySample> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("type").forGetter(EntitySample::type),
            DyeColor.CODEC.optionalFieldOf("color").forGetter(EntitySample::color)
    ).apply(instance, EntitySample::new));
    public static final StreamCodec<ByteBuf, EntitySample> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, EntitySample::type,
            ByteBufCodecs.optional(DyeColor.STREAM_CODEC), EntitySample::color,
            EntitySample::new);

    public static EntitySample from(LivingEntity entity) {
        return new EntitySample(EntityType.getKey(entity.getType()),
                entity instanceof Sheep sheep ? Optional.of(sheep.getColor()) : Optional.empty());
    }

    public Component description() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(type).map(EntityType::getDescription)
                .orElseGet(() -> Component.literal(type.toString()));
    }
}
