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

## 双页图解

给每篇文章在同目录的 `steps.json` 里加一个同名对象。`icons` 写三个已注册的物品 ID，`zh` 和 `en` 各写三句操作说明。每一步尽量控制在 30 个汉字或 60 个英文字符内。读者默认翻看图解，点「阅读详细说明」进入完整 Markdown，点标题返回。配方、代码和公式按钮会直接跳到第一处对应内容。

## 复制代码和公式

用三个反引号包裹代码，起始行可写语言名。独占一行的 `$$ ... $$` 或 `latex`、`math`、`tex` 围栏会显示为数学式。支持分数、根号、上下标、分组、部分希腊字母与运算符。未知命令保留为文字。用花括号包裹多字符上下标。公式不支持宏、矩阵环境或外部包。

```md
$$ B = \frac{64 \times 20}{20} = 64 $$
```

点「复制」取得完整源码，或点「展开」再按 Ctrl+C。显示时的折行和省略号不会写进剪贴板。在笔记中用 Ctrl+V 粘贴，Ctrl+Enter 保存。笔记仍按纯文本储存，上限 2048 字符。

## 三维插图与操作演示

`JournalScene.forPage` 将文章标识映射到模型场景。结构从对应的 `MultiblockPartBlock` 取朝向和层号，生长示例按毫秒定义每种方块状态的显示区间。拖动图解可旋转，点「拖转 / 重置」复位。图中的组装和生长是加速示意，游戏中的多方块机器仍是一次放置成型。

`lessons.json` 按文章标识挂载演示，每行依次为动作、中文提示和英文提示。例子如下。

```json
{
  "glow-goo": [
    ["wall", "放石砖。", "Place bricks."],
    ["brush", "打开调光面板。", "Open the light panel."],
    ["dim", "调低一级。", "Dim by one."],
    ["save", "保存亮度。", "Save brightness."],
    ["paint", "检查结果。", "Check the result."]
  ]
}
```

每条脚本最多 64 步，每步 52 个客户端刻，第 20 刻执行。空格暂停，左右方向键跳步。角色只在客户端绘制，方块放在临时场景内。演示不会运行世界刻、触发服务端生产、执行命令或模拟系统键鼠。教学面板使用独立数据，不能直接把正常联网界面接进来。

| 主题 | 动作顺序 |
|---|---|
| 荧光刷 | `wall → brush → dim → save → paint` |
| 创造能量单元 | `cell → load → open → instant → limit → close` |
| 岩髓凝胶 | `goo → feed → ore → rock → grow → harvest` |

可以重复调光或切换设置。面板动作必须和打开的界面匹配。扩展动作时同步更新 `JournalLesson.Action`、解析检查和 `JournalLessonScreen` 的手持物品、按钮引用及本地动作。回跳会重新执行已完成步骤，因此所有副作用都必须留在演示对象内。
