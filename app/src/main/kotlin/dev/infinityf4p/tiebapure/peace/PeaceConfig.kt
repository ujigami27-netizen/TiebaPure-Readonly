package dev.infinityf4p.tiebapure.peace

/**
 * Single source of truth for the independent TiebaPeace (贴吧Peace) fork.
 * Keeping all fork-specific identity and update endpoints isolated here
 * minimizes merge conflicts when syncing upstream commits from TiebaPure-Android.
 */
object PeaceConfig {
    const val APP_NAME = "贴吧Peace"
    const val APPLICATION_ID = "io.github.ujigami27.tiebapeace"
    const val REPO_OWNER = "ujigami27-netizen"
    const val REPO_NAME = "TiebaPure-Readonly"
    const val PROJECT_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    const val RELEASES_URL = "$PROJECT_URL/releases"
    const val RELEASES_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val UPSTREAM_NAME = "TiebaPure-Android"
    const val UPSTREAM_AUTHOR = "infinityf4p"
    const val UPSTREAM_URL = "https://github.com/infinityf4p/TiebaPure-Android"
    const val UPSTREAM_AUTHOR_URL = "https://github.com/infinityf4p"
    const val LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"
    const val PROTOBUF_LICENSE_URL = "https://github.com/protocolbuffers/protobuf/blob/main/LICENSE"
    const val DEEP_LINK_SCHEME = "tiebapeace"
    const val IMAGE_DIRECTORY = "Pictures/TiebaPeace"
    const val IMAGE_FILE_PREFIX = "TiebaPeace-"
    const val BACKUP_FILE_PREFIX = "TiebaPeace-"
    const val BACKUP_FILE_EXTENSION = "tiebapeacebackup"
    const val STRICT_READ_ONLY = true
}
