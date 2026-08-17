# 设计契约（SpaceLianliankan）

## 0. 元信息

- 应用名 / applicationId：SpaceLianliankan / `tech.illusion.spacelianliankan`（沿用工作区 `tech.illusion.*` 包名惯例，实现阶段以 Gradle 配置为准）
- 设计源类型：Claude 生成视觉稿（文字 PRD → HTML mockup，无 Figma/用户图片输入）
- 设计源位置：`design-ref/design-mockup.html`（已发布 Artifact 供用户预览：https://claude.ai/code/artifact/0442060e-7032-471e-b9e0-484d26ed5e9a）
- 契约版本：v4（v1 两次点选；v2 抓取-搬运-放置；v3 加回开始页+限时挑战+实时分值 HUD；v4 加回**关卡递进**——5 关固定配置，只调网格尺寸+时限两个参数——外加 HUD"重新开始"按钮、开始页历史最佳本地持久化。v3→v4 是用户在 v3 确认同一天内又一次的范围扩大，"不做关卡递进"这条边界从最初的产品规划文档起就写着，这次是明确要推翻它，不是误解）
- 用户确认时间：2026-08-13（v2 抓取-搬运-放置；v3 开始页+限时挑战+实时分值 HUD；v4 关卡递进+HUD重新开始+开始页历史最高分，均于同一天确认，含 v4 内"历史最佳用分值而非关卡数"的一处细化）
- 产品设计参考：`../../docs/superpowers/specs/2026-08-12-space-lianliankan-design.md`（brainstorming 阶段产出，本契约是它的 UI 可截图版本，二者若有冲突以本契约为准）

## 1. 面板清单

**架构确认（已用 `SpaceGomoku` 真实源码核实，非猜测）**：`SpaceGomoku/Main.kt` 明确写了"必须用 `Stage` 而不是 `WindowContainer`——自由 3D 实体、`Scene.rayCast` 和 anchor API 在 `WindowContainer` 下都不合法，而棋盘三者都要用"，其 `GamePage.kt` 用单一 `DefaultStage` 作根容器，内部每块"面板"（`statusHud` / `controlHud` / `resultPanel`）各自是挂在独立 `Entity` + `TransformComponent` 上的 `SpatialView`，不是 `WindowContainer` 也不是 `Subwindow`。本项目复用同一套机制，理由相同（连连看的射线拾取牌面同样需要 `Scene.rayCast`/entity）。

| 面板 id | 容器类型 | 面板尺寸 | 层级/父面板 | 出现时机 |
|---|---|---|---|---|
| `stage_root` | `Stage`（`DefaultStage`，Mixed 样式） | 全空间 | 根 | 启动即显示 |
| `start_panel` | `Stage` 内 `SpatialView`，挂载于独立 `Entity`/`TransformComponent` | Compose 内容约 480×360dp | 挂在 `stage_root` 下，与 `board` 未来出现的位置重合 | 启动即显示；点击"开始游戏"后销毁 |
| `board` | `Stage` 内 `SpatialView`，挂载于独立 `Entity`/`TransformComponent` | 物理尺寸随关卡网格比例变化，最大约 0.62m × 0.47m（8:6，第 3-5 关），小关卡按比例缩小（如第 1 关 4:6） | 挂在 `stage_root` 下 | 点击 `start_panel` 的"开始游戏"后生成第 1 关牌墙；过关后原地重新生成下一关牌墙（不销毁重建 `SpatialView` 本身，只重置内容） |
| `hud_panel` | 同上机制（独立 `Entity`/`TransformComponent` 上的 `SpatialView`） | Compose 内容约 220×220dp（比 v3 高，多了关卡行和重新开始按钮） | 挂在 `stage_root` 下，位于 `board` 右侧约 0.30m（不遮挡任何格子） | 与 `board` 同时出现，`result_panel` 出现时一并销毁；过关切换到下一关时不销毁，只重置数值 |
| `result_panel` | 同上机制（独立 `Entity`/`TransformComponent` 上的 `SpatialView`），命名沿用 `SpaceGomoku` 的 `RESULT_PANEL` 惯例 | Compose 内容约 280×360dp | 挂在 `stage_root` 下，位于 `board` 右侧约 0.35m | 三种结局之一触发：过关（非第 5 关）/ 全部通关（第 5 关过关）/ 失败（倒计时归零） |

`hud_reshuffle_button` 不单独开 `Entity`：它是 `board` 这个 `SpatialView` 内部的 Compose 元素，随牌面状态显示/隐藏。

容器类型是架构决策，实现阶段不得因为编译报错就改成 `WindowContainer`/`Subwindow`——那两者在 `Stage` 语义下的可用性未验证，且本项目的射线选牌强依赖 `Scene.rayCast`。

## 2. 元素表

位置一律用"相对父容器的锚点 + 偏移"表达。

| id | 类型 | 父容器 | 锚点 | 偏移 | 尺寸 | 颜色角色 | 字体角色 | 圆角/形状 |
|---|---|---|---|---|---|---|---|---|
| `board` | 玻璃面板（Compose Box + 3D 变换） | `stage_root` | 与头显启动时高度等高，居中 | 正前方约 1.1m | 约 0.62m×0.47m | `fillSecondary`（玻璃底，与 `SpaceGomoku` 棋盘一致）+ `dividerLine`（边框） | - | 26dp 圆角 |
| `tile` | 玻璃方块（Compose 元素） | `board` | 网格 8 列 × 6 行 | 列/行间距均 7dp | 正方形，边长按面板宽度 8 等分 | `fillTertiary`（玻璃底） | - | 11dp 圆角 |
| `tile` 图案 | 矢量图标 | `tile` | 居中 | - | 覆盖 `tile` 58% | 见下方"4 种固定色相" | - | 按形状（圆/三角/方/菱形/五角星/六边形） |
| `tile`（抓取跟随态） | `tile` 的状态变体 | `board` | 跟随射线在 `board` 平面上的落点 | 相对牌墙表面沿法线方向抬起（视觉等效约 1.5dp 高度差 + 阴影），暗示"已拿起" | 放大至 1.08× | 描边 `labelPrimaryLight`（锁定色，不受环境光 Vibrant 混色影响）+ 外发光 | - | 同 `tile` |
| `tile`（原槽位临时空位） | `tile` 的状态变体 | `board` | 同 `tile` | - | 同 `tile` | `fillTertiary`（比常态更低不透明度），**不加虚线描边**——虚线描边是"已消除"专用，二者必须视觉可分 | - | 同 `tile` |
| `tile`（候选目标高亮态） | `tile` 的状态变体 | `board` | 同 `tile` | - | 同 `tile`，不放大 | 描边 `labelPrimaryLight` + 中等强度外发光（弱于抓取跟随态，避免两个高亮态分不清谁是"手上的"谁是"要放的地方"） | - | 同 `tile` |
| `tile`（已消除） | `tile` 的状态变体 | `board` | 同 `tile` | - | 同 `tile` | `fillTertiary` 更低不透明度 + `dividerLine` 虚线描边 | - | 同 `tile` |
| `connect_line` | 折线（Compose Canvas / 矢量绘制） | `board` | 起点 = 被抓 `tile` 的原槽位中心；终点 = 当前候选目标 `tile` 中心（候选目标随拖拽过程可能变化） | - | 线宽 3dp | `labelPrimaryLight` + 发光 | - | 圆头折线，最多两次转弯（三段直线）；**仅在图案相同且连通判定成立时才渲染**，不成立时整条线不显示（不画"红色叉线"之类的失败态连线） |
| `hud_reshuffle_button` | `Button`（内置组件） | `board` | 右下角 | 悬出面板外约 14dp | wrap × wrap | 容器色：内置 `Button` 默认填充（不额外指定角色）；文字随默认前景色 | `labelMedium` | 999dp（胶囊） |
| `start_panel` 标题 | `Text` | `start_panel` | 居中偏上 | - | wrap × wrap | `labelPrimary` | `headlineSmall` | - |
| `start_panel` 历史最佳行 | `Text`（无记录时不渲染这一行，不留空位） | `start_panel` | 标题下方 | 上方 10dp | wrap × wrap | `labelSecondary` | `bodyMedium` | - |
| `start_panel` 主按钮"开始游戏" | `Button`（内置组件，主操作） | `start_panel` | 居中偏下 | - | wrap × 48dp | 内置 `Button` 默认填充（不额外指定角色） | `labelLarge` | 12dp 圆角 |
| `hud_panel` 关卡行 | 标签+数值组合 | `hud_panel` | 第 1 行 | - | fill × wrap | 标签 `labelSecondary` / 数值 `labelPrimary` | 标签 `bodyMedium` / 数值 `titleMedium` | - |
| `hud_panel` 剩余时间行 | 标签+数值组合 | `hud_panel` | 第 2 行 | - | fill × wrap | 标签 `labelSecondary` / 数值默认 `labelPrimary`，剩余 ≤10s 时数值转 `error` | 标签 `bodyMedium` / 数值 `titleMedium` | - |
| `hud_panel` 分值行 | 标签+数值组合 | `hud_panel` | 第 3 行 | - | fill × wrap | 标签 `labelSecondary` / 数值 `labelPrimary` | 标签 `bodyMedium` / 数值 `titleMedium` | - |
| `hud_panel` 重新开始按钮 | `IconButton` 或小号 `Button`（内置组件，次级操作） | `hud_panel` | 底部 | 上方 10dp | fill × 36dp | 容器色 `fillTertiary`（次级，不用主操作填充抢视觉） | `labelMedium` | 999dp（胶囊） |
| `result_panel` 标题 | `Text`（过关"过关！"/全部通关"全部通关！"/失败"时间到！"三选一） | `result_panel` | 左上 | 0,0（下方留白 14dp） | wrap × wrap | `labelPrimary` | `titleSmall` | - |
| `result_panel` 用时行 | 标签+数值组合（过关、全部通关两种结局显示；全部通关时数值为总用时） | `result_panel` | 第 1 行 | - | fill × wrap | 标签 `labelSecondary` / 数值 `labelPrimary` | 标签 `bodyMedium` / 数值 `titleMedium` | - |
| `result_panel` 步数行 | 标签+数值组合（仅过关（非全部通关）结局显示） | `result_panel` | 第 2 行 | - | fill × wrap | 标签 `labelSecondary` / 数值 `labelPrimary` | 标签 `bodyMedium` / 数值 `titleMedium` | - |
| `result_panel` 已消除对数行 | 标签+数值组合（仅失败结局显示，与用时/步数行互斥，三选一结局最多同时出现其中一组） | `result_panel` | 第 1 行 | - | fill × wrap | 标签 `labelSecondary` / 数值 `labelPrimary` | 标签 `bodyMedium` / 数值 `titleMedium` | - |
| `result_panel` 分值行 | 标签+数值组合（三种结局都显示；全部通关时数值为总分值） | `result_panel` | 其余行之后 | - | fill × wrap | 标签 `labelSecondary` / 数值 `labelPrimary` | 标签 `bodyMedium` / 数值 `titleMedium` | - |
| `result_panel` 分隔线 | `HorizontalDivider` | `result_panel` | 每行下方 | - | fill × 1dp | `dividerLine` | - | - |
| `result_panel` 主按钮"下一关"/"回到开始页"/"重新挑战" | `Button`（内置组件，主操作） | `result_panel` | 底部 | 上方 16dp | fill × 44dp | 内置 `Button` 默认填充（主操作样式，不额外指定角色） | `labelLarge` | 12dp 圆角 |

规则核对（已用 `SpaceGomoku` 源码交叉验证，以下角色确认真实存在于本工作区 SDK 版本）：

- 用到的颜色角色：`fillSecondary`、`fillTertiary`、`labelPrimary`、`labelPrimaryLight`、`labelSecondary`、`dividerLine`——均为 `PicoTheme.colorScheme` 的真实语义角色，**不使用** `onSurface`/`surface`/`primary` 等 Material 命名（这些角色在 PicoTheme 里不存在）
- 用到的字体角色：`headlineSmall`、`titleSmall`、`titleMedium`、`bodyMedium`、`labelMedium`、`labelLarge`——均为 `PicoTheme.typography` 的真实角色
- 牌面 4 种固定色相属于"游戏内容色"，不是 UI 语义色，不套用 `label`/`fill` 角色；按 SDK 的 Vibrant 规则用 `Color(0xFFxxxxxx).withVibrant(Vibrant.None)` 锁定，不随环境光/Vibrant 混色变化，保证配对识别不受场景光照或系统 Vibrant 开关影响：
  - 珊瑚红 `#FF6B6A` · 万寿菊黄 `#FFB648` · 碧玉绿 `#3BC9A8` · 矢车菊蓝 `#5B8DEF`
  - 6 种形状（圆 / 三角 / 方 / 菱形 / 五角星 / 六边形）× 4 种色相 = 24 种可区分图案，每种恰好出现 2 张（48 张牌）

## 3. 状态清单

| 元素 id | 状态 | 视觉变化 |
|---|---|---|
| `tile` | hover（射线悬停，未抓取） | 轻微放大 + 描边浮现（`Modifier.spatialHoverEffect`，禁止用 `hoverable + animateFloatAsState` 手搓） |
| `tile` | grabbed（pinch 抓取，跟随射线移动） | 变为元素表"`tile`（抓取跟随态）"：抬起 + 放大 1.08× + 描边发光，位置跟手 |
| `tile` | origin-empty（被抓起后露出的原槽位） | 变为元素表"`tile`（原槽位临时空位）"；若抓起的牌被放回（弹回）或最终消除，此态结束 |
| `tile` | candidate（拖拽中被判定为最近候选目标） | 变为元素表"`tile`（候选目标高亮态）"；候选目标会随拖拽过程中射线落点变化而切换 |
| `tile` | matched（松手时连通判定成立） | 与被抓 `tile` 一起播放消除粒子后消失，计数 −2 |
| `tile` | snapback（松手时没有合法候选，或候选图案不同 / 连不通） | 从抓取跟随态播放约 0.25s 的回弹动画，落回原槽位，原槽位"临时空位"态结束 |
| `tile` | cleared（已消除） | 变为元素表"`tile`（已消除）"态，不可再被抓取或作为候选目标 |
| `connect_line` | 显示 | 仅在"被抓 `tile` 与当前候选目标图案相同且连通判定成立"时存在，随候选目标切换实时更新端点，判定不成立或未抓取任何牌时不渲染 |
| `hud_reshuffle_button` | 出现 | 仅在"当前牌面无任何可消除组合"时出现，平时不渲染（不占布局位） |
| `start_panel` | 存在 → 销毁 | 启动即存在；点击"开始游戏"后销毁，不可再打开（没有"暂停返回开始页"这类流程） |
| `start_panel` 历史最佳行 | 隐藏 / 显示 | 本地存档为空（从未完成过一局，即从未见过任何结算面板）时不渲染；有记录时显示"历史最高分：{分值}" |
| `board` / `hud_panel` | 不存在 → 出现 | 在 `start_panel` 销毁的同一时刻一起出现，不存在中间态；此后跟随关卡切换重置内容，不再销毁重建 |
| `hud_panel` 剩余时间数值 | 正常 → 示警 | 剩余时间 >10s 为 `labelPrimary`；≤10s 转 `error` 语义色，不闪烁（闪烁效果留待人工试玩后再评估要不要加） |
| `hud_panel` 重新开始按钮 | 点击 → 重置当前关 | 立即重新生成当前关卡的牌墙、倒计时重置为该关时限、分值不清零（分值是跨关累计的，"重新开始"只重开牌局和计时，不是"重新开始整个游戏"），无确认弹窗 |
| `board` / `hud_panel` | 过关切换 | 过关（非第 5 关）结算面板点击"下一关"后：`board` 内容替换为下一关配置的新牌局，`hud_panel` 关卡数 +1、倒计时重置为下一关时限、分值保留累计值，`result_panel` 销毁 |
| `result_panel` | 出现（过关，非第 5 关） | 本关全部消除、倒计时未归零、且当前关卡号 <5 时出现；显示用时/步数/分值三行 + "下一关" |
| `result_panel` | 出现（全部通关） | 本关全部消除、倒计时未归零、且当前关卡号 =5 时出现；显示总用时/总分值两行 + "回到开始页"；**本局到此结束**，本局最终分值与本地历史最高分比较，刷新则写入 |
| `result_panel` | 出现（失败） | 倒计时归零、且当前关牌墙未清空时出现；显示已消除对数/分值两行 + "重新挑战"，同时 `board` 冻结（不再响应抓取/候选检测），点击"重新挑战"重开的是**当前关卡**，不回到第 1 关；**本局同样到此结束**，本局最终分值也要与本地历史最高分比较，刷新则写入（不要求全部通关才算数） |

## 4. 文案清单

| 元素 id | 文案 |
|---|---|
| `start_panel` 标题 | 空间连连看 |
| `start_panel` 历史最佳行（有记录时） | 历史最高分：{分值} |
| `start_panel` 主按钮 | 开始游戏 |
| `hud_panel` 关卡行标签 | 关卡 |
| `hud_panel` 关卡行数值格式 | {N}/5 |
| `hud_panel` 剩余时间行标签 | 剩余时间 |
| `hud_panel` 分值行标签 | 分值 |
| `hud_panel` 重新开始按钮 | ↺ 重新开始 |
| `result_panel` 标题（过关） | 过关！ |
| `result_panel` 标题（全部通关） | 全部通关！ |
| `result_panel` 标题（失败） | 时间到！ |
| `result_panel` 用时行标签 | 用时 |
| `result_panel` 步数行标签 | 步数 |
| `result_panel` 已消除对数行标签 | 已消除 |
| `result_panel` 分值行标签 | 分值 |
| `result_panel` 主按钮（过关） | 下一关 |
| `result_panel` 主按钮（全部通关） | 回到开始页 |
| `result_panel` 主按钮（失败） | 重新挑战 |
| `hud_reshuffle_button` | ↻ 重新排列 |

## 5. 不做清单（YAGNI 边界）

- 全局提示功能（主动高亮场上某一对可消除的牌）——拖拽中的`connect_line`实时预览不算在内，它只回答"手上这张牌放这儿行不行"，不会替玩家去找场上其他可行解
- 5 关固定配置之外的关卡玩法变化：不引入新机制、障碍物、道具，只调网格尺寸和时限两个已有参数
- 跨局"当前进度"续档：每次点"开始游戏"都从第 1 关起步；本地只持久化"历史最佳"这一个统计数字，不是"续上次进度"
- 星级、排行榜、云存档、账号体系——"历史最佳"是本机本地存储的一个数字，不联网、不建账号
- 自定义牌面图案 / 图片资源导入
- 暂停功能 / 从游戏中途返回开始页（倒计时归零前只有"玩下去"或点"重新开始"重开当前关这两条路）
- 自动重排（重排必须由玩家点击 `hud_reshuffle_button` 触发，不允许无操作自动触发）

## 6. 截图验证计划

v4 又加了关卡计数、HUD 重新开始按钮、开始页历史最佳三块表面，截图预算仍然"总数不超过 3 张"——做法是把新增表面折进已有的 3 张里一起核对，而不是新增张数。全部通关 / 失败两种结局态继续沿用 v3 的判断：结构已经在过关态验证过，文案/数值绑定的差异走人工确认。

| 序号 | 状态描述 | 到达方式 | 本图核对的元素 id |
|---|---|---|---|
| 1 | 开始页 | 启动后等待渲染约 6s，不做任何输入。**若本地已有历史最佳存档（比如上一轮门禁 B 测试留下的），这张图应同时能看到历史最佳行；首次全新安装则看不到，两种都合法，不算判定不一致** | `start_panel` 及其标题 / 历史最佳行（如有）/ 主按钮 |
| 2 | 进行中：牌墙 + HUD + 拖拽候选高亮/连线预览 | 点击"开始游戏" → 射线指向一张牌 → pinch 抓取 → 移动到另一张相同图案的牌附近并**保持 pinch 不松开** | `board`、`tile`（含 4 色相×6 形状抽样、抓取跟随态、原槽位临时空位、候选目标高亮态）、`connect_line`、`hud_panel` 及其关卡行/剩余时间行/分值行/重新开始按钮 |
| 3 | 结算面板（过关，非全部通关） | 手动清空第 1 关全部 12 对后触发（实现阶段可加一个仅测试用的"一键清空"调试入口，验证完删除，不带入正式版） | `result_panel` 及其标题 / 用时行 / 步数行 / 分值行 / 主按钮"下一关" |

**未覆盖项（诚实标注，不计入本轮 3 张截图预算，也不计入门禁 B 通过判据）**：`hud_reshuffle_button` 的出现态、消除瞬间的粒子特效、松手弹回的动画过程、`hud_panel` 剩余时间 ≤10s 的示警变色、**全部通关态 `result_panel`**、**失败态 `result_panel`**（后两个与过关态共用组件，只有文案/数值绑定不同，结构已通过过关态验证）、**HUD 重新开始按钮的点击效果**（结构在状态②已可见，点击后的重置行为留人工试玩验证）——这几个要么依赖特定牌面/操作时序，要么是转瞬即逝的过程态，要么是低风险的文案分支，难以/不必在 ≤3 张静态截图预算内覆盖，留待人工试玩确认。
