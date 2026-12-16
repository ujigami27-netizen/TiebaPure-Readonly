package dev.infinityf4p.tiebapure.peace

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.infinityf4p.tiebapure.core.designsystem.ReaderSectionHeader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun PeaceModeScreen(
    controller: PeacePolicyController,
    modifier: Modifier = Modifier,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showsCooldownDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.peaceModeEnabled, state.temporaryUnlockExpiresAtMillis) {
        if (!state.peaceModeEnabled && state.temporaryUnlockExpiresAtMillis != null) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                controller.enforceAutoRevertIfExpired()
                delay(1000L)
            }
        }
    }

    val remainingMillis = state.remainingUnlockMillis(nowMillis)
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item {
            ReaderSectionHeader(
                title = "平和模式状态",
                trailing = if (state.peaceModeEnabled) "已锁定" else "临时放行中",
            )
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (state.peaceModeEnabled) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = null,
                            tint = if (state.peaceModeEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (state.peaceModeEnabled) {
                                    "平和模式生效中（只读防护）"
                                } else {
                                    "已临时解除平和模式"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = when {
                                    state.peaceModeEnabled ->
                                        "发帖、回复/楼中楼、修改资料、删帖已在界面与网络层双重锁定；对外分享永久移除。"
                                    remainingMillis != null ->
                                        "将在 ${formatCountdown(remainingMillis)} 后自动回锁，冷启动也会自动恢复平和模式。"
                                    else ->
                                        "仅本次运行有效，重启应用后自动恢复平和模式；对外分享仍永久禁用。"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!state.peaceModeEnabled) {
                        Button(
                            onClick = controller::relockNow,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        ) {
                            Text("立即恢复平和模式")
                        }
                    }
                }
            }
        }

        item { ReaderSectionHeader("个人整理细粒度开关", trailing = "平和模式下独立生效") }
        item {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column {
                    PeaceSwitchRow(
                        title = "允许关注 / 取关贴吧与用户",
                        subtitle = "仅用于整理常看贴吧与关注列表，不开放任何公开发言。",
                        checked = state.allowFollows,
                        onCheckedChange = controller::setAllowFollows,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PeaceSwitchRow(
                        title = "允许点赞与云端收藏",
                        subtitle = "开启后可在阅读时点赞或同步贴吧云端收藏（本机离线保存始终可用）。",
                        checked = state.allowLikesAndFavorites,
                        onCheckedChange = controller::setAllowLikesAndFavorites,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PeaceSwitchRow(
                        title = "允许贴吧签到",
                        subtitle = "仅保留手动贴吧签到，不包含任何社交输出。",
                        checked = state.allowForumSign,
                        onCheckedChange = controller::setAllowForumSign,
                    )
                }
            }
        }
        item {
            Text(
                text = "默认全部关闭以保持开箱即用的严格零写入；即使全部打开，发帖、回帖/楼中楼、改资料、删帖仍保持锁定。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }

        if (state.peaceModeEnabled) {
            item { ReaderSectionHeader("临时解除平和模式", trailing = "内存级定时回锁") }
            item {
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        PeaceAutoRevertDuration.entries.forEachIndexed { index, duration ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { controller.setSelectedAutoRevert(duration) }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = state.selectedAutoRevert == duration,
                                    onClick = { controller.setSelectedAutoRevert(duration) },
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(duration.label, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (index < PeaceAutoRevertDuration.entries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        OutlinedButton(
                            onClick = { showsCooldownDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .heightIn(min = 44.dp),
                        ) {
                            Text("进入 ${PeacePolicyController.COOLDOWN_SECONDS} 秒冷静期并临时解除")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReaderSectionHeader(
                    title = "本次运行拦截日志（仅内存）",
                    trailing = "${state.blockedEvents.size} 条",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (state.blockedEvents.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "本次运行尚无被拦截的写请求。拦截记录仅暂存于内存，不落盘、不上传。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }
        } else {
            item {
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = controller::clearBlockedEvents)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "清空内存日志",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            items(state.blockedEvents) { event ->
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = event.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = timeFormatter.format(Date(event.timestampMillis)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "分类：${event.action.category.label} · 策略已拦截",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }

    if (showsCooldownDialog) {
        PeaceCooldownUnlockDialog(
            duration = state.selectedAutoRevert,
            onDismiss = { showsCooldownDialog = false },
            onConfirm = {
                showsCooldownDialog = false
                controller.temporarilyUnlock(state.selectedAutoRevert)
            },
        )
    }
}

@Composable
private fun PeaceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PeaceCooldownUnlockDialog(
    duration: PeaceAutoRevertDuration,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var secondsLeft by remember { mutableIntStateOf(PeacePolicyController.COOLDOWN_SECONDS) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("确认临时解除平和模式") },
        text = {
            Text(
                "解除后将临时恢复发帖、回帖与资料编辑能力，并按「${duration.label}」自动回锁。" +
                    "请先冷静 ${PeacePolicyController.COOLDOWN_SECONDS} 秒，确认是否真的需要发言。",
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("保持平和") }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = secondsLeft <= 0,
            ) {
                Text(if (secondsLeft > 0) "请稍候 (${secondsLeft}s)" else "确认临时解除")
            }
        },
    )
}

private fun formatCountdown(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
