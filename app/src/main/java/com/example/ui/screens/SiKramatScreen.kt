package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.SiKramatItem
import com.example.game.SiKramatItemKind
import com.example.game.SiKramatLogic
import com.example.game.SiKramatState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import java.util.Calendar
import kotlin.math.cos
import kotlin.random.Random

/**
 * Menu Si Kramat: hewan peliharaan ringan macam Pou, visual 2.5D digambar
 * di Canvas tanpa aset gambar dan tanpa mesin game. Koinnya dari kerja
 * nyata, tagihan lunas dan report terkirim akun aktif.
 */
@Composable
fun SiKramatScreen(
    accountId: String,
    accountName: String,
    paidBillCount: Int,
    sentReportCount: Int,
    paidTodayCount: Int = 0,
    sentReportTodayCount: Int = 0,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var state by remember(accountId) {
        mutableStateOf(
            SiKramatLogic.decayed(loadSiKramat(context, accountId), System.currentTimeMillis())
        )
    }
    val nowCalendar = remember { Calendar.getInstance() }
    val hour = nowCalendar.get(Calendar.HOUR_OF_DAY)
    val todayKey = remember {
        "%04d-%02d-%02d".format(
            nowCalendar.get(Calendar.YEAR),
            nowCalendar.get(Calendar.MONTH) + 1,
            nowCalendar.get(Calendar.DAY_OF_MONTH)
        )
    }
    var message by remember {
        mutableStateOf(SiKramatLogic.ambientMessage(state, hour, 0))
    }
    var messageSeed by remember { mutableIntStateOf(0) }
    var reaction by remember { mutableStateOf("") }
    var reactionAt by remember { mutableLongStateOf(0L) }
    var showRename by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val jump = remember { Animatable(0f) }

    LaunchedEffect(state, accountId) { saveSiKramat(context, accountId, state) }
    BackHandler { onClose() }

    val earned = SiKramatLogic.earnedCoins(
        paidBillCount, sentReportCount, state.miniGameCoins, state.missionCoins
    )
    val balance = SiKramatLogic.coinBalance(earned, state.spentCoins)
    val level = SiKramatLogic.levelFor(earned)
    val effectiveRoomId = SiKramatLogic.effectiveRoomId(state, hour)
    val room = roomColors(effectiveRoomId)
    val haptic = LocalHapticFeedback.current
    val particles = remember { Animatable(0f) }
    var previousLevel by remember { mutableIntStateOf(level) }

    fun burstParticles() {
        scope.launch {
            particles.snapTo(0f)
            particles.animateTo(1f, tween(900))
        }
    }

    // Misi kerja nyata hari ini, hadiah sekali per hari tanpa dobel.
    LaunchedEffect(paidTodayCount, sentReportTodayCount, todayKey) {
        var next = state
        if (sentReportTodayCount > 0) {
            next = SiKramatLogic.completeMission(next, "misi_report", todayKey)
        }
        if (paidTodayCount > 0) {
            next = SiKramatLogic.completeMission(next, "misi_lunas", todayKey)
        }
        if (next != state) state = next
    }
    // Balon pesan berganti sendiri bila tidak sedang bereaksi.
    LaunchedEffect(Unit) {
        while (true) {
            delay(12000)
            if (System.currentTimeMillis() - reactionAt > 6000) {
                messageSeed += 1
                message = SiKramatLogic.ambientMessage(state, hour, messageSeed)
            }
        }
    }
    LaunchedEffect(level) {
        if (level > previousLevel) {
            message = "Naik level $level. Terima kasih sudah rajin."
            burstParticles()
        }
        previousLevel = level
    }

    fun react(kind: String, text: String) {
        reaction = kind
        reactionAt = System.currentTimeMillis()
        message = text
        scope.launch {
            jump.snapTo(0f)
            jump.animateTo(1f, tween(160))
            jump.animateTo(0f, tween(220))
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFDCEEFF))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(44.dp).clickable { onClose() }.testTag("si_kramat_home")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Home, contentDescription = "Beranda", tint = Color(0xFF14532D))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.name, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF17202B))
                    Text(
                        "Level $level · punya $accountName",
                        fontSize = 13.sp,
                        color = Color(0xFF3D4A42)
                    )
                }
                Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFFFACC15)) {
                    Text(
                        "Koin $balance",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF422006)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Menuju level ${level + 1}",
                    fontSize = 12.sp,
                    color = Color(0xFF3D4A42)
                )
                TextButton(onClick = { showRename = true }, modifier = Modifier.height(44.dp)) {
                    Text("Ganti nama", color = Color(0xFF14532D), fontWeight = FontWeight.Bold)
                }
            }
            LinearProgressIndicator(
                progress = { SiKramatLogic.levelProgress(earned) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                color = Color(0xFF14532D),
                trackColor = Color.White.copy(alpha = 0.65f)
            )

            Spacer(Modifier.height(14.dp))
            // Ruangan Si Kramat
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(370.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(room.wall, room.wallDeep)))
            ) {
                // Pemandangan jendela, hiasan dinding, lantai, karpet, mainan
                RoomScene(
                    roomId = effectiveRoomId,
                    toyId = state.toyId,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                ) {
                    Text(
                        message,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp).width(150.dp),
                        fontSize = 13.sp,
                        color = Color(0xFF17202B)
                    )
                }
                SiKramatPet(
                    state = state,
                    reaction = if (System.currentTimeMillis() - reactionAt < 2500) reaction else "",
                    jumpValue = jump.value,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 26.dp)
                        .size(250.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            state = state.copy(
                                kesenangan = (state.kesenangan + 2).coerceAtMost(100)
                            )
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            burstParticles()
                            react("senang", "Hehe, geli. Lagi dong.")
                        }
                        .testTag("si_kramat_pet")
                )
                if (particles.value in 0.01f..0.99f) {
                    HeartParticles(
                        progress = particles.value,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .padding(bottom = 150.dp).size(220.dp)
                    )
                }
                if (reaction == "tidur" || SiKramatLogic.mood(state) == "ngantuk") {
                    Text(
                        "Z z z",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF334155),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 74.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.92f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusBar("Kenyang", state.kenyang)
                    StatusBar("Kebersihan", state.kebersihan)
                    StatusBar("Energi", state.energi)
                    StatusBar("Kesenangan", state.kesenangan)
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.92f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Misi hari ini", fontWeight = FontWeight.ExtraBold, color = Color(0xFF17202B))
                    val done = SiKramatLogic.missionsDoneOn(state, todayKey)
                    SiKramatLogic.dailyMissions.forEach { mission ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (mission.id in done) "Selesai" else "Belum",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (mission.id in done) Color(0xFF14532D) else Color(0xFF8A6D3B),
                                modifier = Modifier.width(52.dp)
                            )
                            Text(
                                mission.label,
                                fontSize = 13.sp,
                                color = Color(0xFF17202B),
                                modifier = Modifier.weight(1f)
                            )
                            Text("+${mission.reward} koin", fontSize = 12.sp, color = Color(0xFF3D4A42))
                        }
                    }
                    val badges = SiKramatLogic.badges(state, level)
                    if (badges.isNotEmpty()) {
                        Text(
                            "Koleksi: " + badges.joinToString(" · "),
                            fontSize = 12.sp,
                            color = Color(0xFF3D4A42),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ActionButton("Makan", "gratis", Modifier.weight(1f)) {
                    state = SiKramatLogic.completeMission(
                        SiKramatLogic.feed(state), "misi_makan", todayKey
                    )
                    react("makan", "Nyam, kenyang. Terima kasih.")
                }
                ActionButton("Mandi", "gratis", Modifier.weight(1f)) {
                    state = SiKramatLogic.bathe(state)
                    react("mandi", "Segar, bersih lagi.")
                }
                ActionButton("Tidur", "gratis", Modifier.weight(1f)) {
                    state = SiKramatLogic.sleep(state)
                    react("tidur", "Zzz, sebentar saja ya.")
                }
                ActionButton("Main", "30 detik", Modifier.weight(1f), primary = true) {
                    playing = true
                }
            }

            Spacer(Modifier.height(14.dp))
            Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.92f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Cara dapat koin", fontWeight = FontWeight.ExtraBold, color = Color(0xFF17202B))
                    Text(
                        "Tagihan lunas dapat ${SiKramatLogic.COINS_PER_PAID_BILL} koin, " +
                            "report terkirim dapat ${SiKramatLogic.COINS_PER_SENT_REPORT} koin, " +
                            "main ketuk makanan dapat koin dari skor. " +
                            "Sudah terkumpul $earned koin dari $paidBillCount tagihan lunas " +
                            "dan $sentReportCount report terkirim akunmu.",
                        fontSize = 13.sp,
                        color = Color(0xFF3D4A42),
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Toko Si Kramat", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF17202B))
            ShopGroup("Kopiah dan topi", SiKramatItemKind.TOPI, state, balance) { item ->
                buy(item, state, balance, { state = it }, { react("senang", it) })
            }
            ShopGroup("Pakaian badan", SiKramatItemKind.BUSANA, state, balance) { item ->
                buy(item, state, balance, { state = it }, { react("senang", it) })
            }
            ShopGroup("Warna badan", SiKramatItemKind.PAKAIAN, state, balance) { item ->
                buy(item, state, balance, { state = it }, { react("senang", it) })
            }
            ShopGroup("Ruangan", SiKramatItemKind.RUANGAN, state, balance) { item ->
                buy(item, state, balance, { state = it }, { react("senang", it) })
            }
            if (!state.roomChosen) {
                Text(
                    "Ruangan sekarang mengikuti jam HP. Memilih ruangan di toko akan menguncinya.",
                    fontSize = 12.sp,
                    color = Color(0xFF3D4A42),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            ShopGroup("Mainan ruangan", SiKramatItemKind.MAINAN, state, balance) { item ->
                buy(item, state, balance, { state = it }, { react("senang", it) })
            }
            ShopGroup("Jajan", SiKramatItemKind.MAKANAN, state, balance) { item ->
                buy(item, state, balance, { state = it }, { react("makan", it) })
            }
            Spacer(Modifier.height(28.dp))
        }

        if (playing) {
            CatchFoodGame(
                onFinish = { score ->
                    playing = false
                    state = SiKramatLogic.completeMission(
                        SiKramatLogic.finishMiniGame(state, score), "misi_main", todayKey
                    )
                    react("senang", "Skor $score, dapat $score koin. Seru.")
                },
                onClose = { playing = false }
            )
        }
    }

    if (showRename) {
        var draft by remember { mutableStateOf(state.name) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Ganti nama") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(16) },
                    label = { Text("Nama maskot") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) {
                        state = state.copy(name = clean)
                        message = "Namaku sekarang $clean."
                    }
                    showRename = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Batal") }
            }
        )
    }
}

private fun buy(
    item: SiKramatItem,
    state: SiKramatState,
    balance: Int,
    onState: (SiKramatState) -> Unit,
    onMessage: (String) -> Unit
) {
    val next = SiKramatLogic.buyOrEquip(state, item, balance)
    if (next == null) {
        onMessage("Koinnya belum cukup untuk ${item.name}. Kerja dulu ya.")
    } else {
        onState(next)
        onMessage(
            when (item.kind) {
                SiKramatItemKind.MAKANAN -> "Jajan spesial memang enak."
                else -> "${item.name} dipakai. Cocok tidak?"
            }
        )
    }
}

@Composable
private fun StatusBar(label: String, value: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.width(92.dp), fontSize = 13.sp, color = Color(0xFF17202B))
        LinearProgressIndicator(
            progress = { value / 100f },
            modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(99.dp)),
            color = when {
                value < 30 -> Color(0xFFB91C1C)
                value < 55 -> Color(0xFFD97706)
                else -> Color(0xFF15803D)
            },
            trackColor = Color(0xFFE5E7EB)
        )
        Text("$value%", modifier = Modifier.width(44.dp), textAlign = TextAlign.End, fontSize = 13.sp, color = Color(0xFF17202B))
    }
}

@Composable
private fun ActionButton(
    label: String,
    caption: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(58.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) Color(0xFF14532D) else Color.White,
            contentColor = if (primary) Color.White else Color(0xFF14532D)
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Text(caption, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ShopGroup(
    title: String,
    kind: SiKramatItemKind,
    state: SiKramatState,
    balance: Int,
    onPick: (SiKramatItem) -> Unit
) {
    Text(
        title,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF17202B),
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SiKramatLogic.shopItems.filter { it.kind == kind }.forEach { item ->
            val owned = item.id in state.ownedItems
            val equipped = item.id == state.hatId || item.id == state.outfitId ||
                item.id == state.clothingId || item.id == state.toyId ||
                (item.id == state.roomId && state.roomChosen)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.width(150.dp).height(204.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp).fillMaxSize()) {
                    ItemPreview(item, modifier = Modifier.fillMaxWidth().height(54.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        item.name,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color(0xFF17202B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.description,
                        fontSize = 12.sp,
                        color = Color(0xFF3D4A42),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.height(32.dp).padding(top = 2.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { onPick(item) },
                        enabled = !equipped,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF14532D),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFD7ECDD),
                            disabledContentColor = Color(0xFF14532D)
                        )
                    ) {
                        Text(
                            when {
                                equipped -> "Dipakai"
                                owned -> "Pakai"
                                item.price == 0 -> "Pakai"
                                else -> "${item.price} koin"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** Pratinjau mini barang toko, digambar agar bentuknya langsung terlihat. */
@Composable
private fun ItemPreview(item: SiKramatItem, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFEFF6FF))) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        when (item.kind) {
            SiKramatItemKind.TOPI -> drawHat(item.id, cx, cy + size.height * 0.18f, size.width * 0.62f, size.height * 0.95f)
            SiKramatItemKind.PAKAIAN -> {
                val (light, mid, dark) = outfitColors(item.id)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(light, mid, dark),
                        center = Offset(cx - size.minDimension * 0.12f, cy - size.minDimension * 0.12f),
                        radius = size.minDimension * 0.55f
                    ),
                    radius = size.minDimension * 0.36f,
                    center = Offset(cx, cy)
                )
                drawCircle(Color(0xFF17202B), size.minDimension * 0.045f, Offset(cx - size.minDimension * 0.12f, cy))
                drawCircle(Color(0xFF17202B), size.minDimension * 0.045f, Offset(cx + size.minDimension * 0.12f, cy))
            }
            SiKramatItemKind.BUSANA -> {
                drawOval(
                    Color(0xFFF5C04E),
                    Offset(cx - size.width * 0.2f, cy - size.height * 0.42f),
                    Size(size.width * 0.4f, size.height * 0.84f)
                )
                drawClothing(item.id, cx, cy - size.height * 0.42f, size.width * 0.4f, size.height * 0.84f)
            }
            SiKramatItemKind.RUANGAN -> {
                val colors = roomColors(item.id)
                drawRect(colors.wall, Offset(0f, 0f), Size(size.width, size.height * 0.68f))
                drawRect(colors.floor, Offset(0f, size.height * 0.68f), Size(size.width, size.height * 0.32f))
                drawWindowScene(
                    item.id,
                    Offset(size.width * 0.12f, size.height * 0.14f),
                    Size(size.width * 0.34f, size.height * 0.46f)
                )
                drawCircle(Color(0xFFF5C04E), size.minDimension * 0.2f, Offset(size.width * 0.72f, size.height * 0.62f))
            }
            SiKramatItemKind.MAINAN -> drawToy(item.id, cx, size.height * 0.92f, size.minDimension * 0.8f)
            SiKramatItemKind.MAKANAN -> {
                drawArc(
                    Color(0xFF14532D), 0f, 180f, true,
                    Offset(cx - size.width * 0.24f, cy - size.height * 0.1f),
                    Size(size.width * 0.48f, size.height * 0.42f)
                )
                drawOval(
                    Color.White,
                    Offset(cx - size.width * 0.18f, cy - size.height * 0.3f),
                    Size(size.width * 0.36f, size.height * 0.3f)
                )
                drawCircle(Color(0xFFF59E0B), size.minDimension * 0.07f, Offset(cx, cy - size.height * 0.24f))
            }
        }
    }
}

private data class RoomColors(val wall: Color, val wallDeep: Color, val floor: Color, val window: Color)

private fun roomColors(roomId: String): RoomColors = when (roomId) {
    "ruang_senja" -> RoomColors(Color(0xFFFFE3C2), Color(0xFFFFC98F), Color(0xFF8A5A36), Color(0xFFFF9E57))
    "ruang_taman" -> RoomColors(Color(0xFFD9F2D0), Color(0xFFA9D99A), Color(0xFF5E8F4E), Color(0xFFBFE3FF))
    "ruang_malam" -> RoomColors(Color(0xFF2B3A5E), Color(0xFF1C2742), Color(0xFF4A3826), Color(0xFFFDE68A))
    "ruang_siang" -> RoomColors(Color(0xFFCDEBFF), Color(0xFF9AD4FF), Color(0xFF9A744E), Color(0xFFFFFFFF))
    else -> RoomColors(Color(0xFFDDF0FF), Color(0xFFBFE3FF), Color(0xFF9A744E), Color(0xFFFFFFFF))
}

private fun outfitColors(outfitId: String): Triple<Color, Color, Color> = when (outfitId) {
    "warna_hijau" -> Triple(Color(0xFFB7E4C7), Color(0xFF2D9D63), Color(0xFF14532D))
    "warna_biru" -> Triple(Color(0xFFBFDBFE), Color(0xFF3B82C4), Color(0xFF1D4E6B))
    "warna_merah" -> Triple(Color(0xFFFECACA), Color(0xFFD95555), Color(0xFF7F1D1D))
    "warna_ungu" -> Triple(Color(0xFFE9D5FF), Color(0xFF9B6BD3), Color(0xFF553C7B))
    else -> Triple(Color(0xFFFFE9A8), Color(0xFFF5C04E), Color(0xFFD98A1F))
}

@Composable
private fun SiKramatPet(
    state: SiKramatState,
    reaction: String,
    jumpValue: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "siKramat")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    Canvas(modifier = modifier) {
        drawPet(state, reaction, phase, jumpValue)
    }
}

private fun DrawScope.drawPet(state: SiKramatState, reaction: String, phase: Float, jumpValue: Float) {
    val mood = SiKramatLogic.mood(state)
    val breathe = sin(phase * 2 * PI).toFloat() * size.minDimension * 0.012f
    val jumpPx = sin(jumpValue * PI).toFloat() * size.minDimension * 0.14f
    val walk = sin(phase * 2 * PI).toFloat() * size.minDimension * 0.07f
    val cx = size.width / 2f + walk
    val ground = size.height * 0.94f
    val bodyW = size.minDimension * 0.74f
    val bodyH = size.minDimension * 0.82f + breathe
    val top = ground - bodyH - jumpPx
    val (light, mid, dark) = outfitColors(state.outfitId)

    // Bayangan lantai, mengecil saat melompat
    val shadowScale = 1f - sin(jumpValue * PI).toFloat() * 0.3f
    drawOval(
        color = Color.Black.copy(alpha = 0.22f),
        topLeft = Offset(cx - bodyW * 0.42f * shadowScale, ground - size.minDimension * 0.045f),
        size = Size(bodyW * 0.84f * shadowScale, size.minDimension * 0.09f)
    )
    // Kaki
    drawOval(dark, Offset(cx - bodyW * 0.38f, ground - jumpPx - size.minDimension * 0.07f), Size(bodyW * 0.3f, size.minDimension * 0.09f))
    drawOval(dark, Offset(cx + bodyW * 0.08f, ground - jumpPx - size.minDimension * 0.07f), Size(bodyW * 0.3f, size.minDimension * 0.09f))
    // Badan timbul bergradasi cahaya
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(light, mid, dark),
            center = Offset(cx - bodyW * 0.2f, top + bodyH * 0.28f),
            radius = bodyW * 0.85f
        ),
        topLeft = Offset(cx - bodyW / 2f, top),
        size = Size(bodyW, bodyH)
    )
    // Perut terang
    drawOval(
        color = Color.White.copy(alpha = 0.35f),
        topLeft = Offset(cx - bodyW * 0.27f, top + bodyH * 0.52f),
        size = Size(bodyW * 0.54f, bodyH * 0.4f)
    )
    drawClothing(state.clothingId, cx, top, bodyW, bodyH)
    // Tangan
    val armLift = if (reaction == "senang" || reaction == "mandi") -size.minDimension * 0.06f else 0f
    drawOval(mid, Offset(cx - bodyW * 0.62f, top + bodyH * 0.48f + armLift), Size(bodyW * 0.24f, bodyH * 0.3f))
    val waveLift = if (phase in 0.08f..0.3f || reaction == "senang") {
        -size.minDimension * 0.16f + sin(phase * 8 * PI).toFloat() * size.minDimension * 0.02f
    } else armLift
    drawOval(mid, Offset(cx + bodyW * 0.38f, top + bodyH * 0.48f + waveLift), Size(bodyW * 0.24f, bodyH * 0.3f))
    // Kotor bila kebersihan rendah
    if (state.kebersihan < 35) {
        drawCircle(Color(0xFF6B4F2A).copy(alpha = 0.5f), bodyW * 0.07f, Offset(cx - bodyW * 0.3f, top + bodyH * 0.66f))
        drawCircle(Color(0xFF6B4F2A).copy(alpha = 0.45f), bodyW * 0.055f, Offset(cx + bodyW * 0.26f, top + bodyH * 0.78f))
        drawCircle(Color(0xFF6B4F2A).copy(alpha = 0.4f), bodyW * 0.045f, Offset(cx + bodyW * 0.34f, top + bodyH * 0.34f))
    }
    // Pipi
    drawOval(Color(0xFFF472B6).copy(alpha = 0.5f), Offset(cx - bodyW * 0.4f, top + bodyH * 0.47f), Size(bodyW * 0.18f, bodyH * 0.09f))
    drawOval(Color(0xFFF472B6).copy(alpha = 0.5f), Offset(cx + bodyW * 0.22f, top + bodyH * 0.47f), Size(bodyW * 0.18f, bodyH * 0.09f))

    val sleepy = reaction == "tidur" || mood == "ngantuk"
    val blinking = phase > 0.94f
    val eyeY = top + bodyH * 0.36f
    val eyeDx = bodyW * 0.19f
    if (sleepy || blinking) {
        val stroke = Stroke(width = size.minDimension * 0.016f)
        drawArc(Color(0xFF17202B), 15f, 150f, false, Offset(cx - eyeDx - bodyW * 0.07f, eyeY - bodyH * 0.035f), Size(bodyW * 0.14f, bodyH * 0.07f), style = stroke)
        drawArc(Color(0xFF17202B), 15f, 150f, false, Offset(cx + eyeDx - bodyW * 0.07f, eyeY - bodyH * 0.035f), Size(bodyW * 0.14f, bodyH * 0.07f), style = stroke)
    } else {
        listOf(cx - eyeDx, cx + eyeDx).forEach { ex ->
            drawOval(Color.White, Offset(ex - bodyW * 0.075f, eyeY - bodyH * 0.075f), Size(bodyW * 0.15f, bodyH * 0.15f))
            drawCircle(Color(0xFF17202B), bodyW * 0.038f, Offset(ex, eyeY + bodyH * 0.012f))
            drawCircle(Color.White, bodyW * 0.014f, Offset(ex + bodyW * 0.014f, eyeY - bodyH * 0.02f))
        }
    }
    // Mulut mengikuti suasana
    val mouthStroke = Stroke(width = size.minDimension * 0.018f)
    val mouthTop = top + bodyH * 0.5f
    when {
        state.energi < 30 && phase in 0.45f..0.62f -> drawOval(
            Color(0xFF7A3B12),
            Offset(cx - bodyW * 0.06f, mouthTop),
            Size(bodyW * 0.12f, bodyH * 0.14f)
        )
        reaction == "makan" -> drawOval(
            Color(0xFF7A3B12),
            Offset(cx - bodyW * 0.07f, mouthTop),
            Size(bodyW * 0.14f, bodyH * 0.1f)
        )
        mood == "lapar" || mood == "bosan" -> drawArc(
            Color(0xFF7A3B12), 200f, 140f, false,
            Offset(cx - bodyW * 0.13f, mouthTop + bodyH * 0.03f),
            Size(bodyW * 0.26f, bodyH * 0.12f), style = mouthStroke
        )
        else -> drawArc(
            Color(0xFF7A3B12), 20f, 140f, false,
            Offset(cx - bodyW * 0.13f, mouthTop - bodyH * 0.04f),
            Size(bodyW * 0.26f, bodyH * 0.13f), style = mouthStroke
        )
    }
    drawHat(state.hatId, cx, top, bodyW, bodyH)
    if (reaction == "mandi") {
        for (i in 0..7) {
            val bx = cx + sin((phase + i * 0.13f) * 2 * PI).toFloat() * bodyW * 0.42f
            val by = top + bodyH * (0.15f + ((phase + i * 0.17f) % 0.7f))
            drawCircle(
                Color.White.copy(alpha = 0.75f),
                size.minDimension * (0.025f + (i % 3) * 0.012f),
                Offset(bx, by)
            )
            drawCircle(
                Color(0xFF7DD3FC).copy(alpha = 0.6f),
                size.minDimension * (0.025f + (i % 3) * 0.012f),
                Offset(bx, by),
                style = Stroke(width = 2f)
            )
        }
    }
    if (reaction == "makan") {
        val bowlY = ground - jumpPx - size.minDimension * 0.1f
        drawArc(
            Color(0xFF14532D), 0f, 180f, true,
            Offset(cx - bodyW * 0.24f, bowlY),
            Size(bodyW * 0.48f, size.minDimension * 0.16f)
        )
        drawOval(
            Color.White,
            Offset(cx - bodyW * 0.17f, bowlY - size.minDimension * 0.055f),
            Size(bodyW * 0.34f, size.minDimension * 0.09f)
        )
        drawCircle(Color(0xFFF59E0B), size.minDimension * 0.028f, Offset(cx, bowlY - size.minDimension * 0.03f))
    }
}

private fun DrawScope.drawHat(hatId: String, cx: Float, top: Float, bodyW: Float, bodyH: Float) {
    when (hatId) {
        "topi_petani" -> {
            drawOval(Color(0xFFE7C873), Offset(cx - bodyW * 0.46f, top - bodyH * 0.035f), Size(bodyW * 0.92f, bodyH * 0.09f))
            drawArc(Color(0xFFD9B45B), 180f, 180f, true, Offset(cx - bodyW * 0.27f, top - bodyH * 0.17f), Size(bodyW * 0.54f, bodyH * 0.24f))
        }
        "kopiah_hitam", "peci_emas", "kopiah_hijau" -> {
            val color = when (hatId) {
                "kopiah_hitam" -> Color(0xFF1F2937)
                "peci_emas" -> Color(0xFFB8860B)
                else -> Color(0xFF14532D)
            }
            val path = Path().apply {
                moveTo(cx - bodyW * 0.3f, top + bodyH * 0.045f)
                lineTo(cx - bodyW * 0.24f, top - bodyH * 0.13f)
                quadraticTo(cx, top - bodyH * 0.19f, cx + bodyW * 0.24f, top - bodyH * 0.13f)
                lineTo(cx + bodyW * 0.3f, top + bodyH * 0.045f)
                quadraticTo(cx, top + bodyH * 0.1f, cx - bodyW * 0.3f, top + bodyH * 0.045f)
                close()
            }
            drawPath(path, color)
            drawOval(
                Color.White.copy(alpha = 0.22f),
                Offset(cx - bodyW * 0.2f, top - bodyH * 0.12f),
                Size(bodyW * 0.16f, bodyH * 0.05f)
            )
        }
        else -> Unit
    }
}


/** Pakaian badan yang benar-benar tampil di maskot dan pratinjau toko. */
private fun DrawScope.drawClothing(clothingId: String, cx: Float, top: Float, bodyW: Float, bodyH: Float) {
    when (clothingId) {
        "sarung" -> {
            val y = top + bodyH * 0.62f
            drawRect(Color(0xFF166534), Offset(cx - bodyW * 0.44f, y), Size(bodyW * 0.88f, bodyH * 0.3f))
            for (i in -3..3) {
                drawLine(
                    Color(0xFFFACC15).copy(alpha = 0.65f),
                    Offset(cx + i * bodyW * 0.12f, y),
                    Offset(cx + i * bodyW * 0.12f, y + bodyH * 0.3f),
                    strokeWidth = bodyW * 0.018f
                )
            }
            for (i in 0..2) {
                drawLine(
                    Color.White.copy(alpha = 0.4f),
                    Offset(cx - bodyW * 0.44f, y + i * bodyH * 0.1f),
                    Offset(cx + bodyW * 0.44f, y + i * bodyH * 0.1f),
                    strokeWidth = bodyW * 0.014f
                )
            }
        }
        "jaket_petugas" -> {
            drawRect(Color(0xFF14532D), Offset(cx - bodyW * 0.46f, top + bodyH * 0.52f), Size(bodyW * 0.34f, bodyH * 0.42f))
            drawRect(Color(0xFF14532D), Offset(cx + bodyW * 0.12f, top + bodyH * 0.52f), Size(bodyW * 0.34f, bodyH * 0.42f))
            drawLine(
                Color(0xFFFACC15),
                Offset(cx, top + bodyH * 0.52f),
                Offset(cx, top + bodyH * 0.94f),
                strokeWidth = bodyW * 0.03f
            )
            drawRect(Color(0xFFFACC15), Offset(cx - bodyW * 0.4f, top + bodyH * 0.66f), Size(bodyW * 0.16f, bodyH * 0.09f))
        }
        "baju_koko" -> {
            drawRect(Color(0xFFF8FAFC), Offset(cx - bodyW * 0.42f, top + bodyH * 0.5f), Size(bodyW * 0.84f, bodyH * 0.44f))
            drawLine(
                Color(0xFF94A3B8),
                Offset(cx, top + bodyH * 0.5f),
                Offset(cx, top + bodyH * 0.94f),
                strokeWidth = bodyW * 0.016f
            )
            for (i in 0..3) {
                drawCircle(
                    Color(0xFF14532D), bodyW * 0.022f,
                    Offset(cx, top + bodyH * (0.58f + i * 0.1f))
                )
            }
            drawArc(
                Color(0xFF14532D), 20f, 140f, false,
                Offset(cx - bodyW * 0.16f, top + bodyH * 0.42f),
                Size(bodyW * 0.32f, bodyH * 0.14f),
                style = Stroke(width = bodyW * 0.025f)
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawToy(toyId: String, cx: Float, groundY: Float, scale: Float) {
    when (toyId) {
        "bola" -> {
            drawCircle(Color.Black.copy(alpha = 0.18f), scale * 0.3f, Offset(cx, groundY - scale * 0.05f))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFCA5A5), Color(0xFFDC2626)),
                    center = Offset(cx - scale * 0.1f, groundY - scale * 0.42f),
                    radius = scale * 0.45f
                ),
                radius = scale * 0.3f,
                center = Offset(cx, groundY - scale * 0.3f)
            )
            drawArc(
                Color.White, 200f, 140f, false,
                Offset(cx - scale * 0.3f, groundY - scale * 0.6f),
                Size(scale * 0.6f, scale * 0.6f),
                style = Stroke(width = scale * 0.05f)
            )
        }
        "tanaman" -> {
            drawRect(Color(0xFFB45309), Offset(cx - scale * 0.22f, groundY - scale * 0.34f), Size(scale * 0.44f, scale * 0.34f))
            drawRect(Color(0xFF92400E), Offset(cx - scale * 0.27f, groundY - scale * 0.42f), Size(scale * 0.54f, scale * 0.1f))
            for (i in -2..2) {
                drawOval(
                    Color(0xFF22C55E),
                    Offset(cx + i * scale * 0.14f - scale * 0.09f, groundY - scale * (0.78f - kotlin.math.abs(i) * 0.07f)),
                    Size(scale * 0.18f, scale * 0.42f)
                )
            }
        }
        else -> Unit
    }
}

/** Pemandangan di dalam jendela sesuai ruangan, bukan kotak kosong. */
private fun DrawScope.drawWindowScene(roomId: String, topLeft: Offset, windowSize: Size) {
    val sky = when (roomId) {
        "ruang_senja" -> listOf(Color(0xFFFFB26B), Color(0xFFFF7E47))
        "ruang_malam" -> listOf(Color(0xFF1E2A4A), Color(0xFF31456E))
        "ruang_taman" -> listOf(Color(0xFFBFE3FF), Color(0xFFE3F6FF))
        else -> listOf(Color(0xFF8ED0FF), Color(0xFFDDF0FF))
    }
    clipRect(topLeft.x, topLeft.y, topLeft.x + windowSize.width, topLeft.y + windowSize.height) {
        drawRect(
            brush = Brush.verticalGradient(sky, topLeft.y, topLeft.y + windowSize.height),
            topLeft = topLeft,
            size = windowSize
        )
        when (roomId) {
            "ruang_malam" -> {
                drawCircle(
                    Color(0xFFFDE68A), windowSize.minDimension * 0.16f,
                    Offset(topLeft.x + windowSize.width * 0.7f, topLeft.y + windowSize.height * 0.26f)
                )
                drawCircle(
                    sky[0], windowSize.minDimension * 0.14f,
                    Offset(topLeft.x + windowSize.width * 0.78f, topLeft.y + windowSize.height * 0.2f)
                )
                listOf(0.18f to 0.18f, 0.4f to 0.32f, 0.25f to 0.5f, 0.85f to 0.55f).forEach { (fx, fy) ->
                    drawCircle(
                        Color.White, windowSize.minDimension * 0.025f,
                        Offset(topLeft.x + windowSize.width * fx, topLeft.y + windowSize.height * fy)
                    )
                }
            }
            "ruang_senja" -> {
                drawCircle(
                    Color(0xFFFFE3A3), windowSize.minDimension * 0.2f,
                    Offset(topLeft.x + windowSize.width * 0.5f, topLeft.y + windowSize.height * 0.72f)
                )
            }
            else -> {
                val sunY = if (roomId == "ruang_siang") 0.2f else 0.3f
                drawCircle(
                    Color(0xFFFDE047), windowSize.minDimension * 0.17f,
                    Offset(topLeft.x + windowSize.width * 0.72f, topLeft.y + windowSize.height * sunY)
                )
                drawOval(
                    Color.White.copy(alpha = 0.9f),
                    Offset(topLeft.x + windowSize.width * 0.08f, topLeft.y + windowSize.height * 0.16f),
                    Size(windowSize.width * 0.42f, windowSize.height * 0.16f)
                )
                drawOval(
                    Color.White.copy(alpha = 0.8f),
                    Offset(topLeft.x + windowSize.width * 0.42f, topLeft.y + windowSize.height * 0.34f),
                    Size(windowSize.width * 0.36f, windowSize.height * 0.13f)
                )
            }
        }
        // Bukit dan pohon di bawah jendela
        drawOval(
            if (roomId == "ruang_malam") Color(0xFF243B2E) else Color(0xFF7FB069),
            Offset(topLeft.x - windowSize.width * 0.25f, topLeft.y + windowSize.height * 0.68f),
            Size(windowSize.width * 0.95f, windowSize.height * 0.5f)
        )
        drawOval(
            if (roomId == "ruang_malam") Color(0xFF1C2F24) else Color(0xFF5E9C52),
            Offset(topLeft.x + windowSize.width * 0.35f, topLeft.y + windowSize.height * 0.76f),
            Size(windowSize.width * 0.95f, windowSize.height * 0.45f)
        )
        if (roomId == "ruang_taman") {
            drawRect(
                Color(0xFF7A4A21),
                Offset(topLeft.x + windowSize.width * 0.16f, topLeft.y + windowSize.height * 0.52f),
                Size(windowSize.width * 0.07f, windowSize.height * 0.3f)
            )
            drawCircle(
                Color(0xFF2F9E44), windowSize.minDimension * 0.2f,
                Offset(topLeft.x + windowSize.width * 0.2f, topLeft.y + windowSize.height * 0.42f)
            )
        }
    }
    val frame = Stroke(width = windowSize.minDimension * 0.07f)
    drawRect(Color.White.copy(alpha = 0.92f), topLeft, windowSize, style = frame)
    drawLine(
        Color.White.copy(alpha = 0.85f),
        Offset(topLeft.x + windowSize.width / 2f, topLeft.y),
        Offset(topLeft.x + windowSize.width / 2f, topLeft.y + windowSize.height),
        strokeWidth = windowSize.minDimension * 0.045f
    )
    drawLine(
        Color.White.copy(alpha = 0.85f),
        Offset(topLeft.x, topLeft.y + windowSize.height / 2f),
        Offset(topLeft.x + windowSize.width, topLeft.y + windowSize.height / 2f),
        strokeWidth = windowSize.minDimension * 0.045f
    )
}

@Composable
private fun RoomScene(roomId: String, toyId: String, modifier: Modifier = Modifier) {
    val colors = roomColors(roomId)
    Canvas(modifier = modifier) {
        val floorTop = size.height * 0.72f
        drawRect(colors.floor, Offset(0f, floorTop), Size(size.width, size.height - floorTop))
        for (i in 1..4) {
            drawLine(
                Color.Black.copy(alpha = 0.12f),
                Offset(0f, floorTop + i * (size.height - floorTop) / 5f),
                Offset(size.width, floorTop + i * (size.height - floorTop) / 5f),
                strokeWidth = 2f
            )
        }
        // Karpet
        drawOval(
            Color(0xFFB91C1C).copy(alpha = 0.55f),
            Offset(size.width * 0.22f, size.height * 0.82f),
            Size(size.width * 0.56f, size.height * 0.14f)
        )
        drawOval(
            Color(0xFFFACC15).copy(alpha = 0.5f),
            Offset(size.width * 0.3f, size.height * 0.845f),
            Size(size.width * 0.4f, size.height * 0.09f)
        )
        drawWindowScene(
            roomId,
            Offset(size.width * 0.06f, size.height * 0.07f),
            Size(size.width * 0.26f, size.height * 0.34f)
        )
        // Jam dinding
        val clockCenter = Offset(size.width * 0.88f, size.height * 0.16f)
        drawCircle(Color.White, size.minDimension * 0.055f, clockCenter)
        drawCircle(
            Color(0xFF14532D), size.minDimension * 0.055f, clockCenter,
            style = Stroke(width = size.minDimension * 0.012f)
        )
        drawLine(Color(0xFF17202B), clockCenter, Offset(clockCenter.x, clockCenter.y - size.minDimension * 0.035f), strokeWidth = 3f)
        drawLine(Color(0xFF17202B), clockCenter, Offset(clockCenter.x + size.minDimension * 0.03f, clockCenter.y), strokeWidth = 3f)
        // Kalender rembug
        val calTopLeft = Offset(size.width * 0.06f, size.height * 0.48f)
        drawRect(Color.White, calTopLeft, Size(size.width * 0.14f, size.height * 0.15f))
        drawRect(Color(0xFFB91C1C), calTopLeft, Size(size.width * 0.14f, size.height * 0.04f))
        for (row in 0..2) {
            for (col in 0..3) {
                drawCircle(
                    Color(0xFF94A3B8), size.minDimension * 0.008f,
                    Offset(
                        calTopLeft.x + size.width * (0.025f + col * 0.03f),
                        calTopLeft.y + size.height * (0.07f + row * 0.035f)
                    )
                )
            }
        }
        if (toyId != "mainan_tidak_ada") {
            drawToy(toyId, size.width * 0.88f, size.height * 0.97f, size.minDimension * 0.34f)
        }
    }
}

@Composable
private fun HeartParticles(progress: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        for (i in 0..6) {
            val angle = (i / 7f) * 2f * PI.toFloat()
            val distance = progress * size.minDimension * 0.42f
            val center = Offset(
                size.width / 2f + cos(angle) * distance,
                size.height / 2f + sin(angle) * distance * 0.7f - progress * size.height * 0.18f
            )
            val r = size.minDimension * 0.045f * (1f - progress * 0.4f)
            val color = if (i % 2 == 0) Color(0xFFF472B6) else Color(0xFFFACC15)
                .copy(alpha = 1f - progress)
            drawCircle(color, r, Offset(center.x - r * 0.7f, center.y - r * 0.3f))
            drawCircle(color, r, Offset(center.x + r * 0.7f, center.y - r * 0.3f))
            val path = Path().apply {
                moveTo(center.x - r * 1.5f, center.y)
                lineTo(center.x + r * 1.5f, center.y)
                lineTo(center.x, center.y + r * 1.9f)
                close()
            }
            drawPath(path, color)
        }
    }
}

private data class FallingFood(val id: Int, val xFraction: Float, val yFraction: Float)

@Composable
private fun CatchFoodGame(onFinish: (Int) -> Unit, onClose: () -> Unit) {
    var score by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(30) }
    var foods by remember { mutableStateOf<List<FallingFood>>(emptyList()) }
    var nextId by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        var ticks = 0
        while (secondsLeft > 0) {
            delay(50)
            ticks++
            if (ticks % 20 == 0) secondsLeft -= 1
            if (ticks % 14 == 0) {
                foods = foods + FallingFood(nextId++, Random.nextFloat() * 0.85f, -0.08f)
            }
            foods = foods.map { it.copy(yFraction = it.yFraction + 0.014f) }
                .filter { it.yFraction < 1.05f }
        }
        onFinish(score)
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF101A14).copy(alpha = 0.96f)).padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ketuk Makanan", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text("Skor $score · ${secondsLeft} detik", color = Color(0xFFFACC15), fontWeight = FontWeight.Bold)
            }
            Text(
                "Ketuk makanan yang jatuh sebelum menyentuh lantai.",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFDDF0FF), Color(0xFF9A744E))))
            ) {
                foods.forEach { food ->
                    Box(
                        modifier = Modifier
                            .offset(
                                x = maxWidth * food.xFraction,
                                y = maxHeight * food.yFraction
                            )
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFFFFE9A8), Color(0xFFF59E0B))))
                            .border(3.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                            .clickable {
                                foods = foods.filterNot { it.id == food.id }
                                score += 1
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Rp", fontWeight = FontWeight.ExtraBold, color = Color(0xFF7A3B12), fontSize = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF14532D))
            ) {
                Text("Berhenti main", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun loadSiKramat(context: Context, accountId: String): SiKramatState {
    val sp = context.getSharedPreferences("si_kramat_pet", Context.MODE_PRIVATE)
    val prefix = "pet_$accountId" + "_"
    val owned = sp.getString(prefix + "owned", null)
        ?.split(",")?.filter { it.isNotBlank() }?.toSet()
        ?: SiKramatState().ownedItems
    return SiKramatState(
        name = sp.getString(prefix + "name", "Si Kramat") ?: "Si Kramat",
        kenyang = sp.getInt(prefix + "kenyang", 80),
        kebersihan = sp.getInt(prefix + "kebersihan", 80),
        energi = sp.getInt(prefix + "energi", 80),
        kesenangan = sp.getInt(prefix + "kesenangan", 80),
        lastMillis = sp.getLong(prefix + "last", 0L),
        spentCoins = sp.getInt(prefix + "spent", 0),
        miniGameCoins = sp.getInt(prefix + "mini", 0),
        ownedItems = owned,
        hatId = sp.getString(prefix + "hat", "kopiah_hijau") ?: "kopiah_hijau",
        outfitId = sp.getString(prefix + "outfit", "warna_kuning") ?: "warna_kuning",
        roomId = sp.getString(prefix + "room", "ruang_pagi") ?: "ruang_pagi",
        clothingId = sp.getString(prefix + "clothing", "busana_biasa") ?: "busana_biasa",
        toyId = sp.getString(prefix + "toy", "mainan_tidak_ada") ?: "mainan_tidak_ada",
        roomChosen = if (sp.contains(prefix + "roomChosen")) {
            sp.getBoolean(prefix + "roomChosen", false)
        } else {
            // Data lama: ruangan bukan bawaan berarti pernah memilih di toko.
            val oldRoom = sp.getString(prefix + "room", "ruang_pagi") ?: "ruang_pagi"
            oldRoom != "ruang_pagi" || owned.any {
                it.startsWith("ruang_") && it != "ruang_pagi"
            }
        },
        missionCoins = sp.getInt(prefix + "missionCoins", 0),
        missionDate = sp.getString(prefix + "missionDate", "") ?: "",
        missionsDone = sp.getString(prefix + "missionsDone", null)
            ?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
        totalPlays = sp.getInt(prefix + "totalPlays", 0)
    )
}

private fun saveSiKramat(context: Context, accountId: String, state: SiKramatState) {
    val prefix = "pet_$accountId" + "_"
    context.getSharedPreferences("si_kramat_pet", Context.MODE_PRIVATE).edit()
        .putString(prefix + "name", state.name)
        .putInt(prefix + "kenyang", state.kenyang)
        .putInt(prefix + "kebersihan", state.kebersihan)
        .putInt(prefix + "energi", state.energi)
        .putInt(prefix + "kesenangan", state.kesenangan)
        .putLong(prefix + "last", state.lastMillis)
        .putInt(prefix + "spent", state.spentCoins)
        .putInt(prefix + "mini", state.miniGameCoins)
        .putString(prefix + "owned", state.ownedItems.joinToString(","))
        .putString(prefix + "hat", state.hatId)
        .putString(prefix + "outfit", state.outfitId)
        .putString(prefix + "room", state.roomId)
        .putString(prefix + "clothing", state.clothingId)
        .putString(prefix + "toy", state.toyId)
        .putBoolean(prefix + "roomChosen", state.roomChosen)
        .putInt(prefix + "missionCoins", state.missionCoins)
        .putString(prefix + "missionDate", state.missionDate)
        .putString(prefix + "missionsDone", state.missionsDone.joinToString(","))
        .putInt(prefix + "totalPlays", state.totalPlays)
        .apply()
}
