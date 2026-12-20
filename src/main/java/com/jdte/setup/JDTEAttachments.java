package com.jdte.setup;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.jdte.JDTE;
import com.jdte.common.blocks.CamouflageData;
import com.jdte.common.blocks.GooCoating;
import com.jdte.common.blocks.GlowCoating;
import com.jdte.common.manager.GooLinkManager;
import com.jdte.common.autoioconfig.AutoIoConfigData;
import com.jdte.common.player.LifeAppleData;
import com.jdte.common.player.PlayerCloneData;
import com.jdte.common.upgrades.ExtendedUpgradeItemStackHandler;
import com.jdte.common.upgrades.JDTEFluidTank;
import com.jdte.common.upgrades.UpgradeItemStackHandler;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class JDTEAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, JDTE.MODID);

    public static final Supplier<AttachmentType<com.jdte.common.fluid.GooChunkData>> GOO_FLOWS = ATTACHMENT_TYPES.register(
            "goo_flows", () -> AttachmentType.serializable(com.jdte.common.fluid.GooChunkData::new).build());
    public static final Supplier<AttachmentType<com.jdte.common.manager.GooSoilManager>> SOIL_FIELDS = ATTACHMENT_TYPES.register(
            "soil_fields", () -> AttachmentType.builder(com.jdte.common.manager.GooSoilManager::new).build());
    public static final Supplier<AttachmentType<com.jdte.common.manager.GooFlowManager>> GOO_RUNTIME = ATTACHMENT_TYPES.register(
            "goo_runtime", () -> AttachmentType.builder(com.jdte.common.manager.GooFlowManager::new).build());

    public static final Supplier<AttachmentType<GlowCoating>> GLOW_COATING = ATTACHMENT_TYPES.register(
            "glow_coating", () -> AttachmentType.serializable(GlowCoating::new)
                    .sync(new GlowCoating.Sync()).build());
    public static final Supplier<AttachmentType<GooCoating>> GOO_COATING = ATTACHMENT_TYPES.register(
            "goo_coating", () -> AttachmentType.serializable(GooCoating::new).sync(GooCoating.STREAM_CODEC).build());
    public static final Supplier<AttachmentType<GooLinkManager>> GOO_LINKS = ATTACHMENT_TYPES.register(
            "goo_links", () -> AttachmentType.builder(GooLinkManager::new).build());

    public static final Supplier<AttachmentType<CamouflageData>> CAMOUFLAGE = ATTACHMENT_TYPES.register(
            "camouflage", () -> AttachmentType.serializable(CamouflageData::new).sync(new CamouflageData.Sync()).build());

    public static final Supplier<AttachmentType<UpgradeItemStackHandler>> UPGRADE_HANDLER = ATTACHMENT_TYPES.register(
            "upgrade_handler", () -> AttachmentType.serializable(holder -> {
                if (holder instanceof BaseMachineBE machine) {
                    return new UpgradeItemStackHandler(machine);
                }
                return new UpgradeItemStackHandler(null);
            }).build());

    public static final Supplier<AttachmentType<ExtendedUpgradeItemStackHandler>> EXTENDED_UPGRADE_HANDLER = ATTACHMENT_TYPES.register(
            "extended_upgrade_handler", () -> AttachmentType.serializable(holder -> {
                if (holder instanceof BaseMachineBE machine) {
                    return new ExtendedUpgradeItemStackHandler(machine);
                }
                return new ExtendedUpgradeItemStackHandler(null);
            }).build());

    public static final Supplier<AttachmentType<JDTEFluidTank>> CLICKER_FLUID_TANK = ATTACHMENT_TYPES.register(
            "clicker_fluid_tank", () -> AttachmentType.serializable(() -> new JDTEFluidTank(UpgradeItemStackHandler.BASE_CLICKER_FLUID_CAPACITY)).build());

    public static final Supplier<AttachmentType<AutoIoConfigData>> AUTO_IO_CONFIG = ATTACHMENT_TYPES.register(
            "auto_io_config", () -> AttachmentType.serializable(AutoIoConfigData::new).build());

    public static final Supplier<AttachmentType<LifeAppleData>> LIFE_APPLE_DATA = ATTACHMENT_TYPES.register(
            "life_apple_data", () -> AttachmentType.serializable(LifeAppleData::new).build());

    public static final Supplier<AttachmentType<PlayerCloneData>> PLAYER_CLONE = ATTACHMENT_TYPES.register(
            "player_clone", () -> AttachmentType.serializable(PlayerCloneData::new).build());

    public static final Supplier<AttachmentType<com.jdte.common.entities.EntityAccelerationData>> ENTITY_ACCELERATION_DATA = ATTACHMENT_TYPES.register(
            "entity_acceleration_data", () -> AttachmentType.builder(com.jdte.common.entities.EntityAccelerationData::new)
                    .serialize(com.jdte.common.entities.EntityAccelerationData.CODEC)
                    .sync(com.jdte.common.entities.EntityAccelerationData.STREAM_CODEC)
                    .build());
}
