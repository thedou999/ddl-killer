# Tasks

## 1. 进度核验（Penpot 读回）

- [x] 1.1 核验 21 张定稿板存在且命名/位置与 design D2 一致（CAL-01~06、FLOW-01、PRJ-01~14）；验证方式：Penpot 页面板清单读回逐项命中
- [x] 1.2 核验组件与 token 终态：63 个组件母版、129 个 token（70/29/30）且全部激活、无未解析引用；验证方式：组件库与 tokenOverview 读回计数一致

## 2. spec-v1 已定漂移同步

- [x] 2.1 R-C4、§5 概念图、D-18、术语「引用」改为移动语义：拖入暂存后源项消失、完全拖出源位后下方补位、拖回按插入位重现；日历落位后暂存项去向标待定并指向 O-18；验证方式：grep「不剪切源任务」无残留（仅历史说明除外）
- [x] 2.2 R-C14 删除位置提醒点后半句（CAL-02 已无此点）；验证方式：grep「位置提醒点」无残留（历史说明除外）
- [x] 2.3 R-P9/R-P10 删除撤销承诺与「编辑表单内也提供删除入口」，改为拖拽删除键删除、编辑表单以取消收尾（撤销暂缓）；验证方式：grep「可撤销/编辑表单内也提供删除」无残留
- [x] 2.4 R-P7 补项目新建/编辑的颜色选择；O-18 更新为现行放置/拉伸规则指针（不压缩、弧线预览、粒度分档、紧贴跳位、取消只认球、分钟提示规则）；新增决策 D-22（暂存移动语义）、D-23（日历放置不压缩与预选拉伸）；验证方式：读回四处条目且 D 编号连续无冲突
- [x] 2.5 更新 `docs/todo.md` 第 1 项为已完成（长按菜单、撤销注明暂缓；拖拽放置态已由 CAL-04/05/06 落盘）；验证方式：读回 todo 第 1 项状态与条目勾选

## 3. 验证

- [x] 3.1 运行 `openspec validate penpot-interaction-finalization`，验证零错误（`skip_specs` 生效、无代码改动）
- [x] 3.2 运行 `openspec status --change penpot-interaction-finalization --json`，验证全部任务完成后状态为 complete

## Workflow follow-up

- 审阅通过后归档本 change（`openspec archive penpot-interaction-finalization`），同步结果仅为文档记录，不产生能力规格 delta。
- 暂存落位去向（A/B/C）由用户定后另行修订 R-C4 与 ui-interaction-spec 第 2.5/4 章；Compose 切片在 `docs/todo.md` 第 4 项另行推进。
