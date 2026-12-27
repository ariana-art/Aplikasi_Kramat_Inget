package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
    modifier: Modifier = Modifier
) {
    val greeting = remember { resolveIndonesianGreeting() }
    val firstName = remember(displayName) {
        displayName.trim().substringBefore(' ').ifBlank { if (isAdmin) "Admin" else "Petugas" }
    }
    val summary = remember(bills) { computeDashboardSummary(bills) }
    val previewBills = remember(summary.urgentBills) { summary.urgentBills.take(3) }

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
                rembugList = rembugList,
                onRembugClick = onRembugClick,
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
                            text = "Menu Utama",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Pilih ikon untuk membuka fitur",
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
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = when {
                            maxWidth >= 700.dp -> 4
                            maxWidth < 330.dp -> 2
                            else -> 3
                        }
                        val rows = remember(menuItems, columns) { menuItems.chunked(columns) }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        HomeIconTile3D(
                                            item = item,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - rowItems.size) {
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
                            text = "Jadwal Terdekat",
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
                items(previewBills, key = { it.id }) { bill ->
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
    rembugList: List<Rembug> = emptyList(),
    onRembugClick: (Rembug) -> Unit = {},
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

    val nearestRembug = remember(rembugList) {
        if (rembugList.isEmpty()) null
        else rembugList
            .map { rembug ->
                rembug to com.example.data.model.computeNextRembugMeetingMillis(
                    rembug.meetingDay,
                    rembug.meetingTime
                )
            }
            .minByOrNull { it.second }
    }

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
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.88f)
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

                // Info rembug terdekat di dalam kartu (hemat ruang, teks berjalan)
                nearestRembug?.let { (rembug, nextMillis) ->
                    val scheduleText = listOfNotNull(
                        rembug.meetingDay.takeIf { it.isNotBlank() },
                        rembug.meetingTime.takeIf { it.isNotBlank() }?.let { "pukul $it" }
                    ).joinToString(" ")
                    val rembugLine = listOfNotNull(
                        rembug.name.takeIf { it.isNotBlank() },
                        rembug.village.takeIf { it.isNotBlank() }?.let { "Desa $it" },
                        scheduleText.takeIf { it.isNotBlank() },
                        com.example.data.model.formatShortDate(nextMillis)
                            .takeIf { it != "-" }
                            ?.let { "Berikutnya $it" }
                    ).joinToString("  •  ")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { onRembugClick(rembug) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("home_rembug_inside_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = "Rembug terdekat",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "REMBUG: $rembugLine",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier
                                .weight(1f)
                                .basicMarquee(iterations = Int.MAX_VALUE)
                        )
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Compact glass stat strip inside hero
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroMiniStat(
                        icon = Icons.Filled.ErrorOutline,
                        label = "Lewat",
                        value = overdueCount,
                        tint = Color(0xFFFECACA),
                        modifier = Modifier.weight(1f)
                    )
                    HeroStatDivider()
                    HeroMiniStat(
                        icon = Icons.Filled.NotificationsActive,
                        label = "Hari Ini",
                        value = todayCount,
                        tint = Color(0xFFFDE68A),
                        modifier = Modifier.weight(1f)
                    )
                    HeroStatDivider()
                    HeroMiniStat(
                        icon = Icons.Filled.CheckCircle,
                        label = "Aktif",
                        value = activeCount,
                        tint = Color(0xFFBBF7D0),
                        modifier = Modifier.weight(1f)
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

@Composable
private fun HomeIconTile3D(
    item: HomeMenuIcon,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppAccents.current.isDark
    val tint = if (isDark) lerp(item.accentColor, Color.White, 0.35f) else item.accentColor
    val softBackground = tint.copy(alpha = if (isDark) 0.22f else 0.12f)

    Card3D(
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        elevation = 5.dp,
        lipDepth = 1.5.dp,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.55f),
        onClick = item.onClick,
        modifier = modifier.testTag(item.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            BadgedBox(
                badge = {
                    if (item.badgeCount > 0) {
                        if (item.useRedBubble) {
                            ChatUnreadBadge3D(count = item.badgeCount)
                        } else {
                            Badge(
                                containerColor = tint,
                                contentColor = Color.White
                            ) {
                                Text(
                                    text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(softBackground)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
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
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val base = when (hour) {
        in 4..10 -> "Selamat Pagi"
        in 11..14 -> "Selamat Siang"
        in 15..17 -> "Selamat Sore"
        else -> "Selamat Malam"
    }
    return "$base dunia tipu-tipu"
}
