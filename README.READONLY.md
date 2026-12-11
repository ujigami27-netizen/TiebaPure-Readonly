# TiebaPure ReadOnly（独立只读 Fork）

本仓库（`ujigami27-netizen/TiebaPure-Readonly`）是基于上游 [infinityf4p/TiebaPure-Android](https://github.com/infinityf4p/TiebaPure-Android)（GPL-3.0-only）维护的**独立纯只读分支**，在保留低侵入结构、支持自动跟随上游更新的前提下，提供完整只读安全护栏与阅读增强。

> 为最大限度避免同步上游时发生文档合并冲突，原版 [README.md](README.md) 保持上游原样，本分支的所有独立说明均维护在本文件中。

## 独立 Fork 特性与差异

- **独立包名与共存**：`applicationId` 为 `dev.infinityf4p.tiebapure.readonly`，应用名为 `TiebaPure ReadOnly`，可与原版 `TiebaPure` 同时安装、数据完全隔离。
- **独立更新与项目入口**：应用内「我的 → 关于 TiebaPure ReadOnly」中的「检查更新」与「查看源代码」直连本仓库及本仓库 [GitHub Releases](https://github.com/ujigami27-netizen/TiebaPure-Readonly/releases)，同时按 GPL-3.0 规范保留上游项目与原作者溯源。
- **网络层 + 服务层 + 界面层三重只读护栏**：
  - 网络层 `ReadOnlyNetworkInterceptor` 固定位于 `StrictRedirectInterceptor` 之后，同时校验原始路径、规范化路径与解码后路径分段，并拦截所有携带 `WriteDispatchTracker` 的写入传输与重定向写路径。
  - 服务层注入 `ReadOnlyTiebaWriteService`，禁用所有写接口与后台自动签到、冷启动草稿扫描。
  - 界面层通过带默认值的只读参数隐藏发帖、回帖、点赞、关注、删帖、编辑资料、云端收藏与签到开关，不破坏原版函数签名与单元测试。
- **阅读体验增强**：
  - 长贴快捷跳页：帖子顶部显示 `当前页/总页数`，支持弹窗输入页码及「首页 / 上一页 / 下一页 / 末页」快捷跳转，含防旋转重复回顶、触底防竞态与失败即时重试。
  - 增强屏蔽系统：关键词支持 `/正则/` 语法（保留正则大小写以支持 `\D`/`\S`/`\W`），单类屏蔽上限提升至 1000 条，并通过进程级 `SharedBlocklistSnapshotCache` 消除重复查库与正则重编译。
  - 本机记录扩容：浏览历史与阅读位置恢复上限均提升至 2000 条。

## 自动跟随上游与自动发布机制

1. **自动同步上游（`.github/workflows/sync-upstream.yml`）**：
   - 每日北京时间 10:00（UTC 02:00）定时检测 `infinityf4p/TiebaPure-Android` 的 `main` 分支与新版本 tags，也支持随时在 GitHub Actions 中手动触发。
   - **无冲突且测试/Lint 全部通过**：自动合并并推送到 `main`（同步上游新 tags），并直接衔接调用 `build-readonly-apk.yml` 完成签名打包与 GitHub Release 自动发布。
   - **无冲突但校验未通过（或手动关闭自动合并）**：推送到固定分支 `sync/upstream` 并创建/更新唯一一个 PR，绝不污染 `main`。
   - **存在合并冲突**：自动创建/更新带 `upstream-conflict` 标签的唯一 Issue，列出精确冲突文件、上游提交列表与本地一键解决命令。
2. **自动构建与发布（`.github/workflows/build-readonly-apk.yml`）**：
   - 每次推送 `main`、手动触发或由上游同步流联动触发时，自动执行全量单元测试、`lintRelease`、`assembleRelease`、R8 `seeds.txt` 检查、4 份开源许可证资产校验与 `apksigner verify`。
   - 自动将签名版 `TiebaPure-ReadOnly-release.apk` 与 `TiebaPure-ReadOnly-SHA256SUMS.txt` 发布至本仓库 GitHub Releases，并标记为 `Latest`。

## 固定覆盖安装签名配置（强烈建议）

为了保证后续每次 GitHub Releases 发布的新包都可以**直接覆盖安装**手机上的旧包（保留本机历史、离线帖与屏蔽词），请在仓库 `Settings → Secrets and variables → Actions` 中配置以下 4 个 Secrets：

- `TIEBAPURE_ANDROID_KEYSTORE_BASE64`：keystore 文件的 Base64 编码
- `TIEBAPURE_ANDROID_STORE_PASSWORD`：keystore 密码
- `TIEBAPURE_ANDROID_KEY_ALIAS`：签名密钥别名
- `TIEBAPURE_ANDROID_KEY_PASSWORD`：签名密钥密码

未配置时工作流会回退生成临时证书签名并在 Release Notes 中醒目提示。
