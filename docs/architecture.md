# DouTodo 当前架构（Compse 垂直切片）

> 状态：已接入 Room 持久化（快照事务），架构在 `perf-tuning` 分支上整理。产品规格见 `docs/spec-v1.md`，动效规格见 `docs/motion-spec.md`。

## 1. 分层

```
MainActivity / Shell          页面状态提升（CalendarIx、滚动位置）、底栏、唯一 TomatoBall 覆盖层
        │  viewModel() -> AppViewModel（AndroidViewModel：加载/首启 seed/异步保存）
        ├── CalendarScreen    日期条 + Timeline + 块手势 + 暂存面板
        └── ProjectsScreen    两列混排 + 容器级拖拽状态机 + 表单 + 暂存融合面板
        │
ui/ball/Ball.kt               StagingContent：两页共用的暂存区内容（任务卡/迷你项目盒）
ui/components/Components.kt   展示组件：TaskCard、ProjectBox、CalBlock、ColorDots、输入等
ui/motion/AnimatedPrimitives  动画契约：rememberExpandProgress、AnimatedPanelBox、
                              PanelSpec、animatedHorizontalPadding（布局阶段读进度）
ui/theme/                     Color / Type / Motion / Theme token
data/Model.kt                 不可变数据模型
data/AppSnapshot.kt           可持久化领域快照
data/AppSnapshotMapper.kt     Snapshot <-> Room 实体映射（position 保序）
data/AppRepository.kt         load()/save()：Room 事务内整包替换领域表
data/local/                   Room Database / DAO / Entities（schema 版本 1）
ui/AppState.kt                可观察领域列表 + 页面瞬态 + snapshot()/restore()/commit()
ui/AppViewModel.kt            App 级 ViewModel + 持久化协调
```

## 2. 状态归属

- **领域数据**（`projects/tasks/blocks/staged/expandedProjects` + 排序 `leftKeys/rightKeys/taskOrder`）与**跨屏 UI 状态**（`tab/selectedDate/ballExpanded/hideBall/ballHover/placingTaskId`）在 `AppState`；`AppViewModel` 负责启动加载 + 首启示例 + 提交落库，UI 仍只依赖 `AppState` 原接口。
- **持久化边界**：`AppState` 提供 `snapshot()/restore()/commit()`；UI 在用户级操作完成时调用 `commit()`（表单保存、块完成/移动/拉伸、拖拽松手/删除、展开收起、暂存变更），拖拽过程实时改内存列表但不写库。ViewModel 用 conflated Channel（只保留最新快照）+ Mutex 在 IO 线程串行保存；首次无 meta 时 seed 一次并写入 `seeded=1`，之后空数据也不会重灌。仓库目前为小数据取舍做事务内整包替换；数据量变大再换增量 DAO/局部更新。`tab/selectedDate` 存 meta 表（`UiPrefs` + `snapshotFlow` 监听），`MainActivity.onStop` 调用 `flushNow()` 同步刷最新快照与 prefs。
- **页面级瞬态/手势状态**提升到 Shell 持有：
  - `CalendarIx`（viewport、当前拖拽/选中/拉伸/块坐标等）
  - `calendarScroll`、`projectsScroll`（切 tab 不丢滚动位置；为 FLOW-01 双页常驻预留）
- **单屏局部状态**（表单 `sheet`、拖拽会话 `dragEntry/snap*`、选中/展开进度）留在各自 Screen，由组合生命周期管理。
- 暂存引用语义：`StagedRef.TaskRef/ProjectRef` 是**移动**引用；`placeBlock` 生成独立 `CalBlock` 快照，源任务仍留在暂存区可重复放置，块编辑不回写任务/项目。

## 3. 动画/性能契约（新功能必须遵守）

1. **进度只在布局/绘制阶段读**：`progress = { expand.value }` 只允许在 `Modifier.layout`、自定义 `Layout` 测量、`drawWithContent`/Canvas draw、`Modifier.offset {}` placement 内调用；不得在组合函数体里直接读 `.value`（会逐帧重组）。
2. **优先图形/绘制层**：能平移/裁剪/绘制解决的不改布局；必须重排时尽量只让少数叶子节点读取进度（如日历只让时间块 `animatedHorizontalPadding` 缩宽，网格/标签保持固定宽）。
3. **面板固定宽测量 + 绘制裁剪**：`AnimatedPanelBox` 固定 `PanelSpec.Width` 测量，外层 `drawWithContent + clipRect` 按进度裁剪；父 `Layout` 负责摆放。不要再把 `clip` 放在内层强制全宽。
4. **不要用 `requiredWidth` 做溢出**：默认居中会把内容整体左移；需要固定宽溢出时用 `wrapContentWidth(Alignment.Start, unbounded = true) + requiredWidth`。
5. **共享动画件**：新面板/进度动画使用 `ui/motion` 下的 `rememberExpandProgress`、`AnimatedPanelBox`、`PanelSpec`、`animatedHorizontalPadding`；不要在各 Screen 复制私有实现。
6. **弹簧动画按需挂载**：`LookaheadScope + animateBounds` 仅在拖拽 `dragActive` 时通过 `boundsFactory` 返回；展开/收起不启用弹簧。可拖拽列表项必须有稳定 `key(...)`。
7. **几何一律用页内坐标**：`PageGeometry` 保存页面根 `LayoutCoordinates`，所有 `onGloballyPositioned` 用 `positionInRoot() - pageGeometry.origin()` 写入页内坐标（项目页 `bounds` 普通 `HashMap`，日历页 viewport/blockRoots/nodeRoots 同）；禁止缓存 `positionInRoot` 绝对坐标或把页面根位置写进 Snapshot state（FLOW 图层平移会改变 root 坐标且触发重组）。`FlowMotion.deferGeometryUpdates` 仅在纯页间平移（无页内布局动画）时为 true 才跳过高频几何回调；`rememberExpandProgress` 等页内布局动画必须 `beginLayout/endLayout`，否则 FLOW 后 bounds 会停在旧布局。
8. **暂存球/面板互斥规则**：表单打开 `hideBall=true`；球悬停放大仅在收起态且 `near=="ball"`；拖拽/表单/展开状态由 `AppState` + 各 Screen 手势入口保护（`allowToggle = dragEntry == null` 等）。

## 4. 性能基线与验证

- release 构建：`assembleRelease`（R8 全量；不要加 `optimization.packageScope`，会触发类不可访问崩溃），`AndroidManifest.xml` 保留 `<profileable android:shell="true"/>` 供 gfxinfo/Perfetto 采样。
- 模拟器 Pixel_8：release 下展开/收起项目页 janky ~3%，日历页解耦后 ~3–5%（debug 会放大 3–4 倍，不能直接作为结论）。
- 单元测试：`app/src/test/.../CalendarModelTest.kt`、`AppStateTest.kt`、`PersistenceTest.kt`、`FlowMotionTest.kt`、`FlowModelTest.kt`；仪器测试：`app/src/androidTest/.../AppRepositoryInstrumentedTest.kt`（Room 内存库往返）、`ShellUiTest.kt`（底栏切换 / 项目盒展开收起）；命令：`./gradlew testDebugUnitTest connectedDebugAndroidTest`。
- 手势/动画回归仍需模拟器实测（screenrecord/截图/uiautomator）。

## 5. 扩展路线

- **FLOW-01 球拖动切页（已实现）**：Shell 双页常驻并排（项目页左/日历页右），`graphicsLayer.translationX` 在图层次读 `FlowController.progress()`；球唯一覆盖层 x=width*progress、gaze 36→-36；`ui/flow/FlowController` 是 FLOW 单一状态源（`FlowPhase.Idle/Dragging/Settling`，统一 tab/flow/dragProgress/navTab/ballExpanded/FlowMotion 配对/落页恢复展开），指针层只采集事件调用它；落页目标由 `FlowModel.resolveTarget`（0.5 阈值 / 600dp/s 轻扫 / 最小 8% 屏宽位移）决定；底栏选中态由 `navTab` 跨 0.5 更新；非当前页 `clearAndSetSemantics {}` 隔离无障碍；展开态横拖与底栏切页都按「收回→落页→重展」处理（`FlowPhase.Settling(reopenExpanded)`）。
- **项目页拖拽（补充）**：拖到 delete/edit/ball/panel 目标时 source 项 `hidden=true`（alpha=0），不在任务列残留淡态占位；`resolvePlacementStart`/块移动落点均以拖影上沿时间计算。
- **日历块拖动（已实现）**：拖到右下番茄球命中区（96dp）高亮球并松手删除；开启系统移除动画时 `Motion.motionTween/motionSpring` 返回 `snap()`，跟手手势不走动画。：长按点锚点存 `moveStartPage/moveGrabOffset`（页面坐标，滚动不变），落点时间按页面坐标与当前 scroll/hourPx 换算；`BlockMoveGhost` 图层阶段读 `moveTotal` 跟手；占位符 Canvas draw 阶段读 `moveTargetStart`；`moveEdgeDir` 边滚持续重算落点；`resolveMoveStart` 取最近不重叠贴边候选。
- **CAL-02 时间轴缩放（已实现）**：时间轴内容完整 24h（00:00–24:00），视口显示 14h(1×)↔5h(2.8×) 由 `hourHeightPx(viewportPx, zoom)` 计算；捏合过程不更新布局缩放/ScrollState，冻结内容树（alpha=0），由 `TimelinePinchPreview` 纯绘制 Canvas 读取 `previewZoom/previewScrollPx` 重绘网格/标签/任务块/现在线，文字使用预测量 `TextLayoutResult` 固定字号、块几何随缩放变化（不触发组合/布局）；松手提交 `zoom/bucketZoom` 与 `pendingZoomScrollPx`，布局与滚动就绪后撤预览；`blockBucket(minutes, zoom)` = minutes×zoom 阈值 30/45/60 在松手时切桶。
- **大列表**：项目页两列改 Lazy，bounds 只跟踪可见项；每帧失效节点数设预算。
- **持久化（已接入 v1）**：Room schema v1 已导出至 `app/schemas/`；`AppRepository` 负责快照事务读写；UI 瞬态（tab/日期）已存 meta；Room 仪器测试已补（`AppRepositoryInstrumentedTest`）；下一步需要数据库迁移策略与真机 Macrobenchmark/Perfetto 基线。
