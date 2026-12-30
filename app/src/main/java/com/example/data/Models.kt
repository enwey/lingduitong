package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class EventCategory(
    val label: String,
    @param:DrawableRes val coverRes: Int,
) {
    HIKE("户外徒步", R.drawable.img_event_hike),
    CAMP("露营过夜", R.drawable.img_event_camp),
    SOCIAL("兴趣交友", R.drawable.img_event_social);

    companion object {
        fun fromRaw(raw: String?): EventCategory =
            entries.firstOrNull { it.name == raw } ?: HIKE
    }
}

enum class EventStatus(val label: String) {
    ACTIVE("报名中"),
    COMPLETED("已结束"),
    ARCHIVED("已归档");

    companion object {
        fun fromRaw(raw: String?): EventStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class OrderStatus(val label: String) {
    PENDING("锁位中"),
    PAID("已付款"),
    EXPIRED("已释放"),
    REFUNDED("已退款");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class WillingStatus(val label: String) {
    CONTACTED("已私聊"),
    INTERESTED("有兴趣"),
    WILLING_TRY("愿试用"),
    DECLINED("暂不需");

    companion object {
        fun fromRaw(raw: String?): WillingStatus =
            entries.firstOrNull { it.name == raw } ?: CONTACTED
    }
}

data class TicketTier(
    val name: String,
    val priceYuan: Long,
    val quota: Long,
) {
    fun encode(): String = "${name.replace("|", "/")}|${priceYuan.coerceAtLeast(0L)}|${quota.coerceAtLeast(1L)}"

    companion object {
        fun decode(raw: String): TicketTier? {
            val parts = raw.split("|")
            if (parts.size != 3) return null
            val name = parts[0].trim()
            if (name.isEmpty()) return null
            val price = parts[1].toLongOrNull() ?: 0L
            val quota = parts[2].toLongOrNull() ?: 1L
            return TicketTier(name, price.coerceAtLeast(0L), quota.coerceAtLeast(1L))
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ClubEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = EventCategory.HIKE.name,
    val eventDate: String = "",
    val meetingPoint: String = "",
    val leaderPhone: String = "",
    val capacity: Long = 20L,
    val tiers: List<String> = emptyList(),
    val disclaimerText: String = DEFAULT_DISCLAIMER,
    val noticeExtra: String = "",
    val status: String = EventStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCategory: EventCategory get() = EventCategory.fromRaw(category)
    val parsedStatus: EventStatus get() = EventStatus.fromRaw(status)
    val parsedTiers: List<TicketTier> get() = tiers.mapNotNull { TicketTier.decode(it) }
}

@Keep
@IgnoreExtraProperties
data class Registration(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventId: String = "",
    val eventTitle: String = "",
    val nickname: String = "",
    val realName: String = "",
    val phone: String = "",
    val tierName: String = "",
    val amountYuan: Long = 0L,
    val status: String = OrderStatus.PENDING.name,
    val disclaimerAccepted: Boolean = false,
    val checkedIn: Boolean = false,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class OrganizerLead(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val channel: String = "小红书",
    val activityType: String = "户外徒步",
    val frequency: String = "",
    val currentTool: String = "",
    val willingStatus: String = WillingStatus.CONTACTED.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedWillingStatus: WillingStatus get() = WillingStatus.fromRaw(willingStatus)
}

const val DEFAULT_DISCLAIMER =
    "本工具仅提供报名信息整理与对账辅助，活动组织、路线安全与保险配置责任归活动主理人。参加者确认自身健康状况适合参与并自愿承担户外风险。"

const val DEFAULT_NOTICE_EXTRA =
    "请提前15分钟到达上车点签到，穿防滑徒步鞋，备1.5L饮水与防风外套；迟到过时不候，临时退出请私聊领队。"

const val LOCK_DURATION_MILLIS = 15L * 60L * 1000L

const val OUTREACH_SCRIPT =
    "哈喽老师！看你最近一直在带同城活动，想请教一下：如果有一个小工具，不用你自己手动统计接龙，支持15分钟不付款自动释放名额、一键导出含网名/实名/电话的对账单、还能一键生成上车通知文案，报名费直接进你自己合规账户，按人头只扣1元工具费（高频也可¥199/年），你下一场活动愿不愿意免费试跑一次？"

val LEAD_CHANNELS = listOf("小红书", "私域群", "闲鱼", "朋友推荐")
val LEAD_ACTIVITY_TYPES = listOf("户外徒步", "露营", "读书会", "红娘交友", "其他")

fun maskPhone(phone: String): String {
    val trimmed = phone.trim()
    return if (trimmed.length >= 7) {
        trimmed.take(3) + "****" + trimmed.takeLast(4)
    } else if (trimmed.length > 2) {
        trimmed.first() + "***" + trimmed.last()
    } else {
        trimmed
    }
}

fun formatCountdown(remainingMillis: Long): String {
    if (remainingMillis <= 0L) return "已超时"
    val totalSeconds = remainingMillis / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

fun buildNoticeText(
    event: ClubEvent,
    paidCount: Int,
    lockedCount: Int,
): String {
    val seatsLeft = (event.capacity - paidCount - lockedCount).coerceAtLeast(0L)
    val tiersText = if (event.parsedTiers.isNotEmpty()) {
        event.parsedTiers.joinToString(" / ") { "${it.name} ¥${it.priceYuan}" }
    } else {
        "统一规格"
    }
    val stops = parsePickupPoints(event.meetingPoint)
    val stopLine = if (stops.size > 1) stops.joinToString(" / ") else stops.first()
    val policy = RefundPolicy.parseFromNoticeExtra(event.noticeExtra)
    val cleanExtra = RefundPolicy.stripTag(event.noticeExtra)
    return buildString {
        appendLine("【上车集合提醒】${event.title}")
        appendLine("📅 出发时间：${event.eventDate}")
        appendLine("📍 集合上车点：$stopLine")
        if (event.leaderPhone.isNotBlank()) {
            appendLine("📞 领队电话：${event.leaderPhone}")
        }
        appendLine("🎫 费用规格：$tiersText")
        appendLine("🪑 当前名额：已确认 ${paidCount}/${event.capacity}（锁位中 $lockedCount，余 $seatsLeft）")
        appendLine("↩️ 退改规则：${policy.title}（${policy.summary}）")
        if (cleanExtra.isNotBlank()) {
            appendLine("🎒 出行提示：$cleanExtra")
        }
        appendLine("⚠️ 免责提示：${event.disclaimerText}")
    }.trim()
}

private fun csvEscape(value: String): String {
    val escaped = value.replace("\"", "\"\"")
    return "\"$escaped\""
}

fun buildReconciliationCsv(registrations: List<Registration>): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
    val header = "活动名称,网名,实名,电话,规格,实付金额(元),预估工具费(元),订单状态,免责确认,核销状态,下单时间"
    val lines = registrations.map { reg ->
        val fee = if (reg.parsedStatus == OrderStatus.PAID) "1" else "0"
        val disclaimer = if (reg.disclaimerAccepted) "已确认" else "未确认"
        val checkIn = if (reg.checkedIn) "已上车" else "未核销"
        val created = fmt.format(Date((reg.createdAt ?: Timestamp.now()).toDate().time))
        listOf(
            csvEscape(reg.eventTitle),
            csvEscape(reg.nickname),
            csvEscape(reg.realName),
            csvEscape(reg.phone),
            csvEscape(reg.tierName),
            reg.amountYuan.toString(),
            fee,
            csvEscape(reg.parsedStatus.label),
            csvEscape(disclaimer),
            csvEscape(checkIn),
            csvEscape(created),
        ).joinToString(",")
    }
    // Include UTF-8 BOM so Excel opens Chinese headers without garbled text
    return "\uFEFF" + (listOf(header) + lines).joinToString("\n")
}

data class NoticeLogEntry(
    val id: String,
    val eventTitle: String,
    val channelLabel: String,
    val sentAtText: String,
    val summary: String,
)

data class ReminderSchedule(
    val before24h: Boolean = true,
    val before2h: Boolean = true,
    val onChange: Boolean = true,
)

data class SevenStepItem(
    val step: Int,
    val title: String,
    val detail: String,
)

data class RiskItem(
    val title: String,
    val detail: String,
)

val SEVEN_STEPS: List<SevenStepItem> = listOf(
    SevenStepItem(1, "聊 10 位主理人验证需求", "小红书搜同城周末去哪儿/户外/露营，满 3 位愿试用再重投入。"),
    SevenStepItem(2, "只做 MVP 四件套", "多规格报名、15 分钟锁位释放、CSV 对账导出、定时上车提醒。"),
    SevenStepItem(3, "收款合规不二清", "走微信分账或合规代收直接进主理人账户，页面写清免责声明。"),
    SevenStepItem(4, "找种子领队免费试跑", "陪跑一场完整活动，验证对账效率提升并收集转介绍。"),
    SevenStepItem(5, "按频率透明收费", "原文预估 ¥1/单或 ¥199/年专业版，收款前明确退款与投诉归属。"),
    SevenStepItem(6, "三条渠道获客", "闲鱼发合规产品帖、小红书发运营干货、私域群定向谈试用。"),
    SevenStepItem(7, "盯紧复办与续费", "每周看流水、活跃主理人数与复办率，攒到 10 位长期客户前别扩招。"),
)

val RISK_CHECKLIST: List<RiskItem> = listOf(
    RiskItem("防范资金二清红线", "报名费切勿先进个人账户再转账，正式收款必须走合规分账或第三方代收。"),
    RiskItem("明确活动安全责任边界", "报名页已内置免责勾选，高风险户外活动建议提示主理人配置户外保险。"),
    RiskItem("保护参与者实名隐私", "名单含实名与电话，默认脱敏展示，导出后提醒勿发至公开微信群。"),
    RiskItem("提前核验微信类目资质", "上线小程序前确认服务类目、模板消息与支付商户资质要求。"),
)

fun buildPromoPosterText(
    event: ClubEvent,
    paidCount: Int,
    lockedCount: Int,
): String {
    val seatsLeft = (event.capacity - paidCount - lockedCount).coerceAtLeast(0L)
    val minPrice = event.parsedTiers.minOfOrNull { it.priceYuan }
    val tiersSummary = if (event.parsedTiers.isNotEmpty()) {
        event.parsedTiers.joinToString("\n") { "  • ${it.name}：¥${it.priceYuan}/人（${it.quota}席）" }
    } else {
        "  • 标准席位：按活动页公示"
    }
    val stops = parsePickupPoints(event.meetingPoint)
    val stopLine = if (stops.size > 1) stops.joinToString(" / ") else stops.first()
    val policy = RefundPolicy.parseFromNoticeExtra(event.noticeExtra)
    val cleanExtra = RefundPolicy.stripTag(event.noticeExtra)
    return buildString {
        appendLine("【本周末同城招募】${event.title}")
        appendLine()
        appendLine("想逃离工位、结识同频伙伴？这场「${event.parsedCategory.label}」名额已开抢！")
        appendLine()
        appendLine("⏰ 集合时间：${event.eventDate}")
        appendLine("📍 上车地点：$stopLine")
        if (minPrice != null) {
            appendLine("💰 活动费用：¥$minPrice 起")
        }
        appendLine("🎫 票种规格：")
        appendLine(tiersSummary)
        appendLine("🔥 当前余位：仅剩 $seatsLeft / ${event.capacity} 席（下单锁位 15 分钟）")
        appendLine("↩️ 退改保障：${policy.title}（${policy.summary}）")
        if (cleanExtra.isNotBlank()) {
            appendLine()
            appendLine("🎒 贴心提示：$cleanExtra")
        }
        appendLine()
        appendLine("👉 评论区扣「报名」或私信领取报名入口 & 免责须知")
        appendLine("#同城周末去哪儿 #${event.parsedCategory.label} #同城兴趣社群")
    }.trim()
}

fun buildMaskedRosterText(
    title: String,
    registrations: List<Registration>,
): String {
    val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
    val header = "【$title】脱敏核对名单（共 ${registrations.size} 条，仅供领队内部核对）"
    val lines = registrations.mapIndexed { idx, reg ->
        val check = if (reg.checkedIn) "✓已上车" else "待核销"
        val timeText = fmt.format(Date((reg.createdAt ?: Timestamp.now()).toDate().time))
        "${idx + 1}. ${reg.nickname}（${reg.realName.take(1)}*）｜${maskPhone(reg.phone)}｜${reg.tierName} ¥${reg.amountYuan}｜${reg.parsedStatus.label}｜$check｜$timeText"
    }
    return (listOf(header, "") + lines).joinToString("\n")
}

data class RandomParticipant(
    val nickname: String,
    val realName: String,
    val phone: String,
)

private val SAMPLE_PARTICIPANTS = listOf(
    RandomParticipant("清风背包", "张明", "13823456781"),
    RandomParticipant("小满慢跑", "李欣", "13698765432"),
    RandomParticipant("星河露营", "王浩", "13911223344"),
    RandomParticipant("山谷咖啡", "赵雨", "13566778899"),
    RandomParticipant("云端摄友", "孙磊", "13733445566"),
    RandomParticipant("阿宁爱徒步", "周宁", "18655667788"),
    RandomParticipant("周末逃离", "吴涛", "15812349876"),
    RandomParticipant("松果读书", "陈思", "15088776655"),
)

fun sampleRandomParticipant(): RandomParticipant = SAMPLE_PARTICIPANTS.random()

// ---------------- Multi-Pickup Point & Tier Metadata Helpers ----------------

const val PICKUP_SEPARATOR = "｜"
const val TIER_PICKUP_SEPARATOR = " · "

fun parsePickupPoints(meetingPoint: String): List<String> {
    val items = meetingPoint
        .split("｜", "|", "；", ";")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    return if (items.isNotEmpty()) items else listOf(meetingPoint.trim().ifEmpty { "主集合点" })
}

fun encodePickupPoints(points: List<String>): String =
    points.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(PICKUP_SEPARATOR).take(100)

fun encodeTierWithPickup(baseTierName: String, pickupPoint: String?, hasMultipleStops: Boolean): String {
    val cleanTier = baseTierName.trim()
    val cleanStop = pickupPoint?.trim().orEmpty()
    val combined = if (hasMultipleStops && cleanStop.isNotEmpty()) {
        "$cleanTier$TIER_PICKUP_SEPARATOR$cleanStop"
    } else {
        cleanTier
    }
    return combined.take(40)
}

fun extractBaseTierName(encodedTierName: String): String =
    encodedTierName.substringBefore(TIER_PICKUP_SEPARATOR).trim()

fun extractPickupStop(encodedTierName: String): String? =
    if (encodedTierName.contains(TIER_PICKUP_SEPARATOR)) {
        encodedTierName.substringAfter(TIER_PICKUP_SEPARATOR).trim().ifEmpty { null }
    } else null

fun tierUsedCount(
    tierName: String,
    eventOrders: List<Registration>,
): Int = eventOrders.count { reg ->
    (reg.parsedStatus == OrderStatus.PAID || reg.parsedStatus == OrderStatus.PENDING) &&
        extractBaseTierName(reg.tierName) == tierName
}

// ---------------- Tiered Refund Policy & Auto-Calculation ----------------

data class RefundBracket(
    val label: String,
    val percent: Int,
    val note: String,
)

enum class RefundPolicy(
    val title: String,
    val summary: String,
    val tag: String,
    val brackets: List<RefundBracket>,
) {
    STRICT(
        title = "严格户外",
        summary = "72h全退 / 24-72h退50% / 24h内不退",
        tag = "[退改:STRICT]",
        brackets = listOf(
            RefundBracket("出发前 ≥72 小时", 100, "全额退回"),
            RefundBracket("出发前 24–72 小时", 50, "扣留 50% 车费/物料"),
            RefundBracket("出发前 <24 小时", 0, "不可退，建议转给候补"),
        ),
    ),
    FLEXIBLE(
        title = "宽松同城",
        summary = "24h全退 / 12-24h退50% / 12h内不退",
        tag = "[退改:FLEXIBLE]",
        brackets = listOf(
            RefundBracket("开场前 ≥24 小时", 100, "全额退回"),
            RefundBracket("开场前 12–24 小时", 50, "扣留 50% 场地费"),
            RefundBracket("开场前 <12 小时", 0, "不可退，可联系转让"),
        ),
    ),
    FULL(
        title = "全额可退",
        summary = "出发前随时全退 / 出发后不退",
        tag = "[退改:FULL]",
        brackets = listOf(
            RefundBracket("出发前随时取消", 100, "全额退回"),
            RefundBracket("已出发/已核销", 0, "已产生服务不退"),
        ),
    );

    companion object {
        fun parseFromNoticeExtra(noticeExtra: String): RefundPolicy =
            entries.firstOrNull { noticeExtra.contains(it.tag) } ?: STRICT

        fun stripTag(noticeExtra: String): String {
            var result = noticeExtra
            entries.forEach { result = result.replace(it.tag, "") }
            return result.trim()
        }

        fun applyTag(noticeExtra: String, policy: RefundPolicy): String {
            val clean = stripTag(noticeExtra)
            return if (clean.isEmpty()) policy.tag else "$clean\n${policy.tag}".take(400)
        }
    }
}

data class RefundCalculation(
    val originalYuan: Long,
    val refundYuan: Long,
    val retainedYuan: Long,
    val bracketLabel: String,
    val percent: Int,
)

fun calculateRefund(amountYuan: Long, bracket: RefundBracket): RefundCalculation {
    val safeAmount = amountYuan.coerceAtLeast(0L)
    val refund = ((safeAmount * bracket.percent) / 100.0).toLong().coerceIn(0L, safeAmount)
    return RefundCalculation(
        originalYuan = safeAmount,
        refundYuan = refund,
        retainedYuan = safeAmount - refund,
        bracketLabel = bracket.label,
        percent = bracket.percent,
    )
}

data class RefundRecord(
    val id: String,
    val regId: String,
    val eventTitle: String,
    val nickname: String,
    val realName: String,
    val originalYuan: Long,
    val refundYuan: Long,
    val retainedYuan: Long,
    val ruleLabel: String,
    val createdAtText: String,
)

// ---------------- Waitlist Queue Model ----------------

data class WaitlistEntry(
    val id: String,
    val eventId: String,
    val eventTitle: String,
    val nickname: String,
    val realName: String,
    val phone: String,
    val tierName: String,
    val pickupPoint: String,
    val amountYuan: Long,
    val emergencyContact: String,
    val hasSignature: Boolean,
    val createdAtMillis: Long,
    val createdAtText: String,
)

// ---------------- Insurance Template CSV Export ----------------

fun buildInsuranceCsv(
    events: List<ClubEvent>,
    registrations: List<Registration>,
    emergencyContacts: Map<String, String>,
    signedRegIds: Set<String>,
): String {
    val eventMap = events.associateBy { it.id }
    val header = "活动名称,出发日期,真实姓名,联系电话,紧急联系人,上车点,票种规格,免责手写签署,证件类型(待填),证件号码(投保前补填)"
    val paidOrLocked = registrations.filter {
        it.parsedStatus == OrderStatus.PAID || it.parsedStatus == OrderStatus.PENDING
    }
    val lines = paidOrLocked.map { reg ->
        val ev = eventMap[reg.eventId]
        val pickup = extractPickupStop(reg.tierName)
            ?: ev?.let { parsePickupPoints(it.meetingPoint).firstOrNull() }
            ?: ""
        val emergency = emergencyContacts[reg.id].orEmpty()
        val signedText = if (reg.id in signedRegIds) "已手写签署" else if (reg.disclaimerAccepted) "已勾选同意" else "未确认"
        listOf(
            csvEscape(reg.eventTitle),
            csvEscape(ev?.eventDate.orEmpty()),
            csvEscape(reg.realName),
            csvEscape(reg.phone),
            csvEscape(emergency),
            csvEscape(pickup),
            csvEscape(extractBaseTierName(reg.tierName)),
            csvEscape(signedText),
            csvEscape("居民身份证"),
            csvEscape(""),
        ).joinToString(",")
    }
    return "\uFEFF" + (listOf(header) + lines).joinToString("\n")
}


