package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blocks.CamouflageData;
import com.jdte.common.blocks.GlowCoating;
import com.jdte.common.worldgen.*;
import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(JDTE.MODID)
public final class GelRuinsGameTests {
    private GelRuinsGameTests() {}

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        // A private namespace can isolate these tests using the same fixture in a generated test resource directory.
        String fixture = System.getProperty("jdte.gelRuinsTestNamespace", JDTE.MODID) + ":solar_empty";
        return List.of(
                new TestFunction("gel_ruins", "gelruins.soils", fixture, 100, 0, true, GelRuinsGameTests::soils),
                new TestFunction("gel_ruins", "gelruins.attachments", fixture, 100, 0, true, GelRuinsGameTests::attachments),
                new TestFunction("gel_ruins", "gelruins.loot", fixture, 100, 0, true, GelRuinsGameTests::loot),
                new TestFunction("gel_ruins", "gelruins.pieces", fixture, 160, 0, true, GelRuinsGameTests::pieces),
                new TestFunction("gel_ruins", "gelruins.fluidchannel", fixture, 200, 0, true, GelRuinsGameTests::fluidChannel),
                new TestFunction("gel_ruins", "gelruins.registries", fixture, 100, 0, true, GelRuinsGameTests::registries),
                new TestFunction("gel_ruins", "gelruins.naturalsites", fixture, 200, 0, true, GelRuinsGameTests::naturalSites));
    }

    private static void soils(GameTestHelper helper) {
        var level = helper.getLevel();
        var crops = List.of(net.minecraft.world.level.block.Blocks.CARROTS, net.minecraft.world.level.block.Blocks.POTATOES,
                net.minecraft.world.level.block.Blocks.BEETROOTS, net.minecraft.world.level.block.Blocks.WHEAT);
        var ids = new LinkedHashSet<String>();
        for (int roll=0;roll<100;roll++) for (int tier=0;tier<2;tier++) ids.add(GelRuinsSelections.soil(roll,tier));
        helper.assertTrue(ids.size()==8, "Missing ruin soil tier");
        var base = new BlockPos(2,1,2);
        var position = helper.absolutePos(base);
        for (String id : ids) {
            var soil = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow();
            helper.setBlock(base,soil);
            for (var crop : crops) {
                var support = level.getBlockState(position).canSustainPlant(level,position,
                        net.minecraft.core.Direction.UP,crop.defaultBlockState());
                helper.assertTrue(support == net.neoforged.neoforge.common.util.TriState.TRUE,
                        id+" cannot support "+crop);
            }
        }
        helper.succeed();
    }

    private static void attachments(GameTestHelper helper) {
        var level = helper.getLevel();
        var chunkPos = new ChunkPos(helper.absolutePos(new BlockPos(0, 0, 0)));
        var proto = new ProtoChunk(chunkPos, UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
        var pos = new BlockPos(chunkPos.getMinBlockX() + 3, 100, chunkPos.getMinBlockZ() + 4);
        var material = ResourceLocation.withDefaultNamespace("stone_bricks");
        CamouflageData.paintGenerated(proto, Map.of(pos.asLong(), material));
        GlowCoating.paintGenerated(proto, Map.of(pos, 11));
        var promoted = new LevelChunk(level, proto, null);
        helper.assertTrue(material.equals(CamouflageData.at(promoted, pos)), "Camouflage lost on chunk promotion");
        var saved = promoted.getData(JDTEAttachments.GLOW_COATING).serializeNBT(level.registryAccess());
        helper.assertTrue(saved.getLongArray("keys").length == 1 && saved.getByteArray("values")[0] == 11,
                "Permanent glow lost on promotion");
        var restored = new GlowCoating();
        restored.deserializeNBT(level.registryAccess(), saved);
        helper.assertTrue(saved.equals(restored.serializeNBT(level.registryAccess())), "Glow disk round trip changed data");
        helper.succeed();
    }

    private static void loot(GameTestHelper helper) {
        var level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                JDTE.id("chests/gel_ruins/hidden")));
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        int upgrades = 0, cells = 0;
        for (int i = 1; i <= 4096; i++) {
            int special = 0;
            for (var stack : table.getRandomItems(params, i * 0x9e3779b97f4a7c15L)) {
                if (stack.is(JDTEItems.CREATIVE_UPGRADE.get())) { upgrades++; special++; }
                if (stack.is(JDTEBlocks.CREATIVE_ENERGY_CELL.get().asItem())) { cells++; special++; }
            }
            helper.assertTrue(special <= 1, "A hidden chest received multiple creative bonus rolls");
        }
        helper.assertTrue(upgrades > 140 && upgrades < 280, "Creative upgrade distribution is outside 5 percent tolerance " + upgrades);
        helper.assertTrue(cells > 15 && cells < 75, "Creative energy cell distribution is outside 1 percent tolerance " + cells);
        helper.succeed();
    }

    private static void pieces(GameTestHelper helper) {
        var level = helper.getLevel();
        long seed = 6;
        var selected = new LinkedHashMap<Integer, GelRuinsCanvas>();
        boolean foundBio = false, foundSign = false, foundHidden = false;
        for (int tz = 0; tz < 9; tz++) for (int tx = 0; tx < 9; tx++) {
            var drawing = GelRuinsPlan.canvas(GelRuinsVariant.OVERWORLD, seed, tx, tz);
            boolean include = tx == 3 && tz == 2;
            for (int y = GelRuinsPlan.MIN_Y; y <= GelRuinsPlan.MAX_Y; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                var voxel = drawing.at(x,y,z);
                if (voxel == null || voxel.data() == null) continue;
                if (!foundBio && voxel.state().is(JDTEBlocks.BIO_MOTHER_ROCK.get())) { foundBio = true; include = true; }
                if (!foundSign && voxel.data().contains("front_text")) { foundSign = true; include = true; }
                if (!foundHidden && voxel.data().getString("LootTable").endsWith("hidden")) { foundHidden = true; include = true; }
            }
            if (include) selected.put(tz * 9 + tx, drawing);
        }
        int originX = (helper.absolutePos(new BlockPos(1024,0,1024)).getX() >> 4) << 4;
        int originZ = (helper.absolutePos(new BlockPos(1024,0,1024)).getZ() >> 4) << 4;
        var serialization = StructurePieceSerializationContext.fromLevel(level);
        int minerals = 0, biological = 0, hidden = 0, signs = 0;
        for (var entry : selected.entrySet()) {
            int tx = entry.getKey() % 9, tz = entry.getKey() / 9;
            int x = originX + tx * 16, z = originZ + tz * 16;
            var piece = new GelRuinsPiece(originX,100,originZ,tx,tz,GelRuinsVariant.OVERWORLD,seed);
            var restored = new GelRuinsPiece(piece.createTag(serialization));
            helper.assertTrue(piece.createTag(serialization).equals(restored.createTag(serialization)), "Piece disk round trip changed layout");
            level.getChunk(x >> 4,z >> 4);
            restored.postProcess(level,level.structureManager(),level.getChunkSource().getGenerator(),RandomSource.create(1),
                    restored.getBoundingBox(),new ChunkPos(x >> 4,z >> 4),BlockPos.ZERO);
            var drawing = entry.getValue();
            for (int dy = GelRuinsPlan.MIN_Y; dy <= GelRuinsPlan.MAX_Y; dy++) for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
                var voxel = drawing.at(dx,dy,dz);
                if (voxel == null) continue;
                var pos = new BlockPos(x + dx,100 + dy,z + dz);
                if (voxel.skin() != null) helper.assertTrue(voxel.skin().equals(CamouflageData.at(level.getChunkAt(pos),pos)), "Generated phase panel lost coating");
                if (voxel.data() == null) continue;
                var entity = level.getBlockEntity(pos);
                helper.assertTrue(entity != null, "Missing generated block entity " + pos);
                var saved = entity.saveWithoutMetadata(level.registryAccess());
                if (voxel.data().contains("source")) {
                    helper.assertTrue(saved.getString("source").equals(voxel.data().getString("source")), "Mother rock lost mineral sample");
                    minerals++;
                }
                if (voxel.state().is(JDTEBlocks.BIO_MOTHER_ROCK.get())) {
                    helper.assertTrue(saved.getCompound("sample").equals(voxel.data().getCompound("sample")), "Mother rock lost biological sample");
                    biological++;
                }
                if (voxel.data().contains("LootTable")) {
                    helper.assertTrue(saved.getString("LootTable").equals(voxel.data().getString("LootTable")), "Chest lost loot table");
                    helper.assertTrue(saved.getLong("LootTableSeed") == voxel.data().getLong("LootTableSeed"), "Chest lost deterministic seed");
                    if (saved.getString("LootTable").endsWith("hidden")) hidden++;
                }
                if (entity instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign) {
                    helper.assertTrue(sign.getFrontText().getMessage(0,false).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents,
                            "Sign lost translated text");
                    signs++;
                }
            }
        }
        helper.assertTrue(minerals > 0 && biological > 0 && hidden > 0 && signs > 0, "Test columns must cover all generated data types");
        helper.succeed();
    }

    private static void fluidChannel(GameTestHelper helper) {
        long seed = 1;
        while (GelRuinsSelections.roll(seed, 0, 4) != 0) seed++;
        var tiles = new HashMap<Integer, GelRuinsCanvas>();
        for (int z = 104; z <= 120; z++) for (int x = 78; x <= 86; x++) for (int y = 1; y <= 4; y++) {
            int key = z / 16 * 9 + x / 16;
            final long layoutSeed = seed;
            final int tx = x / 16, tz = z / 16;
            var canvas = tiles.computeIfAbsent(key, k -> GelRuinsPlan.canvas(GelRuinsVariant.OVERWORLD, layoutSeed, tx, tz));
            var voxel = canvas.at(x % 16, y, z % 16);
            if (voxel != null) helper.setBlock(new BlockPos(x - 76, y, z - 104), voxel.state());
        }
        var level = helper.getLevel();
        var inletLever = helper.absolutePos(new BlockPos(5, 4, 3));
        var outletLever = helper.absolutePos(new BlockPos(5, 4, 8));
        var inlet = helper.absolutePos(new BlockPos(6, 3, 3));
        var downstream = helper.absolutePos(new BlockPos(6, 3, 4));
        var outlet = helper.absolutePos(new BlockPos(6, 3, 8));
        var receiver = helper.absolutePos(new BlockPos(6, 3, 9));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(level.getFluidState(downstream).isEmpty(), "Closed inlet leaked");
            ((net.minecraft.world.level.block.LeverBlock) level.getBlockState(inletLever).getBlock())
                    .pull(level.getBlockState(inletLever), level, inletLever, null);
            helper.assertTrue(level.getBlockState(inlet).getValue(com.jdte.common.blocks.PhaseBlock.OPEN), "Lever did not open inlet");
        });
        helper.runAfterDelay(75, () -> {
            helper.assertTrue(!level.getFluidState(downstream).isEmpty(), "Inlet did not supply real flowing water");
            helper.assertTrue(level.getFluidState(receiver).isEmpty(), "Closed outlet leaked");
            ((net.minecraft.world.level.block.LeverBlock) level.getBlockState(outletLever).getBlock())
                    .pull(level.getBlockState(outletLever), level, outletLever, null);
            helper.assertTrue(level.getBlockState(outlet).getValue(com.jdte.common.blocks.PhaseBlock.OPEN), "Lever did not open outlet");
        });
        helper.runAfterDelay(145, () -> {
            helper.assertTrue(!level.getFluidState(receiver).isEmpty(), "Fluid cannot reach the demonstration outlet");
            for (int z = 0; z <= 16; z++) for (int x : new int[]{1, 11}) {
                helper.assertTrue(level.getFluidState(helper.absolutePos(new BlockPos(x,3,z))).isEmpty(), "Fluid escaped the channel");
            }
            helper.succeed();
        });
    }

    private static void registries(GameTestHelper helper) {
        var level = helper.getLevel();
        var registries = level.registryAccess();
        var ops = registries.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        for (String variant : new String[]{"overworld", "nether", "end"}) {
            var id = JDTE.id("gel_ruins_" + variant);
            var structure = registries.registryOrThrow(Registries.STRUCTURE).get(id);
            helper.assertTrue(structure instanceof GelRuinsStructure, "Missing structure " + id);
            helper.assertTrue(net.minecraft.world.level.levelgen.structure.Structure.DIRECT_CODEC.encodeStart(ops, structure).isSuccess(), "Structure codec failed " + id);
            helper.assertTrue(registries.registryOrThrow(Registries.STRUCTURE_SET).containsKey(id), "Missing placement set " + id);
            var monsters = structure.spawnOverrides().get(net.minecraft.world.entity.MobCategory.MONSTER);
            helper.assertTrue(monsters != null && monsters.spawns().isEmpty()
                    && monsters.boundingBox() == net.minecraft.world.level.levelgen.structure.StructureSpawnOverride.BoundingBoxType.STRUCTURE,
                    "Natural monster spawns remain enabled in " + id);
            helper.assertTrue(structure.biomes().size() > 0, "Empty biome tag " + id);
        }
        helper.succeed();
    }

    private static void naturalSites(GameTestHelper helper) {
        var level = helper.getLevel();
        var registries = level.registryAccess();
        var dimensions = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(
                net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL).createWorldDimensions();
        var stems = List.of(net.minecraft.world.level.dimension.LevelStem.OVERWORLD,
                net.minecraft.world.level.dimension.LevelStem.NETHER, net.minecraft.world.level.dimension.LevelStem.END);
        boolean allDimensions = true;
        for (int dimension = 0; dimension < stems.size(); dimension++) {
            var stem = dimensions.get(stems.get(dimension)).orElseThrow();
            var generator = (net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator) stem.generator();
            var random = net.minecraft.world.level.levelgen.RandomState.create(generator.generatorSettings().value(),
                    registries.lookupOrThrow(Registries.NOISE), 0);
            var height = net.minecraft.world.level.LevelHeightAccessor.create(stem.type().value().minY(), stem.type().value().height());
            var structure = registries.registryOrThrow(Registries.STRUCTURE).get(JDTE.id("gel_ruins_" + GelRuinsVariant.values()[dimension].getSerializedName()));
            int survey = Math.clamp(Integer.getInteger("jdte.ruinsSurveySide." +
                    GelRuinsVariant.values()[dimension].getSerializedName(), 0), 0, 128);
            if (survey > 0) {
                var state = generator.createState(registries.lookupOrThrow(Registries.STRUCTURE_SET), random, 0);
                var set = registries.registryOrThrow(Registries.STRUCTURE_SET).get(
                        JDTE.id("gel_ruins_" + GelRuinsVariant.values()[dimension].getSerializedName()));
                var spread = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement();
                var sites = new ArrayList<ChunkPos>();
                for (int z = 0; z < survey; z++) for (int x = 0; x < survey; x++) {
                    var pos = spread.getPotentialStructureChunk(0, (x-survey/2)*spread.spacing(), (z-survey/2)*spread.spacing());
                    if (!spread.isStructureChunk(state,pos.x,pos.z)) continue;
                    var context = new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(registries, generator,
                            generator.getBiomeSource(), random, level.getServer().getStructureManager(), 0, pos, height, structure.biomes()::contains);
                    if (structure.findValidGenerationPoint(context).isPresent()) sites.add(pos);
                }
                helper.assertTrue(sites.size() >= 2, "Increase survey size to sample multiple ruins");
                var distances = sites.stream().mapToDouble(a -> sites.stream().filter(b -> a != b)
                        .mapToDouble(b -> 16*Math.hypot(a.x-b.x,a.z-b.z)).min().orElseThrow()).sorted().toArray();
                com.mojang.logging.LogUtils.getLogger().info("Ruins spacing {} sites {} mean {} median {}",
                        stems.get(dimension).location(), sites.size(), Arrays.stream(distances).average(), (distances[distances.length/2]+distances[(distances.length-1)/2])/2);
                continue;
            }
            int accepted = 0;
            for (int z = 2; z < 18; z++) for (int x = 2; x < 18; x++) {
                var context = new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(registries, generator,
                        generator.getBiomeSource(), random, level.getServer().getStructureManager(), 0,
                        new ChunkPos(x * 32, z * 32), height, structure.biomes()::contains);
                if (structure.findValidGenerationPoint(context).isPresent()) accepted++;

            }
            com.mojang.logging.LogUtils.getLogger().info("Gel ruins natural-site survey {} accepted {} of 256 probes", stems.get(dimension).location(), accepted);

            allDimensions &= accepted > 0;
        }
        helper.assertTrue(allDimensions, "Some dimensions have no legal natural sites");
        helper.succeed();
    }
}
