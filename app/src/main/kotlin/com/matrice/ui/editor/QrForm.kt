package com.matrice.ui.editor

import androidx.annotation.StringRes
import com.matrice.R
import com.matrice.domain.model.OtpAlgorithm
import com.matrice.domain.model.OtpType
import com.matrice.domain.model.QrPayload
import com.matrice.domain.model.Symbology
import com.matrice.domain.model.WifiSecurity
import com.matrice.domain.parser.BarcodeText
import com.matrice.domain.parser.QrPayloadCodec
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

enum class FormField(@StringRes val label: Int, val default: String = "") {
    URL(R.string.field_url),
    TEXT(R.string.field_text),
    WIFI_SSID(R.string.field_ssid),
    WIFI_PASSWORD(R.string.field_password),
    EMAIL_ADDRESS(R.string.field_email),
    EMAIL_SUBJECT(R.string.field_subject),
    EMAIL_BODY(R.string.field_message),
    PHONE_NUMBER(R.string.field_phone),
    SMS_NUMBER(R.string.field_phone),
    SMS_MESSAGE(R.string.field_message),
    CONTACT_FIRST_NAME(R.string.field_first_name),
    CONTACT_LAST_NAME(R.string.field_last_name),
    CONTACT_ORGANIZATION(R.string.field_organization),
    CONTACT_TITLE(R.string.field_job_title),
    CONTACT_PHONE(R.string.field_phone),
    CONTACT_EMAIL(R.string.field_email),
    CONTACT_ADDRESS(R.string.field_address),
    CONTACT_WEBSITE(R.string.field_website),
    CONTACT_NOTE(R.string.field_note),
    LATITUDE(R.string.field_latitude),
    LONGITUDE(R.string.field_longitude),
    LOCATION_LABEL(R.string.field_place_name),
    EVENT_TITLE(R.string.field_event_title),
    EVENT_LOCATION(R.string.field_event_location),
    EVENT_DESCRIPTION(R.string.field_description),
    OTP_ACCOUNT(R.string.field_account),
    OTP_ISSUER(R.string.field_issuer),
    OTP_SECRET(R.string.field_secret),
    OTP_PERIOD(R.string.field_period, default = "30"),
    OTP_COUNTER(R.string.field_counter, default = "0"),

    /** The content of a linear barcode, which has no [QrType]. */
    BARCODE(R.string.field_barcode),
}

/** The first field is shown as the summary, so it must not be a secret. */
enum class QrType(@StringRes val label: Int, vararg val fields: FormField) {
    URL(R.string.type_url, FormField.URL),
    TEXT(R.string.type_text, FormField.TEXT),
    WIFI(R.string.type_wifi, FormField.WIFI_SSID, FormField.WIFI_PASSWORD),
    EMAIL(R.string.type_email, FormField.EMAIL_ADDRESS, FormField.EMAIL_SUBJECT, FormField.EMAIL_BODY),
    PHONE(R.string.type_phone, FormField.PHONE_NUMBER),
    SMS(R.string.type_sms, FormField.SMS_NUMBER, FormField.SMS_MESSAGE),
    CONTACT(
        R.string.type_contact,
        FormField.CONTACT_FIRST_NAME,
        FormField.CONTACT_LAST_NAME,
        FormField.CONTACT_ORGANIZATION,
        FormField.CONTACT_TITLE,
        FormField.CONTACT_PHONE,
        FormField.CONTACT_EMAIL,
        FormField.CONTACT_ADDRESS,
        FormField.CONTACT_WEBSITE,
        FormField.CONTACT_NOTE,
    ),
    LOCATION(R.string.type_location, FormField.LATITUDE, FormField.LONGITUDE, FormField.LOCATION_LABEL),
    EVENT(R.string.type_event, FormField.EVENT_TITLE, FormField.EVENT_LOCATION, FormField.EVENT_DESCRIPTION),
    OTP(
        R.string.type_otp,
        FormField.OTP_ACCOUNT,
        FormField.OTP_ISSUER,
        FormField.OTP_SECRET,
        FormField.OTP_PERIOD,
        FormField.OTP_COUNTER,
    ),
}

internal val QrPayload.type: QrType
    get() = when (this) {
        is QrPayload.Url -> QrType.URL
        is QrPayload.Text -> QrType.TEXT
        is QrPayload.Wifi -> QrType.WIFI
        is QrPayload.Email -> QrType.EMAIL
        is QrPayload.Phone -> QrType.PHONE
        is QrPayload.Sms -> QrType.SMS
        is QrPayload.Contact -> QrType.CONTACT
        is QrPayload.Location -> QrType.LOCATION
        is QrPayload.Event -> QrType.EVENT
        is QrPayload.OtpAuth -> QrType.OTP
    }

/** What the user typed, complete or not. Every type keeps its own values when the type changes. */
data class QrForm(
    val type: QrType = QrType.URL,
    val texts: Map<FormField, String> = emptyMap(),
    val wifiSecurity: WifiSecurity = WifiSecurity.WPA,
    val wifiHidden: Boolean = false,
    val eventStart: LocalDateTime,
    val eventEnd: LocalDateTime = eventStart.plusHours(1),
    val eventAllDay: Boolean = false,
    val otpType: OtpType = OtpType.TOTP,
    val otpAlgorithm: OtpAlgorithm = OtpAlgorithm.SHA1,
    val otpDigits: Int = 6,
    val symbology: Symbology = Symbology.QR,
) {
    /** The fields that apply to the current options. */
    val visibleFields: List<FormField>
        get() = if (symbology.linear) listOf(FormField.BARCODE) else type.fields.filterNot {
            (it == FormField.WIFI_PASSWORD && wifiSecurity == WifiSecurity.NONE) ||
                (it == FormField.OTP_PERIOD && otpType != OtpType.TOTP) ||
                (it == FormField.OTP_COUNTER && otpType != OtpType.HOTP)
        }

    /** A short text for the editor, without secrets. */
    val summary: String
        get() = if (symbology.linear) {
            text(FormField.BARCODE).trim()
        } else if (type == QrType.CONTACT) {
            contact().run { fullName.ifEmpty { organization } }
        } else {
            text(type.fields.first()).trim()
        }

    val eventEndsBeforeStart: Boolean
        get() = if (eventAllDay) eventEnd.toLocalDate() < eventStart.toLocalDate() else eventEnd < eventStart

    fun text(field: FormField): String = texts[field] ?: field.default

    fun withText(field: FormField, value: String): QrForm = copy(texts = texts + (field to value))

    /** Fills in an existing code of any kind. */
    fun withCode(content: String, symbology: Symbology): QrForm = if (symbology.linear) {
        copy(symbology = symbology).withText(FormField.BARCODE, content)
    } else {
        copy(symbology = symbology).withPayload(QrPayloadCodec.decode(content))
    }

    /** Fills in an existing code. The other types keep their values. */
    fun withPayload(payload: QrPayload): QrForm = when (payload) {
        is QrPayload.Url -> filled(QrType.URL, FormField.URL to payload.url)
        is QrPayload.Text -> filled(QrType.TEXT, FormField.TEXT to payload.text)
        is QrPayload.Wifi -> filled(
            QrType.WIFI,
            FormField.WIFI_SSID to payload.ssid,
            FormField.WIFI_PASSWORD to payload.password,
        ).copy(wifiSecurity = payload.security, wifiHidden = payload.hidden)
        is QrPayload.Email -> filled(
            QrType.EMAIL,
            FormField.EMAIL_ADDRESS to payload.address,
            FormField.EMAIL_SUBJECT to payload.subject,
            FormField.EMAIL_BODY to payload.body,
        )
        is QrPayload.Phone -> filled(QrType.PHONE, FormField.PHONE_NUMBER to payload.number)
        is QrPayload.Sms -> filled(
            QrType.SMS,
            FormField.SMS_NUMBER to payload.number,
            FormField.SMS_MESSAGE to payload.message,
        )
        is QrPayload.Contact -> filled(
            QrType.CONTACT,
            FormField.CONTACT_FIRST_NAME to payload.firstName,
            FormField.CONTACT_LAST_NAME to payload.lastName,
            FormField.CONTACT_ORGANIZATION to payload.organization,
            FormField.CONTACT_TITLE to payload.title,
            FormField.CONTACT_PHONE to payload.phone,
            FormField.CONTACT_EMAIL to payload.email,
            FormField.CONTACT_ADDRESS to payload.address,
            FormField.CONTACT_WEBSITE to payload.website,
            FormField.CONTACT_NOTE to payload.note,
        )
        is QrPayload.Location -> filled(
            QrType.LOCATION,
            FormField.LATITUDE to payload.latitude.toString(),
            FormField.LONGITUDE to payload.longitude.toString(),
            FormField.LOCATION_LABEL to payload.label,
        )
        is QrPayload.Event -> filled(
            QrType.EVENT,
            FormField.EVENT_TITLE to payload.title,
            FormField.EVENT_LOCATION to payload.location,
            FormField.EVENT_DESCRIPTION to payload.description,
        ).copy(eventStart = payload.start, eventEnd = payload.end ?: payload.start, eventAllDay = payload.allDay)
        is QrPayload.OtpAuth -> filled(
            QrType.OTP,
            FormField.OTP_ACCOUNT to payload.account,
            FormField.OTP_ISSUER to payload.issuer,
            FormField.OTP_SECRET to payload.secret,
            FormField.OTP_PERIOD to payload.period.toString(),
            FormField.OTP_COUNTER to payload.counter.toString(),
        ).copy(otpType = payload.type, otpAlgorithm = payload.algorithm, otpDigits = payload.digits)
    }

    private fun filled(type: QrType, vararg values: Pair<FormField, String>) = copy(type = type, texts = texts + values)

    /** Moves the end as well, so that the event keeps its length. */
    fun withEventStart(start: LocalDateTime): QrForm =
        copy(eventStart = start, eventEnd = eventEnd.plus(Duration.between(eventStart, start)))

    fun isMissing(field: FormField): Boolean = text(field).isBlank() && when (field) {
        FormField.URL, FormField.TEXT, FormField.WIFI_SSID, FormField.WIFI_PASSWORD, FormField.EMAIL_ADDRESS,
        FormField.PHONE_NUMBER, FormField.SMS_NUMBER, FormField.LATITUDE, FormField.LONGITUDE, FormField.EVENT_TITLE,
        FormField.OTP_ACCOUNT, FormField.OTP_SECRET, FormField.OTP_PERIOD, FormField.OTP_COUNTER, FormField.BARCODE,
        -> true
        // A contact needs any one of its names
        FormField.CONTACT_FIRST_NAME ->
            text(FormField.CONTACT_LAST_NAME).isBlank() && text(FormField.CONTACT_ORGANIZATION).isBlank()
        else -> false
    }

    /** Whether the field holds a value that can't be used. Empty fields are never invalid. */
    fun isInvalid(field: FormField): Boolean = text(field).isNotBlank() && when (field) {
        FormField.URL -> text(field).trim().any { it.isWhitespace() }
        FormField.LATITUDE -> coordinate(field, 90.0) == null
        FormField.LONGITUDE -> coordinate(field, 180.0) == null
        FormField.OTP_SECRET -> !base32.matches(secret())
        FormField.OTP_PERIOD -> (text(field).trim().toIntOrNull() ?: 0) < 1
        FormField.OTP_COUNTER -> (text(field).trim().toLongOrNull() ?: -1) < 0
        FormField.BARCODE -> BarcodeText.normalize(symbology, text(field)) == null
        else -> false
    }

    /** Returns `null` while something is missing or invalid. */
    fun toPayload(): QrPayload? {
        if (visibleFields.any { isMissing(it) || isInvalid(it) }) return null
        fun value(field: FormField) = text(field).trim()
        if (symbology.linear) {
            return BarcodeText.normalize(symbology, text(FormField.BARCODE))?.let { QrPayload.Text(it) }
        }
        return when (type) {
            QrType.URL -> QrPayload.Url(value(FormField.URL))
            // Spaces can be part of a text, a network name or a password
            QrType.TEXT -> QrPayload.Text(text(FormField.TEXT))
            QrType.WIFI -> QrPayload.Wifi(
                ssid = text(FormField.WIFI_SSID),
                password = if (wifiSecurity == WifiSecurity.NONE) "" else text(FormField.WIFI_PASSWORD),
                security = wifiSecurity,
                hidden = wifiHidden,
            )
            QrType.EMAIL -> QrPayload.Email(
                address = value(FormField.EMAIL_ADDRESS),
                subject = value(FormField.EMAIL_SUBJECT),
                body = value(FormField.EMAIL_BODY),
            )
            QrType.PHONE -> QrPayload.Phone(value(FormField.PHONE_NUMBER))
            QrType.SMS -> QrPayload.Sms(value(FormField.SMS_NUMBER), value(FormField.SMS_MESSAGE))
            QrType.CONTACT -> contact()
            QrType.LOCATION -> QrPayload.Location(
                latitude = coordinate(FormField.LATITUDE, 90.0) ?: return null,
                longitude = coordinate(FormField.LONGITUDE, 180.0) ?: return null,
                label = value(FormField.LOCATION_LABEL),
            )
            QrType.EVENT -> if (eventEndsBeforeStart) {
                null
            } else {
                QrPayload.Event(
                    title = value(FormField.EVENT_TITLE),
                    start = eventStart,
                    end = eventEnd,
                    allDay = eventAllDay,
                    location = value(FormField.EVENT_LOCATION),
                    description = value(FormField.EVENT_DESCRIPTION),
                )
            }
            QrType.OTP -> QrPayload.OtpAuth(
                secret = secret(),
                account = value(FormField.OTP_ACCOUNT),
                issuer = value(FormField.OTP_ISSUER),
                type = otpType,
                algorithm = otpAlgorithm,
                digits = otpDigits,
                period = value(FormField.OTP_PERIOD).toIntOrNull() ?: 30,
                counter = value(FormField.OTP_COUNTER).toLongOrNull() ?: 0,
            )
        }
    }

    private fun contact() = QrPayload.Contact(
        firstName = text(FormField.CONTACT_FIRST_NAME).trim(),
        lastName = text(FormField.CONTACT_LAST_NAME).trim(),
        phone = text(FormField.CONTACT_PHONE).trim(),
        email = text(FormField.CONTACT_EMAIL).trim(),
        organization = text(FormField.CONTACT_ORGANIZATION).trim(),
        title = text(FormField.CONTACT_TITLE).trim(),
        address = text(FormField.CONTACT_ADDRESS).trim(),
        website = text(FormField.CONTACT_WEBSITE).trim(),
        note = text(FormField.CONTACT_NOTE).trim(),
    )

    /** Accepts a decimal comma, which some keyboards offer instead of a point. */
    private fun coordinate(field: FormField, limit: Double): Double? =
        text(field).trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in -limit..limit }

    /** Services show secrets in groups and sometimes with padding, neither of which belongs in the code. */
    private fun secret(): String =
        text(FormField.OTP_SECRET).filterNot { it.isWhitespace() || it == '-' }.trimEnd('=').uppercase()

    companion object {
        private val base32 = Regex("[A-Z2-7]+")

        /** An empty form whose event starts at the next full hour. */
        fun empty(now: LocalDateTime): QrForm =
            QrForm(eventStart = now.truncatedTo(ChronoUnit.HOURS).plusHours(1))
    }
}
