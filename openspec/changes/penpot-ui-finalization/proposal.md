# Proposal

## Why

Penpot 设计已推进到定稿阶段（token、组件母版、日历三态、项目页与暂存球），但仓库里的 `docs/spec-v1.md` 需要随定稿变化保持对齐，且缺少一份对齐后的进度记录。本 change 把当前设计进度固化为文档，以 spec（产品依据）与定稿（设计实现）双向对齐为准，供后续阅读与实现使用。

## What Changes

- 记录 Penpot 文件的正规组织与 board 命名：`00_说明`、`01_Foundations`、`03_Screens · 定稿`（CAL-01 日历页 → CAL-02 放大时间轴 → CAL-03 选中未来空日 → FLOW-01 跨页中央态 → PRJ-01 项目页）、`99_探索归档`。
- 记录 token 与组件母版清单：primitives / modes/light / semantic 三层 token，以及 DateStrip、TaskCard、ProjectBoxCollapsed/Expanded、CalendarBlock 各时长桶、BottomNav 双态、BigBall 三态母版。
- 记录时间块时长桶规则：每小时高、15/30/45 分钟与 1 小时以上各自的字体、时间行有无、顶部留白和贴合关系；放大时按块高升桶的字体切换规则。
- 记录日历与项目页的定稿状态：日期条（周日起始、任务点）、时间轴窗口、当前时间线、选中未来/过去的相对天数、项目混排与展开、设置与加号按钮样式、暂存球底栏铆钉几何。
- 明确未完成项继续记在 `docs/todo.md`（关键状态板、组件实例化与原型连线、后续 Compose 切片）。本 change 不写代码，不改变 App 行为。

## Capabilities

### New Capabilities

- 无。本 change 为纯文档进度记录，不新增能力规格。

### Modified Capabilities

- 无。`.openspec.yaml` 设置 `skip_specs: true`；后续真正实现时再按定稿另立能力规格。

## Impact

- 仅新增 `openspec/changes/penpot-ui-finalization/` 下的文档 artifact（proposal、design、tasks）。
- 不修改 Android 代码、构建配置或 Penpot 文件；`docs/spec-v1.md` 已按定稿变化对齐修订（见其头部状态说明），`docs/todo.md` 记录未完成项。
