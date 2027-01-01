# ddl-killer

一个把模糊、跨天的意图变成今天日历上具体时间块的 Android 待办应用（Jetpack Compose）。

## 功能

- **项目 + 验收标准**：用一条主线表达想做的事，明确做到什么程度算完成
- **时间块排程**：把任务排进具体时间段，而不是一长串没有时间的待办
- **日期条翻周 + 单日时间轴**：看清当天时间被什么占满
- **本地离线**：单人使用，数据保存在本地，不依赖任何服务

## 技术栈

- Kotlin / Jetpack Compose / Material 3
- Gradle（Kotlin DSL）

## 构建

```bash
./gradlew assembleDebug
```

## 文档

- [需求规格 v1](docs/spec-v1.md)
- [架构说明](docs/architecture.md)
- [交互规格](docs/ui-interaction-spec.md)
- [动效规格](docs/motion-spec.md)

## 许可证

[GPL-3.0](LICENSE)
