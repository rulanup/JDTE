# 凝胶工程手记

拿一本书和一个黏液球无序合成手记，右键打开。默认按 H 查阅主手物品，在容器中指向已收录的物品并按住 H 八个游戏刻即可查阅。关闭后返回原界面。按键可以在控制设置中修改。

按 Ctrl+F 搜索，输入名称、注册 ID、全拼、拼音首字母或正文词语，按 Enter 打开当前结果页的第一篇。方向键、翻页键或滚轮都能翻页。文章底部可以按页收藏或写笔记。保存空白笔记即删除。个人数据保存在游戏目录下的 `jdte/journal/<玩家 UUID>.json`，同一账号的不同世界共用一份。正文重新分页后，旧书签对应的文字可能会移动。

## 增加文章

在 `src/main/resources/assets/jdte/journal` 新建中文 Markdown 文件，英文版放在 `_en_us`，两种语言使用相同的文件名和物品列表。文件名是持久化标识，请保持稳定。

```md
---
navigation:
  title: 荧光凝胶
  icon: "jdte:glow_goo"
  position: 71
item_ids:
  - jdte:glow_goo
  - jdte:glow_goo_brush
---

# 荧光凝胶

把凝胶贴到石砖上，等金色纹路爬到相邻的砖面。

<RecipeFor id="jdte:glow_goo" />

## 调光

拿起刷子，左键空气调节亮度。

另见[形态凝胶](morph-goo.md)。
```

1. 将文件名去掉扩展名后放进 `chapters.json` 对应章节。九组数组按目录顺序排列，组内顺序即阅读顺序。当前章节目录每页适合放十个条目。
2. 在 `pinyin.json` 为该文件名补充全文拼音和缩写，如 `"glow-goo": "yingguangningjiao ygnj"`。正文和注册名自动参与搜索。
3. 普通段落按实际字宽换行。二级标题带荧光笔标记。表格按行展示，各列以间隔点分隔。可使用引用、列表和相对页面链接。
4. 独占一行的 `ItemImage`、`BlockImage`、`ItemIcon` 显示游戏物品图标与名称。`RecipeFor` 使用产物 ID，显示当前客户端配方表中首个匹配的常规工作台配方。无匹配时显示提示。多种原料会轮播。
5. 目前还维护两个旧入口。GuideME 页面由 Gradle 的 processResources 自动导出。请在 `scripts/generate_patchouli_book.py` 的 CATEGORIES 中补充新条目，更新生成资源数量测试，运行以下命令。

```powershell
python -X utf8 scripts/generate_patchouli_book.py
python -X utf8 scripts/validate_docs.py
python -X utf8 -m unittest discover -s scripts -p 'test_*.py'
.\gradlew.bat processResources
```

游戏中按 F3+T 重载资源，然后重新打开手记。章节与页面按需读取。将来移除旧指南时请保留 journal 目录、新物品、配方和客户端阅读器。旧指南导出和帕秋莉脚本校验可单独移除，并检查 JDT 自带手册下的 JDTE 扩展条目。
