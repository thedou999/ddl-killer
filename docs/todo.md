# DouTodo 待办

> 依据关系：`docs/spec-v1.md`（产品需求）与 Penpot 定稿（设计实现）共同构成依据，两者必须保持对齐；第一轮设计后的变化已回写 spec，发现漂移时同步修订，不以任一方旧版本压过另一方。

## 本轮交互修正（2026-12-30 拖拽占位与跟手）

- [x] 项目页拖到编辑/删除/暂存目标时不显示任务列占位预览：`EntryView(hidden=true)` 时 alpha=0（仅 source 且 near 为 delete/edit/ball/panel 时隐藏）；普通列内/项目盒拖拽仍保留原淡态
- [x] 项目页暂时移除右上「设置」胶囊，保留原 96dp 顶部留白使卡区位置不变
- [x] 暂存任务拖到日历：跟手拖影不再瞬移到占位位置；始终以长按锚点（TransformOrigin）自由跟手移动
- [x] 暂存任务拖入时间轴落点改按拖影**上沿**所处时间计算（不再用指尖），占位符上沿与按住任务上沿对齐
- [x] 日历已有块拖动：去掉跟手拖影 1.05 缩放（避免上沿视觉偏移），落点时间按拖影上沿（原块上沿 + moveTotal）计算，占位框上沿与按住块上沿对齐
- [x] 仪器测试 9 项、单元测试、assembleDebug 通过

## P1 收尾（2026-12-30）：拖块删除 / reduce motion / a11y

- [x] **拖块到番茄球删除**
  - `CalendarIx.moveOverBall` + `pageSizePx`：拖块时触点进入右下番茄球命中区（96dp）即高亮球 `ballHover=true`（球 1.15×），占位符隐藏、自动滚动暂停
  - 松手若在球上：从 `state.blocks` 删除该块并 commit；取消/离开球恢复正常落位；实测拖「设计评审」到球上松手块消失
- [x] **Reduce motion**
  - `Motion.reduceMotion` 在 `MainActivity.onResume` 读取 `Settings.Global.ANIMATOR_DURATION_SCALE == 0` 更新
  - 新增 `Motion.motionTween/motionSpring`，全部装饰性 tween/spring/animateBounds 改为走它：开启时直接 `snap()` 跳终态；跟手拖拽/捏合预览/FLOW 跟手不受影响
- [x] **Accessibility 补全（第一轮）**
  - 番茄球：`contentDescription=番茄暂存球`、role Button、`stateDescription` 描述展开/收起与拖动切页、语义 `onClick` 可切换展开
  - 底栏 NavItem：role Tab + selected 语义；日期条格：合并语义描述（月日/周几/今天/有任务/选中）
  - 项目页 FAB：`新建任务或项目`；拖动态删除/编辑键补描述
  - 新增 `ShellUiTest.accessibility_coreControlsHaveDescriptions`（仪器测试 9 项全绿）
- [ ] P1 仍余：球边系统手势排除、翻周/捏合/拖块互斥更细回归、捏合预览视觉细节对齐

## 本轮 bug 修复（2026-12-30 日历块拖动）

- [x] 日历任务块拖动重做 + 落点求解修复
  - 修复下拖受限/无法贴到块上方：`resolveMoveStart` 不再按中心半区反复跳位，改为收集各已有块上/下紧贴候选，过滤不重叠后在窗口内选离 raw 最近的位置（等距优先下方）；单测覆盖上下贴边、向下越过 14:00-17:00 后落到 17:00、以及“任意 15 分钟 raw 结果均不重叠”性质测试
  - 修复向上拖动瞬移：新增 `moveStartPage/moveGrabOffset` 记录长按点页面坐标与块内偏移；落点时间按「长按点页面 Y + 拖动总量」换算，不依赖会随滚动/重排变化的 blockRoots
  - 长按以触点/偏移为锚点自由拖动整块（`BlockMoveGhost` 1.05×、锚点 TransformOrigin 固定；`moveTotal` 只在 offset 图层阶段读取，不逐帧重组）
  - 时间轴内落点改为左上/右下双圆角弧占位符（Canvas 在 draw 阶段读 `moveTargetStart`，无填充无直边），原块 0.35 变淡；静止长按释放仍进入预选/拉伸
  - 拖块靠近时间轴上下 48dp 自动滚动（`moveEdgeDir` + `LaunchedEffect`，指针静止也持续重算落点），解决下方有空间但屏幕外无法拖到的问题；实测可滚至 23:00 块并落位
  - 捏合与块拖动互斥：块被选中/移动时不启动捏合

## 本轮交互修正（2026-12-30 底栏切页保持展开）

- [x] 点击底栏切换页面时与球横拖一致：若切页前暂存区展开，先随收拢动画收回，落页动画结束后在目标页重新展开；原本收起则保持收起
  - `FlowController.onNavClick` 读取当前展开态/未完成 Settling 的 `reopenExpanded`，写入 `FlowPhase.Settling(target, reopenExpanded = reopen)`，落页动画完成后恢复 `ballExpanded=true`
  - 切页动画中直接拖球时 `beginDrag` 延续待恢复的展开态，不会丢失重新展开
  - 新增 `ShellUiTest.bottomNav_keepsStagingExpandedAfterSwitchLikeBallDrag`（展开态底栏切页后恢复展开；收起态切页后仍收起），仪器测试 8 项全绿

## 本轮状态机收口与产品决定（2026-12-30）

- [x] **低风险状态机抽象：FLOW / Shell 状态机（`ui/flow/FlowController`）**
  - 新增 `FlowPhase`：`Idle / Dragging(startProgress, wasExpanded) / Settling(target, reopenExpanded)`；统一持有 `flow / dragProgress / navTab / ballExpanded / 会话 token / settleJob`
  - `FlowMotion.begin/end` 成对收进控制器（拖动阶段 begin→endDrag/ cancel 结束；落页动画在 settleJob 内 begin/finally end；底栏切页同理）
  - `MainActivity` 只保留指针事件采集与 `FlowController` 调用；移除局部 `flow/dragProgress/navTab/FlowMotion` 手动配对、`switchTo/animateFlowTo`
  - 取消安全：settleJob 取消用 session token 防止旧落页回调覆盖新会话；`cancelDrag` 回滚拖进度并恢复展开态；拖拽中忽略底栏切页；展开态拖动仍为收回→落页→重展
  - 单测：`FlowControllerTest`（拖动状态与取消回滚、拖拽中 nav 忽略、点击切换展开）；`FlowModelTest` 保留
- [x] **块交互按产品决定调整**
  - 去掉块短按切换完成态：短按无反应；长按预选/移动/拉伸保留；`CalBlockView` 不再按 `done` 变淡（完成态设计暂缓，模型字段保留待将来）
  - 记录产品决定：块暂不直接编辑、暂不做完成态；长度靠长按拉伸/移动；删除方向为拖到番茄球（待实现）；平滑捏合缩放时间轴列为 P1
  - 同步 `docs/spec-v1.md` R-C6/R-C7/R-C8/D-24
- [x] **P1 平滑捏合缩放时间轴 + 升桶（`test/p1-calendar` 分支）**
  - 架构：新增 `BlockBucket/blockBucket(minutes, zoom)` 按渲染高度升桶；`CalendarIx.zoom` 为已提交缩放（1x–2.8x，1x=14h / 2.8x=5h=118.4dp/h），`pinchScale/pinchTranslateY` 为捏合图层预览值；`pinchPreviewTranslateY/scrollAfterZoomCommit` 纯函数
  - Timeline/CalendarScreen 全部几何改为动态 `hourDp/hourPx`（`HOUR_H * zoom`），拖入放置、移动、拉伸、现在线、自动滚、预览统一跟随
  - 捏合中：Timeline 双指检测（`PointerEventPass.Initial` 只消费双指事件，单指滚动/长按不受影响；`ix.pinching` 阻止长按选中），内容层 `graphicsLayer(scaleY=pinchScale, translationY=pinchTranslateY, origin=0,0)` 以焦点为轴连续缩放，组合阶段不读缩放值
  - 松手：提交 `zoom`，记录 `pendingZoomScrollPx`，内容 `onGloballyPositioned` 布局完成后修正 `ScrollState` 保持焦点位置；一次重排刷新文字清晰度与升桶样式（15m 放大到 30m 桶会显示时间段）
  - 测试：`CalendarModelTest` 增加 maxZoom 小时高、基础/升桶（15m@2.8→M30、30m@1.5→M45、30m@2.8→H60、45m@1.5→H60）、焦点换算单测；`ShellUiTest` 增加 `pinchZoom_smoothlyZoomsTimelineAndUpgradesBucket`（Compose `pinch` 双指手势，验证 15m 块升桶后出现 `08:00 – 08:15`）
  - 单测与 7 项仪器测试全绿
- [x] **P1 缩放修正（2026-12-30 用户反馈）：完整 24h + 文字不缩放**
  - 时间轴内容改为完整 24 小时（`WINDOW_START=0/WINDOW_END=1440`，放置/移动边界与网格/标签同步到 0:00–24:00），可纵向滚动全天
  - 视口同时显示时长 14h（1×）↔ 5h（2.8×）：小时高由 `hourHeightPx(viewportHeightPx, zoom) = viewportHeightPx * zoom / 14` 决定，`timelineContentHeightPx = hourHeightPx * 24`
  - 去掉整层 `graphicsLayer(scaleY)` 方案（会拉伸文字）；改为缩放仅驱动几何布局：`ix.zoom` 在捏合中连续更新，但组合阶段不读取——网格 Canvas 在 draw 阶段读、小时标签与时间块用 `offset {}` / `dynamicHeightPx` 在布局/placement 阶段读、内容高度用 layout 阶段读；时间轴文字与块文字字号不变
  - `bucketZoom` 仅松手时更新 → 只触发一次重组切换升桶样式（`blockBucket` 用有效分钟 minutes×zoom，阈值 30/45/60）
  - 捏合焦点保持：`pinchScrollTargetPx` 纯函数 + `pendingZoomScrollPx` 在内容重新布局后修正滚动；捏合开始清理选中/移动/拉伸态并互斥长按
  - 测试：`CalendarModelTest` 改为 24h/视口 14↔5h 映射/焦点滚动换算；`ShellUiTest` 以 8:00 标签为焦点 pinch，验证 15m 块升桶显示 `08:00 – 08:15` 且轴标签 bounds 高度不变；实测 0:00–23:00 标签可滚动显示全部 24h
- [x] **捏合缩放卡顿修复（2026-12-30）**
  - 根因：上一版每个捏合 pointer 事件都更新 `ix.zoom`，触发内容高度/块高度/标签位置/滚动补偿的连续布局与重新测量（每帧整棵时间轴 re-layout + ScrollState 跳动）
  - 修复：捏合中冻结真实内容树（`graphicsLayer alpha=0`），不更新布局缩放/不更新 ScrollState/不触发重组；新增 `TimelinePinchPreview` 纯绘制 Canvas 覆盖层——读取 `previewZoom/previewScrollPx` 只重绘网格/刻度标签/任务块背景与文字/现在线；小时标签与块文字使用预测量 `TextLayoutResult`（字号固定、不缩放），几何按预览缩放实时计算
  - 松手时才提交 `zoom/bucketZoom` 与 `pendingZoomScrollPx`：内容一次重排，布局与滚动就绪后再撤预览，避免闪跳；预览期间只在开始/结束各一次组合切换
  - 现有 `CalendarModelTest`/`ShellUiTest`（pinch + 升桶 + 轴标签高度不变）通过
- [ ] P1 待做：拖块到番茄删除、reduce motion / a11y 补全

## 本轮 bug 修复与架构收口（2026-12-30）

- [x] 日历放置不变量统一：45 分钟任务不能再塞进 30 分钟空档
  - 根因 1（架构）：放置校验分散三处且规则不一致——拖拽走 `findPlacementStart`（15 分钟吸附 + 冲突让位），点选放置只做 `(raw/15)*15` 向下取整、完全不查冲突，`AppState.placeBlock` 也不校验重叠，任何遗漏入口都能写入重叠块
  - 根因 2：点选放置用向下取整而非 `snapNearest15`，与拖拽的 15 分钟吸附规则不一致
  - 修复：新增 `resolvePlacementStart(rawMin, dur, others)`（统一最近 15 分钟吸附 + `findPlacementStart`）；拖拽、点选、以及 `AppState.placeBlock` 领域兜底全部收敛到这组规则；`placeBlock` 冲突时按同一规则移到下方/上方空位，无空位直接不落块
  - 单测：`findPlacementStart_doesNotFit45Into30MinuteGap`、`resolvePlacementStart_snapsThenAvoidsOverlap`、`placeBlock_neverOverlapsEvenWhenRequestedInsideShortGap`
- [x] 拖入展开项目盒时盒内任务不再突然放大
  - 根因：`ProjectBoxView` 的 `dropTargetScale` 是布尔值直接挂 `graphicsLayer(scale=1.03)`，悬停目标切换瞬间整盒含内部任务跳变 1.03×，无过渡
  - 修复：改为 `animateFloatAsState(target=1.03/1f, spring(0.85/500))`，在 `graphicsLayer {}` 图层阶段读取缩放值（不触发组合/布局），整盒与盒内任务一起平滑放大与回落

## 本轮交互动效（2026-12-30 角落展开 + 展开态可拖切页）

- [x] 暂存面板改为从番茄球所在底角放大展开（替换侧边裁剪）
  - `AnimatedPanelBox` 新增 `PanelAnchor`（项目页 BottomStart / 日历页 BottomEnd）：固定 112dp 宽测量，用 `graphicsLayer` 在该底角做 `scaleX/scaleY = progress`，矩形从角落长出来；在图层阶段读取进度，不触发重组/布局
  - `CalendarExpandLayout` 面板始终贴右摆放（`width - panelFullW`），视觉宽度由右下角缩放产生，时间轴让位仍按 `progress` 线性收缩；项目页面板固定 x=0 由左下角缩放
  - 实测展开中段红框边界由角落逐步扩大（项目页中段红框约 224×1050px，最终 294×全高），确认是两个方向同时放大
- [x] 暂存区展开时可横拖球切换页面
  - 移除球横拖必须 `!state.ballExpanded` 的限制；球 `pointerInput` key 从 `(ballExpanded, tab)` 改为 `(widthPx)`，避免拖动中设置 `ballExpanded=false` 导致手势被取消
  - 展开态开始横拖：暂存面板沿同一角落缩放动画收回番茄球（`ballExpanded=false`），页面全宽滑动避免两页面板重复/留白；落页后（`flow.animateTo` 完成后）再恢复 `ballExpanded=true`，面板从目标页番茄角落重新展开
  - 手势取消兜底：`reopenAfterSettle` 在 finally 中恢复展开态；点击仍切换展开/收起，收起态拖动行为保持不变
  - 模拟器实测：项目页展开状态下向右拖球 → 切到日历且暂存区重新展开；日历页展开状态下向左拖球 → 切回项目且暂存区重新展开

## 本轮 bug 修复与架构收口（2026-12-30 切换页后无法拖动）

- [x] 修复「从日历页切到项目页后偶发无法拖动任务」
  - 根因 1（FLOW 跳过几何更新的假设不成立）：`FlowMotion.active` 期间两页所有 `onGloballyPositioned` 被跳过，前提是「页面只做整体平移、页内布局不变」；但切页时 `switchTo` 同时把 `ballExpanded=false`，触发暂存面板收起布局动画（列宽/间距/位置变化）。若收起动画与 FLOW 同时进行或更早结束，最终布局回调在 FLOW 结束前被跳过 → `bounds` 停留在展开态旧坐标 → `hitTest` 命中失败，任务无法拖动。两者同为 280ms，谁后结束取决于帧时序，故偶发
  - 根因 2（几何坐标依赖 root 平移量）：项目页 `containerPos` 用 Snapshot state 存页面根位置（FLOW 每帧变化会触发重组，所以也被跳过）；日历页 `calendarOrigin/viewport/blockRoots/nodeRoots` 直接存 `positionInRoot` 绝对坐标；FLOW 后若缓存未刷新，页内坐标与 root 平移量会错位
  - 修复：新增 `PageGeometry`（页面根 `LayoutCoordinates` 引用 + `local(coords) = positionInRoot - 当前页面根 positionInRoot`）：项目页 bounds、日历页 viewport/blockRoots/nodeRoots/drag 坐标全部改为页内坐标，移除 `containerPos` state 与 `calendarOrigin` 绝对坐标，坐标不再受跨页图层平移影响，且不再每帧写 state 重组
  - 修复：`FlowMotion` 区分 `flowDepth`（页间平移）与 `layoutDepth`（页内布局动画）；`rememberExpandProgress` 动画期间 `beginLayout/endLayout`；所有几何回调改用 `FlowMotion.deferGeometryUpdates = flowDepth > 0 && layoutDepth == 0`，只有纯平移才跳过，展开/收起并发时几何正常刷新
  - 顺带清理：`ProjectsScreen` 删除遮蔽参数的局部 `rememberScrollState()`，真正使用 Shell 提升的 `projectsScroll`
  - 验证：展开日历暂存区 → 切项目页 0.45s 后拖动任务成功（写周报拖入个人网站盒）；项目页拖回邮件入球暂存 → 切日历 → 展开暂存 → 拖回邮件到时间轴成功生成 17:00–17:30 块；单测 `FlowMotionTest`

## 本轮交互修正（2026-12-30）

- [x] 日历页现在线盖在任务块之上：现在线与圆点从网格 Canvas 拆出，改为在所有任务块/移动预览之后绘制的覆盖 Canvas（实测 14:23 黑线显示在「深度工作」块上）
- [x] 拖动锚点跟随长按位置：项目页容器手势记录长按点相对被拖项左上角的 `dragGrab` 与项尺寸，拖影左上角 = 指尖 − `dragGrab`，1.05 放大以 `TransformOrigin(grabX/w, grabY/h)` 围绕锚点放大；项目页普通任务/项目盒/融合暂存框内项共用同一套逻辑
- [x] 日历页暂存区拖出同样保持锚点：`CalendarIx` 记录 `dragGrab` 与源卡片 `dragSourceSize`，未进入时间轴时拖影按源卡片内相对位置贴在指尖下；进入时间轴后仍按 CAL-04 吸附预览块
- [x] 暂存区展开时番茄球进入放大态：`ballScale` 目标值改为 `ballHover || ballExpanded`，复用拖拽悬停的同一 `spring(0.85/500)` 动画（1.15×），收回/切页恢复 1×

## 当前路线（2026-12-30 评估）

优先级按风险/依赖排序：

- [x] **P0 数据层：Room 持久化 + AppViewModel**（已完成本轮）
  - 新增 `data/AppSnapshot.kt`、`data/AppSnapshotMapper.kt`、`data/AppRepository.kt`、`data/local/{Entities,AppDao,AppDatabase}.kt`
  - Room 实体：projects / criteria / tasks / blocks / staged / column_entries / task_order / expanded_projects / meta；`app/schemas/.../1.json` 已导出，版本 1
  - `AppState` 保留原可观察列表接口不变，新增 `snapshot()/restore()/commit()`；构造注入 `onCommit`，UI 只在用户级操作完成时提交（表单保存、块完成/移动/拉伸、拖拽松手/删除、展开收起、暂存变更），拖拽中间态不写库
  - `AppViewModel`（AndroidViewModel）：首次启动 seed 一次并写入 meta；之后即使数据清空也不再重灌示例；加载完成后 `ready` 才显示 Shell；`commit` 经 conflated Channel + Mutex 异步串行保存，配置变更复用 ViewModel，进程重建从 Room 恢复
  - 快照事务：`Repository.save` 在单个 Room 事务内整包替换领域表（小数据/少实体阶段的取舍；规模扩大后改增量 DAO）
  - 实测（Pixel_8 模拟器）：清数据启动自动写入 3 项目/14 任务/6 块；日历块点按完成、项目页新建任务 PersistTest 后 force-stop/重启仍在且 UI 可见
  - 单测：`PersistenceTest`（snapshot/restore、实体映射往返保序、commit 回调、restore 不触发提交）全部通过
  - 后续已补：UI 瞬态（tab/selectedDate）持久化、Room 仪器测试、后台 flush；仍未做数据库迁移测试
- [x] **P0 FLOW 收尾（本轮完成代码项）**
  - `ui/flow/FlowModel.kt`：拖拽进度、落页目标判定（0.5 阈值 + 600dp/s 轻扫速度阈值 + 最小 8% 屏宽位移防误触）、`tabForProgress` 纯逻辑可单测（`FlowModelTest` 6 项）
  - MainActivity 接入 `VelocityTracker` + `FlowModel`：快扫可切页，慢拖按阈值；手势 `pointerInput(widthPx)` 避免球展开态/切页时被取消
  - 底栏选中态：`snapshotFlow` 读取 flow/dragProgress 跨过 0.5 时切换 `navTab`，拖拽与切页动画中高亮跟随视觉页面，不逐帧重组
  - offscreen 语义隔离：非当前 tab 页面 `clearAndSetSemantics {}`，uiautomator 验证恢复日历页时项目页语义（如“设置”）不再出现在树中
  - 手势互斥保留：表单/拖拽/展开收起与球拖动边界按既有规则；展开态切页现为收回→落页→重展
- [ ] **P0 真机性能验证**
  - 真机 Macrobenchmark（FrameTimingMetric）/Perfetto 验证；模拟器 release 已知剩 GPU draw 瓶颈（Slow UI 已 0）；当前无真机设备（仅 emulator-5554）
- [x] **P0 状态机与测试补齐（本轮可落地部分）**
  - UI 瞬态持久化：`UiPrefs`（tab/selectedDate）存 Room meta 表，`AppRepository.loadUiPrefs/saveUiPrefs`；`AppViewModel` 加载后恢复并用 `snapshotFlow` 持续保存；实测切日历后 force-stop 重启仍停在日历页
  - 进程被杀写入兜底：`AppViewModel.flushNow()` 在 `MainActivity.onStop` 同步刷领域快照 + UI prefs（写锁串行）
  - Room 仪器测试：`AppRepositoryInstrumentedTest`（快照往返、空库不重灌、UI prefs 往返且不被领域保存覆盖）
  - Compose UI 回归测试：`ShellUiTest`（底栏日历/项目切换、点项目盒标题展开/收起；注意合并节点中心会落到任务行，用未合并 Text 节点点标题区）
  - 单测/仪器测试全绿：`testDebugUnitTest` + `connectedDebugAndroidTest` 6/6
  - 仍未做：页面/拖拽/FLOW 全量单一状态机（目前 FlowModel 纯逻辑 + 各页面局部手势状态）、数据库 v1→v2 迁移测试（尚无新 schema 变更）、配置变更/进程重建的自动化测试
- [ ] **P1 日历遗留功能**
  - CAL-02 时间轴放大升桶、块点按编辑、翻周手势（复用 `CalendarModel`/`CalendarIx`）
- [ ] **P1 可访问性与动效收敛**
  - reduce motion 降级、双页不可见页语义隔离、返回手势行为、底栏拖拽态
- [ ] **P2 体验打磨**
  - 空状态、设置页、深色主题（token 语义颜色）、滚轮惯性、球变形容器动效、个人网站进度条语义、标题空校验文案
- [ ] **暂缓**
  - 撤销、长按菜单、块完成态、云同步

## 动画（Phase 0 已完成）

- [x] **Phase 0：动效文档 + token + 地基 + 表单动效**
  - `docs/motion-spec.md`：动效原则、时长/曲线/弹簧 token、表单 F-01~F-09 规格、Penpot 可演示边界、其余场景占位
  - `ui/theme/Motion.kt`：Press 80 / Quick 140 / Standard 220 / Emphasized 280、SheetOpen 280 / SheetClose 200 / Scrim 200-160、EaseOutStandard / EaseInStandard、Spring 0.85/500
  - 表单动效（已实测）：sheet 上滑进/下滑出 + scrim 渐显渐隐（AnimatedContent + animateEnterExit）；页签白片滑动 + 文字色过渡；色点选中环淡入放大；验收行底色/圆圈/文字色过渡 + 新增行自动滚动露出；保存按钮按压变 `#333`
  - 地基重构：日历拖影改 `offset {}` 图层阶段读取；项目页两列 `LookaheadScope` + 每项 `animateBounds`（spring 0.85/500）打开基础让位/尺寸动画；拖拽与实时让位复测正常
  - 顺带修复：验收行超过 2 条时固定 520 面板溢出 → 行区限高 124dp 内部滚动、新增自动滚到底；编辑项目 5 条验收行实测正常
  - 未做（后续阶段）：剩余场景动效（见 motion-spec 3.2~3.6）、行淡入淡出增强、滚轮惯性、reduce motion 降级、真机性能回归

- [x] **交互修正（6 项反馈）**
  - sheet 关闭收束：AnimatedContent 关闭态保持全屏占位（不再缩成中间矩形）；遮罩单独渐显/渐隐、面板保持不透明纯滑动（screenrecord 验证）
  - 跨列落位/从暂存拖出：加飞入动画（从旧位置平移到列中新位置，spring 0.85/500）；列内实时让位仍有 animateBounds
  - 点击任务不再直接弹编辑；任务/项目只在拖到编辑键松手时打开编辑（展开态项目盒从头部区域可整体拖到编辑/删除/暂存）
  - 拖到球/暂存框：球放大 1.15（spring）；移除“松手放入暂存”文字提示
  - 暂存框（融合视图）内任务/迷你项目盒接入拖拽系统：可拖到列（取消暂存并飞入落点）、拖到项目盒、拖到删除/编辑；移除点击/长按移回项目页
  - 展开态项目盒支持整盒拖动（标题/进度/分割线头部区域）

- [x] **项目页拖拽架构重做（统一实时移动模型）**
  - 手势从各卡片节点上移到项目页容器级统一指针状态机（长按判定/点击与滚动放行/命中测试），解决跨列或跨容器移动导致节点重建、手势中断的问题
  - 拖动即实时移动数据（列/项目盒内/暂存区三处互转），松手保持、取消/拖到编辑恢复快照、拖到删除执行删除：列内/跨列实时让位；悬停展开项目盒按指尖插入任务行实时让位（新增 taskOrder 项目内任务顺序）；悬停收起项目盒追加叠条、盒高增长带动下方移位；悬停暂存球/展开框实时移入暂存；从暂存框/项目盒行/项目盒头部拖出同样实时让位
  - 血条/任务/项目所有容器共用同一 LookaheadScope + animateBounds（spring 0.85/500）：包括展开项目盒任务行、暂存迷你盒卡片/行
  - 球悬停放大仅在收起态生效（1.15）；展开态拖入暂存框不放大；移除松手提示文字（保持）
  - 编辑键吸附放大由 1.05 提到 1.2（与删除键一致）
  - 实测：跨列实时让位（大扫除右→左）、展开盒内插入行实时让位（看书插入个人网站首页设计/文案撰写之间）、收起盒叠条增长（买菜→搬家）、项目盒行拖出到列（首页设计→左列，下方卡片下移）、暂存拖出

- [x] **暂存区让位 + 展开收起动画**
  - 暂存面板内同列/跨容器统一实时移动：拖动任意任务/项目到暂存框时按指尖 y 在暂存项间插入实时让位（同列/盒/暂存共用同一套 staged 列表实时重排 + animateBounds spring）；暂存项从别处移入/移出/重排均带动画（任务与迷你项目盒都套 boundsModifier）
  - 暂存框展开/收起动画：项目页（PRJ-01↔PRJ-09）与日历页（CAL-01↔CAL-05）用 Animatable 0..1 连续插值面板宽度（0↔112dp）+ 列起始边距/列距/内边距/时间轴宽度，280ms EaseOutStandard；screenrecord 抽帧验证面板从左侧展开、列压缩、时间轴左推
  - 修复点击编辑/FAB 等后出现的矩形黑影：FAB、任务卡、项目盒的 clickable 未裁剪导致方形 ripple/按压阴影 → 统一先 clip(Circle/Rounded) 再 clickable

- [x] **展开动画性能修复（步骤 1+2）**
  - 动画值退出组合阶段：项目页新增 `ProjectsExpandLayout` + `AnimatedPanelBox`、日历页新增 `CalendarExpandLayout` + `AnimatedPanelBox`，`expand.value` 只在 `Layout` 测量阶段/`Modifier.layout` 里通过 lambda 读取；动画期间不重组项目页卡片/日历时间轴
  - 动画期间卡片参数稳定：`gap/padH` 仅随 `ballExpanded` 开关切换一次；列左缘/宽度、面板可见宽全部由布局阶段插值（面板内容固定 112dp 宽裁剪，文本不重排）
  - `animateBounds` 仅在拖拽期间启用（`boundsFactory` 按 `dragActive` remember），展开/收起期间不启动弹簧、不逐帧重定向；拖拽让位/跨列/项目盒/暂存仍保留 spring 动画（回归实测跨列拖动正常）
  - 日历 Timeline 移除 width 参数：根/网格/块改 fillMaxWidth+padding 填充，块宽随布局约束变化；选择框/BR 手柄改为父尺寸自适应
  - screenrecord 抽帧确认项目页与日历页面板仍连续展开/收起；未做步骤 3（动画期间暂停 bounds 回写）与 release 真机性能实测

- [x] **暂存区动画修正（3 项）**
  - 展开/收起：screenrecord 抽帧确认当前实现收起也有连续动画（此前观感上像没动画主要被下方“内容瞬间左偏”盖过）
  - 点击瞬间内容左偏：根因是 `gap/padH` 在点击时瞬间从 12→8（每张卡文字左移 4dp、列间左移 2dp）；改为 `gapProvider/padHProvider` 在布局阶段读取 expand.value（新增 `Modifier.animatedHorizontalPadding`），卡片内边距与列间距随进度 12↔8 连续变化；TwoColumns 的 Row 换成自定义 Layout 在测量阶段读 gap
  - 暂存区内部换位缓动：StagingContent 的每个暂存项加 `key(ref)`、ProjectBoxView 展开行加 `key(t.id)`（之前缺 key 导致重排时节点按位置复用、animateBounds 跟踪不到移动项）；配合拖拽期间启用的 boundsFactory，暂存项之间换位与项目页同样有 spring 让位动画

- [x] **暂存面板裁剪绘制修复**
  - 根因：`AnimatedPanelBox` 的 clip 在自定义 layout 内层、内部被强制按 112dp 测量，导致面板视觉一直 112dp 宽未裁剪（收缩时列先滑到最左、面板到 t=0 才被撤掉；日历页展开时面板盖住任务）
  - 修复：父 `Layout` 在测量阶段按可见宽摆放（项目页面板固定 112dp 测量、可见宽=112*t；日历页面板贴右 at W-w、时间轴宽 W-w），面板自身用 `drawWithContent + clipRect` 在绘制阶段按进度裁剪可见区域

- [x] **日历展开时任务左缘贴轴修复**
  - 原因：Penpot CAL-05 展开态把时间块左缘设为 44dp（与轴线 x=44 齐平），收起态为 52dp；代码 `blockX = if (panelOpen) 44 else 52` 导致展开时全部块左移 8dp 贴到时间轴上
  - 修复：`blockX` 固定 52dp（块左缘始终在轴线右侧留 8dp），展开/收起只从右侧压缩/展开时间轴宽度；拖出 ghost、预览、手柄同步用 52dp。Penpot CAL-04/05 设计板仍为 x=44，属设计漂移待同步

- [x] **日历页任务常态贴轴**
  - 用户定：常态与展开态 `blockX` 统一为 44dp，任务块左缘始终贴住时间轴；收起/展开只改变右侧宽度（ghost/预览/手柄/选中框同步 44dp）

- [x] **展开/收起卡顿排查（第一轮减负）**
  - `bounds` 从 `mutableStateMapOf` 改为普通 `mutableMapOf`（只被手势回调读取，不参与组合），消除布局变化时每项写快照 map 的 apply 通知
  - 曾尝试动画期间跳过 `onGloballyPositioned` 写入，但实测导致收起后 bounds/blockRoots 停在旧坐标（拖拽命中失败），已回退；保留普通 map + 每帧写入以保证坐标正确
  - 实测（debug + Pixel_8 模拟器，8 次展开/收起）：项目页 259 帧 janky 30（11.58%，p50 16ms/p90 32ms/p95 65ms，Slow UI 5 / Slow draw 26）；日历页 267 帧 janky 26（9.74%，p50 16/p90 32/p95 48，Slow UI 19 / Slow draw 25）；功能回归：拖任务入暂存、展开/收起显示正常；需 release/真机对比
  - 剩余主要开销：LookaheadScope 双趟测量、列宽/时间轴宽每帧变化导致文本/卡片/整列时间轴重排、debug 构建与模拟器放大；待 release/Perfetto 实测后再决定是否做拖拽期才启用 LookaheadScope 或其它布局优化

  - 第 0 步 release 对比（Pixel_8 模拟器，同 8 次展开/收起）：release 项目页 268 帧 janky 8（2.99%，p90 32ms/p95 34ms，Slow UI 3 / Slow draw 8）；日历页 274 帧 janky 15（5.47%，p90 31ms/p95 32ms，Slow UI 2 / Slow draw 15）。对比 debug（11.58% / 9.74%）主要慢绘制压力在模拟器+debug 被放大；release 下项目页已较好，日历页仍有 5.5% 掉帧需继续优化
  - release 构建修复：`optimization { packageScope = ... }` 触发 R8 IllegalAccessError（kotlin.collections 部分混淆导致启动崩溃），移除 packageScope 保留 `optimization { enable = true }` 后正常；AndroidManifest 添加 `<profileable android:shell="true"/>` 以便对 release 运行 gfxinfo/Perfetto

- [x] **日历页展开/收起布局解耦（第一步）**
  - Timeline 内容盒改为固定 `fullWidth`（`wrapContentWidth(Start, unbounded)+requiredWidth`），滚动容器/网格 Canvas/时间标签/背景约束不再随面板宽度变化；根仍按 tlW 测量并 `clipToBounds`，指针命中区与 ix.viewport（含拖拽放置计算）保持不变
  - 仅时间块宽度通过 `Modifier.animatedBlockBounds`（布局阶段读 progress）从右侧收缩（左缘固定 44dp，右留 8dp）；移动预览块同步；选中框 Canvas 宽度与右下拉伸柄位置按进度减去面板宽；update 手机端复测：release 日历页 janky 15/274 (5.47%) → 8/272 (2.94%)（另一轮 13/273 4.76%，仍有波动），Slow UI 2→1、Slow draw 15→8
  - 期间排查修复：`requiredWidth` 默认居中溢出导致内容整体左移（改 wrapContentWidth(Start)）；模拟器 System UI ANR 弹窗会吞掉输入/污染测量需先点 Wait

- [x] **架构整理（通用动画件 / 页面状态提升 / 可测纯逻辑）**
  - 新建 `ui/motion/AnimatedPrimitives.kt`：`PanelSpec` 尺寸契约、`rememberExpandProgress`、共享 `AnimatedPanelBox`（白底衬+圆角裁剪）、通用 `animatedHorizontalPadding(start/end lambda)`；删除项目页/日历页/Components 中重复私有实现
  - 抽取 `ui/calendar/CalendarModel.kt`：14h 窗口常量、`CalendarIx`、`ResizeSel`、`sundayOf`、`snapNearest15`、`findPlacementStart`、`resolveMoveStart`（纯逻辑可单测）
  - 页面状态提升到 Shell：`MainActivity` 持有 `CalendarIx`、`calendarScroll`、`projectsScroll` 并传入两个 Screen，切 tab 保留滚动/手势态，为 FLOW-01 双页常驻做准备
  - 新增单测：`CalendarModelTest`（吸附/让位边界 11 项）、`AppStateTest`（排序/暂存移动语义/placeBlock 独立性/时长下限）
  - 新增 `docs/architecture.md`：分层、状态归属、动画/性能契约、扩展路线

- [x] **FLOW-01 球横拖跨页（双页常驻 + 图层平移）**
  - Shell 两页同时常驻并排：项目页在左、日历页在右，用各自 `graphicsLayer { translationX = ±size.width * p; alpha }` 在图层阶段读 `flow`/`dragProgress`（零重组/零布局），切换不丢两页滚动/手势/表单/选中态
  - 球唯一覆盖层：圆心 x 随进度 `width * p` 从项目页左下角移到日历页右下角，中央 p=0.5 时露完整上半球；脸 gazeX 随进度 36→-36dp 在绘制阶段插值；点击仍切换暂存面板展开
  - 横拖球：`awaitEachGesture` 立即跟手 `dragProgress=startP+dx/width`（钳 0..1）；松手以 UP 坐标算最终进度，>=0.5 切日历否则回项目，`flow.snapTo` 后 tween 回落；未过阈值回弹；面板展开时忽略球横拖；底栏页签切换同一 `flow.animateTo`
  - 实测：项目→日历、日历→项目横拖切换正常；FLOW 中央态双页各半 + 球居中；切页后日历块长按选中/手柄位置正确；切回项目页拖「回邮件」入暂存正常；注意球在屏幕边缘需避开系统手势热区（右侧起手用 <380dp 内）

- [x] **FLOW 视觉/手势/性能修正**
  - 球半径 72→80dp（box 160dp，中心仍在底栏上沿：offset y=23dp-navInset；脸 gaze ±36dp 不变）
  - 页面顺序改为 **日历页在左、项目页在右**：项目页 translationX=+W*p（跟手向右），日历页=-W*(1-p)；球心 x=W*p 即两页接缝（中央态完整上半球）；拖右进日历、拖左回项目
  - 拖拽卡顿原因 1：页面图层平移时根与所有子项 `onGloballyPositioned` 每帧触发；Projects 根写 `containerPos` state 导致 ProjectsContent 子树逐帧重组，bounds/viewport/blockRoots 每帧 `positionInRoot()+Rect` 分配写入（仅顶层日志看不出，实际内容 lambda 在重组）
  - 卡顿原因 2：球视觉与触摸节点是同一个随跟手移动的 Box，pointer 本地坐标随节点移动产生反馈（dx 被球的位移吃掉，progress 只走到 0.32/0.44 且阈值错判）
  - 修复：新增 `FlowMotion` 引用计数（drag begin/end、nav/settle 动画 finally 配对）→ FLOW 期间各页 `onGloballyPositioned` 直接跳过（页面只平移，page-local 坐标不变，静止后仍有效）；球拆成视觉球（deferred 读进度移动/凝视）+ 静止透明触摸锚点（停在静止角落，本地 dx 稳定），UP 坐标算最终进度
  - 实测 debug 球拖动 gfxinfo：janky 93.55%→40.74%，Slow UI 27→10；release：Slow UI 0、Slow draw 10、janky 40.7%（p50 22ms，模拟器 GPU 同时合成两整页的绘制瓶颈，UI 线程已不卡）

## 稍后做

- [x] **1. 补 Penpot 关键状态板（已完成）**
  - 球/展开框：PRJ-09/12/13/14 项目页融合框三态、CAL-05 日历镜像、PRJ-10/11 收起球拖入
  - 项目页拖动态：PRJ-04 拿起、PRJ-05 收纳、PRJ-06 角落吸附；日历放置：CAL-04 弧线预览磁吸、CAL-06 长按预选拉伸
  - 暂缓（用户定）：长按菜单不做、删除撤销暂不做、块完成态暂不做
  - 交互合同见 `docs/ui-interaction-spec.md`

- [ ] **2. 组件实例化与原型连线**
  - 把定稿屏的散形状逐步替换为组件实例：`CalendarBlock` 各时长桶、`DateStrip`、`TaskCard`、`ProjectBoxCollapsed/Expanded`、`BottomNav*`、`BigBall*`
  - 收敛重复母版：`CalendarBlock60mPlus` 与原 `CalendarBlock`（高 82）只保留一套 ≥1h 母版
  - 补齐字号 token 绑定一致性（项目页任务、定稿各处文字）
  - 补原型连线：日期条跳转、球左右拖动切换、右下角加号 → 创建任务/项目选择
  - 同步检查 spec 与定稿一致性（日期条、时间轴窗口、时长桶、暂存球等变化须回写 spec）

- [ ] **4. Compose 垂直切片（已落地内存版，余项在下方）**
  - Theme（按 token 建）→ 日历时间轴 Canvas + 当前时间线 → 本地数据（Project / Criteria / Task / Block）→ 暂存球面板 → 任务放置交互（先点选放上去，拖拽磁吸后补）
  - 小字号策略（用户定）：6/8 小字按 6sp/8sp 原值，不设下限；字体放大下的可读性在验收时再看
  - 已落地：Theme token、日历单日时间轴（14h 窗口/周日开头日期条/整点标签/现在线/四档块）、项目页混排+展开盒、创建/编辑表单（任务步进器简化版时长、项目验收行）、长按拿起拖入暂存球/展开框（移动语义，拖到项目盒可收纳任务、右上删除键删除、右下编辑键进编辑）、点选放置闭环、暂存项落位后留存可重复拖出（用户定 A）
  - 已按 Penpot 定稿逐板对齐（CAL-01/PRJ-01/PRJ-02/03/07/08/PRJ-09/CAL-05）
  - 第二轮精确几何对齐（取 Penpot 数值）：日期选中底 #F1F1F1/高60/宽43.4/圆角14、选中圈28、点4；时间轴 x≥44 底 #FAFAFA + 竖轴线；整点标签 #8C8C8C；时间块上下内缩2（高=时长高度−4）、右距8、左52（展开态44）、块标题 #1F1F1F/时间 #222222；现在线圆点8、标签线上方6；项目盒圆角16、进度条高6/轨道 #EDEDED、标题下16/分割线下7、底8、叠条圆角8、展开行高48/行距7/底12、任务标题 600 #1F1F1F + 时长 #222222；球为 72×72 四分之一圆（圆心在屏角与底栏上沿交点），脸偏 ±36/眼距12/嘴16×4.5；融合框圆角20全角、内容顶16、迷你盒 padH 7、压缩列 x128/240 宽104 间距8 padH 8；底栏标签12sp/未选 #9A9A9A/指示线 18×2；表单面板定高520/圆角20/左右16、把手30×4 #9A9A9A、页签36高、滚轮112高中央带32 #F1F1F1 选中16/邻值13、标签11 #8C8C8C、chips 12sp 间距16、色点28间距12选中环34外扩、保存128×48黑、编辑标题16/验收行编辑态20dp圆圈与灰底删除线/未编辑无圆圈；假数据搬家1/5
- [x] **交互补全第一轮（CAL-04 / CAL-06 / 项目页拖拽）**
  - 日历拖入放置（CAL-04）：暂存面板/展开框长按拖出任务，跟手拖影 101×38（1.05，标题+预估分钟），进入时间轴后 15 分钟吸附，只画左上/右下圆角弧（半径 12、线宽 2、任务色），非整点显示分钟提示（9sp `#8C8C8C`，左侧槽右对齐垂直居中于预览顶线）；与已有块重叠时向下/向上让位；拖到上下边缘自动滚动；拖入时暂存框底加深 `#FFE0DA`；松手生成块、任务仍留在暂存区可重复拖入；点击暂存任务仍保留点选落位兜底
  - 已有块交互（CAL-06）：长按静止松开出预选框（外扩 4/3.5、2dp 黑框）+ TL 黑底/BR 白底 14dp 圆角 4 手柄；拖 TL/BR 手柄调整起止（15 分钟吸附、最短 15 分钟、不越相邻块）；延伸区 35% 本色；移动边分钟提示；长按后移动 = 拖动换位（原位 0.35 变淡、目标位置预览块、按中心上下半区紧贴吸附到碰撞块下/上）；短按仍切换完成态
  - 项目页拖拽：列内拖动实时让位（按卡片中线插入）；跨列松手落位；展开盒内单任务行可单独拖（拖到其他项目盒收纳、拖到列变散任务、拖到删除/编辑/暂存）；收起盒仍整盒拖；拖到项目盒上整盒放大 1.03 且保持正常色；落点吸附：球 1.15（球未改）/删除 1.2/编辑 1.05；跟手拖影 1.05；靠近上下边缘两列一起自动滚（内容超出时）；拖到编辑键/取消时恢复原顺序
  - 仍未对齐/未做：CAL-02 放大升桶、FLOW-01 球拖动切页、滚轮惯性滑动、球动效、Room 持久化、个人网站进度条语义（定稿 6px 与验收 1/2 冲突）
  - 未做（截至该轮）：Room 持久化、拖拽排序/边缘自动滚、球变形动画与拖动切页、正式滚轮、时间轴缩放升桶、长按预选拉伸、块移动紧贴吸附、设置页（其中 Room/拖拽自动滚/球拖动/预选拉伸/块移动吸附已在后续完成）
