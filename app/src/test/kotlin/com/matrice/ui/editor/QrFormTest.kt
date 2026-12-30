package com.matrice.ui.editor

import com.matrice.domain.model.OtpType
import com.matrice.domain.model.QrPayload
import com.matrice.domain.model.WifiSecurity
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrFormTest {
    private val empty = QrForm.empty(LocalDateTime.of(2026, 5, 4, 23, 20))

    private fun form(type: QrType, vararg texts: Pair<FormField, String>) = empty.copy(type = type, texts = mapOf(*texts))

    @Test
    fun `empty forms give no payload`() {
        QrType.entries.forEach { assertNull(it.name, empty.copy(type = it).toPayload()) }
    }

    @Test
    fun `open networks need no password and drop a typed one`() {
        val wifi = form(QrType.WIFI, FormField.WIFI_SSID to "Home", FormField.WIFI_PASSWORD to "secret")
        assertEquals(QrPayload.Wifi("Home", "secret"), wifi.toPayload())
        assertEquals(
            QrPayload.Wifi("Home", "", WifiSecurity.NONE),
            wifi.copy(wifiSecurity = WifiSecurity.NONE).toPayload(),
        )
    }

    @Test
    fun `coordinates accept a decimal comma and are checked`() {
        val place = form(QrType.LOCATION, FormField.LATITUDE to "-33,85", FormField.LONGITUDE to "151.2")
        assertEquals(QrPayload.Location(-33.85, 151.2), place.toPayload())
        val outside = place.withText(FormField.LATITUDE, "91")
        assertTrue(outside.isInvalid(FormField.LATITUDE))
        assertNull(outside.toPayload())
    }

    @Test
    fun `a contact needs only one of its names`() {
        val company = form(QrType.CONTACT, FormField.CONTACT_ORGANIZATION to "Acme")
        assertEquals(QrPayload.Contact(organization = "Acme"), company.toPayload())
        assertEquals("Acme", company.summary)
        assertNull(form(QrType.CONTACT, FormField.CONTACT_PHONE to "1").toPayload())
    }

    @Test
    fun `secrets are cleaned and checked`() {
        val otp = form(QrType.OTP, FormField.OTP_ACCOUNT to "me", FormField.OTP_SECRET to "jbsw y3dp-ehpk 3pxp==")
        assertEquals("JBSWY3DPEHPK3PXP", (otp.toPayload() as QrPayload.OtpAuth).secret)
        assertTrue(otp.withText(FormField.OTP_SECRET, "01189").isInvalid(FormField.OTP_SECRET))
    }

    @Test
    fun `hidden fields do not block the code`() {
        val otp = form(
            QrType.OTP,
            FormField.OTP_ACCOUNT to "me",
            FormField.OTP_SECRET to "JBSWY3DP",
            FormField.OTP_PERIOD to "0",
        )
        assertNull(otp.toPayload())
        assertEquals(OtpType.HOTP, (otp.copy(otpType = OtpType.HOTP).toPayload() as QrPayload.OtpAuth).type)
    }

    @Test
    fun `an existing code fills the form completely`() {
        val start = LocalDateTime.of(2026, 7, 1, 18, 0)
        val payloads = listOf(
            QrPayload.Url("https://example.com"),
            QrPayload.Text(" two\nlines "),
            QrPayload.Wifi("Home", "secret", WifiSecurity.SAE, hidden = true),
            QrPayload.Email("a@example.com", "Hi", "Text"),
            QrPayload.Phone("123"),
            QrPayload.Sms("123", "Hello"),
            QrPayload.Contact("Ada", "L", "1", "a@example.com", "Org", "Dev", "Street 1", "example.com", "Note"),
            QrPayload.Location(-33.85, 151.2, "Harbour"),
            QrPayload.Event("Party", start, start.plusHours(2), location = "Home", description = "Cake"),
            QrPayload.OtpAuth("JBSWY3DP", "me", "Shop", OtpType.HOTP, digits = 8, counter = 5),
        )
        assertEquals(QrType.entries, payloads.map { it.type })
        payloads.forEach { assertEquals(it, empty.withPayload(it).toPayload()) }
    }

    @Test
    fun `moving the start keeps the length of an event`() {
        val event = form(QrType.EVENT, FormField.EVENT_TITLE to "Party")
        assertEquals(LocalDateTime.of(2026, 5, 5, 0, 0), event.eventStart)
        val moved = event.withEventStart(event.eventStart.plusDays(3))
        assertEquals(LocalDateTime.of(2026, 5, 8, 1, 0), moved.eventEnd)
        assertFalse(moved.eventEndsBeforeStart)
        assertNull(moved.copy(eventEnd = moved.eventStart.minusMinutes(1)).toPayload())
    }
}
