package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.formatRupiah
import com.example.data.model.startOfDayMillis
import com.example.ui.components.Card3D
import com.example.ui.components.ChatUnreadBadge3D
import com.example.ui.components.GlobalSearchBillRow
import com.example.ui.components.GlobalSearchFilterChips
import com.example.ui.components.GlobalSearchMemberRow
import com.example.ui.components.GlobalSearchRembugRow
import com.example.ui.components.GlobalSearchScope
import com.example.ui.components.IconOrb3D
import com.example.ui.components.Pill3D
import com.example.ui.components.TagihKuSearchBar
import com.example.ui.components.performGlobalSearch
import com.example.ui.theme.LocalAppAccents
import java.util.Calendar

data class HomeMenuIcon(
    val id: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val badgeCount: Int = 0,
    val useRedBubble: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeHubScreen(
    displayName: String,
    isAdmin: Boolean,
    roleSubtitle: String,
    bills: List<Bill>,
    rembugList: List<Rembug> = emptyList(),
    members: List<Member> = emptyList(),
    menuItems: List<HomeMenuIcon>,
    hasNotificationPermission: Boolean,
    isSyncing: Boolean = false,
    showQuickSyncAction: Boolean = false,
    onQuickSyncClick: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onSwitchAccountClick: () -> Unit,
    onViewAllBillsClick: () -> Unit,
    onBillClick: (Bill) -> Unit,
    onMarkPaidClick: (Bill) -> Unit,
    onWhatsAppClick: (Bill) -> Unit,
    onCallClick: ((Bill) -> Unit)? = null,
    onPromiseClick: ((Bill) -> Unit)? = null,
    onRembugClick: (Rembug) -> Unit = {},
    onMemberClick: (Member) -> Unit = {},
    onDialMember: (String) -> Unit = {},
    homeCardStyle: com.example.data.prefs.HomeCardStyle = com.example.data.prefs.HomeCardStyle.AUTO,
    pendingSyncCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val greeting = remember { resolveIndonesianGreeting() }
    val firstName = remember(displayName) {
        displayName.trim().substringBefore(' ').ifBlank { if (isAdmin) "Admin" else "Petugas" }
    }
    val summary = remember(bills) { computeDashboardSummary(bills) }
    val previewBills = remember(summary.urgentBills) { summary.urgentBills.take(4) }
    // Progres kerjaan hari ini untuk kartu sapaan.
    val todayProgress = remember(bills) {
        val todayStart = startOfDayMillis(System.currentTimeMillis())
        val tomorrowStart = todayStart + 24L * 60L * 60L * 1000L
        val dueToday = bills.filter { it.dueDateMillis in todayStart until tomorrowStart }
        val doneToday = dueToday.count { it.effectiveStatus() == BillStatus.PAID }
        val targetAmount = bills
            .filter {
                it.effectiveStatus() != BillStatus.PAID && it.dueDateMillis < tomorrowStart
            }
            .sumOf { it.amount }
        Triple(doneToday, dueToday.size, targetAmount)
    }

    var globalQuery by rememberSaveable { mutableStateOf("") }
    var globalScope by rememberSaveable { mutableStateOf(GlobalSearchScope.ALL) }
    val isSearching = globalQuery.isNotBlank()
    val searchResult = remember(globalQuery, bills, rembugList, members) {
        performGlobalSearch(
            rawQuery = globalQuery,
            bills = bills,
            rembugList = rembugList,
            members = members
        )
    }

    val homeContext = androidx.compose.ui.platform.LocalContext.current
    val updateState by com.example.update.AppUpdateController.state.collectAsStateWithLifecycle()
    val hasUpdateBanner = updateState is com.example.update.AppUpdateState.UpdateAvailable ||
        updateState is com.example.update.AppUpdateState.Downloading ||
        updateState is com.example.update.AppUpdateState.ReadyToInstall

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Warm Greeting Hero Card with decorative light orbs & mini KPIs
        item {
            GreetingHeroCard3D(
                greeting = greeting,
                firstName = firstName,
                roleLabel = if (isAdmin) "Admin" else "Petugas",
                roleSubtitle = roleSubtitle,
                isAdmin = isAdmin,
                overdueCount = summary.overdueCount,
                todayCount = summary.todayCount,
                activeCount = summary.totalCount - summary.paidCount,
                pendingSyncCount = pendingSyncCount,
                doneToday = todayProgress.first,
                totalToday = todayProgress.second,
                targetAmount = todayProgress.third,
                cardStyle = homeCardStyle,
                onOpenThemePicker = onOpenThemePicker,
                onSwitchAccountClick = onSwitchAccountClick,
                hasUpdate = hasUpdateBanner,
                onCheckUpdateClick = {
                    if (hasUpdateBanner) {
                        com.example.update.AppUpdateController.openDialog()
                    } else {
                        com.example.update.AppUpdateController.checkForUpdate(homeContext, isManual = true)
                    }
                }
            )
        }

        // 1a. Info Rembug sekarang menempel di dalam kartu sapaan (hemat ruang)

        if (hasUpdateBanner) {
            item {
                com.example.ui.components.AppUpdateCompactBanner()
            }
        }

        // 1b. Global Search across Anggota, Rembug, and Tagihan/Kunjungan
        item {
            TagihKuSearchBar(
                query = globalQuery,
                onQueryChange = {
                    globalQuery = it
                    if (it.isBlank()) globalScope = GlobalSearchScope.ALL
                },
                placeholder = "Cari global: anggota, rembug, atau tagihan...",
                modifier = Modifier.testTag("home_global_search_input")
            )
        }

        if (!isSearching) {
        }

        if (isSearching) {
            item {
                GlobalSearchFilterChips(
                    result = searchResult,
                    selectedScope = globalScope,
                    onScopeChange = { globalScope = it }
                )
            }

            if (searchResult.totalCount == 0) {
                item {
                    Card3D(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(18.dp),
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        elevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Tidak ada hasil untuk \"$globalQuery\"",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Coba cari nama anggota, kode, nama rembug, desa, atau petugas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                val perSectionLimit = if (globalScope == GlobalSearchScope.ALL) 6 else 25

                if ((globalScope == GlobalSearchScope.ALL || globalScope == GlobalSearchScope.BILLS) &&
                    searchResult.bills.isNotEmpty()
                ) {
                    item {
                        Text(
                            text = "Tagihan & Kunjungan (${searchResult.bills.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(
                        items = searchResult.bills.take(perSectionLimit),
                        key = { "gs_bill_${it.id}" }
                    ) { bill ->
                        GlobalSearchBillRow(
                            bill = bill,
                            onClick = { onBillClick(bill) }
                        )
                    }
                }

                if ((globalScope == GlobalSearchScope.ALL || globalScope == GlobalSearchScope.REMBUG) &&
                    searchResult.rembugs.isNotEmpty()
                ) {
                    item {
                        Text(
                            text = "Rembug (${searchResult.rembugs.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(
                        items = searchResult.rembugs.take(perSectionLimit),
                        key = { "gs_rembug_${it.id}" }
                    ) { rembug ->
                        GlobalSearchRembugRow(
                            rembug = rembug,
                            onClick = { onRembugClick(rembug) }
                        )
                    }
                }

                if ((globalScope == GlobalSearchScope.ALL || globalScope == GlobalSearchScope.MEMBERS) &&
                    searchResult.members.isNotEmpty()
                ) {
                    item {
                        Text(
                            text = "Anggota (${searchResult.members.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(
                        items = searchResult.members.take(perSectionLimit),
                        key = { "gs_member_${it.id}" }
                    ) { member ->
                        GlobalSearchMemberRow(
                            member = member,
                            onClick = { onMemberClick(member) },
                            onDialClick = if (member.phone.isNotBlank()) {
                                { onDialMember(member.phone) }
                            } else null
                        )
                    }
                }
            }
        } else {
            if (!hasNotificationPermission) {
                item {
                    NotificationPermissionCard(onRequestPermission = onRequestNotificationPermission)
                }
            }

            // 2. Tactile 3D Icon Launcher Grid (replaces bottom tab bar)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Akses Cepat",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Semua menu, tinggal ketuk",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showQuickSyncAction) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = !isSyncing, onClick = onQuickSyncClick)
                                .testTag("home_quick_sync_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Perbarui data",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Sinkron",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = appeared,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                        slideInVertically(
                            initialOffsetY = { it / 6 },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // 2 menu kotak besar khusus: Foto Rekap Anggota & Tambah Pengingat
                    val bigItems = listOfNotNull(
                        menuItems.firstOrNull { it.id.contains("member_report") },
                        menuItems.firstOrNull { it.label == "Tambah Pengingat" },
                        menuItems.firstOrNull { it.id.contains("transfer_proof") },
                        menuItems.firstOrNull { it.id.contains("monitoring") }
                    )
                    if (bigItems.isNotEmpty()) {
                        bigItems.chunked(2).forEach { bigRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            bigRow.forEach { item ->
                                val isFoto = item.id.contains("member_report")
                                val isTransfer = item.id.contains("transfer_proof")
                                val isMonitoring = item.id.contains("monitoring")
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = when { isFoto -> Color(0xFFDB2777); isTransfer -> Color(0xFF0284C7); isMonitoring -> Color(0xFF0F766E); else -> Color(0xFF14532D) },
                                    modifier = Modifier.weight(1f).height(136.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable(onClick = item.onClick)
                                        .testTag("home_big_" + item.id)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White.copy(alpha = 0.22f),
                                            modifier = Modifier.size(46.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = minimalistIconFor(item),
                                                    contentDescription = item.label,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = when { isFoto -> "Foto Rekap Anggota"; isTransfer -> "Rekap Transfer"; isMonitoring -> "Monitoring Pembiayaan"; else -> "Tambah Pengingat" },
                                            style = MaterialTheme.typography.titleMedium
                                                .copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = when { isFoto -> "Report foto + watermark"; isTransfer -> item.subtitle; isMonitoring -> "Form monitoring + PDF"; else -> "Buat jadwal tagih baru" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            repeat(2 - bigRow.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    // Gaya referensi: Akses Cepat 3 kolom, kartu pastel,
                    // ikon lingkaran terisi, label + keterangan + chevron.
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Sembunyikan menu yang sudah ada di navbar bawah
                        val navbarIds = setOf(
                            "gen_reminder", "gen_chat", "gen_account",
                            "admin_bills", "admin_members", "admin_data"
                        )
                        val gridOrder = listOf("history", "members", "rembug", "calculator")
                        menuItems.filterNot { it in bigItems || it.id in navbarIds }
                            .sortedBy { item -> gridOrder.indexOfFirst { item.id.contains(it) }.let { if (it < 0) 99 else it } }
                            .chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { item ->
                                    val accent = item.accentColor
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = accent.copy(alpha = 0.13f),
                                        modifier = Modifier.weight(1f).height(138.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable(onClick = item.onClick)
                                            .testTag(item.testTag)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = accent,
                                                    modifier = Modifier.size(44.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = minimalistIconFor(item),
                                                            contentDescription = item.label,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                                if (item.badgeCount > 0) {
                                                    Badge(
                                                        containerColor = Color(0xFFFACC15),
                                                        contentColor = Color(0xFF422006)
                                                    ) {
                                                        Text(
                                                            text = if (item.badgeCount > 99) "99+"
                                                            else item.badgeCount.toString(),
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.weight(1f))
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.titleSmall
                                                    .copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.ChevronRight,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(4 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    }
                }
            }

            // 3. Compact Upcoming Reminders Preview
            if (previewBills.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Yang perlu dikejar",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(
                            onClick = onViewAllBillsClick,
                            modifier = Modifier.testTag("home_view_all_bills_button")
                        ) {
                            Text("Lihat Semua", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                // Kelompokkan: lewat tempo dulu, lalu hari ini, lalu berikutnya.
                val groupedPreview = previewBills.groupBy { bill ->
                    when {
                        bill.effectiveStatus() == BillStatus.OVERDUE -> "LEWAT TEMPO — DULUAN YA"
                        bill.isDueToday() -> "JATUH TEMPO HARI INI"
                        else -> "BERIKUTNYA"
                    }
                }
                groupedPreview.forEach { (groupLabel, groupBills) ->
                    item(key = "home_group_$groupLabel") {
                        Text(
                            text = groupLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = when {
                                groupLabel.startsWith("LEWAT") -> Color(0xFFFCA5A5)
                                groupLabel.startsWith("JATUH") -> Color(0xFFFCD34D)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    items(groupBills, key = { it.id }) { bill ->
                        UrgentBillCard(
                            bill = bill,
                            showMarkPaid = bill.effectiveStatus() != BillStatus.PAID,
                            onClick = { onBillClick(bill) },
                            onMarkPaid = { onMarkPaidClick(bill) },
                            onWhatsApp = { onWhatsAppClick(bill) },
                            onCallClick = onCallClick?.let { cb -> { cb(bill) } },
                            onPromiseClick = onPromiseClick?.let { cb -> { cb(bill) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GreetingHeroCard3D(
    greeting: String,
    firstName: String,
    roleLabel: String,
    roleSubtitle: String,
    isAdmin: Boolean,
    overdueCount: Int,
    todayCount: Int,
    activeCount: Int,
    pendingSyncCount: Int = 0,
    doneToday: Int = 0,
    totalToday: Int = 0,
    targetAmount: Long = 0L,
    cardStyle: com.example.data.prefs.HomeCardStyle = com.example.data.prefs.HomeCardStyle.AUTO,
    onOpenThemePicker: () -> Unit,
    onSwitchAccountClick: () -> Unit,
    hasUpdate: Boolean = false,
    onCheckUpdateClick: () -> Unit = {}
) {
    val accents = LocalAppAccents.current
    val gradientColors = if (cardStyle == com.example.data.prefs.HomeCardStyle.AUTO) {
        accents.heroGradient
    } else {
        listOf(
            Color(cardStyle.startHex),
            Color(cardStyle.midHex),
            Color(cardStyle.endHex)
        )
    }
    val gradient = Brush.linearGradient(colors = gradientColors)

    Card3D(
        shape = RoundedCornerShape(28.dp),
        containerColor = gradientColors.first(),
        elevation = 14.dp,
        lipDepth = 4.5.dp,
        borderColor = Color.White.copy(alpha = 0.34f),
        shadowTint = gradientColors.first().copy(alpha = if (accents.isDark) 0.65f else 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
        ) {
            // Soft atmospheric circles for depth
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.92f, size.height * 0.12f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = size.minDimension * 0.48f,
                    center = Offset(size.width * 0.08f, size.height * 0.95f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFDE68A)
                        )
                        Text(
                            text = "Halo, $firstName!",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Pill3D(
                            backgroundColor = Color.White.copy(alpha = 0.22f),
                            borderColor = Color.White.copy(alpha = 0.36f),
                            elevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .widthIn(max = 220.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Person,
                                    contentDescription = roleLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = roleSubtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onCheckUpdateClick,
                            modifier = Modifier.testTag("home_check_update_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (hasUpdate) {
                                        Badge(containerColor = Color(0xFFFBBF24)) {}
                                    }
                                }
                            ) {
                                IconOrb3D(
                                    baseColor = Color.White.copy(alpha = 0.24f),
                                    size = 40.dp,
                                    elevation = 4.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SystemUpdate,
                                        contentDescription = "Cek Pembaruan",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onOpenThemePicker,
                            modifier = Modifier.testTag("home_theme_picker_button")
                        ) {
                            IconOrb3D(
                                baseColor = Color.White.copy(alpha = 0.24f),
                                size = 40.dp,
                                elevation = 4.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = "Pilih Tema Warna",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onSwitchAccountClick,
                            modifier = Modifier.testTag("switch_account_top_button")
                        ) {
                            IconOrb3D(
                                baseColor = Color.White.copy(alpha = 0.24f),
                                size = 40.dp,
                                elevation = 4.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = "Ganti Akun",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Status sinkronisasi semi-online: selalu terlihat di beranda.
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (pendingSyncCount > 0) Color(0xFFFFF7D6)
                    else Color.White.copy(alpha = 0.20f),
                    border = BorderStroke(
                        1.dp,
                        if (pendingSyncCount > 0) Color(0xFFFDE68A)
                        else Color.White.copy(alpha = 0.30f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (pendingSyncCount > 0) Color(0xFFF59E0B)
                                    else Color(0xFF4ADE80)
                                )
                        )
                        Text(
                            text = if (pendingSyncCount > 0) {
                                "$pendingSyncCount data menunggu sinyal — aman tersimpan di HP"
                            } else {
                                "Semua data sudah tersinkron"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (pendingSyncCount > 0) Color(0xFF713F12)
                            else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Kerjaan hari ini: progres + target nominal.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.22f))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.16f),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "KERJAAN HARI INI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFFBBF7D0)
                    )
                    Text(
                        text = if (totalToday > 0) {
                            "$doneToday dari $totalToday kunjungan selesai"
                        } else {
                            "Tidak ada jatuh tempo hari ini"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                    val ratio = if (totalToday == 0) 1f
                    else doneToday.toFloat() / totalToday.toFloat()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceIn(0f, 1f))
                                .height(9.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFFACC15))
                        )
                    }
                    Text(
                        text = listOf(
                            if (overdueCount > 0) "$overdueCount lewat tempo" else null,
                            if (todayCount > 0) "$todayCount jatuh tempo hari ini" else null,
                            "$activeCount aktif",
                            if (targetAmount > 0) "target ${formatRupiah(targetAmount)}"
                            else null
                        ).filterNotNull().joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    icon: ImageVector,
    label: String,
    value: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                lineHeight = 18.sp
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeroStatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(Color.White.copy(alpha = 0.25f))
    )
}

/** Ikon garis minimalis satu warna untuk menu beranda. */
private fun minimalistIconFor(item: HomeMenuIcon): ImageVector {
    val key = (item.id + " " + item.label).lowercase()
    return when {
        "pengingat" in key || "reminder" in key || "bills" in key ->
            Icons.Outlined.Notifications
        "bukti" in key || "transfer" in key -> Icons.Outlined.ReceiptLong
        "report" in key -> Icons.Outlined.PhotoCamera
        "rembug" in key -> Icons.Outlined.Groups
        "chat" in key -> Icons.Outlined.ChatBubbleOutline
        "histori" in key || "history" in key -> Icons.Outlined.History
        "kalkulator" in key || "calculator" in key -> Icons.Outlined.Calculate
        "akun" in key || "account" in key || "anggota" in key ||
            "member" in key -> Icons.Outlined.Person
        "data" in key -> Icons.Outlined.Settings
        "tambah" in key || "add" in key -> Icons.Filled.Add
        else -> item.icon
    }
}

@Composable
private fun HomeIconTile3D(
    item: HomeMenuIcon,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppAccents.current.isDark
    val tint = if (isDark) lerp(item.accentColor, Color.White, 0.35f) else item.accentColor
    val softBackground = tint.copy(alpha = if (isDark) 0.16f else 0.10f)

    Card3D(
        shape = RoundedCornerShape(24.dp),
        containerColor = softBackground,
        elevation = 4.dp,
        lipDepth = 1.5.dp,
        borderColor = tint.copy(alpha = 0.35f),
        onClick = item.onClick,
        modifier = modifier.testTag(item.testTag)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = minimalistIconFor(item),
                    contentDescription = item.label,
                    tint = tint,
                    modifier = Modifier.size(27.dp)
                )
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.badgeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFFACC15),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (item.badgeCount > 99) "99+"
                        else item.badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFF422006),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * Kartu rembug terdekat dengan kalender kertas kecil, seperti mockup beranda.
 */
@Composable
private fun NearestRembugCard(
    rembugList: List<Rembug>,
    members: List<Member>,
    onRembugClick: (Rembug) -> Unit
) {
    val nearest = remember(rembugList) {
        rembugList
            .map { rembug ->
                rembug to com.example.data.model.computeNextRembugMeetingMillis(
                    rembug.meetingDay,
                    rembug.meetingTime
                )
            }
            .filter { it.second > 0L }
            .minByOrNull { it.second }
    } ?: return
    val (rembug, nextMillis) = nearest
    val memberCount = remember(members, rembug) {
        members.count { member ->
            member.rembugId == rembug.id ||
                member.rembugName.equals(rembug.name, ignoreCase = true)
        }
    }
    val calendar = remember(nextMillis) {
        Calendar.getInstance().apply { timeInMillis = nextMillis }
    }
    val dayName = when (calendar.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SUNDAY -> "MINGGU"
        Calendar.MONDAY -> "SENIN"
        Calendar.TUESDAY -> "SELASA"
        Calendar.WEDNESDAY -> "RABU"
        Calendar.THURSDAY -> "KAMIS"
        Calendar.FRIDAY -> "JUMAT"
        else -> "SABTU"
    }
    val monthName = arrayOf(
        "JAN", "FEB", "MAR", "APR", "MEI", "JUN",
        "JUL", "AGU", "SEP", "OKT", "NOV", "DES"
    )[calendar.get(Calendar.MONTH)]
    val daysLeft = ((startOfDayMillis(nextMillis) -
        startOfDayMillis(System.currentTimeMillis())) /
        (24L * 60L * 60L * 1000L)).toInt()
    val daysLabel = when {
        daysLeft <= 0 -> "hari ini"
        daysLeft == 1 -> "besok"
        else -> "$daysLeft hari lagi"
    }

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(
            text = "Rembug terdekat",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
            shape = RoundedCornerShape(
                topStart = 22.dp, topEnd = 22.dp,
                bottomEnd = 22.dp, bottomStart = 8.dp
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onRembugClick(rembug) }
                .testTag("home_nearest_rembug_card")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .rotate(-2f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFEF9C3))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFF713F12)
                    )
                    Text(
                        text = calendar.get(Calendar.DAY_OF_MONTH).toString(),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFF713F12)
                    )
                    Text(
                        text = monthName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFF713F12)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = listOfNotNull(
                            rembug.village.takeIf { it.isNotBlank() }
                                ?.let { "Desa $it" },
                            rembug.name.takeIf { it.isNotBlank() }
                        ).joinToString(" • ").ifBlank { "Rembug" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            rembug.meetingTime.takeIf { it.isNotBlank() }
                                ?.let { "Mulai $it" },
                            if (memberCount > 0) "$memberCount anggota" else null,
                            daysLabel
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * Clean 3D top navigation header shown on every secondary screen so users can
 * return directly to the Home Icon Hub without a bottom tab bar.
 */
@Composable
fun SubScreenTopBar3D(
    title: String,
    subtitle: String? = null,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalAppAccents.current
    val isDark = accents.isDark
    val isGlass = accents.isGlass
    Surface(
        color = if (isGlass) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (isDark) 0.66f else 0.74f)
        else MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = if (isGlass) 4.dp else 6.dp,
        tonalElevation = if (isGlass) 0.dp else 2.dp,
        border = BorderStroke(
            width = if (isGlass) 1.dp else 0.8.dp,
            color = when {
                isGlass && isDark -> Color.White.copy(alpha = 0.22f)
                isGlass -> Color.White.copy(alpha = 0.80f)
                isDark -> Color.White.copy(alpha = 0.08f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("subscreen_back_home_button")
            ) {
                IconOrb3D(
                    baseColor = MaterialTheme.colorScheme.primaryContainer,
                    size = 38.dp,
                    shape = CircleShape,
                    elevation = 4.dp
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali ke Beranda",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        onClick = onBackClick
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Beranda",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun resolveIndonesianGreeting(): String {
    val now = Calendar.getInstance()
    // Hari besar Indonesia didahulukan: Tahun Baru, Natal, Idul Fitri, dll.
    com.example.ui.util.HolidayGreeting.greetingFor(now)?.let { return it }
    val hour = now.get(Calendar.HOUR_OF_DAY)
    val base = when (hour) {
        in 4..10 -> "Selamat Pagi"
        in 11..14 -> "Selamat Siang"
        in 15..17 -> "Selamat Sore"
        else -> "Selamat Malam"
    }
    return "$base, semoga sehat selalu"
}
