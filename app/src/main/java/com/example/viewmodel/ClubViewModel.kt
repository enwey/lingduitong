package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClubEvent
import com.example.data.ClubRepository
import com.example.data.EventCategory
import com.example.data.EventStatus
import com.example.data.NoticeLogEntry
import com.example.data.OrderStatus
import com.example.data.OrganizerLead
import com.example.data.RefundCalculation
import com.example.data.RefundRecord
import com.example.data.Registration
import com.example.data.ReminderSchedule
import com.example.data.TicketTier
import com.example.data.WaitlistEntry
import com.example.data.WillingStatus
import com.example.data.extractBaseTierName
import com.example.data.tierUsedCount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class ClubViewModel(
    private val repository: ClubRepository,
    val currentUserId: String,
) : ViewModel(), ClubController {

    override val isDemoMode: Boolean = false

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    override val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    override val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _autoReleaseEnabled = MutableStateFlow(false)
    override val autoReleaseEnabled: StateFlow<Boolean> = _autoReleaseEnabled.asStateFlow()

    private val _reminderSchedule = MutableStateFlow(ReminderSchedule())
    override val reminderSchedule: StateFlow<ReminderSchedule> = _reminderSchedule.asStateFlow()

    private val _noticeLogs = MutableStateFlow<List<NoticeLogEntry>>(emptyList())
    override val noticeLogs: StateFlow<List<NoticeLogEntry>> = _noticeLogs.asStateFlow()

    private val _sevenStepDone = MutableStateFlow<Set<Int>>(emptySet())
    override val sevenStepDone: StateFlow<Set<Int>> = _sevenStepDone.asStateFlow()

    private val _riskChecked = MutableStateFlow<Set<Int>>(emptySet())
    override val riskChecked: StateFlow<Set<Int>> = _riskChecked.asStateFlow()

    private val _waitlist = MutableStateFlow<List<WaitlistEntry>>(emptyList())
    override val waitlist: StateFlow<List<WaitlistEntry>> = _waitlist.asStateFlow()

    private val _refundRecords = MutableStateFlow<List<RefundRecord>>(emptyList())
    override val refundRecords: StateFlow<List<RefundRecord>> = _refundRecords.asStateFlow()

    private val _signedRegIds = MutableStateFlow<Set<String>>(emptySet())
    override val signedRegIds: StateFlow<Set<String>> = _signedRegIds.asStateFlow()

    private val _emergencyContacts = MutableStateFlow<Map<String, String>>(emptyMap())
    override val emergencyContacts: StateFlow<Map<String, String>> = _emergencyContacts.asStateFlow()

    override val eventsState: StateFlow<UiState<List<ClubEvent>>> =
        repository.observeEvents(currentUserId)
            .map<List<ClubEvent>, UiState<List<ClubEvent>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing events", rootError)
                emit(UiState.Error(rootError.message ?: "读取活动列表失败"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    override val registrationsState: StateFlow<UiState<List<Registration>>> =
        repository.observeRegistrations(currentUserId)
            .map<List<Registration>, UiState<List<Registration>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing registrations", rootError)
                emit(UiState.Error(rootError.message ?: "读取报名清单失败"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    override val leadsState: StateFlow<UiState<List<OrganizerLead>>> =
        repository.observeLeads(currentUserId)
            .map<List<OrganizerLead>, UiState<List<OrganizerLead>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing leads", rootError)
                emit(UiState.Error(rootError.message ?: "读取主理人访谈表失败"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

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
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createEvent(
                userId = currentUserId,
                title = title,
                category = category,
                eventDate = eventDate,
                meetingPoint = meetingPoint,
                leaderPhone = leaderPhone,
                capacity = capacity,
                tiers = tiers,
                disclaimerText = disclaimerText,
                noticeExtra = noticeExtra,
            )
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.tryEmit("活动已发布")
                onSuccess()
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "发布失败，请检查输入")
            }
        }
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
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateEvent(
                userId = currentUserId,
                eventId = eventId,
                title = title,
                category = category,
                eventDate = eventDate,
                meetingPoint = meetingPoint,
                leaderPhone = leaderPhone,
                capacity = capacity,
                tiers = tiers,
                disclaimerText = disclaimerText,
                noticeExtra = noticeExtra,
            )
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.tryEmit("活动信息已更新")
                onSuccess()
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "更新失败")
            }
        }
    }

    override fun deleteEvent(eventId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteEvent(currentUserId, eventId)
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.tryEmit("活动已删除")
                onSuccess()
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "删除失败")
            }
        }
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
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateEventNotice(
                userId = currentUserId,
                eventId = eventId,
                meetingPoint = meetingPoint,
                leaderPhone = leaderPhone,
                noticeExtra = noticeExtra,
                disclaimerText = disclaimerText,
            )
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.tryEmit("通知模板已保存")
                onSuccess()
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "保存失败")
            }
        }
    }

    override fun updateEventStatus(eventId: String, status: EventStatus) {
        viewModelScope.launch {
            val result = repository.updateEventStatus(currentUserId, eventId, status)
            result.onSuccess {
                _toastMessage.tryEmit("活动状态已更新为：${status.label}")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "状态更新失败")
            }
        }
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
        val currentOrders = (registrationsState.value as? UiState.Success)?.data.orEmpty()
        val eventOrders = currentOrders.filter { it.eventId == event.id }
        val activeTotal = eventOrders.count {
            it.parsedStatus == OrderStatus.PAID || it.parsedStatus == OrderStatus.PENDING
        }
        if (activeTotal >= event.capacity) {
            _toastMessage.tryEmit("总名额已满，请加入候补队列")
            return
        }
        val baseTier = extractBaseTierName(tierName)
        val matchedTier = event.parsedTiers.firstOrNull { it.name == baseTier }
        if (matchedTier != null && tierUsedCount(matchedTier.name, eventOrders) >= matchedTier.quota) {
            _toastMessage.tryEmit("「${matchedTier.name}」规格已满员，请切换规格或加入候补")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createRegistration(
                userId = currentUserId,
                event = event,
                nickname = nickname,
                realName = realName,
                phone = phone,
                tierName = tierName,
                amountYuan = amountYuan,
                disclaimerAccepted = disclaimerAccepted,
            )
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.tryEmit("已锁定名额 15 分钟，请催付确认")
                onSuccess()
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "报名提交失败")
            }
        }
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
            id = "wl_${UUID.randomUUID().toString().take(6)}",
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
        viewModelScope.launch {
            repository.transitionOrderStatus(currentUserId, regId, OrderStatus.PAID)
                .onSuccess { _toastMessage.tryEmit("已确认收款") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "操作失败") }
        }
    }

    override fun releaseOrder(regId: String) {
        viewModelScope.launch {
            repository.transitionOrderStatus(currentUserId, regId, OrderStatus.EXPIRED)
                .onSuccess { _toastMessage.tryEmit("名额已释放") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "释放失败") }
        }
    }

    override fun relockOrder(regId: String) {
        viewModelScope.launch {
            val newExpiry = System.currentTimeMillis() + 15L * 60L * 1000L
            repository.transitionOrderStatus(currentUserId, regId, OrderStatus.PENDING, newExpiry)
                .onSuccess { _toastMessage.tryEmit("已重新锁位 15 分钟") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "操作失败") }
        }
    }

    override fun refundOrder(regId: String) {
        viewModelScope.launch {
            repository.transitionOrderStatus(currentUserId, regId, OrderStatus.REFUNDED)
                .onSuccess { _toastMessage.tryEmit("已登记退款，名额已空出") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "退款登记失败") }
        }
    }

    override fun refundOrderWithRule(reg: Registration, calculation: RefundCalculation) {
        viewModelScope.launch {
            repository.transitionOrderStatus(currentUserId, reg.id, OrderStatus.REFUNDED)
                .onSuccess {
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
                .onFailure { _toastMessage.tryEmit(it.message ?: "退款登记失败") }
        }
    }

    override fun toggleCheckIn(regId: String, checkedIn: Boolean) {
        viewModelScope.launch {
            repository.toggleCheckIn(currentUserId, regId, checkedIn)
                .onSuccess { _toastMessage.tryEmit(if (checkedIn) "已核销上车" else "已取消核销") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "核销失败") }
        }
    }

    override fun releaseExpiredBatch(expiredIds: List<String>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.releaseExpiredOrders(currentUserId, expiredIds)
            _isBusy.value = false
            result.onSuccess { count ->
                _toastMessage.tryEmit("已自动释放 $count 个超时锁位")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "批量释放失败")
            }
        }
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
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createLead(
                userId = currentUserId,
                name = name,
                channel = channel,
                activityType = activityType,
                frequency = frequency,
                currentTool = currentTool,
                willingStatus = willingStatus,
                notes = notes,
            )
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.tryEmit("已记录主理人访谈")
                onSuccess()
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "保存失败")
            }
        }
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
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateLead(
                userId = currentUserId,
                leadId = leadId,
                name = name,
                channel = channel,
                activityType = activityType,
                frequency = frequency,
                currentTool = currentTool,
                willingStatus = willingStatus,
                notes = notes,
            )
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.tryEmit("访谈记录已更新")
                onSuccess()
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "更新失败")
            }
        }
    }

    override fun updateLeadStatus(leadId: String, status: WillingStatus) {
        viewModelScope.launch {
            repository.updateLeadStatus(currentUserId, leadId, status)
                .onSuccess { _toastMessage.tryEmit("已更新为：${status.label}") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "更新失败") }
        }
    }

    override fun deleteLead(leadId: String) {
        viewModelScope.launch {
            repository.deleteLead(currentUserId, leadId)
                .onSuccess { _toastMessage.tryEmit("已删除访谈记录") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "删除失败") }
        }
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
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.loadDemoPack(currentUserId)
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.tryEmit("已载入演示活动、锁位订单与访谈样例")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "载入演示数据失败")
            }
        }
    }

    override fun emitToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    private companion object {
        const val TAG = "ClubVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
