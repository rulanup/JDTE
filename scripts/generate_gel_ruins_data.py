"""Rebuild the data-driven placement and loot for the three gel engineering ruins."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/data/jdte"


def write(path, value):
    target = ROOT / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def item(name, weight=1, low=1, high=1):
    result = {"type": "minecraft:item", "name": name, "weight": weight, "quality": 0}
    if low != 1 or high != 1:
        result["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]
    return result


def pool(entries, low=1, high=None):
    return {"rolls": low if high is None else {"type": "minecraft:uniform", "min": low, "max": high},
            "bonus_rolls": 0, "entries": entries}


def table(pools):
    return {"type": "minecraft:chest", "pools": pools}


def reference(name, weight=1):
    return {"type": "minecraft:loot_table", "value": "jdte:chests/gel_ruins/" + name, "weight": weight, "quality": 0}


def generate():
    biomes = {
        "overworld": ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:savanna", "minecraft:meadow", "minecraft:forest", "minecraft:birch_forest"],
        "nether": ["minecraft:nether_wastes", "minecraft:soul_sand_valley"],
        "end": ["minecraft:end_highlands", "minecraft:end_midlands"],
    }
    for variant, spacing, separation, frequency, salt in [
        ("overworld", 84, 40, .95, 19741301), ("nether", 76, 34, .95, 19741309), ("end", 34, 16, .72, 19741317)
    ]:
        name = "gel_ruins_" + variant
        write(f"worldgen/structure/{name}.json", {
            "type": "jdte:gel_ruins", "variant": variant, "biomes": "#jdte:has_structure/" + name,
            "step": "surface_structures", "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}}, "terrain_adaptation": "none"
        })
        placement = {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation,
                     "spread_type": "triangular", "salt": salt, "frequency": frequency,
                     "frequency_reduction_method": "default"}
        # Keep unrelated giant landmarks separated without loading or searching live chunks.
        other = {"overworld": "minecraft:villages", "nether": "minecraft:nether_complexes", "end": "minecraft:end_cities"}[variant]
        placement["exclusion_zone"] = {"other_set": other, "chunk_count": 6}
        write(f"worldgen/structure_set/{name}.json", {"structures": [{"structure": "jdte:" + name, "weight": 1}], "placement": placement})
        write(f"tags/worldgen/biome/has_structure/{name}.json", {"replace": False, "values": biomes[variant]})
    write("tags/worldgen/structure/gel_ruins.json", {"replace": False, "values": ["jdte:gel_ruins_" + v for v in biomes]})

    supplies = [
        item("minecraft:bread", 12, 3, 8), item("minecraft:cooked_beef", 5, 2, 5), item("minecraft:torch", 9, 8, 24),
        item("minecraft:iron_ingot", 9, 2, 8), item("minecraft:copper_ingot", 7, 3, 10), item("minecraft:gold_ingot", 4, 1, 4),
        item("minecraft:redstone", 8, 4, 16), item("minecraft:lapis_lazuli", 4, 2, 8), item("minecraft:emerald", 2, 1, 3),
        item("minecraft:wheat_seeds", 5, 4, 12), item("minecraft:carrot", 4, 2, 6), item("minecraft:potato", 4, 2, 6),
        item("minecraft:sugar", 4, 3, 8), item("minecraft:nether_wart", 4, 2, 6), item("minecraft:slime_ball", 5, 2, 8),
        item("jdte:raw_rockvein_iron", 9, 2, 6), item("jdte:raw_ashbloom_gold", 5, 1, 4),
        item("jdte:raw_starprism", 2, 1, 2), item("jdte:time_fluid_catalyst", 3, 1, 3),
        item("jdte:capacity_upgrade", 3), item("jdte:filter_upgrade", 3), item("jdte:range_upgrade", 2),
        item("jdte:rockmarrow_goo", 2), item("jdte:pattern_goo", 2), item("jdte:pattern_restore_goo", 2),
        item("justdirethings:ferricore_ingot", 8, 2, 6), item("justdirethings:blazegold_ingot", 5, 1, 4),
        item("justdirethings:ferricore_pickaxe", 2), item("justdirethings:blazegold_sword", 1),
        item("justdirethings:fluid_canister", 1), item("jdte:block_sampler", 2),
    ]
    tools = [item("jdte:eclipsealloy_wrench", 9), item("jdte:glow_goo_brush", 9), item("jdte:upgrade_storage", 10),
             item("jdte:mineral_survey", 10), item("jdte:block_sampler", 10),
             item("justdirethings:blazegold_pickaxe", 10), item("justdirethings:blazegold_sword", 9),
             item("justdirethings:fluid_canister", 10), item("justdirethings:celestigem_paxel", 3),
             item("jdte:advanced_upgrade_storage", 2), item("jdte:big_fluid_tank", 2), item("jdte:repair_talisman", 1)]
    valuables = [item("jdte:overclock_upgrade", 10), item("jdte:capacity_upgrade", 16, 1, 2), item("jdte:fortune_upgrade", 7),
                 item("jdte:raw_starprism", 10, 2, 5), item("jdte:raw_tide_etched_alloy", 3, 1, 2),
                 item("justdirethings:eclipsealloy_ingot", 4, 1, 2), item("minecraft:diamond", 9, 1, 3),
                 item("minecraft:golden_apple", 8), item("jdte:embercalyx_goo", 7), item("jdte:starpendant_goo", 2)]
    write("loot_table/chests/gel_ruins/supplies.json", table([pool(supplies, 4, 7)]))
    write("loot_table/chests/gel_ruins/valuables.json", table([pool(valuables)]))
    write("loot_table/chests/gel_ruins/hidden.json", table([
        pool([reference("supplies")]), pool(tools),
        # Exactly one mutually exclusive roll. Zero quality and bonus rolls keep Luck out of the 5/1/94 split.
        pool([item("jdte:creative_upgrade", 5), item("jdte:creative_energy_cell", 1), reference("valuables", 94)])
    ]))
    write("loot_table/chests/gel_ruins/maintenance.json", table([
        pool([item("jdte:block_sampler")]), pool([item("jdte:pattern_restore_goo", 1, 1, 2)]),
        pool([item("minecraft:nether_wart", 1, 6, 10)]), pool([item("minecraft:chiseled_stone_bricks", 1, 3, 6)]),
        pool([item("minecraft:chiseled_polished_blackstone", 1, 3, 6)]), pool([item("minecraft:chiseled_quartz_block", 1, 3, 6)])
    ]))


if __name__ == "__main__":
    generate()
