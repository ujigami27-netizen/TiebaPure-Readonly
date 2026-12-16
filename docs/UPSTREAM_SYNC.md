# 贴吧Peace (TiebaPeace) 上游同步与维护指南

## 架构隔离原则

为了能够持续、低冲突地跟随上游 [`infinityf4p/TiebaPure-Android`](https://github.com/infinityf4p/TiebaPure-Android)，贴吧Peace 严格遵守以下隔离边界：

1. **保留内部 Kotlin 包名**：内部源码包名维持 `dev.infinityf4p.tiebapure`，仅在 `app/build.gradle.kts` 中独立配置 `applicationId = "io.github.ujigami27.tiebapeace"` 与独立应用名 `贴吧Peace`，确保上游新增或修改文件时不会产生大规模路径冲突。
2. **集中隔离 Peace 逻辑**：独立项目身份、GitHub Releases 更新检查器、网络层只读门禁、统一转场动效均集中放置在 `app/src/main/kotlin/dev/infinityf4p/tiebapure/peace/` 下。
3. **双层只读防护**：即使上游未来在 UI 层新增新的发帖/互动入口，`AppContainer.kt` 中的 `ReadOnlyTiebaWriteService` 也会在网络层硬性拦截全部 `TiebaWriteService` 写请求，确保零写请求泄露。

## 同步步骤

```bash
chmod +x scripts/sync-upstream.sh
./scripts/sync-upstream.sh
```

同步完成后重点核验：
- `TiebaWriteService` 是否新增了写接口（若有，在 `ReadOnlyTiebaWriteService` 中同步拦截）。
- UI 层是否新增了 `ACTION_SEND` / `createChooser` 分享入口或新的写按钮。
- 运行 `./gradlew test lintRelease assembleRelease` 与 `TiebaPeaceTest` 全部通过。
