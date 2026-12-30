# Design

## Context

见 `proposal.md`。本文件记录 Compose v1 实施中的关键架构取舍与决策；像素/交互合同以 `docs/spec-v1.md`、`docs/ui-interaction-spec.md`、`docs/architecture.md` 为准，不在此复述全部几何常量。

## Goals / Non-Goals

**Goals:**

- 固化 v1 实现架构与验证结果，形成可追溯的 OpenSpec 记录。
- 明确 v1 的产品不变量、性能契约与测试边界。

**Non-Goals:**

- 不新增 v1 功能（不实现任务归档、设置页、深色模式、空状态、云同步等）。
- 不改动 Penpot 文件；不要求 Penpot 组件实例化完成。
- 不解决仍需真机验证的性能问题（Macrobenchmark/Perfetto）。

## Decisions

**D1 三层数据/表现模型。** 项目/验收标准 = 判断层；任务 = 可复用行动模板；日历块 = 某天时段的执行承诺，独立于任务（改时长/删除/勾选不回写）。v1 保留人工验收、全勾无自动动作。落地：`Project/Criterion/TaskItem/CalBlock/StagedRef` + `AppState` 领域方法。

**D2 领域持久化用快照事务。** `AppState.snapshot()/restore()/commit()` 导出领域快照；`AppRepository.save` 在单个 Room 事务内整包替换 9 张表；首次启动 seed 一次并写 `meta.seeded=1`，之后空库不重灌。UI 仅在用户级操作完成时 `commit()`，拖拽中间态不写库。`UiPrefs`（tab/selectedDate）单独存 `meta`，由 `AppViewModel` 恢复并用 `snapshotFlow` 持续保存；`MainActivity.onStop` 调 `flushNow()` 同步刷盘。取舍：小数据阶段避免实时增量写；规模扩大后再改增量 DAO。

**D3 FLOW/Shell 用显式状态机。** `FlowController` 统一 tab / flow 进度 / 拖拽 / nav 选中 / 展开态恢复 / `FlowMotion` 配对：
- `FlowPhase.Idle / Dragging(startProgress, wasExpanded) / Settling(target, reopenExpanded)`
- 松手目标由 `FlowModel.resolveTarget` 决定（0.5 阈值 + 600dp/s 轻扫 + 最小 8% 屏宽位移）
- 展开态横拖与底栏切页均按「收回→落页→重展」
- 指针层只采集事件，状态转移与动画生命周期由控制器负责；`FlowControlerTest` 覆盖取消回滚、拖拽中 nav 忽略、展开恢复。

**D4 页面坐标与几何刷新门控。** 双页通过 `graphicsLayer` 平移，`PageGeometry` 用「页面根 `LayoutCoordinates` 引用 + `positionInRoot - 当前页原点`」把项目页 bounds、日历页 viewport/blockRoots/nodeRoots 统一为页内坐标；移除 `containerPos` state 与 `calendarOrigin` 绝对坐标。`FlowMotion.deferGeometryUpdates = flowDepth > 0 && layoutDepth == 0` 仅在纯平移时跳过 `onGloballyPositioned`；页内布局动画（`rememberExpandProgress`）通过 `beginLayout/endLayout` 计数，避免 FLOW 与展开收起并发时 bounds 停留在旧布局。

**D5 动画性能契约。** 连续变化值只在布局/placement/draw/layer 阶段读取：展开进度 `lambda`、`Modifier.offset {}`、`dynamicHeightPx`、Canvas draw / `graphicsLayer`。暂存面板角落缩放用 `PanelAnchor` + 图层缩放；拖拽投影/占位符用布局与 draw 阶段；滚动/拖拽实时移动采用 `LookaheadScope + animateBounds` 仅在拖拽期启用。

**D6 单日 24h 时间轴与缩放。** 时间轴内容完整 00:00–24:00（`WINDOW_START=0/WINDOW_END=1440`），视口高度决定小时高 `hourHeightPx = viewportHeight * zoom / 14`，`zoom∈[1,2.8]`（14h↔5h）。捏合过程不改布局/ScrollState/不重组：冻结内容树（alpha=0），由 `TimelinePinchPreview` 纯绘制 Canvas 读取 `previewZoom/previewScrollPx` 重绘网格、标签、块与现在线；标签和块文字用预测量 `TextLayoutResult` 固定字号，块位置/高度随缩放几何变化。松手提交 `zoom/bucketZoom` 与 `pendingZoomScrollPx`，布局与滚动补偿就绪后撤预览，避免闪跳与每帧重排。升桶 `blockBucket(minutes, zoom)` 等价按 minutes×zoom 过 30/45/60 阈值。

**D7 拖拽锚点/占位/落点。** 项目页拖影与暂存卡拖影均以长按点为锚（`TransformOrigin` 在抓取点，跟手不瞬移）；暂存拖到日历的落点时间按拖影上沿时间计算，时间轴显示左上/右下双圆角弧占位符；日历已有块拖动以长按点页面坐标 `moveStartPage/moveGrabOffset` 计算，`resolveMoveStart` 收集各块上下贴边候选并选最近合法位置（不重叠、可贴任意块上下方）；拖到上下 48dp 自动滚动；拖到右下番茄球（96dp 命中）高亮球、隐藏占位符、暂停边滚，松手删除块；捏合与块拖动互斥。

**D8 动效与无障碍。** `Motion` token（Press/Quick/Standard/Emphasized、EaseOut/In、Spring 0.85/500）作为统一时间/曲线；`reduceMotion` 在 `MainActivity.onResume` 读取系统 `ANIMATOR_DURATION_SCALE==0`，`motionTween/motionSpring` 返回 `snap()`，只压装饰动画不压跟手交互。无障碍：番茄球 role/描述/stateDescription/语义 onClick，底栏 Tab+selected，日期格合并语义，FAB/删除/编辑键描述；非当前页 `clearAndSetSemantics{}` 隔离。

**D9 测试策略。** 纯逻辑单测：`CalendarModelTest`（24h、放置/移动碰撞、升桶、缩放映射/焦点/视口）、`AppStateTest`、`PersistenceTest`、`FlowMotionTest`、`FlowModelTest`、`FlowControllerTest`；仪器测试：`AppRepositoryInstrumentedTest`（Room 内存库快照/空库/prefs 往返）、`ShellUiTest`（底栏切页、项目盒展开收起、捏合升桶+标签字号不缩放、无障碍描述、底栏切页保持暂存展开）。命令：`./gradlew testDebugUnitTest connectedDebugAndroidTest assembleDebug assembleRelease`。

## Risks / Trade-offs

- [小字号可读性] → 按用户定 6/8sp 原值；后续验收/系统字体缩放再评估。
- [快照事务写] → 数据量小可行；表/数据增长后需增量 DAO 与迁移测试。
- [捏合预览是绘制副本] → 与 Compose 静态布局存在细微像素差风险；已有 bucket/字号测试，仍建议逐项视觉核对与真机性能采样。
- [双页常驻 GPU 绘制] → 模拟器 release 已知跨页剩 GPU draw 瓶颈，真机 Macrobenchmark/Perfetto 未完成。
- [手势竞争] → 球贴边系统返回手势、捏合/滚动/长按/拖块互斥仍需更多真机回归；当前用 `ix.pinching`、`ix.moveBlockId` 等状态互锁。
- [未决产品项] → 任务归档/项目结束方式、设置页、深色模式、空状态、个人网站进度条语义仍待后续决定。

## Migration Plan

1. v1 实现已提交于 `8583662` 并打 annotated tag `v1.0`（`main`/`perf-tuning`/`test/p1-calendar` 同提交）。
2. 本 change 仅记录已完成工作；不改变运行代码与数据库 schema v1。
3. 后续若要继续实现，另建 OpenSpec change；归档本 change 前建议先审阅并运行完整测试。

## Open Questions

- 任务归档/项目验收收束/证据回看机制（后续产品讨论，见 `docs/todo.md` P2）。
- 真机性能基准（Macrobenchmark/Perfetto）与模拟器 GPU draw 优化。
- 设置页、深色模式、空状态、时长滚轮惯性、标题空校验、个人网站进度条语义。
- 捏合预览细节与真实设备手势阈值调校。
