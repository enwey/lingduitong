package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.ClubEvent
import com.example.data.ClubRepository
import com.example.data.OUTREACH_SCRIPT
import com.example.data.OrderStatus
import com.example.data.OrganizerLead
import com.example.data.RefundPolicy
import com.example.data.Registration
import com.example.data.buildInsuranceCsv
import com.example.data.buildMaskedRosterText
import com.example.data.buildReconciliationCsv
import com.example.ui.AddRegistrationSheet
import com.example.ui.AuthScreen
import com.example.ui.CreateOrEditEventSheet
import com.example.ui.CreateOrEditLeadSheet
import com.example.ui.CsvExportPrivacyDialog
import com.example.ui.EventDetailScreen
import com.example.ui.EventsScreen
import com.example.ui.InsuranceExportPrivacyDialog
import com.example.ui.NoticeSheet
import com.example.ui.NoticesScreen
import com.example.ui.OrdersScreen
import com.example.ui.ParticipantPreviewSheet
import com.example.ui.RefundRuleDialog
import com.example.ui.ValidationScreen
import com.example.ui.copyTextToClipboard
import com.example.ui.sharePlainText
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.LingDuiTongTheme
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.SunsetCoralSoft
import com.example.viewmodel.ClubController
import com.example.viewmodel.ClubViewModel
import com.example.viewmodel.DemoClubController
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    EVENTS("活动", Icons.Filled.Terrain, Icons.Outlined.Terrain, "tab_events"),
    ORDERS("对账", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "tab_orders"),
    NOTICES("通知", Icons.Filled.Campaign, Icons.Outlined.Campaign, "tab_notices"),
    PROFILE("我的", Icons.Filled.Person, Icons.Outlined.Person, "tab_validation"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LingDuiTongTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isDemoMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isDemoMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                val viewModel: ClubViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            ClubViewModel(ClubRepository(db), user.uid)
                        }
                    }
                )
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }
                MainAppShell(
                    controller = viewModel,
                    userEmail = user.email,
                    onSignOutClick = { signOut(credentialManager, scope) },
                )
            }
        }

        isDemoMode -> {
            key("demo_session") {
                val demoController = remember { DemoClubController() }
                MainAppShell(
                    controller = demoController,
                    userEmail = "演示账号（模拟登录 · 仅本次会话）",
                    onSignOutClick = { isDemoMode = false },
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onDemoLogin = { isDemoMode = true },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAppShell(
    controller: ClubController,
    userEmail: String?,
    onSignOutClick: () -> Unit,
) {
    val context = LocalContext.current

    val eventsState by controller.eventsState.collectAsStateWithLifecycle()
    val ordersState by controller.registrationsState.collectAsStateWithLifecycle()
    val leadsState by controller.leadsState.collectAsStateWithLifecycle()
    val isBusy by controller.isBusy.collectAsStateWithLifecycle()

    val autoReleaseEnabled by controller.autoReleaseEnabled.collectAsStateWithLifecycle()
    val reminderSchedule by controller.reminderSchedule.collectAsStateWithLifecycle()
    val noticeLogs by controller.noticeLogs.collectAsStateWithLifecycle()
    val sevenStepDone by controller.sevenStepDone.collectAsStateWithLifecycle()
    val riskChecked by controller.riskChecked.collectAsStateWithLifecycle()
    val waitlist by controller.waitlist.collectAsStateWithLifecycle()
    val refundRecords by controller.refundRecords.collectAsStateWithLifecycle()
    val signedRegIds by controller.signedRegIds.collectAsStateWithLifecycle()
    val emergencyContacts by controller.emergencyContacts.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(controller) {
        controller.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // 1-second ticker for live 15-min lock countdowns
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val allEvents = (eventsState as? UiState.Success)?.data.orEmpty()
    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()

    // Auto-release expired pending seats when the organizer enabled auto-release
    LaunchedEffect(autoReleaseEnabled, allOrders, nowMillis) {
        if (autoReleaseEnabled) {
            val expiredIds = allOrders
                .filter { it.parsedStatus == OrderStatus.PENDING && it.expiresAtMillis <= nowMillis }
                .map { it.id }
            if (expiredIds.isNotEmpty()) {
                controller.releaseExpiredBatch(expiredIds)
            }
        }
    }

    var activeTab by remember { mutableStateOf(MainTab.EVENTS) }
    var selectedEventId by remember { mutableStateOf<String?>(null) }

    var showCreateEventSheet by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<ClubEvent?>(null) }
    var previewSignupEvent by remember { mutableStateOf<ClubEvent?>(null) }
    var showAddLeadSheet by remember { mutableStateOf(false) }
    var editingLead by remember { mutableStateOf<OrganizerLead?>(null) }
    var addRegForEvent by remember { mutableStateOf<ClubEvent?>(null) }
    var noticeTarget by remember { mutableStateOf<Triple<ClubEvent, Int, Int>?>(null) }

    var pendingCsvOrders by remember { mutableStateOf<List<Registration>?>(null) }
    var showCsvPrivacyDialog by remember { mutableStateOf(false) }

    var pendingInsuranceOrders by remember { mutableStateOf<List<Registration>?>(null) }
    var showInsurancePrivacyDialog by remember { mutableStateOf(false) }

    var refundTargetReg by remember { mutableStateOf<Registration?>(null) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val orders = pendingCsvOrders
        pendingCsvOrders = null
        if (uri != null && orders != null) {
            try {
                val csv = buildReconciliationCsv(orders)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(csv.toByteArray(Charsets.UTF_8))
                }
                controller.emitToast("已导出 ${orders.size} 条对账单（Excel 可直接打开）")
            } catch (e: Exception) {
                controller.emitToast("导出失败：${e.localizedMessage ?: "未知错误"}")
            }
        }
    }

    val insuranceExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val orders = pendingInsuranceOrders
        pendingInsuranceOrders = null
        if (uri != null && orders != null) {
            try {
                val csv = buildInsuranceCsv(allEvents, orders, emergencyContacts, signedRegIds)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(csv.toByteArray(Charsets.UTF_8))
                }
                val validCount = orders.count {
                    it.parsedStatus == OrderStatus.PAID || it.parsedStatus == OrderStatus.PENDING
                }
                controller.emitToast("已导出 $validCount 条标准投保模板名单（证件号留空供投保前补填）")
            } catch (e: Exception) {
                controller.emitToast("导出投保表失败：${e.localizedMessage ?: "未知错误"}")
            }
        }
    }

    val selectedEvent = selectedEventId?.let { id -> allEvents.firstOrNull { it.id == id } }
    val pendingBadgeCount = allOrders.count { it.parsedStatus == OrderStatus.PENDING }
    val paidGmvYuan = allOrders.filter { it.parsedStatus == OrderStatus.PAID }.sumOf { it.amountYuan }
    val activeEventsCount = allEvents.count { it.status == com.example.data.EventStatus.ACTIVE.name }
    val repeatCount = allEvents.count { it.title.contains("复办") }
    val repeatRatePercent = if (allEvents.isNotEmpty()) (repeatCount * 100 / allEvents.size) else 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (selectedEvent == null) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = when (activeTab) {
                                    MainTab.EVENTS -> stringResource(R.string.app_name)
                                    MainTab.ORDERS -> "对账中心"
                                    MainTab.NOTICES -> "通知与文案"
                                    MainTab.PROFILE -> "我的工作台"
                                },
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    },
                    actions = {
                        if (controller.isDemoMode && activeTab != MainTab.EVENTS && activeTab != MainTab.PROFILE) {
                            Surface(
                                color = SunsetCoralSoft,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.padding(end = 14.dp),
                            ) {
                                Text(
                                    text = "体验模式",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SunsetCoral,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                        if (activeTab == MainTab.EVENTS) {
                            Button(
                                onClick = { showCreateEventSheet = true },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .padding(end = 14.dp)
                                    .testTag("fab_create_event"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Text(stringResource(R.string.create_event))
                            }
                        } else if (activeTab == MainTab.PROFILE) {
                            Button(
                                onClick = { showAddLeadSheet = true },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .padding(end = 14.dp)
                                    .testTag("fab_add_lead"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Text("记访谈")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            }
        },
        bottomBar = {
            if (selectedEvent == null) {
                Column {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 0.dp,
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    if (tab == MainTab.ORDERS && pendingBadgeCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = SunsetCoral, contentColor = Color.White) {
                                                    Text("$pendingBadgeCount")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrandBlue,
                                    selectedTextColor = BrandBlue,
                                    unselectedIconColor = MaterialTheme.colorScheme.outline,
                                    unselectedTextColor = MaterialTheme.colorScheme.outline,
                                    indicatorColor = BrandBlueSoft,
                                ),
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (selectedEvent != null) {
                EventDetailScreen(
                    event = selectedEvent,
                    eventOrders = allOrders.filter { it.eventId == selectedEvent.id },
                    eventWaitlist = waitlist.filter { it.eventId == selectedEvent.id },
                    signedRegIds = signedRegIds,
                    emergencyContacts = emergencyContacts,
                    nowMillis = nowMillis,
                    onBack = { selectedEventId = null },
                    onEditEvent = { editingEvent = selectedEvent },
                    onDuplicateEvent = { controller.duplicateEvent(selectedEvent) },
                    onDeleteEvent = {
                        controller.deleteEvent(selectedEvent.id) {
                            selectedEventId = null
                        }
                    },
                    onPreviewSignup = { previewSignupEvent = selectedEvent },
                    onAddRegistration = { addRegForEvent = selectedEvent },
                    onOpenNotice = { paid, locked ->
                        noticeTarget = Triple(selectedEvent, paid, locked)
                    },
                    onRequestExportCsv = { list ->
                        pendingCsvOrders = list
                        showCsvPrivacyDialog = true
                    },
                    onRequestExportInsurance = { list ->
                        pendingInsuranceOrders = list
                        showInsurancePrivacyDialog = true
                    },
                    onReleaseExpiredBatch = { controller.releaseExpiredBatch(it) },
                    onPromoteWaitlist = { entry -> controller.promoteWaitlist(entry, selectedEvent) },
                    onRemoveWaitlist = { entryId -> controller.removeWaitlist(entryId) },
                    onConfirmPaid = { controller.markOrderPaid(it) },
                    onReleaseSeat = { controller.releaseOrder(it) },
                    onRelock = { controller.relockOrder(it) },
                    onToggleCheckIn = { id, checked -> controller.toggleCheckIn(id, checked) },
                    onRequestRefundWithRule = { reg -> refundTargetReg = reg },
                    onUpdateEventStatus = { controller.updateEventStatus(selectedEvent.id, it) },
                )
            } else {
                when (activeTab) {
                    MainTab.EVENTS -> EventsScreen(
                        eventsState = eventsState,
                        registrations = allOrders,
                        nowMillis = nowMillis,
                        isBusy = isBusy,
                        onCreateEventClick = { showCreateEventSheet = true },
                        onLoadDemoClick = { controller.loadDemoPack() },
                        onExportAllClick = {
                            if (allOrders.isEmpty()) {
                                controller.emitToast("当前暂无可导出的报名记录")
                            } else {
                                pendingCsvOrders = allOrders
                                showCsvPrivacyDialog = true
                            }
                        },
                        onOpenEvent = { selectedEventId = it.id },
                        onPreviewSignup = { previewSignupEvent = it },
                        onDuplicateEvent = { controller.duplicateEvent(it) },
                        onOpenNotice = { ev, paid, locked ->
                            noticeTarget = Triple(ev, paid, locked)
                        },
                    )

                    MainTab.ORDERS -> OrdersScreen(
                        events = allEvents,
                        ordersState = ordersState,
                        waitlist = waitlist,
                        refundRecords = refundRecords,
                        signedRegIds = signedRegIds,
                        emergencyContacts = emergencyContacts,
                        nowMillis = nowMillis,
                        autoReleaseEnabled = autoReleaseEnabled,
                        onToggleAutoRelease = { controller.toggleAutoRelease(it) },
                        onRequestExportCsv = { list ->
                            pendingCsvOrders = list
                            showCsvPrivacyDialog = true
                        },
                        onRequestExportInsurance = { list ->
                            pendingInsuranceOrders = list
                            showInsurancePrivacyDialog = true
                        },
                        onShareMaskedRoster = { title, regs ->
                            val text = buildMaskedRosterText(title, regs)
                            sharePlainText(context, "$title 脱敏核对名单", text)
                            controller.addNoticeLog(title, "脱敏名单 · 分享", "共 ${regs.size} 条记录已生成脱敏核对文本")
                        },
                        onReleaseExpiredBatch = { controller.releaseExpiredBatch(it) },
                        onPromoteWaitlist = { entry ->
                            val ev = allEvents.firstOrNull { it.id == entry.eventId }
                            if (ev != null) {
                                controller.promoteWaitlist(entry, ev)
                            } else {
                                controller.emitToast("未找到对应活动，无法递补")
                            }
                        },
                        onRemoveWaitlist = { entryId -> controller.removeWaitlist(entryId) },
                        onConfirmPaid = { controller.markOrderPaid(it) },
                        onReleaseSeat = { controller.releaseOrder(it) },
                        onRelock = { controller.relockOrder(it) },
                        onToggleCheckIn = { id, checked -> controller.toggleCheckIn(id, checked) },
                        onRequestRefundWithRule = { reg -> refundTargetReg = reg },
                        onGoToEvents = { activeTab = MainTab.EVENTS },
                    )

                    MainTab.NOTICES -> NoticesScreen(
                        events = allEvents,
                        registrations = allOrders,
                        schedule = reminderSchedule,
                        logs = noticeLogs,
                        onUpdateSchedule = { controller.updateReminderSchedule(it) },
                        onEditTemplate = { ev, paid, locked ->
                            noticeTarget = Triple(ev, paid, locked)
                        },
                        onCopyText = { title, channelLabel, summary, text ->
                            copyTextToClipboard(context, channelLabel, text)
                            controller.addNoticeLog(title, channelLabel, summary)
                            controller.emitToast("已复制文案并记录到发送日志")
                        },
                        onShareText = { title, channelLabel, summary, text ->
                            sharePlainText(context, title, text)
                            controller.addNoticeLog(title, channelLabel, summary)
                        },
                        onGoToEvents = { activeTab = MainTab.EVENTS },
                    )

                    MainTab.PROFILE -> ValidationScreen(
                        userEmail = userEmail,
                        isDemoMode = controller.isDemoMode,
                        activeEventsCount = activeEventsCount,
                        gmvYuan = paidGmvYuan,
                        repeatRatePercent = repeatRatePercent,
                        leadsState = leadsState,
                        sevenStepDone = sevenStepDone,
                        riskChecked = riskChecked,
                        onToggleSevenStep = { controller.toggleSevenStep(it) },
                        onToggleRiskCheck = { controller.toggleRiskCheck(it) },
                        onCopyOutreach = {
                            copyTextToClipboard(context, "私信破冰话术", OUTREACH_SCRIPT)
                            controller.emitToast("已复制破冰话术，去小红书/私域群私聊吧")
                        },
                        onAddLeadClick = { showAddLeadSheet = true },
                        onEditLeadClick = { editingLead = it },
                        onUpdateLeadStatus = { id, status -> controller.updateLeadStatus(id, status) },
                        onDeleteLead = { controller.deleteLead(it) },
                        onSignOutClick = onSignOutClick,
                    )
                }
            }
        }
    }

    if (showCreateEventSheet) {
        CreateOrEditEventSheet(
            initialEvent = null,
            isBusy = isBusy,
            onDismiss = { showCreateEventSheet = false },
            onSubmit = { title, cat, date, point, phone, cap, tiers, disclaimer, extra ->
                controller.createEvent(
                    title = title,
                    category = cat,
                    eventDate = date,
                    meetingPoint = point,
                    leaderPhone = phone,
                    capacity = cap,
                    tiers = tiers,
                    disclaimerText = disclaimer,
                    noticeExtra = extra,
                    onSuccess = { showCreateEventSheet = false },
                )
            },
        )
    }

    editingEvent?.let { targetEvent ->
        CreateOrEditEventSheet(
            initialEvent = targetEvent,
            isBusy = isBusy,
            onDismiss = { editingEvent = null },
            onSubmit = { title, cat, date, point, phone, cap, tiers, disclaimer, extra ->
                controller.updateEvent(
                    eventId = targetEvent.id,
                    title = title,
                    category = cat,
                    eventDate = date,
                    meetingPoint = point,
                    leaderPhone = phone,
                    capacity = cap,
                    tiers = tiers,
                    disclaimerText = disclaimer,
                    noticeExtra = extra,
                    onSuccess = { editingEvent = null },
                )
            },
        )
    }

    previewSignupEvent?.let { targetEvent ->
        val evOrders = allOrders.filter { it.eventId == targetEvent.id }
        ParticipantPreviewSheet(
            event = targetEvent,
            eventOrders = evOrders,
            isBusy = isBusy,
            onDismiss = { previewSignupEvent = null },
            onSubmitSignup = { nick, real, phone, tier, amount, accepted, emergency, hasSig ->
                controller.createRegistration(
                    event = targetEvent,
                    nickname = nick,
                    realName = real,
                    phone = phone,
                    tierName = tier,
                    amountYuan = amount,
                    disclaimerAccepted = accepted,
                    emergencyContact = emergency,
                    hasSignature = hasSig,
                    onSuccess = { previewSignupEvent = null },
                )
            },
            onJoinWaitlist = { nick, real, phone, tier, stop, amount, emergency, hasSig ->
                controller.joinWaitlist(
                    event = targetEvent,
                    nickname = nick,
                    realName = real,
                    phone = phone,
                    tierName = tier,
                    pickupPoint = stop,
                    amountYuan = amount,
                    emergencyContact = emergency,
                    hasSignature = hasSig,
                    onSuccess = { previewSignupEvent = null },
                )
            },
        )
    }

    addRegForEvent?.let { targetEvent ->
        val evOrders = allOrders.filter { it.eventId == targetEvent.id }
        AddRegistrationSheet(
            event = targetEvent,
            eventOrders = evOrders,
            isBusy = isBusy,
            onDismiss = { addRegForEvent = null },
            onSubmit = { nick, real, phone, tier, amount, accepted, emergency, hasSig ->
                controller.createRegistration(
                    event = targetEvent,
                    nickname = nick,
                    realName = real,
                    phone = phone,
                    tierName = tier,
                    amountYuan = amount,
                    disclaimerAccepted = accepted,
                    emergencyContact = emergency,
                    hasSignature = hasSig,
                    onSuccess = { addRegForEvent = null },
                )
            },
            onJoinWaitlist = { nick, real, phone, tier, stop, amount, emergency, hasSig ->
                controller.joinWaitlist(
                    event = targetEvent,
                    nickname = nick,
                    realName = real,
                    phone = phone,
                    tierName = tier,
                    pickupPoint = stop,
                    amountYuan = amount,
                    emergencyContact = emergency,
                    hasSignature = hasSig,
                    onSuccess = { addRegForEvent = null },
                )
            },
        )
    }

    noticeTarget?.let { (event, paid, locked) ->
        NoticeSheet(
            event = event,
            paidCount = paid,
            lockedCount = locked,
            isBusy = isBusy,
            onDismiss = { noticeTarget = null },
            onSave = { point, phone, extra, disclaimer ->
                controller.updateEventNotice(
                    eventId = event.id,
                    meetingPoint = point,
                    leaderPhone = phone,
                    noticeExtra = extra,
                    disclaimerText = disclaimer,
                    onSuccess = { noticeTarget = null },
                )
            },
            onCopy = { text ->
                copyTextToClipboard(context, "上车通知", text)
                controller.addNoticeLog(event.title, "上车通知 · 复制", "${event.meetingPoint} · 已付 $paid / 锁位 $locked")
                controller.emitToast("已复制上车通知文案并记录")
            },
            onShare = { text ->
                sharePlainText(context, event.title, text)
                controller.addNoticeLog(event.title, "上车通知 · 转发", "${event.meetingPoint} · 已付 $paid / 锁位 $locked")
            },
        )
    }

    if (showAddLeadSheet) {
        CreateOrEditLeadSheet(
            initialLead = null,
            isBusy = isBusy,
            onDismiss = { showAddLeadSheet = false },
            onSubmit = { name, channel, type, freq, tool, status, notes ->
                controller.createLead(
                    name = name,
                    channel = channel,
                    activityType = type,
                    frequency = freq,
                    currentTool = tool,
                    willingStatus = status,
                    notes = notes,
                    onSuccess = { showAddLeadSheet = false },
                )
            },
        )
    }

    editingLead?.let { targetLead ->
        CreateOrEditLeadSheet(
            initialLead = targetLead,
            isBusy = isBusy,
            onDismiss = { editingLead = null },
            onSubmit = { name, channel, type, freq, tool, status, notes ->
                controller.updateLead(
                    leadId = targetLead.id,
                    name = name,
                    channel = channel,
                    activityType = type,
                    frequency = freq,
                    currentTool = tool,
                    willingStatus = status,
                    notes = notes,
                    onSuccess = { editingLead = null },
                )
            },
        )
    }

    if (showCsvPrivacyDialog && pendingCsvOrders != null) {
        CsvExportPrivacyDialog(
            orderCount = pendingCsvOrders.orEmpty().size,
            onDismiss = {
                showCsvPrivacyDialog = false
                pendingCsvOrders = null
            },
            onConfirmExport = {
                showCsvPrivacyDialog = false
                csvExportLauncher.launch("领队通对账单_${System.currentTimeMillis() / 1000}.csv")
            },
        )
    }

    if (showInsurancePrivacyDialog && pendingInsuranceOrders != null) {
        InsuranceExportPrivacyDialog(
            orderCount = pendingInsuranceOrders.orEmpty().count {
                it.parsedStatus == OrderStatus.PAID || it.parsedStatus == OrderStatus.PENDING
            },
            onDismiss = {
                showInsurancePrivacyDialog = false
                pendingInsuranceOrders = null
            },
            onConfirmExport = {
                showInsurancePrivacyDialog = false
                insuranceExportLauncher.launch("领队通投保模板_${System.currentTimeMillis() / 1000}.csv")
            },
        )
    }

    refundTargetReg?.let { targetReg ->
        val evPolicy = allEvents.firstOrNull { it.id == targetReg.eventId }
            ?.let { RefundPolicy.parseFromNoticeExtra(it.noticeExtra) }
            ?: RefundPolicy.STRICT
        RefundRuleDialog(
            reg = targetReg,
            policy = evPolicy,
            onDismiss = { refundTargetReg = null },
            onConfirm = { calculation ->
                controller.refundOrderWithRule(targetReg, calculation)
                refundTargetReg = null
            },
        )
    }
}
