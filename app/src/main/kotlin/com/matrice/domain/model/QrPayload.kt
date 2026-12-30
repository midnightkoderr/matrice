package com.matrice.domain.model

import java.time.LocalDateTime

/** The content of a QR code, independent of how it is written into the code. */
sealed interface QrPayload {
    data class Url(val url: String) : QrPayload

    data class Text(val text: String) : QrPayload

    data class Wifi(
        val ssid: String,
        val password: String = "",
        val security: WifiSecurity = WifiSecurity.WPA,
        val hidden: Boolean = false,
    ) : QrPayload

    data class Email(
        val address: String,
        val subject: String = "",
        val body: String = "",
    ) : QrPayload

    data class Phone(val number: String) : QrPayload

    data class Sms(val number: String, val message: String = "") : QrPayload

    data class Contact(
        val firstName: String = "",
        val lastName: String = "",
        val phone: String = "",
        val email: String = "",
        val organization: String = "",
        val title: String = "",
        val address: String = "",
        val website: String = "",
        val note: String = "",
    ) : QrPayload {
        val fullName: String get() = "$firstName $lastName".trim()
    }

    data class Location(
        val latitude: Double,
        val longitude: Double,
        val label: String = "",
    ) : QrPayload

    /** Times are local to the user. For [allDay] events only the dates count, and [end] is the last day. */
    data class Event(
        val title: String,
        val start: LocalDateTime,
        val end: LocalDateTime? = null,
        val allDay: Boolean = false,
        val location: String = "",
        val description: String = "",
    ) : QrPayload

    /** [period] is used by [OtpType.TOTP] and [counter] by [OtpType.HOTP]. */
    data class OtpAuth(
        val secret: String,
        val account: String,
        val issuer: String = "",
        val type: OtpType = OtpType.TOTP,
        val algorithm: OtpAlgorithm = OtpAlgorithm.SHA1,
        val digits: Int = 6,
        val period: Int = 30,
        val counter: Long = 0,
    ) : QrPayload
}

enum class WifiSecurity { WPA, WEP, SAE, NONE }

enum class OtpType { TOTP, HOTP }

enum class OtpAlgorithm { SHA1, SHA256, SHA512 }
