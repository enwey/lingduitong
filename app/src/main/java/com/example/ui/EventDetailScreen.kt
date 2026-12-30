package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClubEvent
import com.example.data.EventStatus
import com.example.data.OrderStatus
import com.example.data.RefundPolicy
import com.example.data.Registration
import com.example.data.WaitlistEntry
import com.example.data.extractPickupStop
import com.example.data.parsePickupPoints
import com.example.data.tierUsedCount
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseSoft
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.FreshMint
import com.example.ui.theme.FreshMintSoft
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.SunsetCoralSoft

@Composable
fun EventDetailScreen(
    event: ClubEvent,
    eventOrders: List<Registration>,
    eventWaitlist: List<WaitlistEntry>,
    signedRegIds: Set<String>,
    emergencyContacts: Map<String, String>,
    nowMillis: Long,
    onBack: () -> Unit,
    onEditEvent: () -> Unit,
    onDuplicateEvent: () -> Unit,
    onDeleteEvent: () -> Unit,
    onPreviewSignup: () -> Unit,
    onAddRegistration: () -> Unit,
    onOpenNotice: (Int, Int) -> Unit,
    onRequestExportCsv: (List<Registration>) -> Unit,
    onRequestExportInsurance: (List<Registration>) -> Unit,
    onReleaseExpiredBatch: (List<String>) -> Unit,
    onPromoteWaitlist: (WaitlistEntry) -> Unit,
    onRemoveWaitlist: (String) -> Unit,
    onConfirmPaid: (String) -> Unit,
    onReleaseSeat: (String) -> Unit,
    onRelock: (String) -> Unit,
    onToggleCheckIn: (String, Boolean) -> Unit,
    onRequestRefundWithRule: (Registration) -> Unit,
    onUpdateEventStatus: (EventStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    var maskPii by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val paidOrders = eventOrders.filter { it.parsedStatus == OrderStatus.PAID }
    val activeOrders = eventOrders.filter {
        it.parsedStatus == OrderStatus.PAID || it.parsedStatus == OrderStatus.PENDING
    }
    val paidCount = paidOrders.size
    val checkedInCount = paidOrders.count { it.checkedIn }
    val lockedCount = eventOrders.count { it.parsedStatus == OrderStatus.PENDING }
    val seatsLeft = (event.capacity - paidCount - lockedCount).coerceAtLeast(0L)
    val expiredIds = eventOrders
        .filter { it.parsedStatus == OrderStatus.PENDING && it.expiresAtMillis <= nowMillis }
        .map { it.id }

    val pickupStops = remember(event.id, event.meetingPoint) { parsePickupPoints(event.meetingPoint) }
    val policy = remember(event.id, event.noticeExtra) { RefundPolicy.parseFromNoticeExtra(event.noticeExtra) }

    val filteredOrders = remember(eventOrders, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) eventOrders
        else eventOrders.filter {
            it.nickname.contains(q, ignoreCase = true) ||
                it.realName.contains(q, ignoreCase = true) ||
                it.phone.contains(q, ignoreCase = true) ||
                it.tierName.contains(q, ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("detail_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回活动列表")
                }
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onEditEvent,
                    modifier = Modifier.testTag("detail_edit_event_button"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "编辑活动", tint = BrandBlue)
                }
                IconButton(
                    onClick = onDuplicateEvent,
                    modifier = Modifier.testTag("detail_duplicate_event_button"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "复制复办活动")
                }
                IconButton(
                    onClick = { onOpenNotice(paidCount, lockedCount) },
                    modifier = Modifier.testTag("detail_open_notice_button"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "上车通知模板", tint = SunsetCoral)
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("detail_delete_event_button"),
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "删除活动", tint = AlertRose)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                EventCoverImage(
                    drawableRes = event.parsedCategory.coverRes,
                    contentDescription = event.title,
                    aspectRatio = 16f / 9f,
                    modifier = Modifier.clip(RoundedCornerShape(20.dp)),
                )
            }

            // Summary KPI + Check-in + Tiers Inventory + Multi-Pickup Stats + Refund Policy
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KpiTile("已付款", "$paidCount", FreshMint, Modifier.weight(1f))
                            VerticalDivider(
                                modifier = Modifier
                                    .height(34.dp)
                                    .padding(horizontal = 10.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            KpiTile("锁位中", "$lockedCount", SunsetCoral, Modifier.weight(1f))
                            VerticalDivider(
                                modifier = Modifier
                                    .height(34.dp)
                                    .padding(horizontal = 10.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            KpiTile("总余位", "$seatsLeft", BrandBlue, Modifier.weight(1f))
                        }

                        Spacer(Modifier.height(14.dp))
                        val checkInRatio = if (paidCount > 0) checkedInCount.toFloat() / paidCount else 0f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "现场核销进度",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "$checkedInCount / $paidCount 已上车",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = FreshMint,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { checkInRatio },
                            color = FreshMint,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                        )

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = "${event.parsedCategory.label} · ${event.eventDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (event.leaderPhone.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "领队电话：${event.leaderPhone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Refund policy badge
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = FreshMintSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Policy, contentDescription = null, tint = FreshMint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "退改规则：${policy.title}（${policy.summary}）",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = FreshMint,
                                )
                            }
                        }

                        // Per-tier independent inventory pills
                        if (event.parsedTiers.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "票种独立库存",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                event.parsedTiers.forEach { tier ->
                                    val used = tierUsedCount(tier.name, eventOrders)
                                    val left = (tier.quota - used).coerceAtLeast(0L)
                                    val soldOut = left <= 0L
                                    Surface(
                                        color = if (soldOut) AlertRoseSoft else BrandBlueSoft,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            text = if (soldOut) "${tier.name} ¥${tier.priceYuan} · 已满(0/${tier.quota})"
                                            else "${tier.name} ¥${tier.priceYuan} · 余 $left/${tier.quota}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (soldOut) AlertRose else BrandBlue,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Multi-pickup stops breakdown
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SunsetCoral, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (pickupStops.size > 1) "各上车点人数分布" else "集合上车点",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pickupStops.forEachIndexed { idx, stop ->
                                val count = activeOrders.count { reg ->
                                    val stopTag = extractPickupStop(reg.tierName)
                                    stopTag == stop || (stopTag == null && idx == 0)
                                }
                                Surface(
                                    color = SunsetCoralSoft,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = if (pickupStops.size > 1) "$stop · ${count}人" else stop,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = SunsetCoral,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (expiredIds.isNotEmpty()) {
                item {
                    Surface(
                        color = AlertRoseSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AlertRose.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${expiredIds.size} 个订单已超 15 分钟未付款",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AlertRose,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { onReleaseExpiredBatch(expiredIds) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("detail_release_expired_button"),
                            ) {
                                Text("一键释放", color = AlertRose, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Waitlist Queue Card
            if (eventWaitlist.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, SunsetCoral.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = SunsetCoral, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "候补排队队列（${eventWaitlist.size}）",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                Text(
                                    text = "按先后顺序递补",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                            eventWaitlist.sortedBy { it.createdAtMillis }.forEachIndexed { idx, entry ->
                                Surface(
                                    color = SunsetCoralSoft,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "#${idx + 1} ${entry.nickname}（${entry.realName}）· ${entry.createdAtText}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            )
                                            Text(
                                                text = "${entry.tierName} · ¥${entry.amountYuan}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        TextButton(
                                            onClick = { onPromoteWaitlist(entry) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("promote_waitlist_${entry.id}"),
                                        ) {
                                            Text("递补锁位", color = FreshMint, fontWeight = FontWeight.Bold)
                                        }
                                        IconButton(onClick = { onRemoveWaitlist(entry.id) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "移出候补", tint = MaterialTheme.colorScheme.outline)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onAddRegistration,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .testTag("detail_add_reg_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("录入报名/候补")
                        }
                        OutlinedButton(
                            onClick = onPreviewSignup,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("detail_preview_signup_button"),
                        ) {
                            Icon(Icons.Filled.Smartphone, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("报名页预览", color = BrandBlue)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onRequestExportCsv(eventOrders) },
                            enabled = eventOrders.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("detail_export_csv_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("导出对账单")
                        }
                        OutlinedButton(
                            onClick = { onRequestExportInsurance(eventOrders) },
                            enabled = activeOrders.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FreshMint.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("detail_export_insurance_button"),
                        ) {
                            Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = FreshMint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("导出投保表", color = FreshMint)
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "活动状态切换",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EventStatus.entries.forEach { status ->
                            FilterPillChip(
                                label = status.label,
                                selected = event.parsedStatus == status,
                                onClick = { onUpdateEventStatus(status) },
                                selectedColor = when (status) {
                                    EventStatus.ACTIVE -> FreshMint
                                    EventStatus.COMPLETED -> BrandBlue
                                    EventStatus.ARCHIVED -> MaterialTheme.colorScheme.outline
                                },
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "报名名单（${filteredOrders.size}）",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TextButton(
                            onClick = { maskPii = !maskPii },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(
                                imageVector = if (maskPii) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (maskPii) "已脱敏" else "完整号码", color = BrandBlue)
                        }
                    }
                    if (eventOrders.isNotEmpty()) {
                        SearchInputField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "搜索网名、实名、电话、票种或上车点",
                            testTag = "detail_roster_search_input",
                        )
                    }
                }
            }

            if (eventOrders.isEmpty()) {
                item {
                    EmptyPlaceholderCard(
                        icon = Icons.Filled.LockClock,
                        title = "暂无报名记录",
                        subtitle = "录入第一条报名或打开「报名页预览」模拟手写免责签名与 15 分钟锁位。",
                        primaryLabel = "录入报名",
                        onPrimaryClick = onAddRegistration,
                        secondaryLabel = "预览报名页",
                        onSecondaryClick = onPreviewSignup,
                    )
                }
            } else if (filteredOrders.isEmpty()) {
                item {
                    EmptyPlaceholderCard(
                        icon = Icons.Filled.LockClock,
                        title = "未找到匹配参加者",
                        subtitle = "请换一个关键词或清空搜索条件。",
                        primaryLabel = "清空搜索",
                        onPrimaryClick = { searchQuery = "" },
                    )
                }
            } else {
                items(filteredOrders, key = { it.id }) { reg ->
                    RegistrationRowCard(
                        reg = reg,
                        nowMillis = nowMillis,
                        maskPii = maskPii,
                        showEventTitle = false,
                        isSigned = reg.id in signedRegIds,
                        emergencyContact = emergencyContacts[reg.id],
                        onConfirmPaid = { onConfirmPaid(reg.id) },
                        onReleaseSeat = { onReleaseSeat(reg.id) },
                        onRelock = { onRelock(reg.id) },
                        onToggleCheckIn = { onToggleCheckIn(reg.id, !reg.checkedIn) },
                        onRefund = { onRequestRefundWithRule(reg) },
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除这场活动？") },
            text = { Text("确认删除「${event.title}」吗？删除后在活动列表中不可恢复。") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteEvent()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRose),
                    modifier = Modifier.testTag("confirm_delete_event_button"),
                ) {
                    Text("确认删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            },
        )
    }
}
