package dev.infinityf4p.tiebapure

import dev.infinityf4p.tiebapure.core.data.BlocklistEntity
import dev.infinityf4p.tiebapure.core.model.BlocklistEntry
import dev.infinityf4p.tiebapure.core.model.BlocklistEntryKind
import dev.infinityf4p.tiebapure.core.model.TiebaBlocklistSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * 在应用生命周期内缓存已构建的 [TiebaBlocklistSnapshot]，仅在屏蔽表变更时重建，
 * 避免每次页面请求重复查询数据库并重编译全部正则表达式。
 */
class SharedBlocklistSnapshotCache(
    blocklistEntities: Flow<List<BlocklistEntity>>,
    scope: CoroutineScope,
) {
    private val state: StateFlow<TiebaBlocklistSnapshot?> = blocklistEntities
        .map { entities -> entities.toBlocklistSnapshot().warmUp() }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    val snapshots: Flow<TiebaBlocklistSnapshot> = state.filterNotNull()

    suspend fun current(): TiebaBlocklistSnapshot = state.value ?: snapshots.first()
}

internal fun List<BlocklistEntity>.toBlocklistSnapshot(): TiebaBlocklistSnapshot =
    TiebaBlocklistSnapshot.from(mapNotNull(BlocklistEntity::toBlocklistEntry))

private fun BlocklistEntity.toBlocklistEntry(): BlocklistEntry? {
    val entryKind = BlocklistEntryKind.entries.firstOrNull { it.name == kind } ?: return null
    return BlocklistEntry(entryKind, value, numericId)
}
