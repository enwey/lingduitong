package com.example.viewmodel

import com.example.data.ClubEvent
import com.example.data.DEFAULT_DISCLAIMER
import com.example.data.DEFAULT_NOTICE_EXTRA
import com.example.data.EventCategory
import com.example.data.EventStatus
import com.example.data.LOCK_DURATION_MILLIS
import com.example.data.NoticeLogEntry
import com.example.data.OrderStatus
import com.example.data.OrganizerLead
import com.example.data.RefundCalculation
import com.example.data.RefundPolicy
import com.example.data.RefundRecord
import com.example.data.Registration
import com.example.data.ReminderSchedule
import com.example.data.TicketTier
import com.example.data.WaitlistEntry
import com.example.data.WillingStatus
import com.example.data.extractBaseTierName
import com.example.data.tierUsedCount
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

interface ClubController {
    val eventsState: StateFlow<UiState<List<ClubEvent>>>
    val registrationsState: StateFlow<UiState<List<Registration>>>
    val leadsState: StateFlow<UiState<List<OrganizerLead>>>
    val isBusy: StateFlow<Boolean>
    val toastMessage: SharedFlow<String>
    val isDemoMode: Boolean

    val autoReleaseEnabled: StateFlow<Boolean>
    val reminderSchedule: StateFlow<ReminderSchedule>
    val noticeLogs: StateFlow<List<NoticeLogEntry>>
    val sevenStepDone: StateFlow<Set<Int>>
    val riskChecked: StateFlow<Set<Int>>
    val waitlist: StateFlow<List<WaitlistEntry>>
    val refundRecords: StateFlow<List<RefundRecord>>
    val signedRegIds: StateFlow<Set<String>>
    val emergencyContacts: StateFlow<Map<String, String>>

    fun createEvent(
        title: String,
        category: EventCategory,
        eventDate: String,
        meetingPoint: String,
        leaderPhone: String,
        capacity: Long,
        tiers: List<TicketTier>,
        disclaimerText: String,
        noticeExtra: String,
        onSuccess: () -> Unit,
    )

    fun updateEvent(
        eventId: String,
        title: String,
        category: EventCategory,
        eventDate: String,
        meetingPoint: String,
        leaderPhone: String,
        capacity: Long,
        tiers: List<TicketTier>,
        disclaimerText: String,
        noticeExtra: String,
        onSuccess: () -> Unit,
    )

    fun deleteEvent(eventId: String, onSuccess: () -> Unit = {})

    fun duplicateEvent(event: ClubEvent, onSuccess: () -> Unit = {})

    fun updateEventNotice(
        eventId: String,
        meetingPoint: String,
        leaderPhone: String,
        noticeExtra: String,
        disclaimerText: String,
        onSuccess: () -> Unit = {},
    )

    fun updateEventStatus(eventId: String, status: EventStatus)

    fun createRegistration(
        event: ClubEvent,
        nickname: String,
        realName: String,
        phone: String,
        tierName: String,
        amountYuan: Long,
        disclaimerAccepted: Boolean,
        emergencyContact: String = "",
        hasSignature: Boolean = false,
        onSuccess: () -> Unit,
    )

    fun joinWaitlist(
        event: ClubEvent,
        nickname: String,
        realName: String,
        phone: String,
        tierName: String,
        pickupPoint: String,
        amountYuan: Long,
        emergencyContact: String,
        hasSignature: Boolean,
        onSuccess: () -> Unit,
    )

    fun promoteWaitlist(entry: WaitlistEntry, event: ClubEvent, onSuccess: () -> Unit = {})
    fun removeWaitlist(entryId: String)

    fun markOrderPaid(regId: String)
    fun releaseOrder(regId: String)
    fun relockOrder(regId: String)
    fun refundOrder(regId: String)
    fun refundOrderWithRule(reg: Registration, calculation: RefundCalculation)
    fun toggleCheckIn(regId: String, checkedIn: Boolean)
    fun releaseExpiredBatch(expiredIds: List<String>)

    fun createLead(
        name: String,
        channel: String,
        activityType: String,
        frequency: String,
        currentTool: String,
        willingStatus: WillingStatus,
        notes: String,
        onSuccess: () -> Unit,
    )

    fun updateLead(
        leadId: String,
        name: String,
        channel: String,
        activityType: String,
        frequency: String,
        currentTool: String,
        willingStatus: WillingStatus,
        notes: String,
        onSuccess: () -> Unit,
    )

    fun updateLeadStatus(leadId: String, status: WillingStatus)
    fun deleteLead(leadId: String)

    fun toggleAutoRelease(enabled: Boolean)
    fun updateReminderSchedule(schedule: ReminderSchedule)
    fun addNoticeLog(eventTitle: String, channelLabel: String, summary: String)
    fun toggleSevenStep(step: Int)
    fun toggleRiskCheck(index: Int)

    fun loadDemoPack()
    fun emitToast(message: String)
}

/**
 * Pure in-memory demo controller used exclusively when the user chooses simulated login.
 * Never touches Firebase Auth or Firestore.
 */
class DemoClubController : ClubController {
    override val isDemoMode: Boolean = true

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    override val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    override val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val initialEvents = createSampleEvents()
    private val initialOrders = createSampleRegistrations()
    private val initialLeads = createSampleLeads()

    private val _events = MutableStateFlow<UiState<List<ClubEvent>>>(UiState.Success(initialEvents))
    override val eventsState: StateFlow<UiState<List<ClubEvent>>> = _events.asStateFlow()

    private val _orders = MutableStateFlow<UiState<List<Registration>>>(UiState.Success(initialOrders))
    override val registrationsState: StateFlow<UiState<List<Registration>>> = _orders.asStateFlow()

    private val _leads = MutableStateFlow<UiState<List<OrganizerLead>>>(UiState.Success(initialLeads))
    override val leadsState: StateFlow<UiState<List<OrganizerLead>>> = _leads.asStateFlow()

    private val _autoReleaseEnabled = MutableStateFlow(false)
    override val autoReleaseEnabled: StateFlow<Boolean> = _autoReleaseEnabled.asStateFlow()

    private val _reminderSchedule = MutableStateFlow(ReminderSchedule())
    override val reminderSchedule: StateFlow<ReminderSchedule> = _reminderSchedule.asStateFlow()

    private val _noticeLogs = MutableStateFlow(createSampleNoticeLogs())
    override val noticeLogs: StateFlow<List<NoticeLogEntry>> = _noticeLogs.asStateFlow()

    private val _sevenStepDone = MutableStateFlow(setOf(1, 2))
    override val sevenStepDone: StateFlow<Set<Int>> = _sevenStepDone.asStateFlow()

    private val _riskChecked = MutableStateFlow(setOf(0, 1))
    override val riskChecked: StateFlow<Set<Int>> = _riskChecked.asStateFlow()

    private val _waitlist = MutableStateFlow(createSampleWaitlist())
    override val waitlist: StateFlow<List<WaitlistEntry>> = _waitlist.asStateFlow()

    private val _refundRecords = MutableStateFlow<List<RefundRecord>>(emptyList())
    override val refundRecords: StateFlow<List<RefundRecord>> = _refundRecords.asStateFlow()

    private val _signedRegIds = MutableStateFlow(setOf("demo_reg_1", "demo_reg_2", "demo_reg_4"))
    override val signedRegIds: StateFlow<Set<String>> = _signedRegIds.asStateFlow()

    private val _emergencyContacts = MutableStateFlow(
        mapOf(
            "demo_reg_1" to "林父 13800001111",
            "demo_reg_4" to "苏母 13900002222",
        )
    )
    override val emergencyContacts: StateFlow<Map<String, String>> = _emergencyContacts.asStateFlow()

    override fun createEvent(
        title: String,
        category: EventCategory,
        eventDate: String,
        meetingPoint: String,
        leaderPhone: String,
        capacity: Long,
        tiers: List<TicketTier>,
        disclaimerText: String,
        noticeExtra: String,
        onSuccess: () -> Unit,
    ) {
        val newEvent = ClubEvent(
            id = "demo_ev_${UUID.randomUUID().toString().take(8)}",
            userId = "demo_user",
            title = title.trim(),
            category = category.name,
            eventDate = eventDate.trim(),
            meetingPoint = meetingPoint.trim(),
            leaderPhone = leaderPhone.trim(),
            capacity = capacity.coerceIn(1L, 500L),
            tiers = tiers.take(6).map { it.encode() },
            disclaimerText = disclaimerText.trim(),
            noticeExtra = noticeExtra.trim(),
            status = EventStatus.ACTIVE.name,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
        _events.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(listOf(newEvent) + current)
        }
        _toastMessage.tryEmit("演示活动已发布（仅本次会话有效）")
        onSuccess()
    }

    override fun updateEvent(
        eventId: String,
        title: String,
        category: EventCategory,
        eventDate: String,
        meetingPoint: String,
        leaderPhone: String,
        capacity: Long,
        tiers: List<TicketTier>,
        disclaimerText: String,
        noticeExtra: String,
        onSuccess: () -> Unit,
    ) {
        _events.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(
                current.map { ev ->
                    if (ev.id == eventId) {
                        ev.copy(
                            title = title.trim(),
                            category = category.name,
                            eventDate = eventDate.trim(),
                            meetingPoint = meetingPoint.trim(),
                            leaderPhone = leaderPhone.trim(),
                            capacity = capacity.coerceIn(1L, 500L),
                            tiers = tiers.take(6).map { it.encode() },
                            disclaimerText = disclaimerText.trim(),
                            noticeExtra = noticeExtra.trim(),
                            updatedAt = Timestamp.now(),
                        )
                    } else ev
                }
            )
        }
        _toastMessage.tryEmit("活动信息已更新")
        onSuccess()
    }

    override fun deleteEvent(eventId: String, onSuccess: () -> Unit) {
        _events.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(current.filterNot { it.id == eventId })
        }
        _orders.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(current.filterNot { it.eventId == eventId })
        }
        _toastMessage.tryEmit("活动已删除")
        onSuccess()
    }

    override fun duplicateEvent(event: ClubEvent, onSuccess: () -> Unit) {
        val copyTitle = if (event.title.endsWith("(复办)")) event.title else "${event.title.take(54)}(复办)"
        createEvent(
            title = copyTitle,
            category = event.parsedCategory,
            eventDate = event.eventDate,
            meetingPoint = event.meetingPoint,
            leaderPhone = event.leaderPhone,
            capacity = event.capacity,
            tiers = event.parsedTiers,
            disclaimerText = event.disclaimerText,
            noticeExtra = event.noticeExtra,
            onSuccess = {
                _toastMessage.tryEmit("已复制为新一期复办活动")
                onSuccess()
            },
        )
    }

    override fun updateEventNotice(
        eventId: String,
        meetingPoint: String,
        leaderPhone: String,
        noticeExtra: String,
        disclaimerText: String,
        onSuccess: () -> Unit,
    ) {
        _events.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(
                current.map { ev ->
                    if (ev.id == eventId) {
                        ev.copy(
                            meetingPoint = meetingPoint.trim(),
                            leaderPhone = leaderPhone.trim(),
                            noticeExtra = noticeExtra.trim(),
                            disclaimerText = disclaimerText.trim(),
                            updatedAt = Timestamp.now(),
                        )
                    } else ev
                }
            )
        }
        _toastMessage.tryEmit("通知模板已保存")
        onSuccess()
    }

    override fun updateEventStatus(eventId: String, status: EventStatus) {
        _events.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(
                current.map { ev ->
                    if (ev.id == eventId) ev.copy(status = status.name, updatedAt = Timestamp.now()) else ev
                }
            )
        }
        _toastMessage.tryEmit("活动状态已更新为：${status.label}")
    }

    override fun createRegistration(
        event: ClubEvent,
        nickname: String,
        realName: String,
        phone: String,
        tierName: String,
        amountYuan: Long,
        disclaimerAccepted: Boolean,
        emergencyContact: String,
        hasSignature: Boolean,
        onSuccess: () -> Unit,
    ) {
        if (!disclaimerAccepted) {
            _toastMessage.tryEmit("需确认活动免责声明后才可提交报名")
            return
        }
        val currentOrders = (_orders.value as? UiState.Success)?.data.orEmpty()
        val eventOrders = currentOrders.filter { it.eventId == event.id }
        val activeTotal = eventOrders.count {
            it.parsedStatus == OrderStatus.PAID || it.parsedStatus == OrderStatus.PENDING
        }
        if (activeTotal >= event.capacity) {
            _toastMessage.tryEmit("总名额已满，请让参加者加入候补队列")
            return
        }
        val baseTier = extractBaseTierName(tierName)
        val matchedTier = event.parsedTiers.firstOrNull { it.name == baseTier }
        if (matchedTier != null && tierUsedCount(matchedTier.name, eventOrders) >= matchedTier.quota) {
            _toastMessage.tryEmit("「${matchedTier.name}」规格已满员，请切换规格或加入候补")
            return
        }
        val newId = "demo_reg_${UUID.randomUUID().toString().take(8)}"
        val newReg = Registration(
            id = newId,
            userId = "demo_user",
            eventId = event.id,
            eventTitle = event.title,
            nickname = nickname.trim(),
            realName = realName.trim(),
            phone = phone.trim(),
            tierName = tierName.trim(),
            amountYuan = amountYuan,
            status = OrderStatus.PENDING.name,
            disclaimerAccepted = true,
            checkedIn = false,
            expiresAtMillis = System.currentTimeMillis() + LOCK_DURATION_MILLIS,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
        _orders.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(listOf(newReg) + current)
        }
        if (hasSignature) {
            _signedRegIds.update { it + newId }
        }
        if (emergencyContact.isNotBlank()) {
            _emergencyContacts.update { it + (newId to emergencyContact.trim()) }
        }
        _toastMessage.tryEmit("已锁定名额 15 分钟，请催付确认")
        onSuccess()
    }

    override fun joinWaitlist(
        event: ClubEvent,
        nickname: String,
        realName: String,
        phone: String,
        tierName: String,
        pickupPoint: String,
        amountYuan: Long,
        emergencyContact: String,
        hasSignature: Boolean,
        onSuccess: () -> Unit,
    ) {
        val now = System.currentTimeMillis()
        val timeText = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(now))
        val entry = WaitlistEntry(
            id = "demo_wl_${UUID.randomUUID().toString().take(6)}",
            eventId = event.id,
            eventTitle = event.title,
            nickname = nickname.trim(),
            realName = realName.trim(),
            phone = phone.trim(),
            tierName = tierName.trim(),
            pickupPoint = pickupPoint.trim(),
            amountYuan = amountYuan,
            emergencyContact = emergencyContact.trim(),
            hasSignature = hasSignature,
            createdAtMillis = now,
            createdAtText = timeText,
        )
        _waitlist.update { it + entry }
        _toastMessage.tryEmit("已加入候补队列（当前第 ${_waitlist.value.count { w -> w.eventId == event.id }} 位）")
        onSuccess()
    }

    override fun promoteWaitlist(entry: WaitlistEntry, event: ClubEvent, onSuccess: () -> Unit) {
        createRegistration(
            event = event,
            nickname = entry.nickname,
            realName = entry.realName,
            phone = entry.phone,
            tierName = entry.tierName,
            amountYuan = entry.amountYuan,
            disclaimerAccepted = true,
            emergencyContact = entry.emergencyContact,
            hasSignature = entry.hasSignature,
            onSuccess = {
                _waitlist.update { list -> list.filterNot { it.id == entry.id } }
                _toastMessage.tryEmit("候补「${entry.nickname}」已递补并锁位 15 分钟")
                onSuccess()
            },
        )
    }

    override fun removeWaitlist(entryId: String) {
        _waitlist.update { list -> list.filterNot { it.id == entryId } }
        _toastMessage.tryEmit("已移出候补队列")
    }

    override fun markOrderPaid(regId: String) {
        mutateOrder(regId) { it.copy(status = OrderStatus.PAID.name, updatedAt = Timestamp.now()) }
        _toastMessage.tryEmit("已确认收款")
    }

    override fun releaseOrder(regId: String) {
        mutateOrder(regId) { it.copy(status = OrderStatus.EXPIRED.name, updatedAt = Timestamp.now()) }
        _toastMessage.tryEmit("名额已释放")
    }

    override fun relockOrder(regId: String) {
        val newExpiry = System.currentTimeMillis() + LOCK_DURATION_MILLIS
        mutateOrder(regId) {
            it.copy(status = OrderStatus.PENDING.name, expiresAtMillis = newExpiry, updatedAt = Timestamp.now())
        }
        _toastMessage.tryEmit("已重新锁位 15 分钟")
    }

    override fun refundOrder(regId: String) {
        mutateOrder(regId) { it.copy(status = OrderStatus.REFUNDED.name, updatedAt = Timestamp.now()) }
        _toastMessage.tryEmit("已登记退款，名额已空出")
    }

    override fun refundOrderWithRule(reg: Registration, calculation: RefundCalculation) {
        mutateOrder(reg.id) { it.copy(status = OrderStatus.REFUNDED.name, updatedAt = Timestamp.now()) }
        val timeText = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date())
        val record = RefundRecord(
            id = "rf_${UUID.randomUUID().toString().take(6)}",
            regId = reg.id,
            eventTitle = reg.eventTitle,
            nickname = reg.nickname,
            realName = reg.realName,
            originalYuan = calculation.originalYuan,
            refundYuan = calculation.refundYuan,
            retainedYuan = calculation.retainedYuan,
            ruleLabel = "${calculation.bracketLabel}（退${calculation.percent}%）",
            createdAtText = timeText,
        )
        _refundRecords.update { listOf(record) + it }
        _toastMessage.tryEmit("已登记退款：应退 ¥${calculation.refundYuan}，保留 ¥${calculation.retainedYuan}")
    }

    override fun toggleCheckIn(regId: String, checkedIn: Boolean) {
        mutateOrder(regId) { it.copy(checkedIn = checkedIn, updatedAt = Timestamp.now()) }
        _toastMessage.tryEmit(if (checkedIn) "已核销上车" else "已取消核销")
    }

    override fun releaseExpiredBatch(expiredIds: List<String>) {
        val idSet = expiredIds.toSet()
        _orders.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(
                current.map { reg ->
                    if (reg.id in idSet) reg.copy(status = OrderStatus.EXPIRED.name, updatedAt = Timestamp.now())
                    else reg
                }
            )
        }
        _toastMessage.tryEmit("已自动释放 ${idSet.size} 个超时锁位")
    }

    override fun createLead(
        name: String,
        channel: String,
        activityType: String,
        frequency: String,
        currentTool: String,
        willingStatus: WillingStatus,
        notes: String,
        onSuccess: () -> Unit,
    ) {
        val newLead = OrganizerLead(
            id = "demo_lead_${UUID.randomUUID().toString().take(8)}",
            userId = "demo_user",
            name = name.trim(),
            channel = channel,
            activityType = activityType,
            frequency = frequency.trim(),
            currentTool = currentTool.trim(),
            willingStatus = willingStatus.name,
            notes = notes.trim(),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
        _leads.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(listOf(newLead) + current)
        }
        _toastMessage.tryEmit("已记录主理人访谈")
        onSuccess()
    }

    override fun updateLead(
        leadId: String,
        name: String,
        channel: String,
        activityType: String,
        frequency: String,
        currentTool: String,
        willingStatus: WillingStatus,
        notes: String,
        onSuccess: () -> Unit,
    ) {
        _leads.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(
                current.map { lead ->
                    if (lead.id == leadId) {
                        lead.copy(
                            name = name.trim(),
                            channel = channel,
                            activityType = activityType,
                            frequency = frequency.trim(),
                            currentTool = currentTool.trim(),
                            willingStatus = willingStatus.name,
                            notes = notes.trim(),
                            updatedAt = Timestamp.now(),
                        )
                    } else lead
                }
            )
        }
        _toastMessage.tryEmit("访谈记录已更新")
        onSuccess()
    }

    override fun updateLeadStatus(leadId: String, status: WillingStatus) {
        _leads.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(
                current.map { lead ->
                    if (lead.id == leadId) lead.copy(willingStatus = status.name, updatedAt = Timestamp.now())
                    else lead
                }
            )
        }
        _toastMessage.tryEmit("已更新为：${status.label}")
    }

    override fun deleteLead(leadId: String) {
        _leads.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(current.filterNot { it.id == leadId })
        }
        _toastMessage.tryEmit("已删除访谈记录")
    }

    override fun toggleAutoRelease(enabled: Boolean) {
        _autoReleaseEnabled.value = enabled
        _toastMessage.tryEmit(if (enabled) "已开启超时自动释放名额" else "已关闭自动释放，改为手动确认")
    }

    override fun updateReminderSchedule(schedule: ReminderSchedule) {
        _reminderSchedule.value = schedule
    }

    override fun addNoticeLog(eventTitle: String, channelLabel: String, summary: String) {
        val timeText = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date())
        val entry = NoticeLogEntry(
            id = "log_${UUID.randomUUID().toString().take(6)}",
            eventTitle = eventTitle,
            channelLabel = channelLabel,
            sentAtText = timeText,
            summary = summary,
        )
        _noticeLogs.update { listOf(entry) + it.take(19) }
    }

    override fun toggleSevenStep(step: Int) {
        _sevenStepDone.update { set -> if (step in set) set - step else set + step }
    }

    override fun toggleRiskCheck(index: Int) {
        _riskChecked.update { set -> if (index in set) set - index else set + index }
    }

    override fun loadDemoPack() {
        _toastMessage.tryEmit("当前已在演示模式并加载样例数据")
    }

    override fun emitToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    private fun mutateOrder(regId: String, transform: (Registration) -> Registration) {
        _orders.update { state ->
            val current = (state as? UiState.Success)?.data.orEmpty()
            UiState.Success(current.map { if (it.id == regId) transform(it) else it })
        }
    }

    private fun createSampleNoticeLogs(): List<NoticeLogEntry> = listOf(
        NoticeLogEntry(
            id = "log_init_1",
            eventTitle = "莫干山环线轻徒步（新手友好）",
            channelLabel = "上车通知 · 复制",
            sentAtText = "今天 09:20",
            summary = "人民广场南门集合大巴站 · 已确认 1 人 / 锁位 2 人",
        ),
        NoticeLogEntry(
            id = "log_init_2",
            eventTitle = "千岛湖畔星空露营交友局",
            channelLabel = "宣传文案 · 分享",
            sentAtText = "昨天 20:45",
            summary = "生成小红书/朋友圈周末招募文案",
        ),
    )

    companion object {
        private fun createSampleWaitlist(): List<WaitlistEntry> = listOf(
            WaitlistEntry(
                id = "demo_wl_1",
                eventId = "demo_ev_hike",
                eventTitle = "莫干山环线轻徒步（新手友好）",
                nickname = "云朵徒步",
                realName = "杨雪",
                phone = "13866554433",
                tierName = "早鸟含往返车位 · 世纪大道B口",
                pickupPoint = "世纪大道B口",
                amountYuan = 128L,
                emergencyContact = "杨哥 13911112222",
                hasSignature = true,
                createdAtMillis = System.currentTimeMillis() - 18L * 60_000L,
                createdAtText = "18分钟前",
            ),
            WaitlistEntry(
                id = "demo_wl_2",
                eventId = "demo_ev_camp",
                eventTitle = "千岛湖畔星空露营交友局",
                nickname = "星光账篷",
                realName = "陆远",
                phone = "13799887766",
                tierName = "拎包入住双人帐",
                pickupPoint = "营地游客中心东侧草坪",
                amountYuan = 328L,
                emergencyContact = "陆姐 13633334444",
                hasSignature = false,
                createdAtMillis = System.currentTimeMillis() - 8L * 60_000L,
                createdAtText = "8分钟前",
            ),
        )

        private fun createSampleEvents(): List<ClubEvent> = listOf(
            ClubEvent(
                id = "demo_ev_hike",
                userId = "demo_user",
                title = "莫干山环线轻徒步（新手友好）",
                category = EventCategory.HIKE.name,
                eventDate = "2027-01-03 07:30",
                meetingPoint = "人民广场南门｜世纪大道B口｜虹桥枢纽东",
                leaderPhone = "13800138000",
                capacity = 30L,
                tiers = listOf(
                    TicketTier("早鸟含往返车位", 128L, 2L).encode(),
                    TicketTier("自驾集合位", 58L, 10L).encode(),
                ),
                disclaimerText = DEFAULT_DISCLAIMER,
                noticeExtra = RefundPolicy.applyTag(DEFAULT_NOTICE_EXTRA, RefundPolicy.STRICT),
                status = EventStatus.ACTIVE.name,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
            ),
            ClubEvent(
                id = "demo_ev_camp",
                userId = "demo_user",
                title = "千岛湖畔星空露营交友局",
                category = EventCategory.CAMP.name,
                eventDate = "2027-01-09 14:00",
                meetingPoint = "营地游客中心东侧草坪｜杭州东站接驳点",
                leaderPhone = "13900139000",
                capacity = 24L,
                tiers = listOf(
                    TicketTier("自带帐篷位", 168L, 12L).encode(),
                    TicketTier("拎包入住双人帐", 328L, 12L).encode(),
                ),
                disclaimerText = DEFAULT_DISCLAIMER,
                noticeExtra = RefundPolicy.applyTag("含晚间围炉煮茶与桌游破冰，请自备洗漱用品与保暖睡袋。", RefundPolicy.FLEXIBLE),
                status = EventStatus.ACTIVE.name,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
            ),
            ClubEvent(
                id = "demo_ev_social",
                userId = "demo_user",
                title = "周日咖啡馆读书与同城交友局",
                category = EventCategory.SOCIAL.name,
                eventDate = "2027-01-12 14:30",
                meetingPoint = "静安公园旁青柠庭院咖啡",
                leaderPhone = "13700137000",
                capacity = 18L,
                tiers = listOf(
                    TicketTier("含手冲饮品单人位", 68L, 18L).encode(),
                ),
                disclaimerText = DEFAULT_DISCLAIMER,
                noticeExtra = RefundPolicy.applyTag("请携带一本近期读过并想分享的书籍，现场准点破冰。", RefundPolicy.FULL),
                status = EventStatus.ACTIVE.name,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
            ),
        )

        private fun createSampleRegistrations(): List<Registration> {
            val now = System.currentTimeMillis()
            return listOf(
                Registration(
                    id = "demo_reg_1",
                    userId = "demo_user",
                    eventId = "demo_ev_hike",
                    eventTitle = "莫干山环线轻徒步（新手友好）",
                    nickname = "山野阿杰",
                    realName = "林杰",
                    phone = "13812345678",
                    tierName = "早鸟含往返车位 · 人民广场南门",
                    amountYuan = 128L,
                    status = OrderStatus.PAID.name,
                    disclaimerAccepted = true,
                    checkedIn = true,
                    expiresAtMillis = now + 60_000L,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now(),
                ),
                Registration(
                    id = "demo_reg_2",
                    userId = "demo_user",
                    eventId = "demo_ev_hike",
                    eventTitle = "莫干山环线轻徒步（新手友好）",
                    nickname = "晴天小鹿",
                    realName = "周雯",
                    phone = "13687654321",
                    tierName = "早鸟含往返车位 · 世纪大道B口",
                    amountYuan = 128L,
                    status = OrderStatus.PENDING.name,
                    disclaimerAccepted = true,
                    checkedIn = false,
                    expiresAtMillis = now + 12L * 60L * 1000L,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now(),
                ),
                Registration(
                    id = "demo_reg_3",
                    userId = "demo_user",
                    eventId = "demo_ev_hike",
                    eventTitle = "莫干山环线轻徒步（新手友好）",
                    nickname = "慢慢走",
                    realName = "陈浩",
                    phone = "13755667788",
                    tierName = "自驾集合位",
                    amountYuan = 58L,
                    status = OrderStatus.PENDING.name,
                    disclaimerAccepted = true,
                    checkedIn = false,
                    expiresAtMillis = now - 90_000L,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now(),
                ),
                Registration(
                    id = "demo_reg_4",
                    userId = "demo_user",
                    eventId = "demo_ev_camp",
                    eventTitle = "千岛湖畔星空露营交友局",
                    nickname = "晚风咖啡",
                    realName = "苏婷",
                    phone = "13522334455",
                    tierName = "自带帐篷位",
                    amountYuan = 168L,
                    status = OrderStatus.PAID.name,
                    disclaimerAccepted = true,
                    checkedIn = false,
                    expiresAtMillis = now + 60_000L,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now(),
                ),
                Registration(
                    id = "demo_reg_5",
                    userId = "demo_user",
                    eventId = "demo_ev_social",
                    eventTitle = "周日咖啡馆读书与同城交友局",
                    nickname = "书页折角",
                    realName = "王明",
                    phone = "13966778899",
                    tierName = "含手冲饮品单人位",
                    amountYuan = 68L,
                    status = OrderStatus.EXPIRED.name,
                    disclaimerAccepted = true,
                    checkedIn = false,
                    expiresAtMillis = now - 10L * 60L * 1000L,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now(),
                ),
            )
        }

        private fun createSampleLeads(): List<OrganizerLead> = listOf(
            OrganizerLead(
                id = "demo_lead_1",
                userId = "demo_user",
                name = "周末去野·阿凯",
                channel = "小红书",
                activityType = "户外徒步",
                frequency = "每周1场 / 35人",
                currentTool = "群接龙 + 手工Excel",
                willingStatus = WillingStatus.WILLING_TRY.name,
                notes = "最头疼有人占位不付款，每次活动后对账要花2小时，同意下周试用。",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
            ),
            OrganizerLead(
                id = "demo_lead_2",
                userId = "demo_user",
                name = "林间露营社",
                channel = "私域群",
                activityType = "露营",
                frequency = "每月2场 / 25人",
                currentTool = "微信私转 + 备注表",
                willingStatus = WillingStatus.INTERESTED.name,
                notes = "关心资金不走二清，要求页面写清免责与退款规则。",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
            ),
            OrganizerLead(
                id = "demo_lead_3",
                userId = "demo_user",
                name = "慢读同城小馆",
                channel = "小红书",
                activityType = "读书会",
                frequency = "双周1场 / 16人",
                currentTool = "表单工具",
                willingStatus = WillingStatus.CONTACTED.name,
                notes = "已发原文私信话术，等待回复活动痛点。",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
            ),
        )
    }
}
