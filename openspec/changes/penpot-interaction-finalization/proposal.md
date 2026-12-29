# Proposal

## Why

自 `penpot-ui-finalization` 完成以来，Penpot 设计继续推进：暂存展开融合框、项目页拖拽全套、日历放置与块预选拉伸、球脸、foundations 两轮整理、63 个组件全状态，以及 `docs/ui-interaction-spec.md` 成文。暂存语义也已由「引用」改为「移动」。这些进展尚未固化为 OpenSpec 记录，且 `docs/spec-v1.md` 存在若干已定漂移需同步。本 change 承接上次进度，记录截至目前的全部设计终版结果，并完成已定决策的 spec 同步（未定项保留待定）。

## What Changes

- 记录新增定稿板：PRJ-02~08（新建/编辑表单、拖动三态）、PRJ-09 展开暂存融合框、PRJ-10/11 拖入收起球、PRJ-12/13/14 展开框拖入/拖出/框内收纳、CAL-05 日历展开框、CAL-04 日历拖入放置、CAL-06 块长按预选拉伸；连同原 CAL-01~03、FLOW-01、PRJ-01 共 21 张定稿板。
- 记录拖拽与放置终版规则：拿起即放大 1.05、目标吸附放大（删除/编辑 1.05、球 1.15、目标盒 1.03）、无光晕/阴影/高亮框、插入只让位不画 ghost、源位完全拖出后补位、全部项目页拖动态右上删除键；日历放置不压缩靠边缘滚动、仅左上+右下圆角弧线预览、<7h 跨度 5 分钟吸附、顶部对齐、默认块高、不重叠紧贴跳位、取消只认球、分钟提示小字贴竖线且整点隐藏；块长按先动拖动、先静止预选拉伸。
- 记录球脸静态版（黑胶囊眼+微笑弧、日历看左上/项目看右上/中央正对前方）与 foundations 两轮整理结果：token 共 129（70/29/30），新增危险红、scrim、18/20 字号；遮罩绑 token 重置 fillOpacity 的实测教训（改用形状级 opacity）。
- 记录组件终态：63 个组件母版全部建齐（含每个互动单元的全部状态，见 ui-interaction-spec 第 3 节），控件区整体移至主行上方；展开态日历块贴竖线。
- **BREAKING（设计语义）**：暂存由引用改为移动——拖入后源卡从项目页消失，拖回按插入位重现；拖入日历落位成块后暂存项去向未定，本 change 仅登记待定，不预设。
- 记录 `docs/ui-interaction-spec.md` 为 UI 与交互合同（全局规则 / 组件状态矩阵 / 逐页面状态 / 跨页流程 / 边界汇总）。
- 同步 `docs/spec-v1.md` 已定漂移项：R-C4 与概念图、D-18、术语改为移动语义；R-C14 删除已废弃的位置提醒点；R-P9/R-P10 改为拖拽删除、编辑表单取消代删除（撤销暂缓）；R-P7 补项目颜色选择；O-18 更新为现行放置规则指针。未定项（暂存落位去向等）保留在 O-18/待定清单。
- 本 change 不写 Compose 代码，不改变 App 行为；撤销、长按菜单、块完成态按用户定暂缓。

## Capabilities

### New Capabilities

- 无。本 change 为设计进度记录与文档同步，不新增能力规格。

### Modified Capabilities

- 无。`.openspec.yaml` 设置 `skip_specs: true`；产品行为的事实源为 `docs/spec-v1.md`，其条目修订直接落盘，不产生 openspec delta。

## Impact

- 新增 `openspec/changes/penpot-interaction-finalization/` 下的文档 artifact（proposal、design、tasks）。
- 修订 `docs/spec-v1.md` 的已定漂移条目与术语，更新 `docs/todo.md` 第 1 项状态（关键状态板已补齐，菜单/撤销暂缓注明）。
- 不修改 Android 代码、构建配置；不修改 Penpot 文件（本 change 只记录已完成的板面与组件结果，验证以板面/组件库读回为准）。
