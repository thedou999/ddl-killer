# Proposal

## Why

Penpot 设计定稿之后，Compose Android 垂直切片已从内存原型推进到可用的 v1：完成项目/验收/任务/日历/暂存区核心闭环、Room 持久化、双页 FLOW 状态机、24 小时时间轴与捏合缩放、完整拖拽/占位/删除/拉伸交互、动效与无障碍/减弱动效第一轮，并建立单元测试与仪器测试。

此前 OpenSpec 仅记录 Penpot 设计与交互合同（`penpot-ui-finalization`、`penpot-interaction-finalization`），尚未把 v1 实现内容与验证结果固化。本 change 承接截至 `v1.0` 标签（提交 `8583662`）的全部实现进度，作为 v1 完成的 OpenSpec 变更记录；不新增代码改动。

## What Changes

- 记录 Compose 垂直切片的 v1 实现：主题 token、单日 24h 时间轴与日期条、项目页混排/展开盒、新建/编辑表单、暂存番茄球与融合面板、拖动锚点/占位符/碰撞吸附/自动滚动、拖到番茄删除、块长按预选拉伸。
- 记录架构与状态管理：`AppState` 领域快照、`AppViewModel` + Room 持久化（含 UI prefs meta 与 `flushNow`）、`FlowController` FLOW 状态机、`FlowModel` 纯决策、`PageGeometry` 页内坐标、`FlowMotion` 几何刷新门控、`Motion.motionTween/motionSpring` reduce motion。
- 记录 24 小时时间轴与缩放：内容 00:00–24:00、视口 14h(1×)↔5h(2.8×)、连续捏合 + 纯绘制预览 Canvas + 松手一次布局/升桶、按拖影上沿对齐落点占位符。
- 记录可访问性与测试：番茄球/FAB/日期格/底栏语义、`testDebugUnitTest`、`connectedDebugAndroidTest`、`assembleRelease` 通过情况。
- 同步 `docs/spec-v1.md`、`docs/ui-interaction-spec.md`、`docs/architecture.md`、`docs/todo.md` 中已落盘的 v1 决策与实现说明。

## Capabilities

### New Capabilities

- 无。OpenSpec 的 `specs/` 目录当前为空，产品需求/行为事实源仍是 `docs/spec-v1.md`；本 change 以 `skip_specs: true` 仅固化为 v1 实施变更记录。

### Modified Capabilities

- 无。不产生 OpenSpec capability delta；`docs/spec-v1.md` 的修订已直接在仓库文档中完成。

## Impact

- 新增 `openspec/changes/compose-v1-vertical-slice/`（proposal / design / tasks）。
- 不修改 Android 源码、构建配置或数据库 schema；仅记录已完成实现与验证事实。
- v1 标签：本地 annotated tag `v1.0` 指向 `8583662`；`main` / `perf-tuning` / `test/p1-calendar` 同提交。
