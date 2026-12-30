package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ClubRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("请先使用 Google 账号登录")

    fun observeEvents(userId: String): Flow<List<ClubEvent>> = flow {
        val path = "users/$userId/events"
        emitAll(
            db.collection("users").document(userId).collection("events")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClubEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, path, userId)
                    throw error
                }
        )
    }

    fun observeRegistrations(userId: String): Flow<List<Registration>> = flow {
        val path = "users/$userId/registrations"
        emitAll(
            db.collection("users").document(userId).collection("registrations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Registration::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, path, userId)
                    throw error
                }
        )
    }

    fun observeLeads(userId: String): Flow<List<OrganizerLead>> = flow {
        val path = "users/$userId/leads"
        emitAll(
            db.collection("users").document(userId).collection("leads")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OrganizerLead::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, path, userId)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    suspend fun createEvent(
        userId: String,
        title: String,
        category: EventCategory,
        eventDate: String,
        meetingPoint: String,
        leaderPhone: String,
        capacity: Long,
        tiers: List<TicketTier>,
        disclaimerText: String,
        noticeExtra: String,
    ): Result<String> {
        var docPath = "users/$userId/events"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            val cleanTitle = title.trim()
            val cleanDate = eventDate.trim()
            val cleanPoint = meetingPoint.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 60) { "活动标题需在 1–60 字之间" }
            require(cleanDate.isNotEmpty() && cleanDate.length <= 40) { "请填写出发时间（40 字内）" }
            require(cleanPoint.isNotEmpty() && cleanPoint.length <= 100) { "请填写集合上车点（100 字内）" }
            require(capacity in 1L..500L) { "总名额需在 1–500 人之间" }
            val encodedTiers = tiers.take(6).map { it.encode() }
            val docRef = db.collection("users").document(uid).collection("events").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "eventDate" to cleanDate,
                "meetingPoint" to cleanPoint,
                "leaderPhone" to leaderPhone.trim().take(30),
                "capacity" to capacity,
                "tiers" to encodedTiers,
                "disclaimerText" to disclaimerText.trim().take(500),
                "noticeExtra" to noticeExtra.trim().take(400),
                "status" to EventStatus.ACTIVE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEvent(
        userId: String,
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
    ): Result<Unit> {
        val docPath = "users/$userId/events/$eventId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            val cleanTitle = title.trim()
            val cleanDate = eventDate.trim()
            val cleanPoint = meetingPoint.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 60) { "活动标题需在 1–60 字之间" }
            require(cleanDate.isNotEmpty() && cleanDate.length <= 40) { "请填写出发时间（40 字内）" }
            require(cleanPoint.isNotEmpty() && cleanPoint.length <= 100) { "请填写集合上车点（100 字内）" }
            require(capacity in 1L..500L) { "总名额需在 1–500 人之间" }
            db.document(docPath).update(
                mapOf(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "eventDate" to cleanDate,
                    "meetingPoint" to cleanPoint,
                    "leaderPhone" to leaderPhone.trim().take(30),
                    "capacity" to capacity,
                    "tiers" to tiers.take(6).map { it.encode() },
                    "disclaimerText" to disclaimerText.trim().take(500),
                    "noticeExtra" to noticeExtra.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(
        userId: String,
        eventId: String,
    ): Result<Unit> {
        val docPath = "users/$userId/events/$eventId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEventNotice(
        userId: String,
        eventId: String,
        meetingPoint: String,
        leaderPhone: String,
        noticeExtra: String,
        disclaimerText: String,
    ): Result<Unit> {
        val docPath = "users/$userId/events/$eventId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            val cleanPoint = meetingPoint.trim()
            require(eventId.isNotBlank()) { "活动 ID 不能为空" }
            require(cleanPoint.isNotEmpty() && cleanPoint.length <= 100) { "集合上车点需在 1–100 字之间" }
            db.document(docPath).update(
                mapOf(
                    "meetingPoint" to cleanPoint,
                    "leaderPhone" to leaderPhone.trim().take(30),
                    "noticeExtra" to noticeExtra.trim().take(400),
                    "disclaimerText" to disclaimerText.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEventStatus(
        userId: String,
        eventId: String,
        status: EventStatus,
    ): Result<Unit> {
        val docPath = "users/$userId/events/$eventId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            db.document(docPath).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createRegistration(
        userId: String,
        event: ClubEvent,
        nickname: String,
        realName: String,
        phone: String,
        tierName: String,
        amountYuan: Long,
        disclaimerAccepted: Boolean,
        markPaidImmediately: Boolean = false,
        customExpiresAtMillis: Long? = null,
    ): Result<Unit> {
        var docPath = "users/$userId/registrations"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            val cleanNick = nickname.trim()
            val cleanReal = realName.trim()
            val cleanPhone = phone.trim()
            val cleanTier = tierName.trim()
            require(event.id.isNotBlank()) { "活动无效" }
            require(cleanNick.isNotEmpty() && cleanNick.length <= 40) { "请填写网名（40 字内）" }
            require(cleanReal.isNotEmpty() && cleanReal.length <= 30) { "请填写真实姓名（30 字内）" }
            require(cleanPhone.isNotEmpty() && cleanPhone.length <= 25) { "请填写联系电话（25 字内）" }
            require(cleanTier.isNotEmpty() && cleanTier.length <= 40) { "请选择票种规格" }
            require(amountYuan in 0L..100000L) { "金额超出合理范围" }
            require(disclaimerAccepted) { "需确认活动免责声明后才可提交报名" }
            val docRef = db.collection("users").document(uid).collection("registrations").document()
            docPath = docRef.path
            val status = if (markPaidImmediately) OrderStatus.PAID else OrderStatus.PENDING
            val expiresAt = customExpiresAtMillis ?: (System.currentTimeMillis() + LOCK_DURATION_MILLIS)
            val payload = mapOf(
                "userId" to uid,
                "eventId" to event.id,
                "eventTitle" to event.title.take(60),
                "nickname" to cleanNick,
                "realName" to cleanReal,
                "phone" to cleanPhone,
                "tierName" to cleanTier,
                "amountYuan" to amountYuan,
                "status" to status.name,
                "disclaimerAccepted" to true,
                "checkedIn" to false,
                "expiresAtMillis" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun transitionOrderStatus(
        userId: String,
        regId: String,
        newStatus: OrderStatus,
        newExpiresAtMillis: Long? = null,
    ): Result<Unit> {
        val docPath = "users/$userId/registrations/$regId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            val fields = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (newExpiresAtMillis != null && newStatus == OrderStatus.PENDING) {
                fields["expiresAtMillis"] = newExpiresAtMillis
            }
            db.document(docPath).update(fields).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCheckIn(
        userId: String,
        regId: String,
        checkedIn: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/registrations/$regId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            db.document(docPath).update(
                mapOf(
                    "checkedIn" to checkedIn,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun releaseExpiredOrders(
        userId: String,
        expiredIds: List<String>,
    ): Result<Int> {
        if (expiredIds.isEmpty()) return Result.success(0)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            val batch = db.batch()
            expiredIds.take(40).forEach { regId ->
                val ref = db.collection("users").document(uid).collection("registrations").document(regId)
                batch.update(
                    ref,
                    mapOf(
                        "status" to OrderStatus.EXPIRED.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(expiredIds.size.coerceAtMost(40))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId/registrations")
            Result.failure(e)
        }
    }

    suspend fun createLead(
        userId: String,
        name: String,
        channel: String,
        activityType: String,
        frequency: String,
        currentTool: String,
        willingStatus: WillingStatus,
        notes: String,
    ): Result<Unit> {
        var docPath = "users/$userId/leads"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 40) { "请填写主理人昵称（40 字内）" }
            val docRef = db.collection("users").document(uid).collection("leads").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "channel" to if (channel in LEAD_CHANNELS) channel else "小红书",
                "activityType" to if (activityType in LEAD_ACTIVITY_TYPES) activityType else "其他",
                "frequency" to frequency.trim().take(40),
                "currentTool" to currentTool.trim().take(60),
                "willingStatus" to willingStatus.name,
                "notes" to notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLeadStatus(
        userId: String,
        leadId: String,
        willingStatus: WillingStatus,
    ): Result<Unit> {
        val docPath = "users/$userId/leads/$leadId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            db.document(docPath).update(
                mapOf(
                    "willingStatus" to willingStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLead(
        userId: String,
        leadId: String,
        name: String,
        channel: String,
        activityType: String,
        frequency: String,
        currentTool: String,
        willingStatus: WillingStatus,
        notes: String,
    ): Result<Unit> {
        val docPath = "users/$userId/leads/$leadId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 40) { "请填写主理人昵称（40 字内）" }
            db.document(docPath).update(
                mapOf(
                    "name" to cleanName,
                    "channel" to if (channel in LEAD_CHANNELS) channel else "小红书",
                    "activityType" to if (activityType in LEAD_ACTIVITY_TYPES) activityType else "其他",
                    "frequency" to frequency.trim().take(40),
                    "currentTool" to currentTool.trim().take(60),
                    "willingStatus" to willingStatus.name,
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLead(userId: String, leadId: String): Result<Unit> {
        val docPath = "users/$userId/leads/$leadId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadDemoPack(userId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "登录账号已变更" }
            val now = System.currentTimeMillis()
            val hikeId = createEvent(
                userId = uid,
                title = "莫干山环线轻徒步（新手友好）",
                category = EventCategory.HIKE,
                eventDate = "2027-01-03 07:30",
                meetingPoint = "人民广场南门集合大巴站",
                leaderPhone = "13800138000",
                capacity = 30L,
                tiers = listOf(
                    TicketTier("早鸟含往返车位", 128L, 20L),
                    TicketTier("自驾集合位", 58L, 10L),
                ),
                disclaimerText = DEFAULT_DISCLAIMER,
                noticeExtra = DEFAULT_NOTICE_EXTRA,
            ).getOrThrow()

            val campId = createEvent(
                userId = uid,
                title = "千岛湖畔星空露营交友局",
                category = EventCategory.CAMP,
                eventDate = "2027-01-09 14:00",
                meetingPoint = "营地游客中心东侧草坪",
                leaderPhone = "13900139000",
                capacity = 24L,
                tiers = listOf(
                    TicketTier("自带帐篷位", 168L, 12L),
                    TicketTier("拎包入住双人帐", 328L, 12L),
                ),
                disclaimerText = DEFAULT_DISCLAIMER,
                noticeExtra = "含晚间围炉煮茶与桌游破冰，请自备洗漱用品与保暖睡袋。",
            ).getOrThrow()

            val hikeEvent = ClubEvent(id = hikeId, title = "莫干山环线轻徒步（新手友好）")
            val campEvent = ClubEvent(id = campId, title = "千岛湖畔星空露营交友局")

            createRegistration(
                userId = uid, event = hikeEvent,
                nickname = "山野阿杰", realName = "林杰", phone = "13812345678",
                tierName = "早鸟含往返车位", amountYuan = 128L,
                disclaimerAccepted = true, markPaidImmediately = true,
            ).getOrThrow()
            createRegistration(
                userId = uid, event = hikeEvent,
                nickname = "晴天小鹿", realName = "周雯", phone = "13687654321",
                tierName = "早鸟含往返车位", amountYuan = 128L,
                disclaimerAccepted = true, markPaidImmediately = false,
                customExpiresAtMillis = now + 11L * 60L * 1000L,
            ).getOrThrow()
            createRegistration(
                userId = uid, event = hikeEvent,
                nickname = "慢慢走", realName = "陈浩", phone = "13755667788",
                tierName = "自驾集合位", amountYuan = 58L,
                disclaimerAccepted = true, markPaidImmediately = false,
                customExpiresAtMillis = now - 60L * 1000L,
            ).getOrThrow()
            createRegistration(
                userId = uid, event = campEvent,
                nickname = "晚风咖啡", realName = "苏婷", phone = "13522334455",
                tierName = "自带帐篷位", amountYuan = 168L,
                disclaimerAccepted = true, markPaidImmediately = true,
            ).getOrThrow()

            createLead(
                userId = uid, name = "周末去野·阿凯", channel = "小红书",
                activityType = "户外徒步", frequency = "每周1场 / 35人",
                currentTool = "群接龙 + 手工Excel", willingStatus = WillingStatus.WILLING_TRY,
                notes = "最头疼有人占位不付款，每次活动后对账要花2小时，同意下周试用。",
            ).getOrThrow()
            createLead(
                userId = uid, name = "林间露营社", channel = "私域群",
                activityType = "露营", frequency = "每月2场 / 25人",
                currentTool = "微信私转 + 备注表", willingStatus = WillingStatus.INTERESTED,
                notes = "关心资金不走二清，要求页面写清免责与退款规则。",
            ).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
