package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.local.TagihKuDatabase
import com.example.notifications.ReminderScheduler
import com.example.ui.screens.LocalAccountScreen
import com.example.ui.screens.MainAppScaffold
import com.example.ui.theme.TagihKuTheme
import com.example.ui.viewmodel.OfflineTagihKuViewModel

class MainActivity : ComponentActivity() {

    private var deepLinkBillId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureNotificationChannels(this)
        com.example.notifications.NotificationPrefsStore.ensureLoaded(this)
        com.example.data.prefs.AppPrefsStore.ensureLoaded(this)
        deepLinkBillId = intent?.getStringExtra(ReminderScheduler.EXTRA_OPEN_BILL_ID)

        setContent {
            val appPrefs by com.example.data.prefs.AppPrefsStore.state.collectAsStateWithLifecycle()
            TagihKuTheme(
                palette = appPrefs.themePalette,
                themeMode = appPrefs.themeMode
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

                val accounts by viewModel.accounts.collectAsStateWithLifecycle()
                val rembugList by viewModel.rembugList.collectAsStateWithLifecycle()
                val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
                val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
                val isSeeding by viewModel.isSeeding.collectAsStateWithLifecycle()

                val currentAccount = activeAccount
                if (currentAccount == null) {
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
                                onSuccess = {}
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
                } else {
                    key(currentAccount.id) {
                        MainAppScaffold(
                            viewModel = viewModel,
                            activeAccount = currentAccount,
                            deepLinkBillId = deepLinkBillId,
                            onDeepLinkConsumed = { deepLinkBillId = null }
                        )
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
    }
}
