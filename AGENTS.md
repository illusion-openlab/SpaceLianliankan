# SpaceLianliankan — Project Agent Guidance

## 这个项目是什么

**空间连连看**：PICO OS 6 Spatial SDK 应用（包名 `tech.illusion.spacelianliankan`）。开始页（标题 + 历史最佳 + "开始游戏"）点击后从第 1 关开始，窗口左侧显示牌墙（网格尺寸随关卡变化，最大 8×6），右侧常驻 HUD（关卡 N/5 + 倒计时 + 实时分值 + 重新开始按钮）；交互是"抓取-搬运-放置"——射线/鼠标指向一张牌、pinch 抓起，牌跟随移动，离得最近的同图案候选目标会高亮，且只要连通判定成立（最多两次转弯、允许绕出网格外一圈）就实时画出预览连线；松手时连线亮着就消除（分值 +100），否则弹回原位；图案相同但连通判定不成立时会弹出居中提示条（"这两张图案相同，不过牌墙还没消开，暂时连不通～"，显示 6 秒），避免玩家把规则限制误判成 bug。本关清空且倒计时未归零 → 过关进入下一关（第 5 关则全部通关，回开始页，可能刷新历史最佳）；倒计时归零而本关牌墙未清空 → 失败，重开当前关（不掉回第 1 关）。

**容器：`WindowContainer`（平面窗口），不是 `Stage`。** 2026-08-13 用户明确要求："该游戏不用沉浸式，平面窗口模式就挺合适的"——这个游戏全部内容都是纯 2D Compose，没有真 3D 几何，沉浸式 Stage 没有带来任何这个游戏用得上的能力，于是从 `DefaultStage` 迁移到了 `DefaultWindowContainer`。迁移细节见下面"已验证的 Spatial SDK 能力"和"当前状态"。

**范围演变，读契约时注意版本**：v1（两次点选）→ v2（改成抓取-搬运-放置）→ v3（加回开始页+限时挑战+实时分值 HUD）→ v4（加回**关卡递进**：5 关固定配置 + HUD 重新开始按钮 + 开始页历史最佳本地持久化）→ v4 之后又经历了容器从 Stage 迁移到 WindowContainer（架构级变更，非契约范围条款，但影响了 `BoardStage.kt` 的整体实现方式）。

**产品设计与设计契约（后续所有玩法/UI改动必须先读，以契约为唯一基准）**：

- 产品规划：[`../docs/superpowers/specs/2026-08-12-space-lianliankan-design.md`](../docs/superpowers/specs/2026-08-12-space-lianliankan-design.md)
- 设计契约（v4）：[`.spatialsdk/design-contract.md`](.spatialsdk/design-contract.md) —— 面板/元素/状态/文案/截图验证计划的唯一基准。**注意契约文字仍然是按 Stage/3D 面板悬浮的语境写的，容器已经改成 WindowContainer 了，视觉/交互层面的约束仍然有效，"面板悬浮在头显前方 1.1m" 这类空间定位描述已经不适用，读的时候心里换算一下**
- 视觉稿源文件：[`.spatialsdk/design-ref/design-mockup.html`](.spatialsdk/design-ref/design-mockup.html)

## 当前状态（2026-08-13）

**代码全部落地，核心 bug 已修复，容器已迁移到 WindowContainer，UI 重新设计（配色+布局）已完成。仍然遗留的验证缺口见下方加粗部分。**

**UI 重新设计（本 session 最新一轮）**：用户原话"当前的看起来没有主题色彩，并且页面布局也很丑"，并明确授权自主设计、完成前不用来回确认。做了两件事：

1. **固定深色太空配色**：新增 `content/SpaceTheme.kt` 的 `SpaceLianliankanColorScheme`（`defaultColorScheme(...)` 定制 16 个语义角色，取值来自已批准的 `design-mockup.html` 的 `:root` token），配合 manifest 里 `materialbackground="0"` 关掉系统自适应玻璃，`Main.kt` 用 `PicoTheme(colorScheme = SpaceLianliankanColorScheme)` 包裹；根 `Box` 自己画 `fillSecondary` 背景 + `StarfieldBackground`（Canvas 撒点星星，纯装饰，`remember` 一次不随 tick 重算）。
2. **统一四块卡片的表面**：`BoardStage`（牌墙）、`HudPanel`、`StartPanel`、`ResultPanel` 原本各自用 `Modifier.backgroundMaterial(true, Material.Regular)`——那是系统自适应玻璃，会随环境光/背景内容变色，跟"固定不随环境变化的太空主题"这个设计意图直接矛盾，是"没有主题色彩"这条反馈的真正病灶（配色方案再怎么改，四张卡片自己的底色都不会跟着变）。改成 `content/SpaceTheme.kt` 里新增的共享 `Modifier.spacePanel(cornerRadius)` 扩展函数：`fillPrimary` 底色 + `dividerLine` 描边，四处调用点全部换掉。顺带给 `HudPanelContent` 加了个"航行状态"小标题 + 分隔线，`ResultPanelContent` 的标题颜色按结局语义化（过关/全通关用 `passable` 绿色，失败用 `error` 红色，之前三种结局标题都是同一个白色），`StartPanelContent` 加了副标题和满宽按钮。

这轮改动**只动了颜色/表面/文案，没有动任何尺寸/间距/坐标数学**（`boardWidth`/`boardHeight`/`CELL_SIZE`/`pxToCell` 等全部原样），所以不会影响上面拖拽判定那套逻辑。

**验证情况**：`./gradlew assembleDebug` + `testDebugUnitTest` 全绿；模拟器上装机启动确认 `topResumedActivity` 是自己的包、`adb logcat -b crash` 干净、无异常堆栈——运行时健康有证据。**但目前拿不到一张干净的视觉截图**：另一个并行会话的 `tech.illusion.spacegomoku` 当时开着 Stage（`dumpsys window windows` 能看到它挂了 3 个窗口，含 `Sys2996:` 前缀），只要它的 Stage 还开着，`pico-cli capture screenshot` 截出来的就是压缩掉的模拟房间背景图（`com.pxr.scenarioprovider` 系统组件渲染的），不是本应用的画面——即使本应用窗口在 `dumpsys` 里各项健康指标（`HAS_DRAWN`/`isVisible=true`/正确 frame 尺寸）都跟系统 launcher 窗口完全一致也一样。这不是本应用的 bug，详见记忆 `shared-emulator-across-sessions.md` 里 2026-08-13 追加的那段。**下一个 session 想验证视觉效果时，先检查有没有别的会话的包在 `dumpsys window windows` 里挂多个窗口，没有才截图，否则等它关掉或换真机验证。**

- `MatchEngine`（网格状态/图案生成/BFS 连通判定/`findPath` 真实路径重建/卡住检测/`canMatch` 纯查询）：纯 Kotlin，单测全绿（含 `findPath` 结构性校验、发牌/洗牌可解性回归测试）
- `LevelLibrary`（5 关配置表）、`GameClock`（单关倒计时）：纯 Kotlin，各自有单测
- 开始页 + 关卡系统 + HUD + 历史最高分（v4）：`BoardStage.kt` 是完整状态机（`NotStarted`/`Playing`/`Cleared`/`AllClear`/`Failed`），`StartPanel.kt`/`HudPanel.kt`/`ResultPanel.kt` 三个面板都已实现
- 抓取-搬运-放置拖拽交互：已从 `detectSpatialPointerEvent`（读绝对坐标）**重构为 `detectSpatialDragGesture`（读一次起点 + 累加相对位移）**，原因见下方"已验证的 Spatial SDK 能力"——这是本 session 修复的一个真实坐标 bug，不是风格偏好
- 命中判定：从"累加位置落在哪个格子"的单点判定改成"拎起的牌跟每个格子的重叠面积，面积最大的格子获胜"（`overlapCell()`），对累加误差更宽容
- 连接线预览：从"起点→折角点→终点"的固定两段折线，改成画 `MatchEngine.findPath()` 返回的真实路径（虚拟边框格投影到面板可见边缘，因为面板会裁切超出边界的绘制）
- 图案相同但连不通时的提示条（`BlockedHintBanner`）：居中显示 6 秒，浅色底+深色字，帮玩家分清"我瞄错了"和"规则暂时不允许"

- **本 session 修复的三个真实 bug（不是风格调整，是真的算错了）**：
  1. 牌墙网格外框的 `Column` 从来没有真正吃掉 `BOARD_PADDING` 这块内边距（用 `fillMaxSize()` 而没有配对的 `.padding()`），导致格子被拉伸得比 `pxToCell`/`cellCenterPx` 假设的大，越靠边角落差越大——像素实测验证：修复前格子间距 ~112px，代码假设 94px；修复后实测 ~93-94px，吻合
  2. 抓取-拖拽用 `detectSpatialPointerEvent` 读绝对坐标在头显真实交互下不可靠：PICO 的注视+捏合交互里 `SpatialPointerInfo.x/y` 反映的是注视点，捏合拖拽时注视点基本不动，手的真实位移只在 `dragAmount`（相对增量）字段里——这是同工作区 StockQuote 项目 2026-08-11 用真机原始输入日志实测出的结论（`StockQuote/.../DetailScreen.kt`/`ChartPan.kt` 的注释）。抓取那一下（一次性动作）可靠，但拖拽中/松手时读绝对坐标不可靠，这正是"松手判定的格子跟玩家实际停留的格子对不上"的根因。修复：改用 `detectSpatialDragGesture`，只在 `onDragStart` 读一次起点，之后全靠累加 `dragAmount`
  3. 一次调查中误以为是这个 bug、但实际是"经典规则本身在牌墙密集时确实连不通"的情况——两者外观完全一样（牌不消失），排查时不要想当然，先手工验证 `canConnect` 的路径可行性，或者直接看重叠判定/累加坐标的日志

- **验证缺口（仍然存在，交给下一个 session/用户之前必须读）**：agent 没有工具能模拟真实的头显注视+捏合拖拽手势，`adb shell input tap/swipe` 在模拟器上偶尔能摸到输入管线（logcat 能看到 `SpaceInteractionKindExtra` 被访问）但点不准 `SpatialUI` 按钮、也不能可靠模拟一次完整拖拽，还曾经意外把 App 挤出前台（原因不明，未复现）。**目前所有拖拽相关的验证都是靠用户在模拟器上用鼠标实际操作 + 复盘 `Log.e` 埋点日志（`dragStart`/`dragEnd`，见 `BoardGridContent`）完成的，agent 自己一次都没能独立复现过一次成功的拖拽**。这两处埋点日志目前还留在代码里（`Log.e(TAG, "dragStart ...")` / `"dragEnd ..."`），不是临时钩子，是长期诊断用的，不需要删

### 2026-08-18：赛博朋克换肤（"Neon Grid"，纯配色，不改玩法）

用户要一版赛博风主题色。先用 Artifact 做了 3 版方向差异明显的配色预览（Neon Grid 紫黑+品红/青、Acid Terminal 近黑绿单色、Chrome & Amber 冷钢灰+暖琥珀），每版都用游戏真实面板结构渲染，不是抽象色块——用户选了 Neon Grid，并确认牌面 4 色一起换。

改动：`content/SpaceTheme.kt` 的 `SpaceLianliankanColorScheme`（9 个语义角色换成紫黑底+品红高亮+青色按钮）、`content/TileIcons.kt` 的 `toFixedColor()`（4 个牌面固定色换成电光青/霓虹黄/荧光绿/霓虹橙）、`design-contract.md` §2 同步了新的牌面色值（纯数据更新，没进契约版本号——跟 2026-08-13 那次深色太空换肤一个先例：纯配色/表面改动不算契约版本事件，只有玩法范围变化才进版本号）。

几个不是照抄 Artifact 预览、而是回头看代码后特意保留/调整的地方：
- `fillTertiary`（格子底色）和 `dividerLine`（分隔线）**保留了原来的半透明白色叠加机制**，没有换成实色——`TileCell` 的"空/隐藏"态是这两个值自身 alpha 的一个分数，换成实色会让那套推导失效
- `labelSecondary`/`labelTertiary`/`labelQuaternary` **保留了"跟 labelPrimary 同色相、只降 alpha"这个机制**（分别 ~64%/~38%/~24%），没有单独挑灰紫色——这样三级文字始终是同一色系不同深浅，不是三个不相关的灰色
- `fillLight`（按钮底色 + 提示条底色）**没有选 Artifact 预览里最亮的青色**，选了饱和度高但没那么亮的中调青——因为这个值同时是 `InfoBanner`（"已重新洗牌"提示条）的背景，上面还要叠 `labelPrimary` 的近白色文字，太亮的青会让文字糊掉
- `passable`（全部通关的绿色）从原来的 `#3FCF7A` 挪到了更偏青的 `#2EE6A8`——因为新牌面色里加了一个荧光绿 `#39FF88`，跟旧的 `passable` 太接近，容易在视觉上混

验证情况：`./gradlew assembleDebug` + `testDebugUnitTest` 全绿（纯颜色值改动，没有任何测试覆盖颜色本身，这里只是确认没引入语法/类型错误、没有其它测试被意外改坏）。**没有任何真机/模拟器视觉截图**，同样受这个项目一直以来的"agent 摸不了 SpatialUI"限制——新配色实际观感如何，仍然需要人工装机确认。

### 2026-08-18：窗口改成随内容自适应尺寸（不是纯配色，是尺寸/布局改动）

用户反馈截图：开始页那张 480×300dp 的卡片被摆在一个固定 1040×580dp 的大窗口正中央，四周全是没用上的黑色空间；进游戏后小关卡（如第 1 关只有 4 列）同样在这个大窗口里显得很空。根因是 manifest 里 `pico.spatial.windowcontainer.defaultsize="1040x580"` 是按"最宽的关卡（8 列棋盘）+ 固定 280dp 侧栏"这个上限一次性定死的，且原来 `resizetype="1"`（`ContentMinSize`）只对内容尺寸设下限，不设上限——即使代码里传更小的尺寸给窗口也不会让窗口收缩，只会在窗口比内容还小时把窗口撑大。

**这不是新猜出来的机制，是查了 `pico-dev-knowledge` MCP 的 `declare-a-windowcontainer.md` 文档确认的**：窗口最终尺寸由 `defaultSize` 和 `Modifier.windowConstraints(...)`（在 `content` 参数收到的 `WindowContainerConstraintsScope`/`WindowContainerScope` receiver 上调用）共同决定；`resizetype="2"`（`ContentSize`）才会同时用 `windowConstraints` 的下限和上限，`"1"` 只用下限（上限被忽略）。

改动：
1. `AndroidManifest.xml`：`pico.spatial.windowcontainer.resizetype` 从 `"1"` 改成 `"2"`；`defaultsize` 从 `1040x580` 改成 `528x348`（开始页卡片 480×300 + 每边 24dp 外边距——只影响首帧,后续全靠下面第2点动态覆盖)。
2. `BoardStage.kt`：函数签名从普通 `@Composable fun BoardStage()` 改成 `@Composable fun WindowContainerScope.BoardStage()`——`Modifier.windowConstraints` 是 `WindowContainerConstraintsScope` 的成员扩展函数，只有在这个 receiver 的作用域里才能解析到，而 `DefaultWindowContainer { content }` 的 `content` lambda receiver 正是 `WindowContainerScope`（实现了 `WindowContainerConstraintsScope`）。`Main.kt` 里 `DefaultWindowContainer { PicoTheme { BoardStage() } }` 完全没改——`PicoTheme` 的 content lambda 本身没有 receiver，所以外层 `DefaultWindowContainer` 提供的隐式 `WindowContainerScope` receiver 能穿透它，`BoardStage()` 调用点不需要显式传参就能解析成扩展函数调用。函数体内根据 `phase`（开始页 vs. 进行中/结算，按 `showStart` 布尔值分支）算出目标宽高，通过 `.windowConstraints(width=, height=)` 敷在根 `Box` 上，每次重组都会重新钉一次窗口尺寸：
   - 开始页：直接用 `StartPanel.kt` 新导出的 `START_PANEL_WIDTH`/`START_PANEL_HEIGHT` 常量（480×300dp）+ 外边距。**同时把开始页的渲染也从"Row 左格子+ 右侧固定 280dp 空列"改成单独一个居中 `Box`**——如果只改尺寸不改布局，窗口收缩后原来固定 280dp 的右列会挤爆左边卡片的可用宽度。
   - 进行中/结算：`LevelLibrary.forLevel(currentLevel)` 拿到当前关卡的 `cols`/`rows`，用新提取的 `boardSize(cols, rows)`（原来是 `BoardGridContent` 内联的 `boardWidth`/`boardHeight` 计算，现在两处共用同一个函数，避免尺寸公式在两处各写一遍、以后改一处忘了改另一处）算出棋盘尺寸，加上侧栏宽度（280dp）+ 行内间距（24dp）+外边距。**没有单独测 HUD/结算面板的高度**——`LevelLibrary` 5 关全部是 6 行，棋盘高度（515dp）恒定且明显比 HUD/结算面板内容高，直接拿棋盘高度当整体高度够用，没有必要为了这个再单独测一次侧栏高度。
3. `StartPanel.kt`：把原来内联在 `.size(width=480.dp, height=300.dp)` 里的两个数字提成 `internal val START_PANEL_WIDTH`/`START_PANEL_HEIGHT`，给 `BoardStage.kt` 的窗口尺寸计算复用，避免两处数字各写一份、以后改一个忘了改另一个。

**这不是新猜出来的设计意图，反而是补上了容器迁移时丢掉的东西**：`.spatialsdk/design-contract.md` 里棋盘那一行原文写的是"物理尺寸随关卡网格比例变化，最大约 0.62m×0.47m，小关卡按比例缩小"——Stage→WindowContainer 迁移那次改动把窗口尺寸钉死成了"按最宽关卡算的固定值"，这次是把"随关卡尺寸变化"这条本来就在契约里的约束找回来，不是新提的设计方向，所以没有进契约版本号（跟前两次纯配色改动一个先例，只有玩法范围变化才进版本号）。

验证情况：`./gradlew assembleDebug` + `testDebugUnitTest` 全绿；确认打包后的 `AndroidManifest.xml` 里 `resizetype` 确实是 `"2"`。**同样卡在"agent 摸不了 SpatialUI"这条老限制上，没有任何真机/模拟器视觉截图**——窗口是否真的按预期收缩/随关卡变化，仍然需要人工装机确认（尤其要看第 1 关这种窄棋盘的关卡，以及从开始页进入游戏那一下窗口尺寸切换是否流畅、有没有跳动或裁切）。

**2026-08-18 后续修复：这条窗口自适应尺寸改动引入了一个真 bug——点"开始游戏"没反应，根因是 `LaunchActivity` 缺了 `android:configChanges`。** 用户反馈"点击开始游戏无法正常开始"，附了一段真机/模拟器录屏（鼠标在模拟器实时窗口里点击，不是 adb 脚本模拟）。逐帧看录屏（`ffmpeg -vf fps=15` 抽帧）能看到完整时序：光标停在"开始游戏"按钮上→按钮出现悬停高亮→**按住期间整个窗口内容突然完全消失（纯 passthrough 房间背景，面板不见了）→零点几秒后窗口内容回来，但回到的是开始页，不是牌墙**。这个"内容整个消失又回来，回到的却是初始状态"的时序，跟 Android 的一条标准行为完全对得上：`WindowContainer` 尺寸变化本质上是一次 configuration change，如果宿主 `Activity` 没有在 manifest 里声明 `android:configChanges` 覆盖对应的维度，系统会**销毁并重建这个 Activity** 来套用新配置——而不是简单地把新配置回调给它。`BoardStage.kt` 里所有游戏状态（`phase`/`engine`/`clock`/`cumulativeScore` 等）都是 `remember { mutableStateOf(...) }`，Activity 一旦被系统重建，这些全部清零重新初始化，`phase` 弹回 `GamePhase.NotStarted`——这正是"点了开始游戏，短暂卡一下，又回到开始页"这个症状的成因：**点击其实生效了**（`onStart` 确实被调用，`phase` 确实短暂变成过 `Playing`），只是窗口从"开始页尺寸"跳到"牌墙尺寸"这个自适应尺寸切换本身，把整个 Activity 重启抹掉了。

`AndroidManifest.xml` 里 `LaunchActivity` 原来完全没有 `configChanges` 属性——这在这次改动之前不是问题，因为窗口尺寸从来不会在运行时变化（这也是同工作区 `StockQuote` 项目至今不需要这个属性的原因：它声明了 `resizetype` 但代码里从来没调用过 `Modifier.windowConstraints`，窗口尺寸从头到尾是静态的）。但本 session 早些时候加的窗口自适应尺寸功能，本质上就是"运行时不断调用 `Modifier.windowConstraints(width=, height=)` 让窗口跟着 `phase`/关卡变"，这就把窗口尺寸变成了一个真正会在运行时改变的东西，缺 `configChanges` 这个坑就被踩中了。**修复依据不是猜测，是查了 SDK 自带的示例**：`declare-a-windowcontainer.md` 里两个用非默认 DSL 声明了 `resizeType` 的示例 Activity（`WindowContainerDSLStaticProp`/`WindowContainerDSLDynamicProp`）manifest 里都带着 `android:configChanges="screenLayout|screenSize|smallestScreenSize|orientation"`；反编译 SDK 自己的 `com.pico.spatial.ui.platform.stub.SpatialStubActivity`（非默认 WindowContainer 缺省用的宿主 Activity）manifest 里也带同一组 flag（外加 `keyboard|keyboardHidden`，跟本项目无关没有照抄）。给 `LaunchActivity` 加上同一组 `configChanges` 就是照抄 SDK 自己对"会动态改尺寸的 WindowContainer"的标准处理方式，不是本项目独创的猜测性修复。

**验证情况（已用可复现的 A/B 实验证实因果，不再是"看录屏推断"）**：因为模拟器合成不出点击事件（原因见下段），改用一个**临时诊断探针**绕开输入层验证——在 `BoardStage()` 里加一个 `LaunchedEffect`，3 秒后直接调 `startNewGame()`（走的是跟真实点击**完全同一条**代码路径：`phase=Playing` → `showStart=false` → `windowConstraints` 改变 → 窗口尺寸变化），同时用 `remember { UUID... }` 给每个 composition root 打一个唯一 id 打进 logcat——**id 变了就等于 composition（进而 Activity）被重建过**。两组对照结果：

- **带 `configChanges`（修复后）**：`id=d643de` 全程不变，`phase=Playing level=1 engine=true` 稳定持续 4 秒以上，截图确认牌墙+顶部状态条正常渲染。
- **手动去掉 `configChanges`（复现原 bug）**：`id=25eae9` 触发 auto-start 后 1.9 秒，logcat 出现一个**全新的 composition root `id=204194`，且 `phase=NotStarted`**（状态被抹掉）；再 1 秒后又出现第三个 `id=053d11`。也就是说这不只是"重建一次"，而是一个**震荡循环**：`phase=Playing` → 窗口变大 → Activity 重建 → `phase` 回到 `NotStarted` → 窗口变小 → 再次重建……这正好解释了用户录屏里"内容整个消失、又回来、回到开始页"那个闪烁时序。

探针已经从代码里完整删除（`grep PROBE` 为 0），`configChanges` 已恢复，`./gradlew assembleDebug` + `testDebugUnitTest` 全绿，确认打包后的 manifest 里属性落在 `LaunchActivity` 上，装机启动后 crash buffer 干净、`topResumedActivity` 是自己。**另外这次顺带拿到了这轮 UI 重构（横向状态条 + 窗口自适应尺寸）的第一张干净截图**——牌墙上方状态条显示"关卡 1/5 / 剩余时间 / 分值 / 重新开始"，窗口紧贴内容不再空旷，视觉上符合预期。

**仍然没有验证的**：真人用鼠标/真机实际点"开始游戏"这一下（探针验证的是点击**之后**的整条状态+尺寸路径，不含"点击事件本身能否被 SpatialUI 按钮接收"这一段——但用户录屏里 hover 高亮和按下态都正常出现过，说明点击接收本来就是通的，坏的一直是后面那段）。

**这次调查顺带确认的一条模拟器环境限制（以后不要在这上面浪费时间）**：这台共享模拟器的 `virtual_input` 系统服务被 SELinux 拒绝访问 `/dev/uinput`（`avc: denied { write } for name="uinput" ... scontext=u:r:virtual_input:s0`，`PvrVirtualInput: couldn't open uinput errno=13`），这是烧录进 PICO 6.0.0 模拟器系统镜像里的问题（现建了一个全新 AVD 复现过同样的拒绝日志，证实不是这台共享实例的运行时状态问题，而是镜像本身的 sepolicy 缺陷），导致 agent 用 `adb shell input tap/swipe` 完全模拟不出任何点击/捏合事件（不止是"不准"，是从日志层面看事件根本没能被系统合成出来）。真人用鼠标在模拟器实时窗口里操作走的是另一条输入路径，不受这个 SELinux 拒绝影响（这也是为什么用户能看到 hover 高亮、agent 的 adb tap 却连 hover 都触发不了）。**结论：agent 永远别再试图用 `adb shell input` 去点 SpatialUI 组件**——这不是"点不准"的问题，是这版模拟器镜像根本合成不出事件。要验证点击**之后**的逻辑，用上面那种"临时探针直接调状态转移函数 + 唯一 id 追踪 composition 重建"的办法绕开输入层，这次证明了它非常有效；要验证点击本身，只能靠人。

顺便留意（这次没验证）：从开始页到牌墙那一下窗口物理尺寸切换的过渡观感——配置变化已经不再重建 Activity 了，但 `Modifier.windowConstraints` 触发的窗口尺寸变化本身有没有肉眼可见的跳动/闪烁，仍然需要人眼确认。

### 2026-08-18：右侧栏撤掉——倒计时/分值挪到牌墙上方，结算面板改成居中弹窗

用户原话："进行结算时弹出结算信息，不要在右侧显示结算面板，倒计时以及分值显示在牌局上方"。用 brainstorming 技能先问了一个关键的范围边界问题（右侧那个常驻 280dp 栏——关卡号 N/5、"重新开始"按钮——挪完之后怎么处理），用户选了"整个撤掉，棋盘居中占满"这个推荐项，其余细节（弹窗要不要遮罩、状态条上的"重新开始"按钮结算时怎么处理）按合理设计直接落地，没有逐项确认——沿用这个项目里用户一贯的"自主设计、做完再看"授权。

改动：
1. **`HudPanel.kt` 整个重命名成 `TopStatusBar.kt`**：不是简单改内容，是形状变了（竖排侧栏 `Column` → 横排状态条 `Row`），文件名跟着改避免名不副实。`HudPanelContent(...)` 也跟着改名成 `TopStatusBarContent(...)`，三项数值（关卡/剩余时间/分值）从竖排三行改成横排三段（中间拿 SDK 的 `VerticalDivider` 分隔），宽度从固定 `200.dp` 改成 `fillMaxWidth()`，高度收进新常量 `TOP_STATUS_BAR_HEIGHT = 64.dp`。`onRestart` 参数从 `() -> Unit` 改成 `(() -> Unit)?`——传 `null` 就不渲染"重新开始"按钮，而不是渲染出来但禁用，见下面第 3 点。
2. **`ResultPanelContent` 本身没有改一行**——它一直是一张独立的 280dp 卡片（`Modifier.width(280.dp).spacePanel(...)`），"弹窗"这件事完全是调用方（`BoardStage.kt`）怎么摆它决定的：现在这张卡片被摆在整个根 `Box` 的最上层（`Alignment.Center`），前面垫一层半透明遮罩 `Modifier.background(PicoTheme.colorScheme.fillSecondary.copy(alpha = 0.72f))`——遮罩颜色复用主题已有的 `fillSecondary`（窗口根画布色）调高不透明度，不是新起一个硬编码颜色，跟这个项目一贯"改派生视觉状态时复用已有语义色的 alpha，而不是发明新色值"的做法一致（`TileCell` 空槽位/`labelSecondary` 等三级文字都是这个套路）。
3. **`BoardStage.kt` 的 `Row`（左侧牌墙权重 1f + 右侧固定 280dp 栏）整个改成 `Column`（状态条在上，`Spacer(CONTENT_GAP=16.dp)`，牌墙在下，牌墙那格用 `weight(1f)` 吃掉剩余高度）**。结算弹窗改成 `Column` 渲染完之后另起两个兄弟 `Box`（先遮罩、后弹窗内容）叠在最上面，Compose 里后声明的兄弟节点自然盖在先声明的上面，不需要额外的 z-index 机制。**遮罩本身没有加任何手势拦截**（没有 `clickable`/`pointerInput`）——这样做是安全的，前提是遮罩底下已经没有能响应的交互了：状态条的"重新开始"按钮在非 `Playing` 阶段传 `null` 直接不渲染（见上面第 1 点），牌墙自己的拖拽手势在 `frozen=true`（非 `Playing` 都算 frozen）时 `Modifier.pointerInput` 分支本来就整个不挂载——如果以后哪天要在遮罩显示时保留其他可交互元素，这个"靠别处禁用交互来保证遮罩安全"的假设就要重新检查。
4. **窗口自适应尺寸计算（2026-08-18 早些时候那次改动引入的 `windowSize`）跟着改**：右侧栏宽度（原来的 `SIDE_COLUMN_WIDTH`）从宽度算式里整个删掉，宽度现在只等于棋盘宽度 + 左右各 24dp 外边距；高度从"棋盘高度 + 外边距"改成"`TOP_STATUS_BAR_HEIGHT`(64dp) + `CONTENT_GAP`(16dp) + 棋盘高度 + 外边距"，把状态条自己的高度和它跟牌墙之间的间距也算进去。原来的水平间距常量 `ROW_GAP` 改名成 `CONTENT_GAP`，语义从"牌墙到侧栏的水平间距"变成"状态条到牌墙的垂直间距"，数值从 24dp 调到 16dp（横排状态条比原来的整块侧栏矮很多，不需要那么大的呼吸间距）。

验证情况：`./gradlew assembleDebug` + `testDebugUnitTest` 全绿。**依旧没有真机/模拟器视觉截图**——这次改动直接影响交互流程（结算弹窗出现时原来路径下的按钮消失、遮罩挡住牌墙），下一个 session/用户装机验证时，请额外确认：(a) 结算弹窗弹出瞬间窗口尺寸不会跳动（弹窗没有改变 `windowSize` 计算，理论上不会，但没有实测过），(b) 遮罩显示期间牌墙下面确实点不动、状态条上确实没有多余的按钮可点，(c) 从"下一关"/"重新挑战"点下去到下一关牌墙出现这段过渡看起来不突兀。

## 关键文件与职责

- `app/src/main/java/tech/illusion/spacelianliankan/Main.kt` —— `mainApp` 入口：`DefaultWindowContainer { PicoTheme { BoardStage() } }`（2026-08-13 前是 `DefaultStage`）
- `app/src/main/java/tech/illusion/spacelianliankan/content/BoardStage.kt` —— 游戏状态机（`GamePhase`）+ 牌墙网格渲染 + 拖拽手势，全部是纯 Compose，`WindowContainerScope` 扩展函数（为了能调 `Modifier.windowConstraints(...)` 做窗口自适应尺寸）。布局（2026-08-18 起）：开始页单独居中一张卡；进行中/结算时，`Column` 里状态条（`TopStatusBarContent`）在上、牌墙在下，结算三种结局改成居中弹窗（半透明 `fillSecondary` 遮罩 + `ResultPanelContent`），**不再有常驻右侧栏**。**没有 `Entity`/`TransformComponent`/`HMDTrackingProvider`/`SpatialView`/`AttachmentPanel` 了**——WindowContainer 是普通 2D 窗口，不需要头显高度标定或 3D 锚点定位，这些代码在 Stage→WindowContainer 迁移时整段删除
- `app/src/main/java/tech/illusion/spacelianliankan/content/SpaceTheme.kt` —— `SpaceLianliankanColorScheme`（固定深色太空配色，`defaultColorScheme(...)` 定制）+ `StarfieldBackground`（装饰性星空 Canvas）+ `Modifier.spacePanel(cornerRadius)`（四块卡片共用的表面：`fillPrimary` 底色 + `dividerLine` 描边，替代系统自适应玻璃）
- `app/src/main/java/tech/illusion/spacelianliankan/content/StartPanel.kt` / `TopStatusBar.kt`（2026-08-18 前叫 `HudPanel.kt`，右侧栏撤掉后从竖排侧栏改成横排状态条，改了形状所以跟着改了文件名） / `ResultPanel.kt` —— 三块面板各自的 Compose 内容，表面都走上面的 `Modifier.spacePanel(...)`（2026-08-13 UI 重设计前是各自的 `backgroundMaterial(true, Material.Regular)`，系统自适应玻璃，跟固定太空主题矛盾，已统一替换）
- `app/src/main/java/tech/illusion/spacelianliankan/content/MatchEffectRenderer.kt` —— 跟手的"抓取中"牌浮层（`CarriedTileOverlay`）+ 连通预览线（`ConnectLineOverlay`，画真实路径）+ 连不通提示条（`BlockedHintBanner`）+ `CARRIED_TILE_SCALE` 常量（拖拽视觉大小，跟 `overlapCell()` 判定共用同一个数字）
- `app/src/main/java/tech/illusion/spacelianliankan/content/TileIcons.kt` —— 6 种形状的 Canvas 矢量绘制 + 4 种固定色相（`withVibrant(Vibrant.None)`）
- `app/src/main/java/tech/illusion/spacelianliankan/game/MatchEngine.kt` —— 纯 Kotlin 游戏逻辑。`canConnect()` 现在是 `findPath() != null` 的薄封装；`findPath()` 用同一套 BFS 但额外记录前驱节点、重建真实路径给连线预览用；`generateBoard()`/`reshuffle()` 都改成有上限（200 次）的重试循环，发牌/洗牌后自检 `hasAnyValidMove()`，不满足就重来——修复前实测发牌卡死概率 3.5%-4.4%
- `app/src/main/java/tech/illusion/spacelianliankan/game/LevelConfig.kt` —— `LevelConfig`/`LevelLibrary`，5 关配置表
- `app/src/main/java/tech/illusion/spacelianliankan/game/GameClock.kt` —— 纯 Kotlin 单关倒计时
- `app/src/main/java/tech/illusion/spacelianliankan/game/ProgressStore.kt` —— `SharedPreferences` 包一层，只存一个"历史最高分"整数
- `app/src/main/java/tech/illusion/spacelianliankan/platform/{LaunchActivity,SpatialApplication}.kt` —— 模板生成的启动入口，未改动
- `AndroidManifest.xml` —— `<activity>` 里的 meta-data 块已经从 `pico.spatial.stage.*` 换成 `pico.spatial.windowcontainer.*`（id/style/defaultsize/resizetype/resizerestriction/worldscaletype/captionbar/materialbackground），照抄的是 `StockQuote` 项目的写法。**`defaultsize`/`resizetype` 2026-08-18 起不再是"按最宽关卡定死的固定值"**——`defaultsize=528x348`（只影响首帧，即开始页卡片尺寸）+ `resizetype="2"`（`ContentSize`），配合 `BoardStage.kt` 每次重组用 `Modifier.windowConstraints(...)` 钉的动态尺寸，窗口跟着当前屏幕内容（开始页 vs. 当前关卡棋盘）实际收缩/放大

## 已验证的 Spatial SDK 能力

- **容器：`DefaultWindowContainer`（Form.Planar，2026-08-13 迁移）**。切换前是 `DefaultStage`——这个项目从头到尾没有用过任何 Stage 独有能力（没有 `Scene.rayCast`、没有 3D 实体、没有需要 Full Space 的东西），纯 Compose 内容用 WindowContainer 完全够用，代码量还更小（不需要头显标定/锚点定位）。**不要假设"空间应用就该用 Stage"——先看内容是不是真的需要 3D，纯 UI 应用 WindowContainer 更合适，`StockQuote` 项目一直是这么做的**
- **`detectSpatialDragGesture` 优于 `detectSpatialPointerEvent` 手写状态机，当交互本质是"拖拽"时**：`SpatialPointerInfo.x/y`（`detectSpatialPointerEvent` 用的）在头显注视+捏合场景下反映的是注视点而非手部位移，拖拽全程注视点可能几乎不动——这是 `StockQuote/.../DetailScreen.kt` 2026-08-11 用真机 `ViewRootImpl` 原始输入日志实测的结论，不是猜测。`detectSpatialDragGesture` 的 `onDragStart={offset,_->}` 给一次性起点（可靠），逐帧回调给 `SpatialDragValue.dragAmount`（相对增量，同样的 view-local 像素单位，可靠），`onDragEnd`/`onDragCancel` 收尾。模式：只在 `onDragStart` 读一次绝对坐标，之后全靠累加相对增量，永远不再读任何"当前绝对位置"。`SpaceCube` 的 `V2ControlSurface.kt`、`StockQuote` 的 `ChartPan.kt` 是这个模式在本工作区的另外两个独立实现，遇到类似拖拽需求可以对照抄
- **拖拽命中判定用"重叠面积最大"而不是"点在哪个格子里"**：累加位置这类数值总会有一点点漂移，点式判定在格子边界上很脆弱（差几个像素就误判到相邻格），比较拎起物体的渲染矩形跟候选格子的重叠面积更宽容，这是标准 drag-and-drop 模式，不是本项目独创
- **`AttachmentPanel(id, size, ...)` 的 `size` 是 `IntSize?`（像素），不接受米数**——这条是 Stage 时代的坑，WindowContainer 下已经不需要 `AttachmentPanel` 了，留着这条记录是因为如果以后哪个面板又要塞进 Stage/3D 场景，这个区分还是要注意
- **手部追踪权限**：`AndroidManifest.xml` 已手动加上 `com.picovr.permission.HAND_TRACKING`（SDK AAR 不会自动声明）——迁移到 WindowContainer 后依然需要，这条权限是手势输入能力本身，跟容器类型无关
- **SDK 日志开关**：`AndroidManifest.xml` 已加 `pico.spatial.ui.Logger = "1"`
- **Compose `Canvas`/`Path` 自定义绘制可用**：尽管 `app/build.gradle.kts` 排除了官方 `androidx.compose.foundation:foundation` 和 `androidx.compose.ui:ui-graphics`，功能没有被阉割
- **不要显式 `import androidx.compose.foundation.layout.weight`**：这个具体符号在本项目的依赖配置下解析到一个 `internal` 声明，显式 import 会导致编译错误，`Modifier.weight(1f)` 在 `Row{}`/`Column{}` 内部本来就能通过隐式接收者自动解析
- **牌墙外框尺寸按当前关卡的 `cols`/`rows` 动态算**，同时**内部 `Column` 必须显式 `.padding(BOARD_PADDING)` 吃掉外框预留的内边距**——只在外框尺寸里加这块空间但不消耗它，Compose 会把它摊派进每个格子，格子被拉伸，`pxToCell`/`cellCenterPx` 的坐标假设就和实际渲染对不上（本 session 修复的 bug #1）
- **`AttachmentPanel`/`WindowContainer` 内容里凡是依赖某个普通对象（非 `mutableStateOf`）内部字段的地方，必须显式读一个会变化的 Compose 状态变量才会重组**：`GameClock.remainingSeconds`/`MatchEngine` 的 `tiles` 都是这种情况，每个独立渲染的 slot 都要单独读一次 `tick`，漏一个那个 slot 就不刷新
- **模拟器点不了空间 `Button`、拖不动体积内容，但也不是完全摸不到输入管线**：`adb shell input tap` 在这版模拟器上确认能让 `SpaceInteractionKindExtra` 相关 hidden-API 被访问（说明事件确实进了 App 的空间指针管线），但摸不准 `SpatialUI` 组件的点击判定，也不能可靠驱动一次完整拖拽，偶尔还会把 App 意外挤出前台（未查明原因、未复现）。**结论：能力比"完全测不了"强一点，但离"可靠自动化"还很远**，验证交互功能仍然只能靠人（用户在模拟器上用鼠标，或者真机）实际操作 + 看 `Log.e` 埋点复盘，不要在没有把握的情况下反复用 `adb shell input` 盲试坐标

## SpatialUI 唯一规则（硬约束）

所有 2D UI 一律用 SpatialUI（`com.pico.spatial.ui.*`）并包在 `PicoTheme` 里；**禁止** `androidx.compose.material`、`material3`、`MaterialTheme` 或任何 Material 组件。颜色/字体一律走 `PicoTheme.colorScheme.*` / `PicoTheme.typography.*` 真实语义角色，不硬编码色值。牌面图案的 4 种固定色相是"游戏内容色"不是 UI 语义色，用 `Color(0xFFxxxxxx).withVibrant(Vibrant.None)` 锁定，不走 `label*`/`fill*`。

## 下一步

1. **最优先**：请用户实际看一眼新配色/布局（真机最可靠，模拟器要先确认没有别的会话占着 Stage 再截图）——这轮重设计 agent 自己没能拿到一张干净截图，只做到了"编译通过+单测绿+运行时不崩溃+dumpsys 证明窗口本身健康"这个层级的验证，视觉层面完全没有人眼确认过
2. 顺带完整试一遍交互（抓牌、拖动、看连线预览、松手消除或弹回、卡住时点"重新排列"、通关看结算、失败重开），这次架构级的坐标修复（`detectSpatialDragGesture`+重叠判定）理论上解决了根因，但 agent 没有工具能独立验证头显上的真实手感
3. 如果真机上仍然出现"看着能连却连不上"的情况，先怀疑是不是经典规则的 2 转弯限制本身（牌墙密集时很正常），再怀疑坐标/判定 bug——两者外观一样，鉴别方法见上面"当前状态"里的 bug #3
4. 结算面板三种结局（过关/全部通关/失败）目前只有临时钩子截图验证过静态渲染，真人走一次真实拖拽触发结算的记录还没有，真机试玩顺带截几张图补进 `.spatialsdk/ui-verification-log.md`
5. `dragStart`/`dragEnd` 的 `Log.e` 诊断埋点是长期保留的，以后再查拖拽问题直接拉 `adb logcat` 过滤 `SpaceLianliankan` 标签即可，不用重新加

## 构建、安装、运行

```bash
export PICO_HOME='/Users/zohar/Library/PICO/sdk'
export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
./gradlew assembleDebug
pico-cli emulator start --avd Pico_Emulator_6_0 --wait-timeout 180 -y   # 若模拟器未在跑
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --device emulator-5554
pico-cli app launch tech.illusion.spacelianliankan --device emulator-5554
pico-cli capture screenshot --device emulator-5554 -o .spatialsdk/ui-verify/<round>-<state>.png
pico-cli app stop tech.illusion.spacelianliankan --device emulator-5554   # 验证完立刻 stop，让出设备
```

工作区是多会话共享同一台模拟器/真机，任何装机/截图前先用 `.claude/skills/spatial-design-first-build/scripts/device-lock.sh acquire <owner> <ttl> emulator-5554` 抢锁，完事立刻 `release`。**两台设备同时在线（真机 + 模拟器）时，每条 `pico-cli` 命令都必须显式 `--device emulator-5554`**——默认选中可能打到真机。PICO_HOME/JAVA_HOME 不跨 Bash 调用持续，每条要用的命令前都要重新 `export`。
