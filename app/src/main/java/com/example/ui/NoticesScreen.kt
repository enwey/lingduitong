package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClubEvent
import com.example.data.NoticeLogEntry
import com.example.data.OrderStatus
import com.example.data.Registration
import com.example.data.ReminderSchedule
import com.example.data.buildNoticeText
import com.example.data.buildPromoPosterText
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.FreshMint
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.SunsetCoralBright
import com.example.ui.theme.SunsetCoralSoft

@Composable
fun NoticesScreen(
    events: List<ClubEvent>,
    registrations: List<Registration>,
    schedule: ReminderSchedule,
    logs: List<NoticeLogEntry>,
    onUpdateSchedule: (ReminderSchedule) -> Unit,
    onEditTemplate: (ClubEvent, Int, Int) -> Unit,
    onCopyText: (eventTitle: String, channelLabel: String, summary: String, text: String) -> Unit,
    onShareText: (eventTitle: String, channelLabel: String, summary: String, text: String) -> Unit,
    onGoToEvents: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedEventId by remember(events) { mutableStateOf(events.firstOrNull()?.id) }
    var templateMode by remember { mutableIntStateOf(0) } // 0: 上车通知, 1: 招募宣传文案

    val selectedEvent = events.firstOrNull { it.id == selectedEventId } ?: events.firstOrNull()
    val paidCount = selectedEvent?.let { ev ->
        registrations.count { it.eventId == ev.id && it.parsedStatus == OrderStatus.PAID }
    } ?: 0
    val lockedCount = selectedEvent?.let { ev ->
        registrations.count { it.eventId == ev.id && it.parsedStatus == OrderStatus.PENDING }
    } ?: 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Warm Sunset / Cobalt Header Card
        item {
            GradientHeroCard(
                colors = listOf(BrandBlueDeep, BrandBlue, SunsetCoralBright.copy(alpha = 0.85f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "通知与宣传文案中心",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "一键生成上车集合提醒与小红书/朋友圈招募海报文案，减少逐人通知耗时",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f),
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Campaign,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }

        // Reminder Timing Plan Toggles
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = SunsetCoral,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "定时上车提醒计划",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "当前为移动工作台版本，开关用于标记提醒节点；一键复制/转发到微信群即可完成通知。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    Spacer(Modifier.height(10.dp))
                    ScheduleToggleRow(
                        title = "出发前 24 小时提醒",
                        subtitle = "提前发送装备、天气与集合点确认",
                        checked = schedule.before24h,
                        onCheckedChange = { onUpdateSchedule(schedule.copy(before24h = it)) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    ScheduleToggleRow(
                        title = "出发前 2 小时提醒",
                        subtitle = "提醒提前 15 分钟到达大巴停靠点",
                        checked = schedule.before2h,
                        onCheckedChange = { onUpdateSchedule(schedule.copy(before2h = it)) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    ScheduleToggleRow(
                        title = "集合点变更即时提醒",
                        subtitle = "修改模板后快速重新生成并转发",
                        checked = schedule.onChange,
                        onCheckedChange = { onUpdateSchedule(schedule.copy(onChange = it)) },
                    )
                }
            }
        }

        if (selectedEvent == null) {
            item {
                EmptyPlaceholderCard(
                    icon = Icons.Filled.Campaign,
                    title = "暂无可用活动",
                    subtitle = "先发布一场同城活动，这里会自动生成上车集合提醒与小红书招募文案。",
                    primaryLabel = "前往活动",
                    onPrimaryClick = onGoToEvents,
                )
            }
        } else {
            // Event Selector + Template Mode Generator
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "选择活动",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            events.forEach { ev ->
                                FilterPillChip(
                                    label = ev.title.take(12),
                                    selected = ev.id == selectedEvent.id,
                                    onClick = { selectedEventId = ev.id },
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterPillChip(
                                label = "上车集合通知",
                                selected = templateMode == 0,
                                onClick = { templateMode = 0 },
                                selectedColor = BrandBlue,
                            )
                            FilterPillChip(
                                label = "小红书/朋友圈招募",
                                selected = templateMode == 1,
                                onClick = { templateMode = 1 },
                                selectedColor = SunsetCoral,
                            )
                        }

                        val generatedText = if (templateMode == 0) {
                            buildNoticeText(selectedEvent, paidCount, lockedCount)
                        } else {
                            buildPromoPosterText(selectedEvent, paidCount, lockedCount)
                        }
                        val channelName = if (templateMode == 0) "上车通知" else "宣传文案"
                        val summary = if (templateMode == 0) {
                            "${selectedEvent.meetingPoint} · 已付 $paidCount / 锁位 $lockedCount"
                        } else {
                            "余 ${(selectedEvent.capacity - paidCount - lockedCount).coerceAtLeast(0L)} 席 · 招募推广文案"
                        }

                        Surface(
                            color = if (templateMode == 0) BrandBlueSoft else SunsetCoralSoft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = generatedText,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = MaterialTheme.typography.bodyMedium.lineHeight),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onCopyText(selectedEvent.title, "$channelName · 复制", summary, generatedText)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("notices_copy_button"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("复制文案")
                            }
                            OutlinedButton(
                                onClick = {
                                    onShareText(selectedEvent.title, "$channelName · 转发", summary, generatedText)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("notices_share_button"),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("转发到群", color = BrandBlue)
                            }
                        }

                        if (templateMode == 0) {
                            TextButton(
                                onClick = { onEditTemplate(selectedEvent, paidCount, lockedCount) },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("编辑集合点与出行提示")
                            }
                        }
                    }
                }
            }
        }

        // Send/Copy History Logs
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = FreshMint,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "通知与文案操作记录（${logs.size}）",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }

        if (logs.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "暂无操作记录。点击上方「复制文案」或「转发到群」后会自动归档到这里。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(logs, key = { it.id }) { log ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = BrandBlueSoft,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = log.channelLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = BrandBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Text(
                                text = log.sentAtText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = log.eventTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = log.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = FreshMint),
        )
    }
}
