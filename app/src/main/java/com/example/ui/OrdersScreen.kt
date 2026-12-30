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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.data.OrderStatus
import com.example.data.RefundRecord
import com.example.data.Registration
import com.example.data.WaitlistEntry
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseSoft
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.FreshMint
import com.example.ui.theme.FreshMintSoft
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.SunsetCoralSoft
import com.example.viewmodel.UiState
import kotlin.math.roundToInt

@Composable
fun OrdersScreen(
    events: List<ClubEvent>,
    ordersState: UiState<List<Registration>>,
    waitlist: List<WaitlistEntry>,
    refundRecords: List<RefundRecord>,
    signedRegIds: Set<String>,
    emergencyContacts: Map<String, String>,
    nowMillis: Long,
    autoReleaseEnabled: Boolean,
    onToggleAutoRelease: (Boolean) -> Unit,
    onRequestExportCsv: (List<Registration>) -> Unit,
    onRequestExportInsurance: (List<Registration>) -> Unit,
    onShareMaskedRoster: (String, List<Registration>) -> Unit,
    onReleaseExpiredBatch: (List<String>) -> Unit,
    onPromoteWaitlist: (WaitlistEntry) -> Unit,
    onRemoveWaitlist: (String) -> Unit,
    onConfirmPaid: (String) -> Unit,
    onReleaseSeat: (String) -> Unit,
    onRelock: (String) -> Unit,
    onToggleCheckIn: (String, Boolean) -> Unit,
    onRequestRefundWithRule: (Registration) -> Unit,
    onGoToEvents: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var eventFilterId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var maskPii by remember { mutableStateOf(true) }
    var yearlyOrdersSlider by remember { mutableFloatStateOf(240f) }

    when (ordersState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.5.dp, color = BrandBlue)
            }
        }

        is UiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("读取订单失败：${ordersState.message}", color = MaterialTheme.colorScheme.error)
            }
        }

        is UiState.Success -> {
            val allOrders = ordersState.data
            val paidOrders = allOrders.filter { it.parsedStatus == OrderStatus.PAID }
            val gmvYuan = paidOrders.sumOf { it.amountYuan }
            val estimatedFee = paidOrders.size
            val refundedCount = allOrders.count { it.parsedStatus == OrderStatus.REFUNDED }
            val expiredPendingIds = allOrders
                .filter { it.parsedStatus == OrderStatus.PENDING && it.expiresAtMillis <= nowMillis }
                .map { it.id }

            val filtered = remember(allOrders, statusFilter, eventFilterId, searchQuery) {
                val q = searchQuery.trim()
                allOrders.filter { reg ->
                    val matchStatus = statusFilter == null || reg.parsedStatus == statusFilter
                    val matchEvent = eventFilterId == null || reg.eventId == eventFilterId
                    val matchQuery = q.isEmpty() ||
                        reg.nickname.contains(q, ignoreCase = true) ||
                        reg.realName.contains(q, ignoreCase = true) ||
                        reg.phone.contains(q, ignoreCase = true) ||
                        reg.eventTitle.contains(q, ignoreCase = true)
                    matchStatus && matchEvent && matchQuery
                }
            }

            val barData = remember(allOrders) {
                val palette = listOf(BrandBlue, FreshMint, SunsetCoral, Color(0xFF6366F1))
                allOrders
                    .filter { it.parsedStatus == OrderStatus.PAID }
                    .groupBy { it.eventTitle }
                    .entries
                    .mapIndexed { idx, (title, regs) ->
                        ChartBarDatum(
                            label = title,
                            amountYuan = regs.sumOf { it.amountYuan },
                            color = palette[idx % palette.size],
                        )
                    }
                    .sortedByDescending { it.amountYuan }
                    .take(5)
            }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Gradient Financial Overview Card
                item {
                    GradientHeroCard {
                        Text(
                            text = "累计已收流水（直达主理人账户）",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "¥$gmvYuan",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OrderHeroStat("已收订单", "${paidOrders.size} 单", Modifier.weight(1f))
                            OrderHeroStat("按单工具费*", "¥$estimatedFee", Modifier.weight(1f))
                            OrderHeroStat("已退款", "$refundedCount 单", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "*按原文参考预估 ¥1/单 测算；正式收款须走微信分账/合规代收，避免二清。",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                }

                // Auto-release switch card
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = SunsetCoralSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoMode,
                                        contentDescription = null,
                                        tint = SunsetCoral,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "超时 15 分钟自动释放名额",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (autoReleaseEnabled) "已开启：倒计时归零自动释放给候补" else "已关闭：需领队手动确认释放",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = autoReleaseEnabled,
                                onCheckedChange = onToggleAutoRelease,
                                colors = SwitchDefaults.colors(checkedTrackColor = BrandBlue),
                                modifier = Modifier.testTag("auto_release_switch"),
                            )
                        }
                    }
                }

                // Per-event Revenue Canvas Bar Chart
                if (barData.isNotEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.BarChart,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "各活动已收流水分布",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                RevenueBarChart(items = barData)
                            }
                        }
                    }
                }

                // Interactive Pricing Break-even Calculator (reference simulation)
                item {
                    val estOrders = yearlyOrdersSlider.roundToInt()
                    val perOrderCost = estOrders * 1
                    val recommendAnnual = estOrders > 199
                    val savings = kotlin.math.abs(perOrderCost - 199)

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Calculate,
                                        contentDescription = null,
                                        tint = FreshMint,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "收费模式模拟测算（参考）",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                Surface(
                                    color = if (recommendAnnual) FreshMintSoft else BrandBlueSoft,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = if (recommendAnnual) "推荐年费版" else "推荐按单付费",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (recommendAnnual) FreshMint else BrandBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Text(
                                text = "预计年度成交报名：$estOrders 单（199 单为盈亏平衡点）",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Slider(
                                value = yearlyOrdersSlider,
                                onValueChange = { yearlyOrdersSlider = it },
                                valueRange = 20f..500f,
                                colors = SliderDefaults.colors(
                                    thumbColor = BrandBlue,
                                    activeTrackColor = BrandBlue,
                                ),
                                modifier = Modifier.testTag("fee_calculator_slider"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = if (!recommendAnnual) BrandBlueSoft else MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("按单 ¥1/单", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "¥$perOrderCost / 年",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (!recommendAnnual) BrandBlue else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                Surface(
                                    color = if (recommendAnnual) FreshMintSoft else MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("专业版年费", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "¥199 / 年",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (recommendAnnual) FreshMint else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (recommendAnnual) {
                                    "注：基于原文预估口径，选年费预计可省 ¥$savings/年；非实际承诺定价。"
                                } else {
                                    "注：基于原文预估口径，低频阶段按单付费比年费省 ¥$savings/年；非实际承诺定价。"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }

                if (expiredPendingIds.isNotEmpty()) {
                    item {
                        Surface(
                            color = AlertRoseSoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AlertRose.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${expiredPendingIds.size} 个锁位已超时未付款",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = AlertRose,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = { onReleaseExpiredBatch(expiredPendingIds) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("orders_release_expired_button"),
                                ) {
                                    Text("释放全部", color = AlertRose, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Waitlist Queue Overview Card
                if (waitlist.isNotEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(20.dp),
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
                                        Icon(
                                            imageVector = Icons.Filled.HourglassTop,
                                            contentDescription = null,
                                            tint = SunsetCoral,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "候补队列总览（${waitlist.size} 人）",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                    Surface(
                                        color = SunsetCoralSoft,
                                        shape = RoundedCornerShape(50),
                                    ) {
                                        Text(
                                            text = "按先后顺位",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = SunsetCoral,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                waitlist.forEachIndexed { idx, entry ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "#${idx + 1} ${entry.nickname}（${entry.realName}）",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${entry.eventTitle} · ${entry.tierName} · ¥${entry.amountYuan}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            TextButton(
                                                onClick = { onRemoveWaitlist(entry.id) },
                                                contentPadding = PaddingValues(horizontal = 6.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("orders_remove_wl_${entry.id}"),
                                            ) {
                                                Text("移除", color = MaterialTheme.colorScheme.outline)
                                            }
                                            Button(
                                                onClick = { onPromoteWaitlist(entry) },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = SunsetCoral),
                                                contentPadding = PaddingValues(horizontal = 10.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("orders_promote_wl_${entry.id}"),
                                            ) {
                                                Text("递补锁位", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Refund Rule Calculation Ledger
                if (refundRecords.isNotEmpty()) {
                    item {
                        val totalRefunded = refundRecords.sumOf { it.refundYuan }
                        val totalRetained = refundRecords.sumOf { it.retainedYuan }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "阶梯退改账本（${refundRecords.size} 笔）",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "实退 ¥$totalRefunded · 扣留 ¥$totalRetained",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = AlertRose,
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                                refundRecords.forEach { rec ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${rec.nickname}（${rec.realName}）· ${rec.eventTitle}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${rec.ruleLabel} · ${rec.createdAtText}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.outline,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "退 ¥${rec.refundYuan}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = AlertRose,
                                            )
                                            if (rec.retainedYuan > 0) {
                                                Text(
                                                    text = "留 ¥${rec.retainedYuan}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FreshMint,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Export + Insurance Export + Share Masked Roster + Mask Toggle
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { onRequestExportCsv(filtered) },
                                enabled = filtered.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("orders_export_csv_button"),
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("对账单 CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onRequestExportInsurance(filtered) },
                                enabled = filtered.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FreshMint.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("orders_export_insurance_button"),
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = FreshMint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("投保表 CSV", color = FreshMint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val label = events.firstOrNull { it.id == eventFilterId }?.title ?: "全部活动对账"
                                onShareMaskedRoster(label, filtered)
                            },
                            enabled = filtered.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("orders_share_masked_button"),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("分享脱敏核对名单（隐藏手机号中间四位）", color = BrandBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "对账订单（${filtered.size}）",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            TextButton(
                                onClick = { maskPii = !maskPii },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("toggle_mask_pii_button"),
                            ) {
                                Icon(
                                    imageVector = if (maskPii) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (maskPii) "隐藏号码" else "完整号码", color = BrandBlue)
                            }
                        }

                        SearchInputField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "搜索网名、实名、电话或活动名称",
                            testTag = "orders_search_input",
                        )

                        // Status filter chips
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterPillChip(
                                label = "全部 ${allOrders.size}",
                                selected = statusFilter == null,
                                onClick = { statusFilter = null },
                            )
                            OrderStatus.entries.forEach { st ->
                                val count = allOrders.count { it.parsedStatus == st }
                                FilterPillChip(
                                    label = "${st.label} $count",
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = st },
                                    selectedColor = when (st) {
                                        OrderStatus.PAID -> FreshMint
                                        OrderStatus.PENDING -> SunsetCoral
                                        OrderStatus.EXPIRED -> Color(0xFF475569)
                                        OrderStatus.REFUNDED -> AlertRose
                                    },
                                )
                            }
                        }

                        // Event filter chips
                        if (events.size > 1) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterPillChip(
                                    label = "所有场次",
                                    selected = eventFilterId == null,
                                    onClick = { eventFilterId = null },
                                )
                                events.forEach { ev ->
                                    FilterPillChip(
                                        label = ev.title.take(10),
                                        selected = eventFilterId == ev.id,
                                        onClick = { eventFilterId = ev.id },
                                    )
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Filled.ReceiptLong,
                            title = if (allOrders.isEmpty()) "暂无对账订单" else "当前筛选无订单",
                            subtitle = "前往「活动」打开任意场次录入报名，即可管理 15 分钟锁位并导出 CSV 对账单。",
                            primaryLabel = if (allOrders.isEmpty()) "前往活动" else "重置筛选",
                            onPrimaryClick = {
                                if (allOrders.isEmpty()) onGoToEvents()
                                else {
                                    statusFilter = null
                                    eventFilterId = null
                                    searchQuery = ""
                                }
                            },
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { reg ->
                        RegistrationRowCard(
                            reg = reg,
                            nowMillis = nowMillis,
                            maskPii = maskPii,
                            showEventTitle = true,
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
    }
}

@Composable
private fun OrderHeroStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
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
