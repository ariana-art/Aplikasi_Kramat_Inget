package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag

data class PickedContact(
    val name: String,
    val phone: String
)

/**
 * Normalizes a phone number picked from the system Contacts app into clean Indonesian format
 * (strips spaces/dashes/parens and converts leading +62/62 to 0 when followed by mobile digits).
 */
fun normalizePickedPhone(raw: String): String {
    val cleaned = raw.trim().filter { it.isDigit() || it == '+' }
    return when {
        cleaned.startsWith("+62") && cleaned.length > 5 -> "0" + cleaned.removePrefix("+62")
        cleaned.startsWith("628") && cleaned.length > 6 -> "0" + cleaned.removePrefix("62")
        else -> cleaned
    }
}

/**
 * Reads only the single contact row returned by the system Contact Picker URI.
 * Uses Android's zero-permission ACTION_PICK flow — no READ_CONTACTS permission required.
 */
fun readContactFromUri(context: Context, uri: Uri): PickedContact? {
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER
    )
    return runCatching {
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
            val rawPhone = if (phoneIdx >= 0) cursor.getString(phoneIdx).orEmpty().trim() else ""
            val phone = normalizePickedPhone(rawPhone)
            if (phone.isBlank()) null else PickedContact(name = name, phone = phone)
        }
    }.getOrNull()
}

/**
 * Guards App Lock from locking the screen while the user is picking a phone number
 * from the system Contacts app.
 */
object ExternalPickerGuard {
    @Volatile
    private var launchedAtMillis: Long = 0L

    fun markLaunched() {
        launchedAtMillis = System.currentTimeMillis()
    }

    fun clear() {
        launchedAtMillis = 0L
    }

    fun consumeSkipLock(): Boolean {
        val ts = launchedAtMillis
        if (ts == 0L) return false
        launchedAtMillis = 0L
        // Only suppress lock for a normal contact-pick round trip (up to 3 minutes)
        return (System.currentTimeMillis() - ts) in 0L..180_000L
    }
}

@Composable
fun rememberContactPickerLauncher(
    onContactPicked: (PickedContact) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        ExternalPickerGuard.clear()
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        val picked = readContactFromUri(context, uri)
        if (picked != null) {
            onContactPicked(picked)
        } else {
            Toast.makeText(context, "Nomor telepon pada kontak ini kosong.", Toast.LENGTH_SHORT).show()
        }
    }
    return {
        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        ExternalPickerGuard.markLaunched()
        runCatching { launcher.launch(intent) }.onFailure {
            ExternalPickerGuard.clear()
            Toast.makeText(context, "Aplikasi Kontak tidak tersedia di perangkat ini.", Toast.LENGTH_SHORT).show()
        }
    }
}

/**
 * Standard 48.dp-accessible trailing icon button that opens the system Contact Picker
 * to populate phone number fields without requesting broad READ_CONTACTS permission.
 */
@Composable
fun ContactPickerIconButton(
    onContactPicked: (PickedContact) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "pick_contact_button"
) {
    val launchPicker = rememberContactPickerLauncher(onContactPicked = onContactPicked)
    IconButton(
        onClick = launchPicker,
        modifier = modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Filled.Contacts,
            contentDescription = "Pilih nomor dari Kontak HP",
            tint = MaterialTheme.colorScheme.primary
        )
    }
}
