package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClubEvent
import com.example.data.EventCategory
import com.example.data.EventStatus
import com.example.data.OrderStatus
import com.example.data.Registration
import com.example.data.parsePickupPoints
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.FreshMint
import com.example.ui.theme.SunsetCoral
import com.example.viewmodel.UiState

@Composable
fun EventsScreen(
    eventsState: UiState<List<ClubEvent>>,
    registrations: List<Registration>,
    nowMillis: Long,
    isBusy: Boolean,
    onCreateEventClick: () -> Unit,
    onLoadDemoClick: () -> Unit,
    onExportAllClick: () -> Unit,
    onOpenEvent: (ClubEvent) -> Unit,
    onPreviewSignup: (ClubEvent) -> Unit,
    onDuplicateEvent: (ClubEvent) -> Unit,
    onOpenNotice: (ClubEvent, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<EventCategory?>(null) }
    var selectedStatus by remember { mutableStateOf<EventStatus?>(null) }

    when (eventsState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.5.dp, color = BrandBlue)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "加载活动失败：${eventsState.message}",
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        is UiState.Success -> {
            val allEvents = eventsState.data
            val filtered = remember(allEvents, searchQuery, selectedCategory, selectedStatus) {
                val q = searchQuery.trim()
                allEvents.filter { ev ->
                    val matchCat = selectedCategory == null || ev.parsedCategory == selectedCategory
                    val matchStatus = selectedStatus == null || ev.parsedStatus == selectedStatus
                    val matchQuery = q.isEmpty() ||
                        ev.title.contains(q, ignoreCase = true) ||
                        ev.meetingPoint.contains(q, ignoreCase = true) ||
                        ev.eventDate.contains(q, ignoreCase = true)
                    matchCat && matchStatus && matchQuery
                }
            }
            val paidTotal = registrations.count { it.parsedStatus == OrderStatus.PAID }
            val lockedTotal = registrations.count { it.parsedStatus == OrderStatus.PENDING }
            val overdueTotal = registrations.count {
                it.parsedStatus == OrderStatus.PENDING && it.expiresAtMillis <= nowMillis
            }
            val gmvYuan = registrations
                .filter { it.parsedStatus == OrderStatus.PAID }
                .sumOf { it.amountYuan }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Sunlit Lake Cobalt Gradient Hero Dashboard
                item {
                    GradientHeroCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column {
                                Text(
                                    text = "已收活动总流水",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.82f),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "¥$gmvYuan",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                            if (overdueTotal > 0) {
                                Surface(
                                    color = SunsetCoral,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = "$overdueTotal 单待释放",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            } else {
                                Surface(
                                    color = Color.White.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = "${allEvents.size} 场活动",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HeroMetricPill("已付款", "$paidTotal 人", Modifier.weight(1f))
                            HeroMetricPill("锁位中", "$lockedTotal 人", Modifier.weight(1f))
                            HeroMetricPill("超时待清", "$overdueTotal 单", Modifier.weight(1f))
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HeroActionButton(
                                icon = Icons.Filled.Add,
                                label = "发布新活动",
                                filledWhite = true,
                                onClick = onCreateEventClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hero_create_event_button"),
                            )
                            HeroActionButton(
                                icon = Icons.Filled.Download,
                                label = "导出对账单",
                                filledWhite = false,
                                onClick = onExportAllClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hero_export_csv_button"),
                            )
                        }
                    }
                }

                if (allEvents.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SearchInputField(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "搜索活动标题、集合上车点或日期",
                                testTag = "events_search_input",
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterPillChip(
                                    label = "全部 ${allEvents.size}",
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                )
                                EventCategory.entries.forEach { cat ->
                                    val count = allEvents.count { it.parsedCategory == cat }
                                    FilterPillChip(
                                        label = "${cat.label} $count",
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterPillChip(
                                    label = "不限状态",
                                    selected = selectedStatus == null,
                                    onClick = { selectedStatus = null },
                                    selectedColor = FreshMint,
                                )
                                EventStatus.entries.forEach { st ->
                                    FilterPillChip(
                                        label = st.label,
                                        selected = selectedStatus == st,
                                        onClick = { selectedStatus = st },
                                        selectedColor = FreshMint,
                                    )
                                }
                            }
                        }
                    }
                }

                if (allEvents.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Filled.Terrain,
                            title = "暂无同城活动",
                            subtitle = "发布你的第一场多规格活动，或载入演示数据体验锁位、通知与 CSV 对账导出。",
                            primaryLabel = "发布首场活动",
                            onPrimaryClick = onCreateEventClick,
                            secondaryLabel = if (isBusy) "载入中..." else "载入演示",
                            onSecondaryClick = if (isBusy) null else onLoadDemoClick,
                            primaryTag = "empty_create_event_button",
                            secondaryTag = "load_demo_button",
                        )
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Filled.Terrain,
                            title = "未找到匹配活动",
                            subtitle = "试试清空搜索关键词或切换活动分类筛选。",
                            primaryLabel = "重置筛选",
                            onPrimaryClick = {
                                searchQuery = ""
                                selectedCategory = null
                                selectedStatus = null
                            },
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { event ->
                        val eventOrders = registrations.filter { it.eventId == event.id }
                        val paidCount = eventOrders.count { it.parsedStatus == OrderStatus.PAID }
                        val lockedCount = eventOrders.count { it.parsedStatus == OrderStatus.PENDING }
                        EventCard(
                            event = event,
                            paidCount = paidCount,
                            lockedCount = lockedCount,
                            onClick = { onOpenEvent(event) },
                            onPreviewSignup = { onPreviewSignup(event) },
                            onDuplicate = { onDuplicateEvent(event) },
                            onNoticeClick = { onOpenNotice(event, paidCount, lockedCount) },
                        )
                    }
                }

                item {
                    ComplianceBanner()
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HeroActionButton(
    icon: ImageVector,
    label: String,
    filledWhite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (filledWhite) Color.White else Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(14.dp),
        border = if (filledWhite) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (filledWhite) BrandBlue else Color.White,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (filledWhite) BrandBlue else Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EventCard(
    event: ClubEvent,
    paidCount: Int,
    lockedCount: Int,
    onClick: () -> Unit,
    onPreviewSignup: () -> Unit,
    onDuplicate: () -> Unit,
    onNoticeClick: () -> Unit,
) {
    val category = event.parsedCategory
    val fillRatio = if (event.capacity > 0) {
        ((paidCount + lockedCount).toFloat() / event.capacity.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val progressColor = when {
        fillRatio >= 0.85f -> SunsetCoral
        fillRatio >= 0.5f -> FreshMint
        else -> BrandBlue
    }
    val minPrice = event.parsedTiers.minOfOrNull { it.priceYuan }
    val seatsLeft = (event.capacity - paidCount - lockedCount).coerceAtLeast(0L)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("event_card_${event.id}"),
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth()) {
                EventCoverImage(
                    drawableRes = category.coverRes,
                    contentDescription = event.title,
                    aspectRatio = 16f / 9f,
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.55f),
                                )
                            )
                        ),
                )
                // Top Left Category + Status Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BrandBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        color = when (event.parsedStatus) {
                            EventStatus.ACTIVE -> FreshMint
                            EventStatus.COMPLETED -> BrandBlue
                            EventStatus.ARCHIVED -> Color(0xFF475569)
                        },
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = event.parsedStatus.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                // Bottom Price + Remaining Seats overlay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .align(Alignment.BottomStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "余 $seatsLeft / ${event.capacity} 席",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                    if (minPrice != null) {
                        Surface(
                            color = SunsetCoral,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "¥$minPrice 起",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = event.eventDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = SunsetCoral,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    val formattedStops = remember(event.meetingPoint) {
                        parsePickupPoints(event.meetingPoint).joinToString(" / ")
                    }
                    Text(
                        text = formattedStops,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "已付款 $paidCount · 锁位中 $lockedCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        text = "${(fillRatio * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = progressColor,
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { fillRatio },
                    color = progressColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EventQuickAction(
                    icon = Icons.Filled.Smartphone,
                    label = "预览",
                    tint = BrandBlue,
                    onClick = onPreviewSignup,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_event_${event.id}"),
                )
                EventQuickAction(
                    icon = Icons.Filled.ContentCopy,
                    label = "复办",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onDuplicate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("duplicate_event_${event.id}"),
                )
                EventQuickAction(
                    icon = Icons.Filled.Campaign,
                    label = "通知",
                    tint = SunsetCoral,
                    onClick = onNoticeClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("notice_event_${event.id}"),
                )
                EventQuickAction(
                    icon = Icons.Filled.Terrain,
                    label = "管理",
                    tint = FreshMint,
                    onClick = onClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manage_event_${event.id}"),
                )
            }
        }
    }
}

@Composable
private fun EventQuickAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1,
        )
    }
}
