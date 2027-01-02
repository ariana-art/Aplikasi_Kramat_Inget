package com.example.notifications

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.data.local.TagihKuDatabase
import com.example.data.prefs.AppPrefsStore
import com.example.ui.theme.LocalAppAccents
import com.example.ui.theme.TagihKuTheme
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FullScreenReminderActivity : ComponentActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val timerHandler = Handler(Looper.getMainLooper())
    private var remainingSeconds by mutableIntStateOf(30)
    private var totalSeconds = 30
    private var effectsStopped by mutableStateOf(false)
    private var autoCloseEnabled = true
    private var isPreviewMode = false
    private var activeNotifId = 800_999
    private var activeTitle = ""
    private var activeMessage = ""
    private var activeBillId: String? = null

    private val countdownRunnable = object : Runnable {
        override fun run() {
            if (remainingSeconds > 1) {
                remainingSeconds -= 1
                timerHandler.postDelayed(this, 1000L)
            } else {
                remainingSeconds = 0
                stopAlertEffects()
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (autoCloseEnabled) {
                    if (!isPreviewMode) {
                        ReminderScheduler.showNotification(
                            context = this@FullScreenReminderActivity,
                            notificationId = activeNotifId + 50_000,
                            channelId = ReminderScheduler.CHANNEL_SUMMARY_ID,
                            title = "Terlewat: $activeTitle",
                            message = activeMessage,
                            openBillId = activeBillId,
                            forceStyle = NotificationDisplayStyle.SHORT
                        )
                    }
                    finish()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenFlags()
        enableEdgeToEdge()

        val prefs = NotificationPrefsStore.ensureLoaded(this)
        val appPrefs = AppPrefsStore.ensureLoaded(this)

        activeNotifId = intent.getIntExtra(EXTRA_NOTIF_ID, 800_999)
        activeBillId = intent.getStringExtra(ReminderScheduler.EXTRA_BILL_ID)
        activeTitle = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Pengingat Kramat Inget"
        activeMessage = intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE)
            ?: "Ada jadwal pengingat yang perlu ditindaklanjuti."
        val phone = intent.getStringExtra(EXTRA_PHONE).orEmpty()
        isPreviewMode = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: ReminderScheduler.TYPE_BILL

        totalSeconds = prefs.fullScreenDurationSeconds.coerceIn(5, 300)
        remainingSeconds = totalSeconds
        autoCloseEnabled = prefs.autoCloseFullScreen

        startAlertEffects(prefs)
        timerHandler.postDelayed(countdownRunnable, 1000L)

        setContent {
            val baseDensity = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                    density = baseDensity.density * com.example.APP_DISPLAY_SCALE,
                    fontScale = baseDensity.fontScale * if (appPrefs.lapanganMode) 1.18f else 1f
                )
            ) {
            TagihKuTheme(
                palette = appPrefs.themePalette,
                themeMode = appPrefs.themeMode,
                themeStyle = appPrefs.themeStyle
            ) {
                FullScreenReminderContent(
                    title = activeTitle,
                    message = activeMessage,
                    type = type,
                    phone = phone,
                    snoozeMinutes = prefs.snoozeMinutes,
                    totalSeconds = totalSeconds,
                    remainingSeconds = remainingSeconds,
                    effectsStopped = effectsStopped,
                    autoCloseEnabled = autoCloseEnabled,
                    hasBillAction = !activeBillId.isNullOrBlank() && !isPreviewMode,
                    isPreview = isPreviewMode,
                    onMarkDone = {
                        stopAlertEffects()
                        NotificationManagerCompat.from(this).cancel(activeNotifId)
                        val billId = activeBillId
                        if (!billId.isNullOrBlank() && !isPreviewMode) {
                            ReminderScheduler.cancelBillReminder(this, billId)
                            val appCtx = applicationContext
                            CoroutineScope(Dispatchers.IO).launch {
                                runCatching {
                                    TagihKuDatabase.getInstance(appCtx).dao()
                                        .markBillPaid(billId, System.currentTimeMillis())
                                }
                            }
                        }
                        finish()
                    },
                    onSnooze = {
                        stopAlertEffects()
                        NotificationManagerCompat.from(this).cancel(activeNotifId)
                        if (!isPreviewMode) {
                            ReminderScheduler.scheduleSnoozeReminder(
                                context = this,
                                billId = activeBillId,
                                type = type,
                                title = activeTitle,
                                message = activeMessage,
                                delayMinutes = prefs.snoozeMinutes,
                                phone = phone
                            )
                        }
                        finish()
                    },
                    onWhatsApp = {
                        stopAlertEffects()
                        ReminderScheduler.openWhatsAppDirect(
                            context = this,
                            phone = phone,
                            message = "$activeTitle\n$activeMessage"
                        )
                    },
                    onOpenApp = {
                        stopAlertEffects()
                        NotificationManagerCompat.from(this).cancel(activeNotifId)
                        val launch = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            if (!activeBillId.isNullOrBlank()) {
                                putExtra(ReminderScheduler.EXTRA_OPEN_BILL_ID, activeBillId)
                            }
                        }
                        startActivity(launch)
                        finish()
                    },
                    onDismiss = {
                        stopAlertEffects()
                        NotificationManagerCompat.from(this).cancel(activeNotifId)
                        finish()
                    }
                )
            }
            }
        }
    }

    private fun configureLockScreenFlags() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
    }

    private fun startAlertEffects(prefs: NotificationPrefs) {
        val soundUri = NotificationPrefsStore.resolveSoundUri(this, prefs)
        if (soundUri != null) {
            runCatching {
                val player = MediaPlayer().apply {
                    val usage = if (prefs.soundMode == NotificationSoundMode.ALARM) {
                        AudioAttributes.USAGE_ALARM
                    } else {
                        AudioAttributes.USAGE_NOTIFICATION_RINGTONE
                    }
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(usage)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(applicationContext, soundUri)
                    isLooping = prefs.loopSoundInFullScreen
                    prepare()
                    start()
                }
                mediaPlayer = player
            }
        }

        if (prefs.vibrateEnabled) {
            runCatching {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                vibrator = vib
                val pattern = longArrayOf(0L, 450L, 350L, 450L, 900L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib.vibrate(VibrationEffect.createWaveform(pattern, if (prefs.loopSoundInFullScreen) 0 else -1))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(pattern, if (prefs.loopSoundInFullScreen) 0 else -1)
                }
            }
        }
    }

    private fun stopAlertEffects() {
        timerHandler.removeCallbacks(countdownRunnable)
        effectsStopped = true
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    override fun onDestroy() {
        stopAlertEffects()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"
        const val EXTRA_PHONE = "extra_phone"
    }
}

@Composable
private fun FullScreenReminderContent(
    title: String,
    message: String,
    type: String,
    phone: String,
    snoozeMinutes: Int,
    totalSeconds: Int,
    remainingSeconds: Int,
    effectsStopped: Boolean,
    autoCloseEnabled: Boolean,
    hasBillAction: Boolean,
    isPreview: Boolean,
    onMarkDone: () -> Unit,
    onSnooze: () -> Unit,
    onWhatsApp: () -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val accents = LocalAppAccents.current
    val infinite = rememberInfiniteTransition(label = "fullscreen_bell_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = if (effectsStopped) 1.0f else 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val timeText = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID")).format(Date())
    val badgeText = when {
        isPreview -> "Uji Coba Layar Penuh"
        type == ReminderScheduler.TYPE_REMBUG -> "Jadwal Rembug"
        type == ReminderScheduler.TYPE_SUMMARY -> "Ringkasan Harian"
        else -> "Pengingat Kramat Inget"
    }
    val progress = if (totalSeconds > 0) (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = accents.heroGradient))
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = timeText,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                // Countdown duration pill & bar
                Surface(
                    color = Color.Black.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(0.86f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when {
                                    effectsStopped -> "Alarm berhenti otomatis"
                                    autoCloseEnabled -> "Mati & tutup otomatis dalam ${remainingSeconds} dtk"
                                    else -> "Alarm berhenti dalam ${remainingSeconds} dtk"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = Color(0xFFFBBF24),
                            trackColor = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .scale(pulse)
                            .background(Color.White.copy(alpha = 0.14f), CircleShape)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(88.dp)
                            .background(Color(0xFFFBBF24), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Pengingat aktif",
                            tint = Color(0xFF1F2937),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.96f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasBillAction) {
                    Button(
                        onClick = onMarkDone,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF22C55E),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier.fillMaxWidth().testTag("fullscreen_mark_done_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tandai Selesai", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }

                if (phone.isNotBlank()) {
                    Button(
                        onClick = onWhatsApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth().testTag("fullscreen_wa_button")
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Chat WhatsApp Anggota")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSnooze,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.weight(1f).testTag("fullscreen_snooze_button")
                    ) {
                        Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tunda $snoozeMinutes mnt")
                    }
                    Button(
                        onClick = onOpenApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFBBF24),
                            contentColor = Color(0xFF1F2937)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.weight(1f).testTag("fullscreen_open_button")
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPreview) "Kembali" else "Buka")
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().testTag("fullscreen_dismiss_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White.copy(alpha = 0.88f))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tutup Notifikasi", color = Color.White.copy(alpha = 0.92f))
                }
            }
        }
    }
}
