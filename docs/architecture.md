# DouTodo 当前架构（Compse 垂直切片）

> 状态：内存数据版，架构在 `perf-tuning` 分支上整理。产品规格见 `docs/spec-v1.md`，动效规格见 `docs/motion-spec.md`。

## 1. 分层

```
MainActivity / Shell          页面状态提升（CalendarIx、滚动位置）、底栏、唯一 TomatoBall 覆盖层
        │
        ├── CalendarScreen    日期条 + Timeline + 块手势 + 暂存面板
        └── ProjectsScreen    两列混排 + 容器级拖拽状态机 + 表单 + 暂存融合面板
        │
ui/ball/Ball.kt               StagingContent：两页共用的暂存区内容（任务卡/迷你项目盒）
ui/components/Components.kt   展示组件：TaskCard、ProjectBox、CalBlock、ColorDots、输入等
ui/motion/AnimatedPrimitives  动画契约：rememberExpandProgress、AnimatedPanelBox、
                              PanelSpec、animatedHorizontalPadding（布局阶段读进度）
ui/theme/                     Color / Type / Motion / Theme token
data/Model.kt                 不可变数据模型
ui/AppState.kt                单例可观察状态 + 领域操作 + fakeState
```

## 2. 状态归属

- **领域数据**（`projects/tasks/blocks/staged/expandedProjects` + 排序 `leftKeys/rightKeys/taskOrder`）与**跨屏 UI 状态**（`tab/selectedDate/ballExpanded/hideBall/ballHover/placingTaskId`）在 `AppState`；后续换 Room 时只替换这一层的数据来源/写入，UI 仍依赖同一组查询方法。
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
7. **bounds 只读回调**：拖拽命中 `bounds` 用普通 `HashMap`（不参与组合、无 Snapshot 通知），每帧由 `onGloballyPositioned` 更新以保证收起/展开后的命中正确，不要在动画期间跳过导致终态坐标过期。
8. **暂存球/面板互斥规则**：表单打开 `hideBall=true`；球悬停放大仅在收起态且 `near=="ball"`；拖拽/表单/展开状态由 `AppState` + 各 Screen 手势入口保护（`allowToggle = dragEntry == null` 等）。

## 4. 性能基线与验证

- release 构建：`assembleRelease`（R8 全量；不要加 `optimization.packageScope`，会触发类不可访问崩溃），`AndroidManifest.xml` 保留 `<profileable android:shell="true"/>` 供 gfxinfo/Perfetto 采样。
- 模拟器 Pixel_8：release 下展开/收起项目页 janky ~3%，日历页解耦后 ~3–5%（debug 会放大 3–4 倍，不能直接作为结论）。
- 单元测试：`app/src/test/.../CalendarModelTest.kt`（吸附/碰撞/让位算法、14h 窗口常量、周日映射）、`AppStateTest.kt`（项目内排序、暂存移动语义、`placeBlock` 独立性、时长下限）。
- 手势/动画回归仍需模拟器实测（screenrecord/截图/uiautomator）。

## 5. 扩展路线

- **FLOW-01 球拖动切页（已实现）**：Shell 双页常驻并排（项目页左/日历页右），`graphicsLayer.translationX` 在图层次读 `flow`/`dragProgress`；球唯一覆盖层 x=width*progress、gaze 36→-36；松手按 UP 坐标阈值 0.5 切页或回弹；切页保留两页状态。后续可把手势互斥规则进一步收敛到 Flow 状态机。
- **CAL-02 时间轴缩放**：缩放只改时间轴几何参数，不改 Timeline 外层；升桶渲染已抽离在 `CalBlockView`，按缩放后的块高映射桶。
- **大列表**：项目页两列改 Lazy，bounds 只跟踪可见项；每帧失效节点数设预算。
- **持久化**：在 `AppState` 背后接 Room/Repository，状态 API 保持不变。
