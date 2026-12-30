package com.matrice.ui.scanner

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PersistableBundle
import android.provider.CalendarContract
import android.provider.ContactsContract
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.matrice.R
import com.matrice.domain.model.QrPayload
import com.matrice.domain.parser.QrPayloadCodec
import java.time.ZoneId
import java.time.ZoneOffset

/** Whether the content should stay out of previews. */
internal val QrPayload.isSecret: Boolean get() = this is QrPayload.Wifi || this is QrPayload.OtpAuth

@StringRes
internal fun QrPayload.typeLabel(): Int = when (this) {
    is QrPayload.Url -> R.string.type_url
    is QrPayload.Text -> R.string.type_text
    is QrPayload.Wifi -> R.string.type_wifi
    is QrPayload.Email -> R.string.type_email
    is QrPayload.Phone -> R.string.type_phone
    is QrPayload.Sms -> R.string.type_sms
    is QrPayload.Contact -> R.string.type_contact
    is QrPayload.Location -> R.string.type_location
    is QrPayload.Event -> R.string.type_event
    is QrPayload.OtpAuth -> R.string.type_otp
}

/** The label of the main action, or `null` if another app has nothing to do with this content. */
@StringRes
internal fun QrPayload.openLabel(): Int? = when (this) {
    is QrPayload.Url -> R.string.action_open_link
    is QrPayload.Email -> R.string.action_write_email
    is QrPayload.Phone -> R.string.action_dial
    is QrPayload.Sms -> R.string.action_write_message
    is QrPayload.Contact -> R.string.action_add_contact
    is QrPayload.Location -> R.string.action_open_map
    is QrPayload.Event -> R.string.action_add_event
    is QrPayload.OtpAuth -> R.string.action_add_otp
    is QrPayload.Text, is QrPayload.Wifi -> null
}

private fun QrPayload.openIntent(raw: String): Intent? = when (this) {
    is QrPayload.Url -> Intent(Intent.ACTION_VIEW, url.toUri().normalizeScheme())
    is QrPayload.Email -> Intent(Intent.ACTION_SENDTO, QrPayloadCodec.encode(this).toUri())
    is QrPayload.Phone -> Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
    is QrPayload.Sms -> Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)).putExtra("sms_body", message)
    is QrPayload.Location -> Intent(Intent.ACTION_VIEW, QrPayloadCodec.encode(this).toUri())
    is QrPayload.OtpAuth -> Intent(Intent.ACTION_VIEW, raw.trim().toUri().normalizeScheme())
    is QrPayload.Contact -> Intent(ContactsContract.Intents.Insert.ACTION)
        .setType(ContactsContract.RawContacts.CONTENT_TYPE)
        .putExtra(ContactsContract.Intents.Insert.NAME, fullName)
        .putExtra(ContactsContract.Intents.Insert.PHONE, phone)
        .putExtra(ContactsContract.Intents.Insert.EMAIL, email)
        .putExtra(ContactsContract.Intents.Insert.COMPANY, organization)
        .putExtra(ContactsContract.Intents.Insert.JOB_TITLE, title)
        .putExtra(ContactsContract.Intents.Insert.POSTAL, address)
        .putExtra(ContactsContract.Intents.Insert.NOTES, listOf(website, note).filter { it.isNotEmpty() }.joinToString("\n"))
    is QrPayload.Event -> {
        // The calendar expects all-day events in UTC, with the end on the day after the last one
        val zone = if (allDay) ZoneOffset.UTC else ZoneId.systemDefault()
        val last = if (allDay) (end ?: start).plusDays(1) else end
        Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            .putExtra(CalendarContract.Events.DESCRIPTION, description)
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, allDay)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.atZone(zone).toInstant().toEpochMilli())
            .apply {
                if (last != null) putExtra(CalendarContract.EXTRA_EVENT_END_TIME, last.atZone(zone).toInstant().toEpochMilli())
            }
    }
    is QrPayload.Text, is QrPayload.Wifi -> null
}

/** Returns `false` if no installed app can open the content. */
internal fun Context.openPayload(result: ScanResult): Boolean {
    val intent = result.payload.openIntent(result.raw) ?: return false
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        // The matching app doesn't accept calls from others
        false
    }
}

internal fun Context.shareText(text: String) {
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(intent, null))
}

/** Set [sensitive] to hide the text in the clipboard preview. */
internal fun Context.copyText(text: String, sensitive: Boolean) {
    val clip = ClipData.newPlainText(getString(R.string.app_name), text)
    if (sensitive) {
        clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    }
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}
