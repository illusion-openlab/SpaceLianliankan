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

## 关键文件与职责

- `app/src/main/java/tech/illusion/spacelianliankan/Main.kt` —— `mainApp` 入口：`DefaultWindowContainer { PicoTheme { BoardStage() } }`（2026-08-13 前是 `DefaultStage`）
- `app/src/main/java/tech/illusion/spacelianliankan/content/BoardStage.kt` —— 游戏状态机（`GamePhase`）+ 牌墙网格渲染 + 拖拽手势，全部是纯 Compose（`Row` 布局，左侧 `weight(1f)` 放开始页/牌墙，右侧固定 `280.dp` 放 HUD/结算面板）。**没有 `Entity`/`TransformComponent`/`HMDTrackingProvider`/`SpatialView`/`AttachmentPanel` 了**——WindowContainer 是普通 2D 窗口，不需要头显高度标定或 3D 锚点定位，这些代码在 Stage→WindowContainer 迁移时整段删除
- `app/src/main/java/tech/illusion/spacelianliankan/content/SpaceTheme.kt` —— `SpaceLianliankanColorScheme`（固定深色太空配色，`defaultColorScheme(...)` 定制）+ `StarfieldBackground`（装饰性星空 Canvas）+ `Modifier.spacePanel(cornerRadius)`（四块卡片共用的表面：`fillPrimary` 底色 + `dividerLine` 描边，替代系统自适应玻璃）
- `app/src/main/java/tech/illusion/spacelianliankan/content/StartPanel.kt` / `HudPanel.kt` / `ResultPanel.kt` —— 三块面板各自的 Compose 内容，表面都走上面的 `Modifier.spacePanel(...)`（2026-08-13 UI 重设计前是各自的 `backgroundMaterial(true, Material.Regular)`，系统自适应玻璃，跟固定太空主题矛盾，已统一替换）
- `app/src/main/java/tech/illusion/spacelianliankan/content/MatchEffectRenderer.kt` —— 跟手的"抓取中"牌浮层（`CarriedTileOverlay`）+ 连通预览线（`ConnectLineOverlay`，画真实路径）+ 连不通提示条（`BlockedHintBanner`）+ `CARRIED_TILE_SCALE` 常量（拖拽视觉大小，跟 `overlapCell()` 判定共用同一个数字）
- `app/src/main/java/tech/illusion/spacelianliankan/content/TileIcons.kt` —— 6 种形状的 Canvas 矢量绘制 + 4 种固定色相（`withVibrant(Vibrant.None)`）
- `app/src/main/java/tech/illusion/spacelianliankan/game/MatchEngine.kt` —— 纯 Kotlin 游戏逻辑。`canConnect()` 现在是 `findPath() != null` 的薄封装；`findPath()` 用同一套 BFS 但额外记录前驱节点、重建真实路径给连线预览用；`generateBoard()`/`reshuffle()` 都改成有上限（200 次）的重试循环，发牌/洗牌后自检 `hasAnyValidMove()`，不满足就重来——修复前实测发牌卡死概率 3.5%-4.4%
- `app/src/main/java/tech/illusion/spacelianliankan/game/LevelConfig.kt` —— `LevelConfig`/`LevelLibrary`，5 关配置表
- `app/src/main/java/tech/illusion/spacelianliankan/game/GameClock.kt` —— 纯 Kotlin 单关倒计时
- `app/src/main/java/tech/illusion/spacelianliankan/game/ProgressStore.kt` —— `SharedPreferences` 包一层，只存一个"历史最高分"整数
- `app/src/main/java/tech/illusion/spacelianliankan/platform/{LaunchActivity,SpatialApplication}.kt` —— 模板生成的启动入口，未改动
- `AndroidManifest.xml` —— `<activity>` 里的 meta-data 块已经从 `pico.spatial.stage.*` 换成 `pico.spatial.windowcontainer.*`（id/style/defaultsize=1040x580dp/resizetype/resizerestriction/worldscaletype/captionbar/materialbackground），照抄的是 `StockQuote` 项目的写法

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
