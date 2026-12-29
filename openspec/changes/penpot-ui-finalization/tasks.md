# Tasks

## 1. 进度文档

- [x] 1.1 完成 `proposal.md`：写明为什么固化进度、变更范围、能力划分（无新增/修改能力，`skip_specs: true`）与影响；验证方式：文件存在且包含 Why、What Changes、Capabilities、Impact 四节
- [x] 1.2 完成 `design.md`：记录 D1–D9 决策（spec 与定稿双向对齐、文件组织、token、时长桶、时间轴与升桶、日期条、项目页混排、暂存球）；验证方式：文件存在且决策与 Penpot 定稿 board（CAL-01/CAL-02/CAL-03/FLOW-01/PRJ-01）逐项核对一致
- [x] 1.3 完成本 `tasks.md` 并确认未完成项只指向 `docs/todo.md`（状态板、实例化、Compose 切片均不在本 change 内）；验证方式：`openspec status` 显示 tasks 为 done

## 2. 验证

- [x] 2.1 运行 `openspec validate penpot-ui-finalization`，验证零错误（纯文档、`skip_specs` 生效、无代码改动）

## Workflow follow-up

- 审阅通过后归档本 change（`openspec archive penpot-ui-finalization`），同步结果仅为文档记录，不产生能力规格 delta。
- `docs/todo.md` 中的第 1、2、4 项在后续另行推进，不在本 change 内完成。
