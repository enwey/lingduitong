package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.OUTREACH_SCRIPT
import com.example.data.OrganizerLead
import com.example.data.RISK_CHECKLIST
import com.example.data.SEVEN_STEPS
import com.example.data.WillingStatus
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.FreshMint
import com.example.ui.theme.FreshMintSoft
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.SunsetCoralSoft
import com.example.viewmodel.UiState

@Composable
fun ValidationScreen(
    userEmail: String?,
    isDemoMode: Boolean,
    activeEventsCount: Int,
    gmvYuan: Long,
    repeatRatePercent: Int,
    leadsState: UiState<List<OrganizerLead>>,
    sevenStepDone: Set<Int>,
    riskChecked: Set<Int>,
    onToggleSevenStep: (Int) -> Unit,
    onToggleRiskCheck: (Int) -> Unit,
    onCopyOutreach: () -> Unit,
    onAddLeadClick: () -> Unit,
    onEditLeadClick: (OrganizerLead) -> Unit,
    onUpdateLeadStatus: (String, WillingStatus) -> Unit,
    onDeleteLead: (String) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (leadsState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.5.dp, color = BrandBlue)
            }
        }

        is UiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("读取访谈表失败：${leadsState.message}", color = MaterialTheme.colorScheme.error)
            }
        }

        is UiState.Success -> {
            val leads = leadsState.data
            val contactedCount = leads.size
            val willingCount = leads.count { it.parsedWillingStatus == WillingStatus.WILLING_TRY }
            val interviewProgress = (contactedCount.toFloat() / 10f).coerceIn(0f, 1f)

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Account Profile Hero Card
                item {
                    GradientHeroCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountCircle,
                                        contentDescription = "账号头像",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isDemoMode) "体验模式主理人" else "云端同步主理人",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                                Text(
                                    text = userEmail ?: "已登录 Google 账号",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onSignOutClick)
                                    .testTag("sign_out_button"),
                            ) {
                                Text(
                                    text = if (isDemoMode) "切换登录" else "退出登录",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // 3 Weekly Core Metrics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ProfileMetricPill("本周已收", "¥$gmvYuan", Modifier.weight(1f))
                            ProfileMetricPill("活跃活动", "$activeEventsCount 场", Modifier.weight(1f))
                            ProfileMetricPill("复办比例", "$repeatRatePercent%", Modifier.weight(1f))
                        }
                    }
                }

                // Weekly Metrics & Stop-Loss Card
                item {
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Insights, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "主理人需求验证进度（第 1 步）",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Text(
                                    text = "已访谈 $contactedCount / 10 位 · 愿试用 $willingCount / 3 位",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${(interviewProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (willingCount >= 3) FreshMint else BrandBlue,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { interviewProgress },
                                color = if (willingCount >= 3) FreshMint else BrandBlue,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                            Text(
                                text = "止损线：7天私聊满10位，14天≥3位愿试用且≥1场完整对账。注：¥1/单、¥199/年及10位客户回本均为原文参考预估。",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }

                // Outreach Script Card
                item {
                    Surface(
                        color = BrandBlueSoft,
                        shape = RoundedCornerShape(18.dp),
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
                                    text = "原文私信破冰话术",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BrandBlue,
                                )
                                Button(
                                    onClick = onCopyOutreach,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("copy_outreach_button"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("复制")
                                }
                            }
                            Text(
                                text = OUTREACH_SCRIPT,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Leads Section Header + Add button
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "主理人访谈表（${leads.size}）",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        TextButton(
                            onClick = onAddLeadClick,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("inline_add_lead_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("新增记录", color = BrandBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (leads.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Filled.FactCheck,
                            title = "尚未记录访谈对象",
                            subtitle = "去小红书搜「同城周末去哪儿」「户外徒步」「露营」，将回复结果记录到这里。",
                            primaryLabel = "记录首位主理人",
                            onPrimaryClick = onAddLeadClick,
                            primaryTag = "empty_add_lead_button",
                        )
                    }
                } else {
                    items(leads, key = { it.id }) { lead ->
                        LeadCard(
                            lead = lead,
                            onEdit = { onEditLeadClick(lead) },
                            onStatusSelected = { onUpdateLeadStatus(lead.id, it) },
                            onDelete = { onDeleteLead(lead.id) },
                        )
                    }
                }

                // Interactive 7-Step Execution Plan Checklist
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Checklist, contentDescription = null, tint = FreshMint, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "落地 7 步执行清单",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                Surface(
                                    color = FreshMintSoft,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = "${sevenStepDone.size} / ${SEVEN_STEPS.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = FreshMint,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            SEVEN_STEPS.forEachIndexed { idx, item ->
                                val checked = item.step in sevenStepDone
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleSevenStep(item.step) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleSevenStep(item.step) },
                                        colors = CheckboxDefaults.colors(checkedColor = FreshMint),
                                    )
                                    Column(modifier = Modifier.padding(top = 10.dp, end = 6.dp)) {
                                        Text(
                                            text = "${item.step}. ${item.title}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (checked) TextDecoration.LineThrough else null,
                                            ),
                                            color = if (checked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = item.detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (idx < SEVEN_STEPS.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                                }
                            }
                        }
                    }
                }

                // Risk & Compliance Self-Check Card
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Security, contentDescription = null, tint = SunsetCoral, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "风险与合规避坑自查",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                Surface(
                                    color = SunsetCoralSoft,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = "${riskChecked.size} / ${RISK_CHECKLIST.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SunsetCoral,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            RISK_CHECKLIST.forEachIndexed { idx, risk ->
                                val checked = idx in riskChecked
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleRiskCheck(idx) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleRiskCheck(idx) },
                                        colors = CheckboxDefaults.colors(checkedColor = SunsetCoral),
                                    )
                                    Column(modifier = Modifier.padding(top = 10.dp, end = 6.dp)) {
                                        Text(
                                            text = risk.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = risk.detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (idx < RISK_CHECKLIST.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMetricPill(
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

@Composable
private fun LeadCard(
    lead: OrganizerLead,
    onEdit: () -> Unit,
    onStatusSelected: (WillingStatus) -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(18.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lead.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "${lead.channel} · ${lead.activityType}${if (lead.frequency.isNotBlank()) " · ${lead.frequency}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_lead_${lead.id}")) {
                    Icon(Icons.Filled.Edit, contentDescription = "编辑访谈记录", tint = BrandBlue)
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_lead_${lead.id}")) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "删除访谈记录", tint = MaterialTheme.colorScheme.outline)
                }
            }
            if (lead.currentTool.isNotBlank()) {
                Text(
                    text = "对账方式：${lead.currentTool}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (lead.notes.isNotBlank()) {
                Text(
                    text = lead.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WillingStatus.entries.forEach { st ->
                    FilterPillChip(
                        label = st.label,
                        selected = lead.parsedWillingStatus == st,
                        onClick = { onStatusSelected(st) },
                        selectedColor = when (st) {
                            WillingStatus.WILLING_TRY -> FreshMint
                            WillingStatus.INTERESTED -> BrandBlue
                            WillingStatus.CONTACTED -> SunsetCoral
                            WillingStatus.DECLINED -> MaterialTheme.colorScheme.outline
                        },
                    )
                }
            }
        }
    }
}
