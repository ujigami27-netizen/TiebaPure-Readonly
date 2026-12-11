package dev.infinityf4p.tiebapure

import dev.infinityf4p.tiebapure.feature.settings.SettingsAboutInfo

/**
 * 独立只读 Fork（TiebaPure-Readonly）的集中元数据配置。
 * 将本分支的仓库、检查更新（GitHub Releases）与上游溯源链接集中维护，
 * 既确保应用内更新与源码入口指向当前独立 Fork，也最大化减少同步上游时的合并冲突。
 */
internal object ReadOnlyForkConfig {
    const val REPOSITORY_URL = "https://github.com/ujigami27-netizen/TiebaPure-Readonly"
    const val RELEASES_URL = "$REPOSITORY_URL/releases"
    const val MAINTAINER_NAME = "ujigami27-netizen"
    const val MAINTAINER_URL = "https://github.com/ujigami27-netizen"
    const val UPSTREAM_REPOSITORY_URL = "https://github.com/infinityf4p/TiebaPure-Android"
    const val UPSTREAM_AUTHOR_NAME = "infinityf4p"

    fun aboutInfo(versionName: String): SettingsAboutInfo = SettingsAboutInfo(
        versionName = versionName,
        projectUrl = REPOSITORY_URL,
        authorUrl = MAINTAINER_URL,
        releasesUrl = RELEASES_URL,
        authorName = MAINTAINER_NAME,
        upstreamProjectUrl = UPSTREAM_REPOSITORY_URL,
        upstreamAuthorName = UPSTREAM_AUTHOR_NAME,
    )
}
