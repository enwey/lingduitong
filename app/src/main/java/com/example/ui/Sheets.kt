package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ClubEvent
import com.example.data.DEFAULT_DISCLAIMER
import com.example.data.DEFAULT_NOTICE_EXTRA
import com.example.data.EventCategory
import com.example.data.LEAD_ACTIVITY_TYPES
import com.example.data.LEAD_CHANNELS
import com.example.data.OrderStatus
import com.example.data.OrganizerLead
import com.example.data.RefundPolicy
import com.example.data.Registration
import com.example.data.TicketTier
import com.example.data.WillingStatus
import com.example.data.buildNoticeText
import com.example.data.encodePickupPoints
import com.example.data.encodeTierWithPickup
import com.example.data.parsePickupPoints
import com.example.data.sampleRandomParticipant
import com.example.data.tierUsedCount
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseSoft
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.FreshMint
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.SunsetCoralSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrEditEventSheet(
    initialEvent: ClubEvent? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        category: EventCategory,
        eventDate: String,
        meetingPoint: String,
        leaderPhone: String,
        capacity: Long,
        tiers: List<TicketTier>,
        disclaimerText: String,
        noticeExtra: String,
    ) -> Unit,
) {
    val isEdit = initialEvent != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialEvent?.id) { mutableStateOf(initialEvent?.title ?: "") }
    var category by remember(initialEvent?.id) { mutableStateOf(initialEvent?.parsedCategory ?: EventCategory.HIKE) }
    var eventDate by remember(initialEvent?.id) { mutableStateOf(initialEvent?.eventDate ?: "2027-01-10 08:00") }
    var leaderPhone by remember(initialEvent?.id) { mutableStateOf(initialEvent?.leaderPhone ?: "") }
    var capacityText by remember(initialEvent?.id) { mutableStateOf((initialEvent?.capacity ?: 30L).toString()) }
    var noticeExtra by remember(initialEvent?.id) {
        mutableStateOf(
            if (initialEvent != null) RefundPolicy.stripTag(initialEvent.noticeExtra) else DEFAULT_NOTICE_EXTRA
        )
    }
    var refundPolicy by remember(initialEvent?.id) {
        mutableStateOf(
            if (initialEvent != null) RefundPolicy.parseFromNoticeExtra(initialEvent.noticeExtra) else RefundPolicy.STRICT
        )
    }
    var disclaimerText by remember(initialEvent?.id) { mutableStateOf(initialEvent?.disclaimerText ?: DEFAULT_DISCLAIMER) }

    val pickupPoints = remember(initialEvent?.id) {
        mutableStateListOf<String>().apply {
            if (initialEvent != null) {
                addAll(parsePickupPoints(initialEvent.meetingPoint))
            }
        }
    }
    var newPickupPoint by remember { mutableStateOf("") }

    val tiers = remember(initialEvent?.id) {
        mutableStateListOf<TicketTier>().apply {
            val loaded = initialEvent?.parsedTiers.orEmpty()
            if (loaded.isNotEmpty()) addAll(loaded)
            else {
                add(TicketTier("早鸟含往返车位", 128L, 20L))
                add(TicketTier("自驾集合位", 58L, 10L))
            }
        }
    }
    var newTierName by remember { mutableStateOf("") }
    var newTierPrice by remember { mutableStateOf("") }
    var newTierQuota by remember { mutableStateOf("10") }

    val resolvedMeetingPoint = encodePickupPoints(
        if (pickupPoints.isNotEmpty()) pickupPoints.toList()
        else listOfNotNull(newPickupPoint.trim().ifEmpty { null })
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isEdit) "编辑活动信息" else "发布多规格活动",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "支持独立票种库存防超卖、多上车点分站统计、阶梯退改模板与电子手写免责签名。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EventCategory.entries.forEach { item ->
                    FilterPillChip(
                        label = item.label,
                        selected = category == item,
                        onClick = { category = item },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 60) title = it },
                label = { Text("活动标题 *") },
                placeholder = { Text("例：周末西山环线轻徒步") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input"),
            )
            OutlinedTextField(
                value = eventDate,
                onValueChange = { if (it.length <= 40) eventDate = it },
                label = { Text("出发时间 *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // Multi-pickup points editor
            Text(
                text = "集合上车点（支持多站点，${pickupPoints.size}/5）*",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            pickupPoints.forEachIndexed { idx, stop ->
                Surface(
                    color = SunsetCoralSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SunsetCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "站点${idx + 1}：$stop",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = SunsetCoral,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { pickupPoints.removeAt(idx) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "删除站点")
                        }
                    }
                }
            }
            if (pickupPoints.size < 5) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newPickupPoint,
                        onValueChange = { if (it.length <= 30) newPickupPoint = it },
                        label = { Text(if (pickupPoints.isEmpty()) "添加集合上车点" else "再加一个上车点") },
                        placeholder = { Text("例：人民广场南门") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("event_meeting_point_input"),
                    )
                    IconButton(
                        onClick = {
                            val stop = newPickupPoint.trim()
                            if (stop.isNotEmpty()) {
                                pickupPoints.add(stop)
                                newPickupPoint = ""
                            }
                        },
                        modifier = Modifier.testTag("add_pickup_point_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "添加上车点", tint = SunsetCoral)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = leaderPhone,
                    onValueChange = { if (it.length <= 30) leaderPhone = it },
                    label = { Text("领队电话") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                )
                OutlinedTextField(
                    value = capacityText,
                    onValueChange = { capacityText = it.filter(Char::isDigit).take(3) },
                    label = { Text("总名额 *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.7f),
                )
            }

            // Refund Policy Template Selector
            Text("阶梯退改规则模板", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RefundPolicy.entries.forEach { policy ->
                    FilterPillChip(
                        label = policy.title,
                        selected = refundPolicy == policy,
                        onClick = { refundPolicy = policy },
                        selectedColor = FreshMint,
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${refundPolicy.title}：${refundPolicy.summary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp),
                )
            }

            Text("票种规格（独立库存校验，${tiers.size}/6）", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            tiers.forEachIndexed { idx, tier ->
                Surface(
                    color = BrandBlueSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${tier.name} · ¥${tier.priceYuan} · ${tier.quota}席",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = BrandBlue,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { tiers.removeAt(idx) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "删除规格")
                        }
                    }
                }
            }
            if (tiers.size < 6) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newTierName,
                        onValueChange = { if (it.length <= 20) newTierName = it },
                        label = { Text("新规格") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                    )
                    OutlinedTextField(
                        value = newTierPrice,
                        onValueChange = { newTierPrice = it.filter(Char::isDigit).take(5) },
                        label = { Text("元") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                    )
                    OutlinedTextField(
                        value = newTierQuota,
                        onValueChange = { newTierQuota = it.filter(Char::isDigit).take(3) },
                        label = { Text("席") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.6f),
                    )
                    IconButton(
                        onClick = {
                            val name = newTierName.trim()
                            val price = newTierPrice.toLongOrNull() ?: 0L
                            val quota = (newTierQuota.toLongOrNull() ?: 10L).coerceAtLeast(1L)
                            if (name.isNotEmpty()) {
                                tiers.add(TicketTier(name, price, quota))
                                newTierName = ""
                                newTierPrice = ""
                            }
                        },
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "添加票种规格", tint = BrandBlue)
                    }
                }
            }

            OutlinedTextField(
                value = noticeExtra,
                onValueChange = { if (it.length <= 360) noticeExtra = it },
                label = { Text("出行与装备提示") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = disclaimerText,
                onValueChange = { if (it.length <= 500) disclaimerText = it },
                label = { Text("活动免责声明（参与者需手写签名确认）") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val cap = (capacityText.toLongOrNull() ?: 30L).coerceIn(1L, 500L)
                    val encodedExtra = RefundPolicy.applyTag(noticeExtra, refundPolicy)
                    onSubmit(
                        title, category, eventDate, resolvedMeetingPoint,
                        leaderPhone, cap, tiers.toList(), disclaimerText, encodedExtra,
                    )
                },
                enabled = !isBusy && title.isNotBlank() && eventDate.isNotBlank() && resolvedMeetingPoint.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_create_event_button"),
            ) {
                Text(
                    text = if (isBusy) "保存中..." else if (isEdit) "保存活动修改" else "确认发布活动",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRegistrationSheet(
    event: ClubEvent,
    eventOrders: List<Registration>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        nickname: String,
        realName: String,
        phone: String,
        tierName: String,
        amountYuan: Long,
        disclaimerAccepted: Boolean,
        emergencyContact: String,
        hasSignature: Boolean,
    ) -> Unit,
    onJoinWaitlist: (
        nickname: String,
        realName: String,
        phone: String,
        tierName: String,
        pickupPoint: String,
        amountYuan: Long,
        emergencyContact: String,
        hasSignature: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableTiers = remember(event.id) {
        event.parsedTiers.ifEmpty { listOf(TicketTier("标准报名位", 99L, event.capacity)) }
    }
    val pickupStops = remember(event.id, event.meetingPoint) { parsePickupPoints(event.meetingPoint) }
    val activeTotal = eventOrders.count {
        it.parsedStatus == OrderStatus.PAID || it.parsedStatus == OrderStatus.PENDING
    }
    val isEventFull = activeTotal >= event.capacity

    var selectedTier by remember { mutableStateOf(availableTiers.first()) }
    var selectedStop by remember { mutableStateOf(pickupStops.first()) }
    var nickname by remember { mutableStateOf("") }
    var realName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var disclaimerAccepted by remember { mutableStateOf(false) }
    var hasSignature by remember { mutableStateOf(false) }

    val selectedTierUsed = tierUsedCount(selectedTier.name, eventOrders)
    val selectedTierLeft = (selectedTier.quota - selectedTierUsed).coerceAtLeast(0L)
    val shouldWaitlist = isEventFull || selectedTierLeft <= 0L
    val encodedTier = encodeTierWithPickup(selectedTier.name, selectedStop, pickupStops.size > 1)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (shouldWaitlist) "名额已满 · 加入候补" else "登记新报名（锁 15 分钟）",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
                TextButton(
                    onClick = {
                        val p = sampleRandomParticipant()
                        nickname = p.nickname
                        realName = p.realName
                        phone = p.phone
                        emergencyContact = "家人 13900008888"
                        disclaimerAccepted = true
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = null, tint = SunsetCoral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("随机填充", color = SunsetCoral, fontWeight = FontWeight.SemiBold)
                }
            }

            if (shouldWaitlist) {
                Surface(
                    color = AlertRoseSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isEventFull) "当前活动总名额已满，提交后将按时间顺序进入候补队列。"
                        else "「${selectedTier.name}」规格已满员（0/${selectedTier.quota}），可切换其他规格或直接加入候补队列。",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AlertRose,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Text("选择票种规格（自动校验独立库存）", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availableTiers.forEach { tier ->
                    val left = (tier.quota - tierUsedCount(tier.name, eventOrders)).coerceAtLeast(0L)
                    FilterPillChip(
                        label = "${tier.name} ¥${tier.priceYuan} (余$left)",
                        selected = selectedTier.name == tier.name,
                        onClick = { selectedTier = tier },
                        selectedColor = if (left <= 0L) AlertRose else BrandBlue,
                    )
                }
            }

            if (pickupStops.size > 1) {
                Text("选择集合上车点", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pickupStops.forEach { stop ->
                        FilterPillChip(
                            label = stop,
                            selected = selectedStop == stop,
                            onClick = { selectedStop = stop },
                            selectedColor = SunsetCoral,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = nickname,
                onValueChange = { if (it.length <= 40) nickname = it },
                label = { Text("微信/社群网名 *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_nickname_input"),
            )
            OutlinedTextField(
                value = realName,
                onValueChange = { if (it.length <= 30) realName = it },
                label = { Text("真实姓名（用于对账与投保名单）*") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_realname_input"),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= 25) phone = it },
                label = { Text("联系电话 *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_phone_input"),
            )
            OutlinedTextField(
                value = emergencyContact,
                onValueChange = { if (it.length <= 40) emergencyContact = it },
                label = { Text("紧急联系人（可选，如：王父 139xxxx）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 12.dp, top = 6.dp, bottom = 6.dp),
                ) {
                    Checkbox(
                        checked = disclaimerAccepted,
                        onCheckedChange = { disclaimerAccepted = it },
                        modifier = Modifier.testTag("reg_disclaimer_checkbox"),
                    )
                    Text(
                        text = event.disclaimerText.ifBlank { DEFAULT_DISCLAIMER },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SignaturePad(
                hasSignature = hasSignature,
                onSignatureChanged = { hasSignature = it },
            )

            Button(
                onClick = {
                    if (shouldWaitlist) {
                        onJoinWaitlist(
                            nickname, realName, phone,
                            encodedTier, selectedStop, selectedTier.priceYuan,
                            emergencyContact, hasSignature,
                        )
                    } else {
                        onSubmit(
                            nickname, realName, phone,
                            encodedTier, selectedTier.priceYuan, disclaimerAccepted,
                            emergencyContact, hasSignature,
                        )
                    }
                },
                enabled = !isBusy && nickname.isNotBlank() && realName.isNotBlank() &&
                    phone.isNotBlank() && disclaimerAccepted,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (shouldWaitlist) SunsetCoral else BrandBlue,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_registration_button"),
            ) {
                Text(
                    text = if (isBusy) "提交中..."
                    else if (shouldWaitlist) "加入候补队列（有退位自动提示）"
                    else "提交并锁位 15 分钟（¥${selectedTier.priceYuan}）",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticipantPreviewSheet(
    event: ClubEvent,
    eventOrders: List<Registration>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitSignup: (
        nickname: String,
        realName: String,
        phone: String,
        tierName: String,
        amountYuan: Long,
        disclaimerAccepted: Boolean,
        emergencyContact: String,
        hasSignature: Boolean,
    ) -> Unit,
    onJoinWaitlist: (
        nickname: String,
        realName: String,
        phone: String,
        tierName: String,
        pickupPoint: String,
        amountYuan: Long,
        emergencyContact: String,
        hasSignature: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableTiers = remember(event.id) {
        event.parsedTiers.ifEmpty { listOf(TicketTier("标准报名位", 99L, event.capacity)) }
    }
    val pickupStops = remember(event.id, event.meetingPoint) { parsePickupPoints(event.meetingPoint) }
    val policy = RefundPolicy.parseFromNoticeExtra(event.noticeExtra)
    val cleanExtra = RefundPolicy.stripTag(event.noticeExtra)

    val paidCount = eventOrders.count { it.parsedStatus == OrderStatus.PAID }
    val lockedCount = eventOrders.count { it.parsedStatus == OrderStatus.PENDING }
    val seatsLeft = (event.capacity - paidCount - lockedCount).coerceAtLeast(0L)
    val isEventFull = seatsLeft <= 0L

    var selectedTier by remember { mutableStateOf(availableTiers.first()) }
    var selectedStop by remember { mutableStateOf(pickupStops.first()) }
    var nickname by remember { mutableStateOf("") }
    var realName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var accepted by remember { mutableStateOf(false) }
    var hasSignature by remember { mutableStateOf(false) }

    val selectedTierLeft = (selectedTier.quota - tierUsedCount(selectedTier.name, eventOrders)).coerceAtLeast(0L)
    val shouldWaitlist = isEventFull || selectedTierLeft <= 0L
    val encodedTier = encodeTierWithPickup(selectedTier.name, selectedStop, pickupStops.size > 1)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = SunsetCoralSoft,
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    text = "参与者视角 · 活动报名页预览",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SunsetCoral,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            EventCoverImage(
                drawableRes = event.parsedCategory.coverRes,
                contentDescription = event.title,
                aspectRatio = 16f / 9f,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)),
            )
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            Surface(
                color = BrandBlueSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("出发时间：${event.eventDate}", style = MaterialTheme.typography.bodySmall)
                    Text("退改保障：${policy.title}（${policy.summary}）", style = MaterialTheme.typography.bodySmall, color = FreshMint, fontWeight = FontWeight.Medium)
                    Text(
                        text = "总余位：$seatsLeft / ${event.capacity}（锁位后 15 分钟内付款）",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = BrandBlue,
                    )
                    if (cleanExtra.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text("出行提示：$cleanExtra", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("选择票种规格", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                TextButton(
                    onClick = {
                        val p = sampleRandomParticipant()
                        nickname = p.nickname
                        realName = p.realName
                        phone = p.phone
                        emergencyContact = "家人 13900008888"
                        accepted = true
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("一键模拟填写", color = SunsetCoral)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                availableTiers.forEach { tier ->
                    val left = (tier.quota - tierUsedCount(tier.name, eventOrders)).coerceAtLeast(0L)
                    val isSel = selectedTier.name == tier.name
                    val soldOut = left <= 0L
                    Surface(
                        color = when {
                            isSel && soldOut -> AlertRoseSoft
                            isSel -> BrandBlueSoft
                            else -> MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (isSel) 1.5.dp else 1.dp,
                            when {
                                isSel && soldOut -> AlertRose
                                isSel -> BrandBlue
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        onClick = { selectedTier = tier },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = tier.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal),
                                    color = if (soldOut) AlertRose else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (soldOut) "已满员 · 可加入候补排队" else "剩余 $left / ${tier.quota} 席",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (soldOut) AlertRose else FreshMint,
                                )
                            }
                            Text(
                                text = "¥${tier.priceYuan}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSel) BrandBlue else SunsetCoral,
                            )
                        }
                    }
                }
            }

            if (pickupStops.size > 1) {
                Text("选择您的上车站点", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pickupStops.forEach { stop ->
                        FilterPillChip(
                            label = stop,
                            selected = selectedStop == stop,
                            onClick = { selectedStop = stop },
                            selectedColor = SunsetCoral,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = nickname,
                onValueChange = { if (it.length <= 40) nickname = it },
                label = { Text("社群网名 *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = realName,
                onValueChange = { if (it.length <= 30) realName = it },
                label = { Text("真实姓名 *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= 25) phone = it },
                label = { Text("手机号 *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = emergencyContact,
                onValueChange = { if (it.length <= 40) emergencyContact = it },
                label = { Text("紧急联系人（可选，用于户外安全联络）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 12.dp, top = 6.dp, bottom = 6.dp),
                ) {
                    Checkbox(checked = accepted, onCheckedChange = { accepted = it })
                    Text(
                        text = event.disclaimerText.ifBlank { DEFAULT_DISCLAIMER },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SignaturePad(
                hasSignature = hasSignature,
                onSignatureChanged = { hasSignature = it },
            )

            Button(
                onClick = {
                    if (shouldWaitlist) {
                        onJoinWaitlist(
                            nickname, realName, phone,
                            encodedTier, selectedStop, selectedTier.priceYuan,
                            emergencyContact, hasSignature,
                        )
                    } else {
                        onSubmitSignup(
                            nickname, realName, phone,
                            encodedTier, selectedTier.priceYuan, accepted,
                            emergencyContact, hasSignature,
                        )
                    }
                },
                enabled = !isBusy && nickname.isNotBlank() && realName.isNotBlank() && phone.isNotBlank() && accepted,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (shouldWaitlist) SunsetCoral else FreshMint,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("preview_submit_signup_button"),
            ) {
                Text(
                    text = if (shouldWaitlist) "名额已满，立即加入候补队列"
                    else "立即锁定名额（¥${selectedTier.priceYuan} · 15分内付款）",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticeSheet(
    event: ClubEvent,
    paidCount: Int,
    lockedCount: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (meetingPoint: String, leaderPhone: String, noticeExtra: String, disclaimerText: String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var meetingPoint by remember(event.id) { mutableStateOf(event.meetingPoint) }
    var leaderPhone by remember(event.id) { mutableStateOf(event.leaderPhone) }
    var noticeExtra by remember(event.id) { mutableStateOf(RefundPolicy.stripTag(event.noticeExtra)) }
    val currentPolicy = remember(event.id) { RefundPolicy.parseFromNoticeExtra(event.noticeExtra) }
    var disclaimerText by remember(event.id) { mutableStateOf(event.disclaimerText) }

    val previewEvent = event.copy(
        meetingPoint = meetingPoint,
        leaderPhone = leaderPhone,
        noticeExtra = RefundPolicy.applyTag(noticeExtra, currentPolicy),
        disclaimerText = disclaimerText,
    )
    val previewText = buildNoticeText(previewEvent, paidCount, lockedCount)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "上车集合通知模板",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            )
            Surface(
                color = BrandBlueSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = { onCopy(previewText) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("copy_notice_sheet_button"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("复制文案")
                }
                OutlinedButton(
                    onClick = { onShare(previewText) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_notice_sheet_button"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("转发到群")
                }
            }
            OutlinedTextField(
                value = meetingPoint,
                onValueChange = { if (it.length <= 100) meetingPoint = it },
                label = { Text("集合上车点（多站点用 ｜ 分隔）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = leaderPhone,
                onValueChange = { if (it.length <= 30) leaderPhone = it },
                label = { Text("领队联系电话") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = noticeExtra,
                onValueChange = { if (it.length <= 360) noticeExtra = it },
                label = { Text("出行提示") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = disclaimerText,
                onValueChange = { if (it.length <= 500) disclaimerText = it },
                label = { Text("免责声明") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onSave(
                        meetingPoint,
                        leaderPhone,
                        RefundPolicy.applyTag(noticeExtra, currentPolicy),
                        disclaimerText,
                    )
                },
                enabled = !isBusy && meetingPoint.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text("保存模板修改")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrEditLeadSheet(
    initialLead: OrganizerLead? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        channel: String,
        activityType: String,
        frequency: String,
        currentTool: String,
        willingStatus: WillingStatus,
        notes: String,
    ) -> Unit,
) {
    val isEdit = initialLead != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialLead?.id) { mutableStateOf(initialLead?.name ?: "") }
    var channel by remember(initialLead?.id) { mutableStateOf(initialLead?.channel ?: LEAD_CHANNELS.first()) }
    var activityType by remember(initialLead?.id) { mutableStateOf(initialLead?.activityType ?: LEAD_ACTIVITY_TYPES.first()) }
    var frequency by remember(initialLead?.id) { mutableStateOf(initialLead?.frequency ?: "") }
    var currentTool by remember(initialLead?.id) { mutableStateOf(initialLead?.currentTool ?: "") }
    var willingStatus by remember(initialLead?.id) { mutableStateOf(initialLead?.parsedWillingStatus ?: WillingStatus.CONTACTED) }
    var notes by remember(initialLead?.id) { mutableStateOf(initialLead?.notes ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isEdit) "编辑主理人访谈" else "记录主理人访谈",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "目标：聊满 10 位同城主理人，至少 3 位愿意拿下一场活动免费试用后再重投入开发。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                label = { Text("主理人/博主昵称 *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lead_name_input"),
            )
            Text("来源渠道", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LEAD_CHANNELS.forEach { ch ->
                    FilterPillChip(
                        label = ch,
                        selected = channel == ch,
                        onClick = { channel = ch },
                    )
                }
            }
            Text("活动类型", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LEAD_ACTIVITY_TYPES.forEach { tp ->
                    FilterPillChip(
                        label = tp,
                        selected = activityType == tp,
                        onClick = { activityType = tp },
                    )
                }
            }
            OutlinedTextField(
                value = frequency,
                onValueChange = { if (it.length <= 40) frequency = it },
                label = { Text("活动频率与人数") },
                placeholder = { Text("例：每周1场 / 30人") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = currentTool,
                onValueChange = { if (it.length <= 60) currentTool = it },
                label = { Text("目前对账方式") },
                placeholder = { Text("例：群接龙 + Excel 手工核对") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("试用愿意度", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WillingStatus.entries.forEach { st ->
                    FilterPillChip(
                        label = st.label,
                        selected = willingStatus == st,
                        onClick = { willingStatus = st },
                    )
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text("痛点与异议备注") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSubmit(name, channel, activityType, frequency, currentTool, willingStatus, notes) },
                enabled = !isBusy && name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_lead_button"),
            ) {
                Text(if (isBusy) "保存中..." else if (isEdit) "保存修改" else "保存访谈记录")
            }
        }
    }
}

@Composable
fun CsvExportPrivacyDialog(
    orderCount: Int,
    onDismiss: () -> Unit,
    onConfirmExport: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导出含隐私字段的对账单") },
        text = {
            Text(
                "即将导出 $orderCount 条记录（含网名、实名、电话、金额与预估工具费）。文件带 UTF-8 BOM 可直接用 Excel 打开。\n\n隐私提醒：请仅限领队本人核对使用，切勿将含实名与电话的表格转发到公开社群。"
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmExport,
                modifier = Modifier.testTag("confirm_csv_export_button"),
            ) {
                Text("确认导出 CSV")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}
