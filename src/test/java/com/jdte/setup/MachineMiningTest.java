package com.jdte.setup;

import com.direwolf20.justdirethings.common.blocks.baseblocks.BaseMachineBlock;
import com.google.gson.JsonParser;
import com.jdte.common.blocks.MultiblockPartBlock;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MachineMiningTest {
    @Test
    void allMachinesAndTheirPartsAreMineableWithPickaxes() throws IOException {
        try (var input = getClass().getResourceAsStream("/data/minecraft/tags/block/mineable/pickaxe.json")) {
            assertNotNull(input);
            var tag = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(tag.get("replace").getAsBoolean());
            var ids = new HashSet<String>();
            tag.getAsJsonArray("values").forEach(id -> assertTrue(ids.add(id.getAsString()), id.toString()));
            assertTrue(ids.contains("jdte:extended_time_accelerator"));
            for (var entry : JDTEBlocks.BLOCKS.getEntries()) {
                if (entry.get() instanceof BaseMachineBlock || entry.get() instanceof MultiblockPartBlock)
                    assertTrue(ids.contains(entry.getId().toString()), entry.getId().toString());
            }
        }
    }
}
