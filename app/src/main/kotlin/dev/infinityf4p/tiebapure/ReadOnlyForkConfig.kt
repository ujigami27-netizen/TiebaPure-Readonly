package dev.infinityf4p.tiebapure

import dev.infinityf4p.tiebapure.feature.settings.SettingsAboutInfo

/**
 * 独立只读分支「贴吧Peace」（TiebaPure-Readonly）的集中元数据配置。
 * 统一维护应用名称、独立仓库、GitHub Releases 更新入口与上游 GPL-3.0 溯源信息，
 * 同时最大限度减少自动跟随上游时的合并冲突面。
 */
internal object ReadOnlyForkConfig {
    const val APP_NAME = "贴吧Peace"
    const val APPLICATION_ID = "io.github.ujigami27.tiebapeace"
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
        appName = APP_NAME,
    )
}
