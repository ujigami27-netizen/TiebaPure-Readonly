# 贴吧Peace（TiebaPeace）

**贴吧Peace**（`ujigami27-netizen/TiebaPure-Readonly`）是基于开源项目 [infinityf4p/TiebaPure-Android](https://github.com/infinityf4p/TiebaPure-Android)（GPL-3.0-only）独立维护的**纯净、克制、专注阅读的第三方百度贴吧客户端**。

> 为保证上游自动跟随同步零冲突，原版 [README.md](README.md) 保持上游原样，贴吧Peace 的独立特性、视觉体系与自动发布说明统一维护在本文件中。

## 核心特点

- **独立身份与共存**：应用名 **贴吧Peace**，独立包名 `io.github.ujigami27.tiebapeace`，拥有独立正式发布签名与经典百度贴吧「贴」字矢量图标（禁用系统 Material You 动态取色，保留纯正经典贴吧蓝白浅色与深炭蓝深色自动切换），可与原版 TiebaPure 完全共存。
- **经典贴吧蓝统一视觉体系**：桌面图标、Android 12+ 启动画面（飞出图标）、关于页品牌标识与应用内静态 Material 3 主题全链路统一为经典贴吧蓝（全程禁用动态取色），浅色净白微灰纸底与深色沉稳炭蓝墨底自然衔接，搭配统一圆角图标胶囊与发丝分隔线。
- **网络层 + 服务层 + 界面层三重可逆只读护栏**：
  - 默认纯只读启动：网络层 `ReadOnlyNetworkInterceptor` 置于 `StrictRedirectInterceptor` 之后，同时校验原始路径、规范化路径与解码分段，并拦截一切写入传输标记（`WriteDispatchTracker`）与 3xx 重定向写入目标；服务层 `SwitchableTiebaWriteService` 默认走 `ReadOnlyTiebaWriteService`；界面层通过带默认值的只读参数隐藏写入入口，冷启动不扫描草稿、不自动签到。
  - **可逆短期恢复正常交互**：可在「我的 → 设置 → 只读保护」底部经二次确认临时解除只读 15 分钟（纯内存状态、绝不落盘，实时倒计时，到期自动锁回、随时一键恢复、重启应用 100% 自动回到纯只读）；解锁期间 100% 复用上游原版经过验证的发帖/回帖/点赞/关注/收藏/签到/编辑资料实现与风控确认机制。
- **精品阅读体验增强**：
  - **长贴跳页**：顶部 `当前页/总页数` 按钮支持输入页码（含越界实时提示）及「首页 / 上一页 / 下一页 / 末页」快捷跳转，支持防旋转重复回顶、触底防竞态、服务端异常零页码兜底与删楼收缩防死循环。
  - **高性能正则屏蔽**：支持 `/正则/` 关键词（保留大小写以支持 `\D`/`\S`/`\W`），单类屏蔽上限 1000 条，通过 `SharedBlocklistSnapshotCache` 后台 IO 预编译正则，并对病态回溯正则提供 `StackOverflowError` 防护。
  - **大容量本地记录**：浏览历史与阅读位置恢复上限 2000 条，历史过滤在后台 `Dispatchers.Default` 异步执行不阻塞主线程。
- **独立更新链路**：应用内「我的 → 关于 贴吧Peace → 检查更新」直连本仓库 [GitHub Releases](https://github.com/ujigami27-netizen/TiebaPure-Readonly/releases)。

## 自动跟随上游与自动发布

1. **自动同步上游（`.github/workflows/sync-upstream.yml`）**：
   - 每日北京时间 10:00（UTC 02:00）定时检测上游 `main` 与新版本 `v*` tags，亦支持手动触发。
   - **无冲突且全量验证（`test` + `lintRelease` + `assembleRelease` + R8 + 开源许可证校验）通过**：自动合入 `main` 并同步上游 tags，随即通过 `workflow_call` 无缝联动触发正式 APK 构建与 GitHub Release 发布。
   - **存在测试/Lint 失败或手动审核模式**：幂等推送到 `sync/upstream` 分支并维护唯一一个 PR，绝不污染 `main`。
   - **存在合并冲突，或上游改动了 `.github/workflows/`**：自动创建或更新带 `upstream-conflict` 标签的唯一 Issue，列出精确文件清单、上游提交日志与本地同步命令。
2. **自动构建与发布（`.github/workflows/build-readonly-apk.yml`）**：
   - 每次推送 `main`、手动触发或由上游同步流触发，自动执行全量单测、`lintRelease`、`assembleRelease`、R8 `seeds.txt` 检查、4 份开源许可证资产校验与 `apksigner verify`，发布 `TiebaPeace-release.apk` 与 `TiebaPeace-SHA256SUMS.txt` 至 GitHub Releases。

## 固定覆盖安装签名配置

在仓库 `Settings → Secrets and variables → Actions` 配置以下 4 个 Secrets 后，GitHub Releases 每次自动发布的 APK 均使用固定正式证书签名，支持直接覆盖升级：

- `TIEBAPURE_ANDROID_KEYSTORE_BASE64`
- `TIEBAPURE_ANDROID_STORE_PASSWORD`
- `TIEBAPURE_ANDROID_KEY_ALIAS`
- `TIEBAPURE_ANDROID_KEY_PASSWORD`

> **旧版包名迁移提示**：如果你此前安装过早期 `dev.infinityf4p.tiebapure.readonly`（TiebaPure ReadOnly）测试包，本次更名为 `io.github.ujigami27.tiebapeace`（贴吧Peace）后属于独立新包名，无法直接覆盖安装旧包（会并存为两个应用，确认数据无误后再卸载旧包即可）；此后所有贴吧Peace 版本在配置上述 4 个 Secrets 后均可直接覆盖升级。
