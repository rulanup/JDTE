#!/usr/bin/env python3
"""Validate bilingual Engineering Journal articles, item mappings and translations."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LANG_DIR = ROOT / "src/main/resources/assets/jdte/lang"
GUIDE_DIR = ROOT / "src/main/resources/assets/jdte/journal"
RECIPE_DIR = ROOT / "src/main/resources/data/jdte/recipe"
BLOCKS_JAVA = ROOT / "src/main/java/com/jdte/setup/JDTEBlocks.java"
ITEMS_JAVA = ROOT / "src/main/java/com/jdte/setup/JDTEItems.java"

ITEM_DECLARATION = re.compile(
    r"public\s+static\s+final\s+DeferredHolder<Item,"
)
ITEM_REGISTRATION = re.compile(
    r"public\s+static\s+final\s+DeferredHolder<Item,.*?>\s+[A-Z0-9_]+\s*=\s*"
    r'(?:ITEMS\.register|blockItem)\s*\(\s*"([a-z0-9_]+)"',
    re.DOTALL,
)

# Machines documented on a shared page instead of a family page of their own.
GUIDE_ALIASES = {
    "extended_clicker": "extended-machines",
    "extended_block_breaker": "extended-machines",
    "extended_block_placer": "extended-machines",
    "extended_block_swapper": "extended-machines",
    "extended_dropper": "extended-machines",
    "extended_sensor": "extended-machines",
    "extended_fluid_collector": "extended-machines",
    "extended_fluid_placer": "extended-machines",
    "extended_generator": "extended-machines",
    "extended_fluid_generator": "extended-machines",
    "extended_experience_holder": "extended-machines",
    "large_mineral_extractor": "mineral-extractor",
    "raw_rockvein_iron_cluster": "rockmarrow-goo",
    "mineral_mother_rock": "rockmarrow-goo",
    "mineral_crystal_cluster": "rockmarrow-goo",
    "embercalyx_goo": "rockmarrow-goo",
    "raw_ashbloom_gold_cluster": "rockmarrow-goo",
    "starpendant_goo": "rockmarrow-goo",
    "raw_starprism_cluster": "rockmarrow-goo",
    "dusktide_goo": "rockmarrow-goo",
    "raw_tide_etched_alloy_cluster": "rockmarrow-goo",
    "bio_pod": "bio-mother-rock",
    "life_goo": "bio-mother-rock",
    "sampled_stairs": "pattern-goo",
}

# Internal structure blocks are registered for world state, not as standalone machines.
NON_GUIDE_BLOCKS = {"large_greenhouse_part", "life_synthesis_part", "large_mineral_extractor_part"}

TIER_PREFIXES = ("basic_", "advanced_", "extended_")


def fail(errors):
    for err in errors:
        print(f"ERROR: {err}")
    sys.exit(1)


def load_lang(name):
    path = LANG_DIR / name
    with path.open(encoding="utf-8") as fh:
        return json.load(fh)


def registered_blocks():
    text = BLOCKS_JAVA.read_text(encoding="utf-8")
    return re.findall(r'BLOCKS\.register\("([a-z0-9_]+)"', text)


def registered_items_from_source(source):
    declaration_count = len(ITEM_DECLARATION.findall(source))
    item_ids = ITEM_REGISTRATION.findall(source)
    if len(item_ids) != declaration_count or len(set(item_ids)) != len(item_ids):
        raise ValueError(
            "unrecognized item registration or duplicate item id in JDTEItems.java"
        )
    return set(item_ids)


def article_item_ids(path):
    # Mirror JournalLibrary.parse. Lists in the Markdown body are not item mappings.
    parts = re.split(r"^---[ \t]*\n", path.read_text(encoding="utf-8"), maxsplit=2, flags=re.M)
    if len(parts) != 3:
        raise ValueError(f"missing journal front matter in {path}")
    lines = (line.strip().replace('"', '') for line in parts[1].splitlines())
    return [line[2:].strip() for line in lines if line.startswith("- ")]


def guide_item_ids(guide_dir):
    return {
        item.removeprefix("jdte:")
        for path in guide_dir.glob("*.md")
        for item in article_item_ids(path)
        if item.startswith("jdte:")
    }


def mismatched_localized_item_ids(guide_dir):
    english_dir = guide_dir / "_en_us"
    mismatches = []
    for chinese_path in sorted(guide_dir.glob("*.md")):
        english_path = english_dir / chinese_path.name
        if not english_path.is_file():
            continue
        if article_item_ids(chinese_path) != article_item_ids(english_path):
            mismatches.append(chinese_path.name)
    return mismatches


def undocumented_registered_items(items_java, guide_dir):
    registered = registered_items_from_source(items_java.read_text(encoding="utf-8"))
    return sorted(registered - guide_item_ids(guide_dir))


def item_page_errors(guide_dir, entries):
    topics = {p.stem: set(article_item_ids(p)) for p in guide_dir.glob("*.md")}
    for name, entry in entries.items():
        topic = entry.get("topic")
        if f"jdte:{name}" not in topics.get(topic, ()):
            yield f"item page {name} missing from topic {topic}"
        for lang in ("zh", "en"):
            text = entry.get(lang)
            if not isinstance(text, str) or not text.strip():
                yield f"item page {name} missing {lang} text"


def recipe_errors(guide_dir, recipe_dir):
    # JournalScreen indexes crafting outputs, not recipe filenames or smithing recipes.
    outputs = set()
    for path in recipe_dir.rglob("*.json"):
        recipe = json.loads(path.read_text(encoding="utf-8"))
        if recipe.get("type") in ("minecraft:crafting_shaped", "minecraft:crafting_shapeless"):
            outputs.add(recipe["result"]["id"])
    pattern = re.compile(r'<RecipeFor\s+[^>]*?id="([^"]+)"')
    for page in guide_dir.glob("*.md"):
        english = guide_dir / "_en_us" / page.name
        refs = set(pattern.findall(page.read_text(encoding="utf-8")))
        if english.is_file() and refs != set(pattern.findall(english.read_text(encoding="utf-8"))):
            yield f"localized recipe references differ: {page.name}"
        for item in sorted(refs - outputs):
            if item.startswith("jdte:"):
                yield f"no displayable crafting recipe for {item} in {page.name}"


def guide_family(block_name):
    if block_name in GUIDE_ALIASES:
        return GUIDE_ALIASES[block_name]
    if block_name.startswith("greenhouse_matrix_"):
        return "greenhouse-matrix"
    name = block_name
    for prefix in TIER_PREFIXES:
        if name.startswith(prefix):
            name = name[len(prefix):]
            break
    return name.replace("_", "-")


def main():
    errors = []

    en = load_lang("en_us.json")
    zh = load_lang("zh_cn.json")
    only_en = sorted(set(en) - set(zh))
    only_zh = sorted(set(zh) - set(en))
    for key in only_en:
        errors.append(f"lang key only in en_us.json: {key}")
    for key in only_zh:
        errors.append(f"lang key only in zh_cn.json: {key}")

    blocks = registered_blocks()
    if not blocks:
        errors.append("no block registrations parsed from JDTEBlocks.java")
    for block in blocks:
        key = f"block.jdte.{block}"
        if key not in en:
            errors.append(f"missing lang key: {key}")

    zh_pages = {p.name for p in GUIDE_DIR.glob("*.md")}
    en_pages = {p.name for p in (GUIDE_DIR / "_en_us").glob("*.md")}
    chapters = json.loads((GUIDE_DIR / "chapters.json").read_text(encoding="utf-8"))
    pages = [slug + ".md" for chapter in chapters for slug in chapter]
    if len(chapters) != 9 or len(pages) != len(set(pages)) or set(pages) != zh_pages:
        errors.append("journal chapters must cover every article exactly once")
    for directory in (GUIDE_DIR, GUIDE_DIR / "_en_us"):
        for path in directory.glob("*.md"):
            for target in re.findall(r"\]\(([^)#]+\.md)(?:#[^)]*)?\)", path.read_text(encoding="utf-8")):
                if target not in pages:
                    errors.append(f"unresolved article link in {path.name}: {target}")
    for page in sorted(zh_pages - en_pages):
        errors.append(f"journal page missing English translation: _en_us/{page}")
    for page in sorted(en_pages - zh_pages):
        errors.append(f"journal page missing Chinese original: {page}")
    for page in mismatched_localized_item_ids(GUIDE_DIR):
        errors.append(f"localized journal item_ids differ: {page}")

    entries = json.loads((GUIDE_DIR / "items.json").read_text(encoding="utf-8"))
    errors.extend(item_page_errors(GUIDE_DIR, entries))
    errors.extend(recipe_errors(GUIDE_DIR, RECIPE_DIR))
    steps = json.loads((GUIDE_DIR / "steps.json").read_text(encoding="utf-8"))
    if set(steps) != {path.stem for path in GUIDE_DIR.glob("*.md")}:
        errors.append("illustrated steps must cover every article")
    for slug, card in steps.items():
        for key in ("icons", "zh", "en"):
            if len(card.get(key, [])) != 3 or not all(card[key]):
                errors.append(f"{slug} requires three non-empty {key} steps")

    mapped = guide_item_ids(GUIDE_DIR)
    for block in blocks:
        if block in NON_GUIDE_BLOCKS or block in mapped:
            continue
        family = guide_family(block)
        full = block.replace("_", "-")
        if f"{family}.md" not in zh_pages and f"{full}.md" not in zh_pages:
            errors.append(f"no journal page for machine '{block}' (expected {family}.md or {full}.md)")

    try:
        missing_item_docs = undocumented_registered_items(ITEMS_JAVA, GUIDE_DIR)
    except ValueError as exception:
        errors.append(str(exception))
    else:
        for item_id in missing_item_docs:
            errors.append(f"undocumented registered item: jdte:{item_id}")

    if errors:
        fail(errors)
    print(f"OK: {len(en)} lang keys, {len(blocks)} blocks, {len(zh_pages)} articles, {len(entries)} item pages validated")


if __name__ == "__main__":
    main()
