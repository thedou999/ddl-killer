# Tasks

## 1. 工程、主题与基础 Shell

- [x] 1.1 建立 Compose 工程垂直切片：`MainActivity` / `DouTodoShell`、双页常驻（日历左/项目右）、底栏日历/项目、番茄球唯一覆盖层；验证：`assembleDebug` 成功
- [x] 1.2 按 token 实现主题与组件：`ui/theme/Color.kt Type.kt Motion.kt Theme.kt`、`ui/components/Components.kt`（TaskCard/ProjectBox/CalBlock/ColorDots/表单输入等）；验证：单测与 UI 编译通过
- [x] 1.3 接入 Room schema v1（9 表）+ `AppState` 快照提交 + `AppViewModel` 首启 seed/conflated channel 持久化 + `UiPrefs` meta 持久化 + `onStop flushNow`；验证：`PersistenceTest`、`AppRepositoryInstrumentedTest`、模拟器 force-stop 重启保持数据/tab

## 2. 项目页与日历页核心交互

- [x] 2.1 项目页混排两列、项目盒收起/展开、进度条、任务卡与创建/编辑任务/项目表单（时长滚轮、归属 chips、7 色、验收行）；验证：仪器测试展开收起与模拟器实测
- [x] 2.2 项目页容器级拖拽：锚点 ghost（TransformOrigin 抓取点）、实时让位/收纳/暂存、删除/编辑落点、隐藏动作目标源占位；验证：模拟器拖拽 + `ShellUiTest`
- [x] 2.3 暂存番茄球/展开面板：角落缩放展开、点按展开/横拖切页、展开态收回→落页→重展（底栏一致）、暂存框内拖动接入项目页系统；验证：模拟器与仪器测试
- [x] 2.4 日历页单日 24h 时间轴、日期条（周日起始/翻周/任务点）、月份标题与今天胶囊、现在线置顶、块四时长桶样式与 6 块示例；验证：`CalendarModelTest` 与模拟器
- [x] 2.5 暂存任务拖入日历：15 分钟吸附、碰撞让位、上下边缘自动滚动、双圆角弧占位符与分钟提示、松手落块且源任务仍暂存；验证：模拟器/junit
- [x] 2.6 日历已有块交互：长按预选/拖动/拉伸（TL/BR 手柄、15 分钟粒度、贴边不重叠）、拖动锚点跟手、上沿对齐占位符、拖块到番茄球删除、静态长按选预选；验证：模拟器实测 + `CalendarModelTest`
- [x] 2.7 放置不变量收口：`resolvePlacementStart`/`findPlacementStart`/`resolveMoveStart` 统一 15 分钟吸附与不重叠，`AppState.placeBlock` 兜底拒绝重叠；验证：`CalendarModelTest` 与 `AppStateTest`

## 3. 时间轴缩放与动效

- [x] 3.1 平滑捏合缩放：内容 24h、视口 14h↔5h、`blockBucket(minutes, zoom)` 升桶、`hourHeightPx/pinchScrollTargetPx` 纯函数；验证：`CalendarModelTest` + `ShellUiTest.pinchZoom_smoothlyZoomsTimelineAndUpgradesBucket`
- [x] 3.2 缩放性能架构：捏合期间冻结内容树，`TimelinePinchPreview` 纯 Canvas 重绘、文字预测量不缩放，松手一次提交 zoom/bucketZoom/pendingScroll；验证：预览测试 + 模拟器
- [x] 3.3 表单/动效 Phase 0：sheet 进出、scrim、页签滑块、色环、验收行颜色、保存按压；共享 `rememberExpandProgress/AnimatedPanelBox/PanelSpec/animatedHorizontalPadding`；验证：模拟器抽帧/构建
- [x] 3.4 Reduce motion：系统动画关闭时装饰 tween/spring 自动 snap；验证：构建通过、代码接入全部动画调用点

## 4. 状态机、性能与架构收口

- [x] 4.1 `FlowModel` + `FlowController`：FLOW 纯决策、状态机统一 tab/进度/拖拽/nav/展开恢复/FlowMotion 配对；验证：`FlowModelTest`、`FlowControllerTest`
- [x] 4.2 `FlowMotion`/`PageGeometry`：页内坐标、纯平移跳过几何回调、并发布局动画（beginLayout/endLayout）不丢 bounds；验证：`FlowMotionTest` 与回归拖拽
- [x] 4.3 拖拽/缩放性能问题定位与修复：拖影锚点、占位 Canvas、缩放预览、`FlowController` 取消安全、系统手势/点击回归；验证：模拟器脚本
- [x] 4.4 Accessibility 第一轮：番茄球/FAB/日期格/底栏/删除编辑键语义与内容描述；非当前页语义隔离；验证：`ShellUiTest.accessibility_coreControlsHaveDescriptions`

## 5. 文档与验证

- [x] 5.1 同步 `docs/spec-v1.md`（24h 时间轴/14–5h/升桶/块交互/项目页拖拽等）、`docs/ui-interaction-spec.md`、`docs/architecture.md`、`docs/todo.md`；验证：文档读回一致
- [x] 5.2 单元测试与仪器测试：`./gradlew testDebugUnitTest connectedDebugAndroidTest`（9 项仪器测试）全绿；`assembleDebug` 与 `assembleRelease` 通过；验证：命令输出
- [x] 5.3 保存 v1 里程碑：Git 提交 `8583662`、三个分支同步、annotated tag `v1.0`；验证：`git status` 干净、分支/tag 指向一致

## Deferred / Follow-up

- 真机 Macrobenchmark/Perfetto；设置页、深色模式、空状态、任务归档/项目验收收束/证据回看；Room schema 迁移测试；更深层项目页/日历拖拽 reducer 化。详见 `docs/todo.md`。
