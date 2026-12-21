#!/usr/bin/env python3
from pathlib import Path
import tempfile
import unittest

from validate_docs import (
    GUIDE_DIR,
    ITEMS_JAVA,
    article_item_ids,
    item_page_errors,
    mismatched_localized_item_ids,
    recipe_errors,
    registered_items_from_source,
    undocumented_registered_items,
)


class RegisteredItemsTest(unittest.TestCase):
    def test_short_pages_require_a_matching_article_and_both_languages(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "goo.md").write_text("---\nitem_ids:\n  - jdte:goo\n---\n", encoding="utf-8")
            entry = {"topic": "goo", "zh": "凝胶", "en": "Goo"}
            self.assertEqual([], list(item_page_errors(root, {"goo": entry})))
            entry["en"] = " "
            self.assertEqual(
                ["item page bucket missing from topic goo", "item page bucket missing en text"],
                list(item_page_errors(root, {"bucket": entry})),
            )

    def test_recipe_cards_require_matching_crafting_outputs_in_both_languages(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            english = root / "_en_us"
            english.mkdir()
            recipes = root / "recipes"
            recipes.mkdir()
            ref = '<RecipeFor id="jdte:goo" />'
            (root / "goo.md").write_text(ref, encoding="utf-8")
            (english / "goo.md").write_text("", encoding="utf-8")
            path = recipes / "alternate.json"
            path.write_text('{"type":"minecraft:smithing_transform","result":{"id":"jdte:goo"}}', encoding="utf-8")
            self.assertEqual(
                ["localized recipe references differ: goo.md", "no displayable crafting recipe for jdte:goo in goo.md"],
                list(recipe_errors(root, recipes)),
            )
            (english / "goo.md").write_text(ref, encoding="utf-8")
            path.write_text('{"type":"minecraft:crafting_shapeless","result":{"id":"jdte:goo"}}', encoding="utf-8")
            self.assertEqual([], list(recipe_errors(root, recipes)))

    def test_journal_mappings_ignore_body_lists_and_handle_quoted_ids(self):
        with tempfile.TemporaryDirectory() as directory:
            page = Path(directory) / "machine.md"
            page.write_bytes(
                b'---\r\nitem_ids:\r\n  - "jdte:machine"\r\n---\r\n- jdte:example\r\n'
            )
            self.assertEqual(["jdte:machine"], article_item_ids(page))

    def test_journal_requires_closed_front_matter(self):
        with tempfile.TemporaryDirectory() as directory:
            page = Path(directory) / "machine.md"
            page.write_text("---\nitem_ids:\n  - jdte:machine\n", encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "machine.md"):
                article_item_ids(page)

    def test_parses_direct_and_block_item_registrations(self):
        source = """
        public static final DeferredHolder<Item, Item> DIRECT =
            ITEMS.register("direct", Item::new);
        public static final DeferredHolder<Item, BlockItem> BLOCK =
            blockItem("block", JDTEBlocks.BLOCK);
        """

        self.assertEqual(
            {"direct", "block"},
            registered_items_from_source(source),
        )

    def test_rejects_unrecognized_deferred_item_declaration(self):
        source = """
        public static final DeferredHolder<Item, Item> HIDDEN = makeItem("hidden");
        """

        with self.assertRaisesRegex(ValueError, "unrecognized item registration"):
            registered_items_from_source(source)

    def test_every_static_jdte_item_is_present_in_guide_item_ids(self):
        self.assertEqual(
            [],
            undocumented_registered_items(ITEMS_JAVA, GUIDE_DIR),
        )

    def test_reports_localized_item_id_mismatch(self):
        template = """---
navigation:
  title: {title}
  icon: "jdte:machine"
  position: 1
item_ids:
  - jdte:{item_id}
---

# {title}
"""
        with tempfile.TemporaryDirectory() as temporary_directory:
            guide_dir = Path(temporary_directory)
            english_dir = guide_dir / "_en_us"
            english_dir.mkdir()
            (guide_dir / "machine.md").write_text(
                template.format(title="机器", item_id="machine"),
                encoding="utf-8",
            )
            (english_dir / "machine.md").write_text(
                template.format(title="Machine", item_id="different_machine"),
                encoding="utf-8",
            )

            self.assertEqual(
                ["machine.md"],
                mismatched_localized_item_ids(guide_dir),
            )


if __name__ == "__main__":
    unittest.main()
