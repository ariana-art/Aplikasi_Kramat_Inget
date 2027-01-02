package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.local.TagihKuDatabase
import com.example.notifications.ReminderScheduler
import com.example.data.model.AccountRole
import com.example.data.prefs.AppPrefsStore
import com.example.ui.screens.AppLockOverlayScreen
import com.example.ui.screens.InitialSetupWizardScreen
import com.example.ui.screens.LocalAccountScreen
import com.example.ui.screens.MainAppScaffold
import com.example.ui.theme.GlassBackdrop
import com.example.ui.theme.TagihKuTheme
import com.example.ui.viewmodel.OfflineTagihKuViewModel

/** Skala tampilan aplikasi: 85% agar lebih banyak isi terlihat di layar. */
const val APP_DISPLAY_SCALE = 0.85f

class MainActivity : ComponentActivity() {

    private var deepLinkBillId by mutableStateOf<String?>(null)
    private var deepLinkOpenChat by mutableStateOf(false)
    private var deepLinkBillFilter by mutableStateOf<String?>(null)
    private var deepLinkOpenRembug by mutableStateOf(false)
    private var deepLinkAddBill by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureNotificationChannels(this)
        com.example.notifications.NotificationPrefsStore.ensureLoaded(this)
        com.example.data.prefs.AppPrefsStore.ensureLoaded(this)
        deepLinkBillId = intent?.getStringExtra(ReminderScheduler.EXTRA_OPEN_BILL_ID)
        deepLinkOpenChat = intent?.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_CHAT, false) == true
        deepLinkBillFilter = intent?.getStringExtra(com.example.widget.KramatWidgetUpdater.EXTRA_OPEN_BILL_FILTER)
        deepLinkOpenRembug = intent?.getBooleanExtra(com.example.widget.KramatWidgetUpdater.EXTRA_OPEN_REMBUG, false) == true
        deepLinkAddBill = intent?.getBooleanExtra(com.example.widget.KramatWidgetUpdater.EXTRA_OPEN_ADD_BILL, false) == true

        setContent {
            val appPrefs by com.example.data.prefs.AppPrefsStore.state.collectAsStateWithLifecycle()
            val baseDensity = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                    density = baseDensity.density * APP_DISPLAY_SCALE,
                    fontScale = baseDensity.fontScale * if (appPrefs.lapanganMode) 1.18f else 1f
                )
            ) {
            TagihKuTheme(
                palette = appPrefs.themePalette,
                customColorHex = appPrefs.customThemeColorHex,
                themeMode = appPrefs.themeMode,
                themeStyle = appPrefs.themeStyle,
                fontOption = appPrefs.fontOption
            ) {
                val database = remember { TagihKuDatabase.getInstance(applicationContext) }
                val repository = remember { OfflineTagihKuRepository(database.dao()) }
                val viewModel: OfflineTagihKuViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { OfflineTagihKuViewModel(repository) }
                    }
                )

                // Seed hidden PIN-protected Admin account & bundled 17 Desa / 152 Rembug / 4,110 Anggota CSV
                LaunchedEffect(Unit) {
                    viewModel.ensureSeeded(applicationContext)
                }

                // Auto-check GitHub Releases update once on launch (throttled to 6h interval)
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(1_500L)
                    com.example.update.AppUpdateController.checkForUpdate(
                        context = applicationContext,
                        isManual = false
                    )
                }

                com.example.ui.components.AppUpdateDialogHost()

                val accounts by viewModel.accounts.collectAsStateWithLifecycle()
                val rembugList by viewModel.rembugList.collectAsStateWithLifecycle()
                val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
                val isSessionLoaded = sessionState.isLoaded
                val currentAccount = sessionState.activeAccount
                val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
                val isSeeding by viewModel.isSeeding.collectAsStateWithLifecycle()
                var previousAccountId by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(currentAccount?.id) {
                    val newId = currentAccount?.id
                    if (previousAccountId != null && newId == null) {
                        ReminderScheduler.clearAllAccountNotificationsAndAlarms(applicationContext)
                        ReminderScheduler.cancelBackgroundSync(applicationContext)
                        com.example.notifications.FcmTopicManager.clearOnSignOut(applicationContext)
                    } else if (previousAccountId != null && newId != null && previousAccountId != newId) {
                        ReminderScheduler.clearAllAccountNotificationsAndAlarms(applicationContext)
                        com.example.notifications.FcmTopicManager.clearOnSignOut(applicationContext)
                    }
                    previousAccountId = newId
                }

                var isAppLocked by rememberSaveable { mutableStateOf(appPrefs.appLockEnabled) }
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, appPrefs.appLockEnabled) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP && !isChangingConfigurations && appPrefs.appLockEnabled) {
                            if (!com.example.ui.components.ExternalPickerGuard.consumeSkipLock()) {
                                isAppLocked = true
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                GlassBackdrop {
                    if (appPrefs.appLockEnabled && appPrefs.appLockPinHash.isNotBlank() && isAppLocked) {
                        AppLockOverlayScreen(
                            expectedHash = appPrefs.appLockPinHash,
                            expectedSalt = appPrefs.appLockPinSalt,
                            onUnlocked = { isAppLocked = false }
                        )
                    } else if (!isSessionLoaded) {
                        Surface(
                            modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {}
                    } else if (currentAccount == null) {
                    val hasGeneralAccount = remember(accounts) {
                        accounts.any { it.role == AccountRole.UMUM }
                    }
                    if (!isSeeding && !appPrefs.onboardingCompleted && !hasGeneralAccount) {
                        InitialSetupWizardScreen(
                            isBusy = isBusy,
                            onCompleteSetup = { displayName, username, pin, hour, minute, daysBefore, dailyEnabled, onError ->
                                viewModel.createAccount(
                                    displayName = displayName,
                                    username = username,
                                    role = AccountRole.UMUM,
                                    pin = pin,
                                    rembugFilter = "",
                                    reminderHour = hour,
                                    reminderMinute = minute,
                                    remindDaysBefore = daysBefore,
                                    dailySummaryEnabled = dailyEnabled,
                                    onError = onError,
                                    onSuccess = {
                                        AppPrefsStore.update(applicationContext) {
                                            it.copy(onboardingCompleted = true)
                                        }
                                        ReminderScheduler.scheduleDailySummary(
                                            context = applicationContext,
                                            enabled = dailyEnabled,
                                            hour = hour,
                                            minute = minute,
                                            pendingCount = 0,
                                            overdueCount = 0
                                        )
                                    }
                                )
                            },
                            onSkipToLogin = {
                                AppPrefsStore.update(applicationContext) {
                                    it.copy(onboardingCompleted = true)
                                }
                            }
                        )
                    } else {
                        LocalAccountScreen(
                            accounts = accounts,
                            rembugList = rembugList,
                            isBusy = isBusy,
                            isSeeding = isSeeding,
                            onCreateAccount = { displayName, username, role, pin, rembugFilter, onError ->
                                viewModel.createAccount(
                                    displayName = displayName,
                                    username = username,
                                    role = role,
                                    pin = pin,
                                    rembugFilter = rembugFilter,
                                    onError = onError,
                                    onSuccess = {
                                        AppPrefsStore.update(applicationContext) {
                                            it.copy(onboardingCompleted = true)
                                        }
                                    }
                                )
                            },
                        onLoginAccount = { account, pin, onError ->
                            viewModel.loginAccount(
                                account = account,
                                pin = pin,
                                onError = onError,
                                onSuccess = {}
                            )
                        },
                        onAdminLogin = { pin, onError ->
                            viewModel.loginAdminByPin(
                                pin = pin,
                                onError = onError,
                                onSuccess = {}
                            )
                        }
                    )
                    }
                } else {
                    key(currentAccount.id) {
                        MainAppScaffold(
                            viewModel = viewModel,
                            activeAccount = currentAccount,
                            deepLinkBillId = deepLinkBillId,
                            onDeepLinkConsumed = { deepLinkBillId = null },
                            deepLinkOpenChat = deepLinkOpenChat,
                            onOpenChatConsumed = { deepLinkOpenChat = false },
                            deepLinkBillFilter = deepLinkBillFilter,
                            onBillFilterDeepLinkConsumed = { deepLinkBillFilter = null },
                            deepLinkOpenRembug = deepLinkOpenRembug,
                            onOpenRembugConsumed = { deepLinkOpenRembug = false },
                            deepLinkAddBill = deepLinkAddBill,
                            onAddBillConsumed = { deepLinkAddBill = false }
                        )
                    }
                }
                    }
            }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val openId = intent.getStringExtra(ReminderScheduler.EXTRA_OPEN_BILL_ID)
        if (!openId.isNullOrBlank()) {
            deepLinkBillId = openId
        }
        if (intent.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_CHAT, false)) {
            deepLinkOpenChat = true
        }
        val filterExtra = intent.getStringExtra(com.example.widget.KramatWidgetUpdater.EXTRA_OPEN_BILL_FILTER)
        if (!filterExtra.isNullOrBlank()) {
            deepLinkBillFilter = filterExtra
        }
        if (intent.getBooleanExtra(com.example.widget.KramatWidgetUpdater.EXTRA_OPEN_REMBUG, false)) {
            deepLinkOpenRembug = true
        }
        if (intent.getBooleanExtra(com.example.widget.KramatWidgetUpdater.EXTRA_OPEN_ADD_BILL, false)) {
            deepLinkAddBill = true
        }
    }
}
