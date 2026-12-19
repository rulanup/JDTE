package com.jdte.setup;

import com.jdte.JDTE;
import com.jdte.common.worldgen.GelRuinsPiece;
import com.jdte.common.worldgen.GelRuinsStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public final class JDTEStructures {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, JDTE.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, JDTE.MODID);
    public static final Supplier<StructureType<GelRuinsStructure>> GEL_RUINS = TYPES.register("gel_ruins", () -> () -> GelRuinsStructure.CODEC);
    public static final Supplier<StructurePieceType> GEL_RUINS_PIECE = PIECES.register("gel_ruins", () ->
            (StructurePieceType.ContextlessType) GelRuinsPiece::new);

    private JDTEStructures() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }
}
